package com.trillai.trillestradio.stt

import java.util.Locale

/**
 * Deterministic normalizer that converts spoken English numbers into real digits
 * (e.g. "one two three four five six seven eight nine zero" -> "1234567890",
 * "fifteen hundred north ocoee" -> "1500 north ocoee", "exit twenty five" -> "exit 25").
 *
 * Designed to be idempotent and safe for police/EMS dispatch radio prose.
 */
object SpokenDigitsNormalizer {

    private val singleDigitWords = mapOf(
        "zero" to "0",
        "oh" to "0",
        "one" to "1",
        "two" to "2",
        "three" to "3",
        "four" to "4",
        "five" to "5",
        "six" to "6",
        "seven" to "7",
        "eight" to "8",
        "nine" to "9",
    )

    private val onesValues = mapOf(
        "zero" to 0,
        "one" to 1,
        "two" to 2,
        "three" to 3,
        "four" to 4,
        "five" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "eleven" to 11,
        "twelve" to 12,
        "thirteen" to 13,
        "fourteen" to 14,
        "fifteen" to 15,
        "sixteen" to 16,
        "seventeen" to 17,
        "eighteen" to 18,
        "nineteen" to 19,
    )

    private val tensValues = mapOf(
        "twenty" to 20,
        "thirty" to 30,
        "forty" to 40,
        "fourty" to 40,
        "fifty" to 50,
        "sixty" to 60,
        "seventy" to 70,
        "eighty" to 80,
        "ninety" to 90,
    )

    private val scaleWords = setOf("hundred", "thousand", "million")

    private val numericContextPrev = setOf(
        "code", "signal", "exit", "highway", "hwy", "route", "rt", "unit", "car",
        "apt", "apartment", "suite", "ste", "lot", "mile", "marker", "mm", "room",
        "rm", "channel", "ch", "tag", "plate", "number", "num", "call",
        "dispatch", "station", "engine", "medic", "squad", "ladder", "truck",
        "district", "zone", "beat", "sector", "block", "at", "address", "age",
        "years", "yr", "speed", "mph", "floor", "box", "ten", "eleven",
        "i-75", "us", "tn", "sr", "apd", "ext", "extension", "zip", "phone",
        "cell", "pin", "case", "report", "badge", "radio", "freq", "frequency",
        "degrees", "heading", "point", "dot", "dash", "over",
    )

    private val pronounGuardPrev = setOf(
        "no", "any", "every", "some", "that", "this", "each", "either", "another",
        "only", "the", "my", "our", "your", "his", "her", "their", "its", "which",
        "what", "good", "bad", "old", "new", "big", "last", "next", "first",
    )

    private val pronounGuardNext = setOf(
        "of", "is", "was", "were", "has", "have", "had", "here", "there", "else",
        "knows", "knew", "saw", "seen", "injured", "hurt", "home", "around",
        "left", "right", "way", "time", "day", "thing", "side", "person",
    )

    private val radioPairRegex = Regex(
        "\\b(ten|eleven)[\\s-]+(zero|oh|one|two|three|four|five|six|seven|eight|nine|" +
            "twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)" +
            "(?:[\\s-]+(one|two|three|four|five|six|seven|eight|nine))?\\b",
        RegexOption.IGNORE_CASE,
    )

