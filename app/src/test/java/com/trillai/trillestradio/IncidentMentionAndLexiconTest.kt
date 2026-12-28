package com.trillai.trillestradio

import com.trillai.trillestradio.data.model.TranscriptCorrectionLearner
import com.trillai.trillestradio.data.model.TriggerRule
import com.trillai.trillestradio.stt.IncidentMentionCategory
import com.trillai.trillestradio.stt.IncidentMentionClassifier
import com.trillai.trillestradio.stt.PoliceRadioLexicon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentMentionAndLexiconTest {

    @Test
    fun `disclaimer string matches required copy`() {
        assertEquals("Not a verified crime report", IncidentMentionClassifier.DISCLAIMER)
    }

    @Test
    fun `classifies all 9 incident mention categories`() {
        val cases = listOf(
            "robbery in progress at walmart" to IncidentMentionCategory.CRIME,
            "shots fired near keith street" to IncidentMentionCategory.WEAPON,
            "10-33 officer needs help structure fire" to IncidentMentionCategory.EMERGENCY,
            "domestic disturbance loud fight" to IncidentMentionCategory.DISTURBANCE,
            "subject detained in custody" to IncidentMentionCategory.CUSTODY,
            "traffic crash rollover lane blocked" to IncidentMentionCategory.TRAFFIC,
            "high speed pursuit fleeing north" to IncidentMentionCategory.CHASE,
            "bomb threat lockdown reported" to IncidentMentionCategory.THREAT,
            "unresponsive body found possible doa" to IncidentMentionCategory.DEAD,
        )
        cases.forEach { (text, expected) ->
            val (cats, terms) = IncidentMentionClassifier.classify(text)
            assertTrue("Expected $expected for '$text', got $cats", expected in cats)
            assertTrue("Expected matched terms for '$text'", terms.isNotEmpty())
        }
    }

    @Test
    fun `trigger matching respects caseSensitive and wholeWord flags`() {
        val rule = TriggerRule(id = "r1", phrase = "Fire", isEnabled = true)
        val partial = PoliceRadioLexicon.matchTriggers("backfire heard", listOf(rule), caseSensitive = false, wholeWord = true)
        assertTrue("Whole word should reject 'backfire'", partial.isEmpty())

        val substr = PoliceRadioLexicon.matchTriggers("backfire heard", listOf(rule), caseSensitive = false, wholeWord = false)
        assertEquals(1, substr.size)

        val wrongCase = PoliceRadioLexicon.matchTriggers("fire on ocoee", listOf(rule), caseSensitive = true, wholeWord = true)
        assertTrue("Case-sensitive should reject lowercase 'fire'", wrongCase.isEmpty())

        val exactCase = PoliceRadioLexicon.matchTriggers("Fire on Ocoee", listOf(rule), caseSensitive = true, wholeWord = true)
        assertEquals(1, exactCase.size)
    }

    @Test
    fun `correction learner applies learned replacements recursively`() {
        var rules = TranscriptCorrectionLearner.learn(emptyList(), "oquee street", "Ocoee Street")
        rules = TranscriptCorrectionLearner.learn(rules, "paul huf", "Paul Huff")
        val corrected = TranscriptCorrectionLearner.apply("en route oquee street near paul huf", rules)
        assertTrue(corrected.contains("Ocoee Street"))
        assertTrue(corrected.contains("Paul Huff"))
        assertFalse(corrected.contains("oquee street", ignoreCase = true))
    }

    @Test
    fun `preserves short police radio statements cleanly`() {
        val cases = listOf(
            "ten four" to "10-4.",
            "i copy" to "I copy.",
            "ten eight" to "10-8.",
            "clear" to "Clear.",
        )
        cases.forEach { (raw, expected) ->
            val out = PoliceRadioLexicon.normalize(raw)
            assertEquals("Expected '$expected' for '$raw'", expected, out)
        }
    }
}
