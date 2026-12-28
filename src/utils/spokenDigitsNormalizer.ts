const SINGLE_DIGIT_WORDS: Record<string, string> = {
  zero: '0',
  oh: '0',
  one: '1',
  two: '2',
  three: '3',
  four: '4',
  five: '5',
  six: '6',
  seven: '7',
  eight: '8',
  nine: '9',
};

const ONES_VALUES: Record<string, number> = {
  zero: 0,
  one: 1,
  two: 2,
  three: 3,
  four: 4,
  five: 5,
  six: 6,
  seven: 7,
  eight: 8,
  nine: 9,
  ten: 10,
  eleven: 11,
  twelve: 12,
  thirteen: 13,
  fourteen: 14,
  fifteen: 15,
  sixteen: 16,
  seventeen: 17,
  eighteen: 18,
  nineteen: 19,
};

const TENS_VALUES: Record<string, number> = {
  twenty: 20,
  thirty: 30,
  forty: 40,
  fourty: 40,
  fifty: 50,
  sixty: 60,
  seventy: 70,
  eighty: 80,
  ninety: 90,
};

const SCALE_WORDS = new Set(['hundred', 'thousand', 'million']);

const NUMERIC_CONTEXT_PREV = new Set([
  'code', 'signal', 'exit', 'highway', 'hwy', 'route', 'rt', 'unit', 'car',
  'apt', 'apartment', 'suite', 'ste', 'lot', 'mile', 'marker', 'mm', 'room',
  'rm', 'channel', 'ch', 'tag', 'plate', 'number', 'num', 'call',
  'dispatch', 'station', 'engine', 'medic', 'squad', 'ladder', 'truck',
  'district', 'zone', 'beat', 'sector', 'block', 'at', 'address', 'age',
  'years', 'yr', 'speed', 'mph', 'floor', 'box', 'ten', 'eleven',
  'i-75', 'us', 'tn', 'sr', 'apd', 'ext', 'extension', 'zip', 'phone',
  'cell', 'pin', 'case', 'report', 'badge', 'radio', 'freq', 'frequency',
  'degrees', 'heading', 'point', 'dot', 'dash', 'over',
]);

const PRONOUN_GUARD_PREV = new Set([
  'no', 'any', 'every', 'some', 'that', 'this', 'each', 'either', 'another',
  'only', 'the', 'my', 'our', 'your', 'his', 'her', 'their', 'its', 'which',
  'what', 'good', 'bad', 'old', 'new', 'big', 'last', 'next', 'first',
]);

const PRONOUN_GUARD_NEXT = new Set([
  'of', 'is', 'was', 'were', 'has', 'have', 'had', 'here', 'there', 'else',
  'knows', 'knew', 'saw', 'seen', 'injured', 'hurt', 'home', 'around',
  'left', 'right', 'way', 'time', 'day', 'thing', 'side', 'person',
]);

const RADIO_PAIR_REGEX =
  /\b(ten|eleven)[\s-]+(zero|oh|one|two|three|four|five|six|seven|eight|nine|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)(?:[\s-]+(one|two|three|four|five|six|seven|eight|nine))?\b/gi;

const DOUBLE_TRIPLE_REGEX =
  /\b(double|triple)\s+(zero|oh|one|two|three|four|five|six|seven|eight|nine|\d)\b/gi;

const DECIMAL_WORD_REGEX =
  /(\d+)\s+(?:point|dot)\s+((?:(?:zero|oh|one|two|three|four|five|six|seven|eight|nine|\d)\s*)+)\b/gi;

