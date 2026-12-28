import type { TriggerRule } from '../types/models';
import { normalizeSpokenDigits } from './spokenDigitsNormalizer';

const PHRASE_REPLACEMENTS: Array<[RegExp, string]> = [
  [/\bcode[- ]?([1-8])\b/gi, 'CODE $1'],
  [/\bbe on the lookout\b/gi, 'BOLO'],
  [/\ball points bulletin\b/gi, 'APB'],
  [/\bmotor vehicle accident\b/gi, 'MVA'],
  [/\bdriving under the influence\b/gi, 'DUI'],
  [/\bemergency medical services\b/gi, 'EMS'],
  [/\bgunshot wound\b/gi, 'GSW'],
  [/\bno further action\b/gi, 'NFA'],
  [/\bperson of interest\b/gi, 'POI'],
  [/\bsignal[- ]?100\b/gi, 'SIGNAL 100'],
  [/\b10[- ]+(\d{1,3})\b/gi, '10-$1'],
  [/\b11[- ]+(\d{2})\b/gi, '11-$1'],
];

const CODE_PATTERNS: RegExp[] = [
  /\b10-\d{1,3}\b/gi,
  /\b11-\d{2}\b/gi,
  /\bCODE\s+[1-8]\b/gi,
  /\bSIGNAL\s+\d{1,3}\b/gi,
  /\b(?:BOLO|APB|MVA|DUI|EMS|GSW|GOA|UTL|ATL|DOA|ETA|RP)\b/gi,
  /\b(?:187|211|245|415|459|484|502|503|901|911)\b/g,
];

const HALLUCINATION_PATTERNS: RegExp[] = [
  /^\s*\[\s*(blank_audio|music|silence|applause|laughter|inaudible|noise|static)\s*]\s*$/i,
  /^\s*\(\s*(music|silence|applause|laughter|inaudible|noise|static|buzzing|beeping)\s*\)\s*$/i,
  /^\s*(thank you for watching|thanks for watching|subscribe|subtitles by.*)\s*\.?\s*$/i,
  /^\s*[^\w\s]+\s*$/,
];

const SHORT_RADIO_REPLACEMENTS: Array<[RegExp, string]> = [
  [/^\s*(?:ten\s*four|10[- ]?4)\s*\.?\s*$/i, '10-4.'],
  [/^\s*(?:i\s+)?copy(?:\s+that)?\s*\.?\s*$/i, 'I copy.'],
  [/^\s*(?:ten\s*eight|10[- ]?8)\s*\.?\s*$/i, '10-8.'],
  [/^\s*(?:ten\s*seven|10[- ]?7)\s*\.?\s*$/i, '10-7.'],
  [/^\s*clear\s*\.?\s*$/i, 'Clear.'],
  [/^\s*go\s+ahead\s*\.?\s*$/i, 'Go ahead.'],
  [/^\s*affirmative\s*\.?\s*$/i, 'Affirmative.'],
  [/^\s*negative\s*\.?\s*$/i, 'Negative.'],
  [/^\s*stand\s*by\s*\.?\s*$/i, 'Stand by.'],
  [/^\s*en\s*route\s*\.?\s*$/i, 'En route.'],
  [/^\s*on\s*scene\s*\.?\s*$/i, 'On scene.'],
];

const SHORT_RADIO_WHITELIST =
  /^(?:10-\d{1,3}|copy|i copy|clear|go ahead|affirmative|negative|stand by|en route|on scene|received|roger|ok|k)\.?$/i;

function escapeRegExp(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

export function normalizeRadioTranscript(raw: string): string | null {
  const trimmed = raw.trim().replace(/\s+/g, ' ');
  if (!trimmed) return null;
  if (HALLUCINATION_PATTERNS.some((r) => r.test(trimmed))) return null;

  for (const [pattern, formatted] of SHORT_RADIO_REPLACEMENTS) {
    if (pattern.test(trimmed)) return formatted;
  }
  if (trimmed.length < 2 && !SHORT_RADIO_WHITELIST.test(trimmed)) return null;

  let normalized = normalizeSpokenDigits(trimmed);
  if (!normalized.trim()) return null;

  for (const [pattern, replacement] of PHRASE_REPLACEMENTS) {
    normalized = normalized.replace(pattern, replacement);
  }
  const cleaned = normalized.trim();
  return cleaned || null;
}

export function extractRadioCodes(text: string): string[] {
  const found = new Set<string>();
  for (const regex of CODE_PATTERNS) {
    const matches = text.match(regex);
    if (matches) {
      for (const m of matches) {
        found.add(m.toUpperCase().replace(/\s+/g, ' '));
      }
    }
  }
  return Array.from(found);
}

export function matchTriggerRules(
  text: string,
  rules: TriggerRule[],
  caseSensitive = false,
  wholeWord = true
): TriggerRule[] {
  if (!text.trim() || rules.length === 0) return [];
  const compactText = text.replace(/-/g, ' ').replace(/\s+/g, ' ');
  const flags = caseSensitive ? '' : 'i';

  return rules.filter((rule) => {
    if (!rule.isEnabled) return false;
    const needle = rule.phrase.trim();
    if (!needle) return false;
    const compactNeedle = needle.replace(/-/g, ' ').replace(/\s+/g, ' ');

    if (wholeWord) {
      const pattern = new RegExp(`(?<![A-Za-z0-9])${escapeRegExp(needle)}(?![A-Za-z0-9])`, flags);
      const compactPattern = new RegExp(
        `(?<![A-Za-z0-9])${escapeRegExp(compactNeedle)}(?![A-Za-z0-9])`,
        flags
      );
      return pattern.test(text) || compactPattern.test(compactText);
    }

    if (caseSensitive) {
      return text.includes(needle) || compactText.includes(compactNeedle);
    }
    return (
      text.toLowerCase().includes(needle.toLowerCase()) ||
      compactText.toLowerCase().includes(compactNeedle.toLowerCase())
    );
  });
}
