import type { TranscriptSegment } from '../types/models';

const MAX_RELATED_GAP_MS = 15 * 60_000;
const GENERIC_CODES = new Set(['10-4', '10-6', '10-7', '10-8', '10-9']);
const STOP_WORDS = new Set(['the', 'and', 'for', 'with', 'that', 'this', 'from', 'unit', 'dispatch']);

function norm(value: string): string {
  return value.toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim().replace(/\s+/g, ' ');
}

function tokens(text: string): Set<string> {
  return new Set(
    text
      .toLowerCase()
      .split(/[^a-z0-9]+/)
      .filter((t) => t.length >= 3 && !STOP_WORDS.has(t))
  );
}

function textSimilarity(a: string, b: string): number {
  const ta = tokens(a);
  const tb = tokens(b);
  if (ta.size === 0 || tb.size === 0) return 0;
  let inter = 0;
  ta.forEach((t) => {
    if (tb.has(t)) inter++;
  });
  const union = new Set([...ta, ...tb]).size;
  return union === 0 ? 0 : inter / union;
}

function significantCodes(s: TranscriptSegment): Set<string> {
  return new Set(
    s.detectedCodes.map((c) => c.toUpperCase().replace(/\s+/g, '-')).filter((c) => !GENERIC_CODES.has(c))
  );
}

function isMatterCandidate(s: TranscriptSegment): boolean {
  return (
    s.incidentCategory.toLowerCase() !== 'routine' ||
    s.urgencyLevel.toLowerCase() !== 'routine' ||
    s.matchedTriggers.length > 0 ||
    s.detectedCodes.some((c) => !GENERIC_CODES.has(c.toUpperCase())) ||
    s.resolvedLocationLabel.trim().length > 0
  );
}

function isRelated(a: TranscriptSegment, b: TranscriptSegment): boolean {
  const locA = norm(a.resolvedLocationLabel);
  const locB = norm(b.resolvedLocationLabel);
  const sameLocation =
    locA.length > 0 && locB.length > 0 && (locA === locB || locA.includes(locB) || locB.includes(locA));
  const catA = a.incidentCategory.toLowerCase();
  const catB = b.incidentCategory.toLowerCase();
  const sameCategory = catA === catB && catA !== 'routine';
  const codesA = significantCodes(a);
  const codesB = significantCodes(b);
  const hasSharedCodes = [...codesA].some((c) => codesB.has(c));
  const trigA = new Set(a.matchedTriggers.map(norm).filter(Boolean));
  const hasSharedTriggers = b.matchedTriggers.map(norm).some((t) => t && trigA.has(t));
  const sim = textSimilarity(a.text, b.text);

  if (sameLocation && (sameCategory || hasSharedCodes || hasSharedTriggers || sim >= 0.35)) return true;
  if (sameCategory && hasSharedCodes && sim >= 0.25) return true;
  if (hasSharedTriggers && (sameLocation || (sameCategory && sim >= 0.2))) return true;
  if (sameLocation && sim >= 0.55) return true;
  return false;
}

export function analyzeMatters(input: TranscriptSegment[]): TranscriptSegment[] {
  if (input.length === 0) return [];
  const existingNotes = new Map<string, string>();
  for (const seg of input) {
    if (seg.matterId && seg.matterNotes) existingNotes.set(seg.matterId, seg.matterNotes);
  }
  const ordered = [...input].sort((a, b) => a.timestampMs - b.timestampMs);
  interface Matter {
    id: string;
    title: string;
    startMs: number;
    endMs: number;
    notes: string;
    representative: TranscriptSegment;
    ids: string[];
  }
  const matters: Matter[] = [];
  const assignments = new Map<string, Matter>();

  for (const seg of ordered) {
    if (!isMatterCandidate(seg)) continue;
    const segEnd = Math.max(seg.timestampMs, seg.timestampMs + Math.max(0, seg.durationMs));
    let best: Matter | undefined;
    let bestGap = Infinity;
    for (const m of matters) {
      const gap = seg.timestampMs - m.endMs;
      if (seg.timestampMs >= m.startMs && gap <= MAX_RELATED_GAP_MS && isRelated(seg, m.representative)) {
        if (gap < bestGap) {
          bestGap = gap;
          best = m;
        }
      }
    }
    const matter =
      best ??
      (() => {
        const created: Matter = {
          id: `matter-${seg.id}`,
          title: `${seg.incidentCategory || 'Radio report'} · ${seg.resolvedLocationLabel || seg.feedName}`,
          startMs: seg.timestampMs,
          endMs: segEnd,
          notes: existingNotes.get(`matter-${seg.id}`) ?? '',
          representative: seg,
          ids: [],
        };
        matters.push(created);
        return created;
      })();

    matter.endMs = Math.max(matter.endMs, segEnd);
    matter.ids.push(seg.id);
    assignments.set(seg.id, matter);
  }

  return ordered
    .map((seg) => {
      const matter = assignments.get(seg.id);
      if (!matter) return seg;
      return {
        ...seg,
        matterId: matter.id,
        matterTitle: matter.title,
        matterStartMs: matter.startMs,
        matterEndMs: matter.endMs,
        matterNotes: existingNotes.get(matter.id) ?? matter.notes,
        matterTranscriptCount: matter.ids.length,
      };
    })
    .sort((a, b) => b.timestampMs - a.timestampMs);
}