const TOKEN_REGEX = /[A-Za-z0-9]+(?:[-'][A-Za-z0-9]+)*|[^\sA-Za-z0-9]+|\s+/g;

function isAnyNumberWord(word: string): boolean {
  return (
    word in SINGLE_DIGIT_WORDS ||
    word in ONES_VALUES ||
    word in TENS_VALUES ||
    SCALE_WORDS.has(word)
  );
}

function isHyphenatedCompoundNumber(word: string): boolean {
  if (!word.includes('-')) return false;
  const parts = word.split('-');
  if (parts.length !== 2) return false;
  return (
    parts[0] in TENS_VALUES &&
    parts[1] in SINGLE_DIGIT_WORDS &&
    parts[1] !== 'oh' &&
    parts[1] !== 'zero'
  );
}

function parseHyphenatedCompound(word: string): number | null {
  const parts = word.split('-');
  if (parts.length !== 2) return null;
  const t = TENS_VALUES[parts[0]];
  const o = ONES_VALUES[parts[1]];
  if (t === undefined || o === undefined) return null;
  return t + o;
}

function parseSimpleSub100(tokens: string[]): number | null {
  if (tokens.length === 0) return 0;
  if (tokens.length === 1) {
    const t = tokens[0];
    const h = parseHyphenatedCompound(t);
    if (h !== null) return h;
    if (t in TENS_VALUES) return TENS_VALUES[t];
    if (t in ONES_VALUES) return ONES_VALUES[t];
    const n = Number(t);
    return Number.isInteger(n) ? n : null;
  }
  if (tokens.length === 2) {
    const t = TENS_VALUES[tokens[0]];
    const o = ONES_VALUES[tokens[1]];
    if (t !== undefined && o !== undefined && o >= 1 && o <= 9) return t + o;
  }
  return null;
}

function convertCompoundNumberRun(words: string[]): string {
  const cleaned = words.filter((w) => w !== 'and');
  if (cleaned.length === 0) return '';

  const hundredIdx = cleaned.indexOf('hundred');
  if (
    hundredIdx >= 1 &&
    hundredIdx <= 2 &&
    !cleaned.some((w) => w === 'thousand' || w === 'million')
  ) {
    const prefixVal = parseSimpleSub100(cleaned.slice(0, hundredIdx));
    const tailVal =
      hundredIdx + 1 < cleaned.length
        ? parseSimpleSub100(cleaned.slice(hundredIdx + 1))
        : 0;
    if (
      prefixVal !== null &&
      tailVal !== null &&
      prefixVal >= 1 &&
      prefixVal <= 99 &&
      tailVal <= 99
    ) {
      return String(prefixVal * 100 + tailVal);
    }
  }

  let total = 0;
  let current = 0;
  let consumedAny = false;
  const outputParts: string[] = [];

  const flushNumber = () => {
    if (consumedAny) {
      outputParts.push(String(total + current));
      total = 0;
      current = 0;
      consumedAny = false;
    }
  };

  for (const w of cleaned) {
    const hyphen = parseHyphenatedCompound(w);
    if (hyphen !== null) {
      if (current >= 1 && current <= 99 && total === 0) flushNumber();
      current += hyphen;
      consumedAny = true;
    } else if (w in ONES_VALUES) {
      const v = ONES_VALUES[w];
      const canAddToTens = current >= 20 && current <= 90 && current % 10 === 0 && v >= 1 && v <= 9;
      if (!canAddToTens && current > 0) flushNumber();
      current += v;
      consumedAny = true;
    } else if (w in TENS_VALUES) {
      if (current > 0 && current % 100 !== 0) flushNumber();
      current += TENS_VALUES[w];
      consumedAny = true;
    } else if (w === 'hundred') {
      current = current === 0 ? 100 : current * 100;
      consumedAny = true;
    } else if (w === 'thousand') {
      total += (current === 0 ? 1 : current) * 1000;
      current = 0;
      consumedAny = true;
    } else if (w === 'million') {
      total += (current === 0 ? 1 : current) * 1_000_000;
      current = 0;
      consumedAny = true;
    } else if (/^\d+$/.test(w)) {
      flushNumber();
      outputParts.push(w);
    } else {
      flushNumber();
      outputParts.push(w);
    }
  }
  flushNumber();
  return outputParts.join(' ');
}

export function normalizeSpokenDigits(input: string): string {
  if (!input.trim()) return input;

  // Step 1: Expand "double five" -> "55", "triple zero" -> "000"
  let text = input.replace(DOUBLE_TRIPLE_REGEX, (_, mult: string, tok: string) => {
    const count = mult.toLowerCase() === 'triple' ? 3 : 2;
    const digit = SINGLE_DIGIT_WORDS[tok.toLowerCase()] ?? tok;
    return `__DT__${digit.repeat(count)}__DT__`;
  });
  text = text.replace(/__DT__(\d+)__DT__(?:\s+__DT__(\d+)__DT__)+/g, (m) =>
    (m.match(/\d+/g) ?? []).join('')
  );
  text = text.replace(/__DT__/g, '');

  // Step 2: Normalize 10-codes / 11-codes with spoken parts ("ten thirty three" -> "10-33")
  text = text.replace(RADIO_PAIR_REGEX, (full, p: string, f: string, s?: string) => {
    const prefix = p.toLowerCase() === 'eleven' ? '11' : '10';
    const first = f.toLowerCase();
    const second = (s ?? '').toLowerCase();
    const firstVal =
      TENS_VALUES[first] ??
      ONES_VALUES[first] ??
      (SINGLE_DIGIT_WORDS[first] !== undefined ? Number(SINGLE_DIGIT_WORDS[first]) : undefined);
    if (firstVal === undefined) return full;
    if (second && first in TENS_VALUES) {
      const secondVal = ONES_VALUES[second] ?? 0;
      return `${prefix}-${firstVal + secondVal}`;
    }
    return `${prefix}-${firstVal}`;
  });

  // Step 3: Token-level numeric parsing
  const rawTokens = text.match(TOKEN_REGEX) ?? [];
  const result: string[] = [];

  const prevWord = (rawIdx: number): string => {
    for (let k = rawIdx - 1; k >= 0; k--) {
      const t = rawTokens[k];
      if (t.trim() && /[A-Za-z0-9]/.test(t[0])) return t.toLowerCase();
    }
    return '';
  };

  const nextWord = (rawIdx: number): string => {
    for (let k = rawIdx + 1; k < rawTokens.length; k++) {
      const t = rawTokens[k];
      if (t.trim() && /[A-Za-z0-9]/.test(t[0])) return t.toLowerCase();
    }
    return '';
  };

  let i = 0;
  while (i < rawTokens.length) {
    const tok = rawTokens[i];
    const lower = tok.toLowerCase();

    if (isHyphenatedCompoundNumber(lower)) {
      const parsed = parseHyphenatedCompound(lower);
      if (parsed !== null) {
        result.push(String(parsed));
        i++;
        continue;
      }
    }

    if (isAnyNumberWord(lower)) {
      const runWords: string[] = [];
      let j = i;
      let lastWordEnd = i;
      let hasScaleOrTeenOrTens = false;
      let hasOh = false;

      while (j < rawTokens.length) {
        const cur = rawTokens[j];
        const curLower = cur.toLowerCase();
        if (!cur.trim()) {
          j++;
          continue;
        }
        if (curLower === 'and' && runWords.length > 0 && SCALE_WORDS.has(runWords[runWords.length - 1])) {
          let peek = j + 1;
          while (peek < rawTokens.length && !rawTokens[peek].trim()) peek++;
          if (peek < rawTokens.length && isAnyNumberWord(rawTokens[peek].toLowerCase())) {
            runWords.push('and');
            j++;
            continue;
          }
          break;
        }
        if (isAnyNumberWord(curLower) || isHyphenatedCompoundNumber(curLower)) {
          runWords.push(curLower);
          if (
            SCALE_WORDS.has(curLower) ||
            curLower in TENS_VALUES ||
            isHyphenatedCompoundNumber(curLower) ||
            (ONES_VALUES[curLower] ?? 0) >= 10
          ) {
            hasScaleOrTeenOrTens = true;
          }
          if (curLower === 'oh') hasOh = true;
          lastWordEnd = j;
          j++;
        } else if (/^\d+$/.test(cur) && runWords.length > 0) {
          runWords.push(curLower);
          lastWordEnd = j;
          j++;
        } else {
          break;
        }
      }

      if (runWords.length === 1 && runWords[0] === 'oh') {
        result.push(tok);
        i++;
        continue;
      }

      if (runWords.length === 1 && runWords[0] === 'one') {
        const prev = prevWord(i);
        const next = nextWord(lastWordEnd);
        const inNumericContext = NUMERIC_CONTEXT_PREV.has(prev) || next === 'point' || next === 'dot';
        if (!inNumericContext && (PRONOUN_GUARD_PREV.has(prev) || PRONOUN_GUARD_NEXT.has(next))) {
          result.push(tok);
          i++;
          continue;
        }
        if (!inNumericContext) {
          result.push(tok);
          i++;
          continue;
        }
      }

      const allSingleDigitsOrDigits = runWords.every(
        (w) => w in SINGLE_DIGIT_WORDS || /^\d+$/.test(w)
      );

      let converted: string;
      if (runWords.length >= 2 && allSingleDigitsOrDigits) {
        converted = runWords.map((w) => SINGLE_DIGIT_WORDS[w] ?? w).join('');
      } else if (hasScaleOrTeenOrTens) {
        converted = convertCompoundNumberRun(runWords);
      } else if (runWords.length === 1) {
        const w = runWords[0];
        if (isHyphenatedCompoundNumber(w)) {
          converted = String(parseHyphenatedCompound(w) ?? tok);
        } else if (w === 'hundred' || w === 'thousand') {
          converted = tok;
        } else {
          converted =
            SINGLE_DIGIT_WORDS[w] ??
            (ONES_VALUES[w] !== undefined ? String(ONES_VALUES[w]) : undefined) ??
            (TENS_VALUES[w] !== undefined ? String(TENS_VALUES[w]) : undefined) ??
            tok;
        }
      } else if (hasOh && runWords.length >= 2) {
        converted = runWords
          .map(
            (w) =>
              SINGLE_DIGIT_WORDS[w] ??
              (ONES_VALUES[w] !== undefined ? String(ONES_VALUES[w]) : undefined) ??
              (TENS_VALUES[w] !== undefined ? String(TENS_VALUES[w]) : undefined) ??
              (parseHyphenatedCompound(w) !== null ? String(parseHyphenatedCompound(w)) : undefined) ??
              w
          )
          .join('');
      } else {
        converted = convertCompoundNumberRun(runWords);
      }

      result.push(converted);
      i = lastWordEnd + 1;
      continue;
    }

    result.push(tok);
    i++;
  }

  let output = result.join('');
  output = output.replace(DECIMAL_WORD_REGEX, (_, whole: string, fracRaw: string) => {
    const frac = fracRaw
      .trim()
      .split(/\s+/)
      .map((t) => SINGLE_DIGIT_WORDS[t.toLowerCase()] ?? t)
      .join('');
    return `${whole}.${frac}`;
  });
  output = output.replace(/\b(?:\d\s+){2,}\d\b/g, (m) => m.replace(/\s+/g, ''));

  return output.replace(/ {2,}/g, ' ').trim();
}
