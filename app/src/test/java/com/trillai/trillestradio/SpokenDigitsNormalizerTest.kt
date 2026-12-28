package com.trillai.trillestradio

import com.trillai.trillestradio.stt.PoliceRadioLexicon
import com.trillai.trillestradio.stt.SpokenDigitsNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenDigitsNormalizerTest {

    @Test
    fun `converts full digit sequence to real numbers`() {
        val input = "callback one two three four five six seven eight nine zero"
        val out = SpokenDigitsNormalizer.normalize(input)
        assertTrue("Expected 1234567890 in '$out'", out.contains("1234567890"))
    }

    @Test
    fun `handles double and triple digits`() {
        val out = SpokenDigitsNormalizer.normalize("unit triple five double zero responding")
        assertTrue("Expected 55500 in '$out'", out.contains("55500"))
    }

    @Test
    fun `normalizes 10 and 11 radio codes`() {
        assertEquals("10-33 emergency traffic", SpokenDigitsNormalizer.normalize("ten thirty three emergency traffic"))
        assertEquals("10-4 copy that", SpokenDigitsNormalizer.normalize("ten four copy that"))
        assertEquals("11-99 officer needs help", SpokenDigitsNormalizer.normalize("eleven ninety nine officer needs help"))
    }

    @Test
    fun `normalizes compound street and highway numbers`() {
        val fifteen = SpokenDigitsNormalizer.normalize("fifteen hundred north ocoee street")
        assertTrue("Expected 1500 in '$fifteen'", fifteen.contains("1500"))

        val twentyFour = SpokenDigitsNormalizer.normalize("twenty four hundred keith street")
        assertTrue("Expected 2400 in '$twentyFour'", twentyFour.contains("2400"))

        val exit = SpokenDigitsNormalizer.normalize("en route exit twenty five on highway sixty")
        assertTrue("Expected exit 25 in '$exit'", exit.contains("25"))
        assertTrue("Expected highway 60 in '$exit'", exit.contains("60"))
    }

    @Test
    fun `normalizes year style two thousand fifteen`() {
        val out = SpokenDigitsNormalizer.normalize("case two thousand fifteen north ocoee")
        assertTrue("Expected 2015 in '$out'", out.contains("2015"))
    }

    @Test
    fun `preserves pronoun phrases like no one`() {
        val out = SpokenDigitsNormalizer.normalize("no one injured on scene")
        assertTrue("Expected 'no one' preserved in '$out'", out.lowercase().contains("no one"))
    }

    @Test
    fun `lexicon normalization is idempotent`() {
        val samples = listOf(
            "ten thirty three at fifteen hundred north ocoee street call one two three four five six seven eight nine zero",
            "code three response exit twenty five near walmart no one injured",
            "unit four two en route to eleven ninety nine",
        )
        samples.forEach { sample ->
            val once = PoliceRadioLexicon.normalize(sample) ?: ""
            val twice = PoliceRadioLexicon.normalize(once) ?: ""
            assertEquals("Idempotence failed for '$sample'", once, twice)
        }
    }
}
