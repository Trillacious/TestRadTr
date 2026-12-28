package com.trillai.trillestradio.stt

import com.trillai.trillestradio.data.model.TriggerRule
import java.util.regex.Pattern

object PoliceRadioLexicon {

    private val phraseReplacements: List<Pair<Regex, String>> = listOf(
        Regex("\\bcode[- ]?([1-8])\\b", RegexOption.IGNORE_CASE) to "CODE $1",
        Regex("\\bbe on the lookout\\b", RegexOption.IGNORE_CASE) to "BOLO",
        Regex("\\ball points bulletin\\b", RegexOption.IGNORE_CASE) to "APB",
        Regex("\\bmotor vehicle accident\\b", RegexOption.IGNORE_CASE) to "MVA",
        Regex("\\bdriving under the influence\\b", RegexOption.IGNORE_CASE) to "DUI",
        Regex("\\bemergency medical services\\b", RegexOption.IGNORE_CASE) to "EMS",
        Regex("\\bgunshot wound\\b", RegexOption.IGNORE_CASE) to "GSW",
        Regex("\\bno further action\\b", RegexOption.IGNORE_CASE) to "NFA",
        Regex("\\bperson of interest\\b", RegexOption.IGNORE_CASE) to "POI",
        Regex("\\bsignal[- ]?100\\b", RegexOption.IGNORE_CASE) to "SIGNAL 100",
        Regex("\\b10[- ]+(\\d{1,3})\\b", RegexOption.IGNORE_CASE) to "10-$1",
        Regex("\\b11[- ]+(\\d{2})\\b", RegexOption.IGNORE_CASE) to "11-$1",
    )

    private val codePatterns: List<Regex> = listOf(
        Regex("\\b10-\\d{1,3}\\b", RegexOption.IGNORE_CASE),
        Regex("\\b11-\\d{2}\\b", RegexOption.IGNORE_CASE),
        Regex("\\bCODE\\s+[1-8]\\b", RegexOption.IGNORE_CASE),
        Regex("\\bSIGNAL\\s+\\d{1,3}\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(?:BOLO|APB|MVA|DUI|EMS|GSW|GOA|UTL|ATL|DOA|ETA|RP)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(?:187|211|245|415|459|484|502|503|901|911)\\b"),
    )

    private val hallucinationPatterns: List<Regex> = listOf(
        Regex("^\\s*\\[\\s*(blank_audio|music|silence|applause|laughter|inaudible|noise|static)\\s*]\\s*$", RegexOption.IGNORE_CASE),
        Regex("^\\s*\\(\\s*(music|silence|applause|laughter|inaudible|noise|static|buzzing|beeping)\\s*\\)\\s*$", RegexOption.IGNORE_CASE),
        Regex("^\\s*(thank you for watching|thanks for watching|subscribe|subtitles by.*)\\s*\\.?\\s*$", RegexOption.IGNORE_CASE),
        Regex("^\\s*[\\p{Punct}\\s]+\\s*$"),
    )

    private val shortRadioReplacements: List<Pair<Regex, String>> = listOf(
        Regex("^\\s*(?:ten\\s*four|10[- ]?4)\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "10-4.",
        Regex("^\\s*(?:i\\s+)?copy(?:\\s+that)?\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "I copy.",
        Regex("^\\s*(?:ten\\s*eight|10[- ]?8)\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "10-8.",
        Regex("^\\s*(?:ten\\s*seven|10[- ]?7)\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "10-7.",
        Regex("^\\s*clear\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "Clear.",
        Regex("^\\s*go\\s+ahead\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "Go ahead.",
        Regex("^\\s*affirmative\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "Affirmative.",
        Regex("^\\s*negative\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "Negative.",
        Regex("^\\s*stand\\s*by\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "Stand by.",
        Regex("^\\s*en\\s*route\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "En route.",
        Regex("^\\s*on\\s*scene\\s*\\.?\\s*$", RegexOption.IGNORE_CASE) to "On scene.",
    )

    private val shortRadioWhitelist = Regex(
        "^(?:10-\\d{1,3}|copy|i copy|clear|go ahead|affirmative|negative|stand by|en route|on scene|received|roger|ok|k)\\.?$",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Cleans raw on-device or cloud STT output into crisp scanner transcript text,
     * converting all spoken numbers to digits (e.g. "1234567890", "1500", "10-33")
     * and preserving short dispatch acknowledgements like "10-4." or "I copy.".
     * Returns null when the output is a known silence hallucination or pure noise.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return null
        if (hallucinationPatterns.any { it.matches(trimmed) }) return null

        // Preserve & crisp up short radio acknowledgements immediately
        for ((pattern, formatted) in shortRadioReplacements) {
            if (pattern.matches(trimmed)) return formatted
        }
        if (trimmed.length < 2 && !shortRadioWhitelist.matches(trimmed)) return null

        // Convert spoken English numbers into real digits first
        var normalized = SpokenDigitsNormalizer.normalize(trimmed)
        if (normalized.isBlank()) return null

        for ((pattern, replacement) in phraseReplacements) {
            normalized = pattern.replace(normalized, replacement)
        }
        val cleaned = normalized.trim()
        if (cleaned.isBlank()) return null
        return cleaned
    }

    /**
     * Extracts unique dispatch codes and radio abbreviations (e.g. "10-4", "CODE 3", "BOLO").
     */
    fun extractCodes(text: String): List<String> {
        val found = linkedSetOf<String>()
        for (regex in codePatterns) {
            regex.findAll(text).forEach { match ->
                found.add(match.value.uppercase().replace(Regex("\\s+"), " "))
            }
        }
        return found.toList()
    }

    /**
     * Matches enabled user trigger rules against normalized transcript text.
     * Supports whole-word/phrase matching and optional case sensitivity.
     */
    fun matchTriggers(
        text: String,
        rules: List<TriggerRule>,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = true,
    ): List<TriggerRule> {
        if (text.isBlank() || rules.isEmpty()) return emptyList()
        val compactText = text.replace("-", " ").replace(Regex("\\s+"), " ")
        val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)

        return rules.filter { rule ->
            if (!rule.isEnabled) return@filter false
            val needle = rule.phrase.trim()
            if (needle.isEmpty()) return@filter false
            val compactNeedle = needle.replace("-", " ").replace(Regex("\\s+"), " ")
            if (wholeWord) {
                val pattern = Regex("(?<![A-Za-z0-9])${Pattern.quote(needle)}(?![A-Za-z0-9])", options)
                val compactPattern = Regex("(?<![A-Za-z0-9])${Pattern.quote(compactNeedle)}(?![A-Za-z0-9])", options)
                pattern.containsMatchIn(text) || compactPattern.containsMatchIn(compactText)
            } else {
                val flags = !caseSensitive
                text.contains(needle, ignoreCase = flags) || compactText.contains(compactNeedle, ignoreCase = flags)
            }
        }
    }
}
