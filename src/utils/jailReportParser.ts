import type { JailReportRecord } from '../types/models';

const NAME_LABEL = /Offender'?s\s+Name\s*:/gi;
const CHARGES_LABEL = /CURRENT\s+CHARGES/i;
const FIELD_LABELS = [
  "Offender's Name",
  'Booking #',
  'Book Date/Time',
  'Age',
  'Address',
  'Arresting Agency',
  'Arresting Officer',
  'Arrest Date/Time',
  'Bond Amount',
  'Total Bond',
  'Bond',
  'Bail',
  'Sex',
  'Height',
  'Weight (lbs.)',
  'Weight',
  'Eye Color',
  'Hair Color',
  'Race',
  'Complexion',
];

const FEATURE_LINE = /^(?:Sex|Height|Weight(?:\s*\(lbs\.\))?|Eye\s+Color|Hair\s+Color|Race|Complexion)\s*:/i;
const SECTION_NOISE = /^(?:Features|CURRENT\s+CHARGES|News\s+Release\s+By\s+Date|MISSED|\[Name\]|\[Image.*)$/i;
const BOND_INLINE = /(?:Total\s+Bond|Bond\s+Amount|Bond|Bail)\s*[:-]?\s*(\$?\s*[\d,]+(?:\.\d{2})?|No\s+Bond|None|ROR|PR|OR\b|Hold)/i;

function escapeRegExp(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function normalizeForFields(value: string): string {
  return value
    .replace(/’/g, "'")
    .replace(/\s+/g, ' ')
    .replace(/\|/g, ' ')
    .replace(/\*\*/g, '')
    .replace(/<[^>]+>/g, ' ')
    .trim();
}

function clean(value: string): string {
  const s = value.replace(/\s+/g, ' ').trim().replace(/^[*_|]+|[*_|]+$/g, '').trim();
  return s ? s.charAt(0).toUpperCase() + s.slice(1) : s;
}

function extractField(block: string, label: string): string {
  const normalized = normalizeForFields(block);
  const nextLabels = FIELD_LABELS.filter((l) => l.toLowerCase() !== label.toLowerCase())
    .map(escapeRegExp)
    .join('|');
  const pattern = new RegExp(
    `${escapeRegExp(label)}\\s*:\\s*(.*?)(?=\\s+(?:${nextLabels})\\s*:|\\s+(?:Features|CURRENT\\s+CHARGES)(?:\\s|:|$)|$)`,
    'i'
  );
  const match = normalized.match(pattern);
  return match ? clean(match[1]) : '';
}

function extractBond(block: string): string {
  const labeled =
    extractField(block, 'Total Bond') ||
    extractField(block, 'Bond Amount') ||
    extractField(block, 'Bond') ||
    extractField(block, 'Bail');
  if (labeled) return labeled;
  const match = normalizeForFields(block).match(BOND_INLINE);
  return match ? match[1].replace(/\s+/g, ' ').trim() : '';
}

function chargesFromBlock(block: string): string {
  const match = block.match(CHARGES_LABEL);
  if (!match || match.index === undefined) return '';
  const tail = block.slice(match.index + match[0].length);
  return tail
    .split(/\r?\n/)
    .map((line) =>
      line
        .replace(/\|/g, ' ')
        .replace(/<[^>]+>/g, ' ')
        .replace(/\*\*/g, '')
        .replace(/\s+/g, ' ')
        .replace(/^[ \-_ *]+|[ \-_ *]+$/g, '')
        .trim()
    )
    .filter((line) => line && !SECTION_NOISE.test(line) && !FEATURE_LINE.test(line))
    .join('; ')
    .slice(0, 1600);
}

export function buildJailReportUrlCandidates(year: number, month: number, day: number): string[] {
  const dir = 'https://file-cdn.chattanoogan.com/old/Breaking-News/bradleycounty/';
  const yy = String(year % 100).padStart(2, '0');
  const m = String(month);
  const mm = String(month).padStart(2, '0');
  const d = String(day);
  const dd = String(day).padStart(2, '0');
  return Array.from(
    new Set([
      `${dir}arrests${m}.${dd}.${yy}.pdf`,
      `${dir}arrests${mm}.${dd}.${yy}.pdf`,
      `${dir}arrests${m}.${d}.${yy}.pdf`,
      `${dir}arrests${mm}.${d}.${yy}.pdf`,
    ])
  );
}

export function dateKeyFromYmd(year: number, month: number, day: number): string {
  return `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function parseJailReportPages(pages: string[], dateKey = ''): JailReportRecord[] {
  const records: JailReportRecord[] = [];
  pages.forEach((pageText, pageIndex) => {
    const matches = Array.from(pageText.matchAll(NAME_LABEL));
    matches.forEach((m, index) => {
      const start = m.index ?? 0;
      const end = matches[index + 1]?.index ?? pageText.length;
      const block = pageText.slice(start, end).trim();
      const name = extractField(block, "Offender's Name");
      if (!name) return;
      const bookingNumber = extractField(block, 'Booking #');
      const prefix = dateKey ? `jail-${dateKey}` : 'jail';
      const weight = extractField(block, 'Weight (lbs.)') || extractField(block, 'Weight');
      const id = `${prefix}-${pageIndex}-${index}-${bookingNumber || name.replace(/\W+/g, '').slice(0, 16)}`;
      records.push({
        id,
        name,
        bookingNumber,
        bookDateTime: extractField(block, 'Book Date/Time'),
        age: extractField(block, 'Age'),
        address: extractField(block, 'Address'),
        arrestingAgency: extractField(block, 'Arresting Agency'),
        arrestingOfficer: extractField(block, 'Arresting Officer'),
        arrestDateTime: extractField(block, 'Arrest Date/Time'),
        sex: extractField(block, 'Sex'),
        race: extractField(block, 'Race'),
        height: extractField(block, 'Height'),
        weight,
        eyeColor: extractField(block, 'Eye Color'),
        hairColor: extractField(block, 'Hair Color'),
        complexion: extractField(block, 'Complexion'),
        bond: extractBond(block),
        charges: chargesFromBlock(block),
        details: block,
        pageIndex,
        dateKey,
      });
    });
  });
  return records;
}