    private val doubleTripleRegex = Regex(
        "\\b(double|triple)\\s+(zero|oh|one|two|three|four|five|six|seven|eight|nine|\\d)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val decimalWordRegex = Regex(
        "(\\d+)\\s+(?:point|dot)\\s+((?:(?:zero|oh|one|two|three|four|five|six|seven|eight|nine|\\d)\\s*)+)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val spokenTimeRegex = Regex(
        "\\b(zero|oh|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|" +
            "thirteen|fourteen|fifteen|sixteen|seventeen|eighteen|nineteen|twenty|" +
            "twenty[- ]one|twenty[- ]two|twenty[- ]three)\\s+" +
            "(zero|oh)\\s+(one|two|three|four|five|six|seven|eight|nine)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val tokenRegex = Regex("[A-Za-z0-9]+(?:[-'][A-Za-z0-9]+)*|[^\\sA-Za-z0-9]+|\\s+")

    /**
     * Converts spoken English numbers into digits while preserving punctuation and spacing.
     */
    fun normalize(input: String): String {
        if (input.isBlank()) return input

        // Step 1: Expand "double five" -> "55", "triple zero" -> "000" and join adjacent digit runs
        var text = doubleTripleRegex.replace(input) { match ->
            val count = if (match.groupValues[1].equals("triple", ignoreCase = true)) 3 else 2
            val token = match.groupValues[2].lowercase(Locale.US)
            val digit = singleDigitWords[token] ?: token
            "__DT__${digit.repeat(count)}__DT__"
        }
        // Collapse consecutive __DT__digit__DT__ chunks with spaces between them (e.g. "triple five double zero" -> "55500")
        text = Regex("__DT__(\\d+)__DT__(?:\\s+__DT__(\\d+)__DT__)+").replace(text) { m ->
            Regex("\\d+").findAll(m.value).joinToString("") { it.value }
        }
        text = text.replace("__DT__", "")

        // Step 2: Normalize 10-codes / 11-codes with spoken parts first ("ten thirty three" -> "10-33")
        text = radioPairRegex.replace(text) { match ->
            val prefix = if (match.groupValues[1].equals("eleven", ignoreCase = true)) "11" else "10"
            val first = match.groupValues[2].lowercase(Locale.US)
            val second = match.groupValues[3].lowercase(Locale.US)
            val firstVal = tensValues[first] ?: onesValues[first] ?: singleDigitWords[first]?.toIntOrNull()
            if (firstVal == null) {
                match.value
            } else if (second.isNotBlank() && first in tensValues) {
                val secondVal = onesValues[second] ?: 0
                "$prefix-${firstVal + secondVal}"
            } else {
                "$prefix-$firstVal"
            }
        }

        // Step 3: Token-level numeric parsing (digit runs + compound numbers)
        val rawTokens = tokenRegex.findAll(text).map { it.value }.toList()
        val result = StringBuilder()

        // Track indices of non-whitespace word tokens for context checks
        val wordPositions = mutableListOf<Int>()
        rawTokens.forEachIndexed { idx, tok ->
            if (tok.isNotBlank() && tok[0].isLetterOrDigit()) {
                wordPositions.add(idx)
            }
        }

        fun prevWord(rawIdx: Int): String {
            var k = rawIdx - 1
            while (k >= 0) {
                val t = rawTokens[k]
                if (t.isNotBlank() && t[0].isLetterOrDigit()) return t.lowercase(Locale.US)
                k--
            }
            return ""
        }

        fun nextWord(rawIdx: Int): String {
            var k = rawIdx + 1
            while (k < rawTokens.size) {
                val t = rawTokens[k]
                if (t.isNotBlank() && t[0].isLetterOrDigit()) return t.lowercase(Locale.US)
                k++
            }
            return ""
        }

        var i = 0
        while (i < rawTokens.size) {
            val tok = rawTokens[i]
            val lower = tok.lowercase(Locale.US)

            if (isHyphenatedCompoundNumber(lower)) {
                val parsed = parseHyphenatedCompound(lower)
                if (parsed != null) {
                    result.append(parsed)
                    i++
                    continue
                }
            }

            if (isAnyNumberWord(lower)) {
                // Collect contiguous run of number words (allowing single whitespace between them)
                val runWords = mutableListOf<String>()
                var j = i
                var lastWordEnd = i
                var hasScaleOrTeenOrTens = false
                var hasOh = false

                while (j < rawTokens.size) {
                    val cur = rawTokens[j]
                    val curLower = cur.lowercase(Locale.US)
                    if (cur.isBlank()) {
                        j++
                        continue
                    }
                    if (curLower == "and" && runWords.isNotEmpty() && runWords.last() in scaleWords) {
                        // Look ahead for a number word after "and"
                        var peek = j + 1
                        while (peek < rawTokens.size && rawTokens[peek].isBlank()) peek++
                        if (peek < rawTokens.size && isAnyNumberWord(rawTokens[peek].lowercase(Locale.US))) {
                            runWords.add("and")
                            j++
                            continue
                        }
                        break
                    }
                    if (isAnyNumberWord(curLower) || isHyphenatedCompoundNumber(curLower)) {
                        runWords.add(curLower)
                        if (curLower in scaleWords || curLower in tensValues || isHyphenatedCompoundNumber(curLower) ||
                            (onesValues[curLower] ?: 0) >= 10
                        ) {
                            hasScaleOrTeenOrTens = true
                        }
                        if (curLower == "oh") hasOh = true
                        lastWordEnd = j
                        j++
                    } else if (cur.all { it.isDigit() } && runWords.isNotEmpty()) {
                        runWords.add(curLower)
                        lastWordEnd = j
                        j++
                    } else {
                        break
                    }
                }

                // Special safety check for lone "oh" (e.g., "Oh, I see")
                if (runWords.size == 1 && runWords[0] == "oh") {
                    result.append(tok)
                    i++
                    continue
                }

                // Special safety check for lone "one" used as a pronoun ("no one injured")
                if (runWords.size == 1 && runWords[0] == "one") {
                    val prev = prevWord(i)
                    val next = nextWord(lastWordEnd)
                    val inNumericContext = prev in numericContextPrev || next == "point" || next == "dot"
                    if (!inNumericContext && (prev in pronounGuardPrev || next in pronounGuardNext)) {
                        result.append(tok)
                        i++
                        continue
                    }
                    // Also leave isolated "one" alone when neither side suggests a number
                    if (!inNumericContext) {
                        result.append(tok)
                        i++
                        continue
                    }
                }

                // Check if lone "zero"/"two".."nine" or longer run
                val allSingleDigitsOrDigits = runWords.all {
                    it in singleDigitWords || (it.isNotEmpty() && it.all(Char::isDigit))
                }

                val converted = when {
                    runWords.size >= 2 && allSingleDigitsOrDigits -> {
                        // Concatenate spoken digit sequence into real digits: "one two three..." -> "123..."
                        runWords.joinToString("") { singleDigitWords[it] ?: it }
                    }
                    hasScaleOrTeenOrTens -> {
                        convertCompoundNumberRun(runWords)
                    }
                    runWords.size == 1 -> {
                        val w = runWords[0]
                        if (isHyphenatedCompoundNumber(w)) {
                            parseHyphenatedCompound(w)?.toString() ?: tok
                        } else if (w == "hundred" || w == "thousand") {
                            tok
                        } else {
                            singleDigitWords[w] ?: onesValues[w]?.toString() ?: tensValues[w]?.toString() ?: tok
                        }
                    }
                    hasOh && runWords.size >= 2 -> {
                        // Mixed digit run like "twenty oh five" -> "2005"
                        runWords.joinToString("") {
                            singleDigitWords[it]
                                ?: onesValues[it]?.toString()
                                ?: tensValues[it]?.toString()
                                ?: parseHyphenatedCompound(it)?.toString()
                                ?: it
                        }
                    }
                    else -> {
                        convertCompoundNumberRun(runWords)
                    }
                }

                // Only skip leading whitespace inside the run; preserve anything after lastWordEnd
                result.append(converted)
                i = lastWordEnd + 1
                continue
            }

            result.append(tok)
            i++
        }

        var output = result.toString()

        // Step 4: Normalize decimals ("451 point 5" -> "451.5", "451 dot 50" -> "451.50")
        output = decimalWordRegex.replace(output) { match ->
            val whole = match.groupValues[1]
            val fracTokens = match.groupValues[2].trim().split(Regex("\\s+"))
            val frac = fracTokens.joinToString("") { singleDigitWords[it.lowercase(Locale.US)] ?: it }
            "$whole.$frac"
        }

        // Step 5: Merge adjacent space-separated standalone single-digit sequences when clearly a phone/ID run
        // e.g. "1 2 3 4 5 6 7 8 9 0" -> "1234567890"
        output = Regex("\\b(?:\\d\\s+){2,}\\d\\b").replace(output) { match ->
            match.value.replace(Regex("\\s+"), "")
        }

        return output.replace(Regex(" {2,}"), " ").trim()
    }

    private fun isAnyNumberWord(word: String): Boolean =
        word in singleDigitWords || word in onesValues || word in tensValues || word in scaleWords

    private fun isHyphenatedCompoundNumber(word: String): Boolean {
        if (!word.contains('-')) return false
        val parts = word.split('-')
        if (parts.size != 2) return false
        return parts[0] in tensValues && parts[1] in singleDigitWords && parts[1] != "oh" && parts[1] != "zero"
    }

    private fun parseHyphenatedCompound(word: String): Int? {
        val parts = word.split('-')
        if (parts.size != 2) return null
        val t = tensValues[parts[0]] ?: return null
        val o = onesValues[parts[1]] ?: return null
        return t + o
    }

    /**
     * Handles compound English numbers including dispatch colloquialisms like
     * "fifteen hundred" -> "1500", "twenty four hundred" -> "2400",
     * "two thousand fifteen" -> "2015", "one hundred twenty five" -> "125".
     */
    private fun convertCompoundNumberRun(words: List<String>): String {
        val cleaned = words.filter { it != "and" }
        if (cleaned.isEmpty()) return ""

        // Special case: "<number> hundred [<tail>]" where <number> is 11..99 (e.g. "fifteen hundred", "twenty four hundred")
        val hundredIdx = cleaned.indexOf("hundred")
        if (hundredIdx in 1..2 && cleaned.none { it == "thousand" || it == "million" }) {
            val prefixTokens = cleaned.subList(0, hundredIdx)
            val prefixVal = parseSimpleSub100(prefixTokens)
            val tailTokens = cleaned.subList(hundredIdx + 1, cleaned.size)
            val tailVal = if (tailTokens.isEmpty()) 0 else parseSimpleSub100(tailTokens)
            if (prefixVal != null && tailVal != null && prefixVal >= 1 && prefixVal <= 99 && tailVal <= 99) {
                return (prefixVal * 100 + tailVal).toString()
            }
        }

        var total = 0L
        var current = 0L
        var consumedAny = false
        val outputParts = mutableListOf<String>()

        fun flushNumber() {
            if (consumedAny) {
                outputParts.add((total + current).toString())
                total = 0L
                current = 0L
                consumedAny = false
            }
        }

        var idx = 0
        while (idx < cleaned.size) {
            val w = cleaned[idx]
            val hyphen = parseHyphenatedCompound(w)
            when {
                hyphen != null -> {
                    if (current in 1..99 && total == 0L) flushNumber()
                    current += hyphen
                    consumedAny = true
                }
                w in onesValues -> {
                    val v = onesValues[w]!!.toLong()
                    // Add ones (1..9) to pure tens (20, 30, ..., 90) so "twenty five" -> 25; flush otherwise.
                    val canAddToTens = (current in 20L..90L && current % 10L == 0L && v in 1L..9L)
                    if (!canAddToTens && current > 0L) {
                        flushNumber()
                    }
                    current += v
                    consumedAny = true
                }
                w in tensValues -> {
                    if (current > 0 && current % 100 != 0L) {
                        // e.g. "fifteen twenty" -> "15 20" (rare, preserve separately)
                        flushNumber()
                    }
                    current += tensValues[w]!!.toLong()
                    consumedAny = true
                }
                w == "hundred" -> {
                    current = if (current == 0L) 100L else current * 100L
                    consumedAny = true
                }
                w == "thousand" -> {
                    total += (if (current == 0L) 1L else current) * 1000L
                    current = 0L
                    consumedAny = true
                }
                w == "million" -> {
                    total += (if (current == 0L) 1L else current) * 1_000_000L
                    current = 0L
                    consumedAny = true
                }
                w.all(Char::isDigit) -> {
                    flushNumber()
                    outputParts.add(w)
                }
                else -> {
                    flushNumber()
                    outputParts.add(w)
                }
            }
            idx++
        }
        flushNumber()
        return outputParts.joinToString(" ")
    }

    private fun parseSimpleSub100(tokens: List<String>): Int? {
        if (tokens.isEmpty()) return 0
        if (tokens.size == 1) {
            val t = tokens[0]
            return parseHyphenatedCompound(t) ?: tensValues[t] ?: onesValues[t] ?: t.toIntOrNull()
        }
        if (tokens.size == 2) {
            val t = tensValues[tokens[0]] ?: return null
            val o = onesValues[tokens[1]] ?: return null
            return if (o in 1..9) t + o else null
        }
        return null
    }
}
