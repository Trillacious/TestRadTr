package com.trillai.trillestradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.trillai.trillestradio.data.local.ScannerPreferences
import com.trillai.trillestradio.ui.theme.AppThemeId
import com.trillai.trillestradio.ui.theme.TranscriptDensity
import com.trillai.trillestradio.ui.theme.TranscriptTextSize
import com.trillai.trillestradio.ui.theme.paletteFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndSettingsTest {

    @Test
    fun `all 7 themes resolve palettes cleanly`() {
        assertEquals(7, AppThemeId.entries.size)
        AppThemeId.entries.forEach { id ->
            val p = paletteFor(id)
            assertEquals(id, p.id)
        }
        assertTrue(paletteFor(AppThemeId.DAYLIGHT).id.isLight)
        assertFalse(paletteFor(AppThemeId.TRILL_DARK).id.isLight)
    }

    @Test
    fun `datastore persists theme, display controls, map toggles, and learned corrections`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ScannerPreferences(context)

        prefs.setAppTheme(AppThemeId.MIDNIGHT)
        prefs.setTextSize(TranscriptTextSize.XXL)
        prefs.setDensity(TranscriptDensity.COMPACT)
        prefs.setDistanceMode(true)
        prefs.setShowPublicPlaces(false)
        prefs.setKeywordCaseSensitive(true)
        prefs.setKeywordWholeWord(false)
        prefs.learnCorrection("oquee", "Ocoee")

        val loaded = prefs.settings.first()
        assertEquals(AppThemeId.MIDNIGHT, loaded.appTheme)
        assertEquals(TranscriptTextSize.XXL, loaded.textSize)
        assertEquals(TranscriptDensity.COMPACT, loaded.density)
        assertTrue(loaded.distanceMode)
        assertFalse(loaded.showPublicPlaces)
        assertTrue(loaded.keywordCaseSensitive)
        assertFalse(loaded.keywordWholeWord)

        val rules = prefs.loadCorrectionRules()
        assertEquals(1, rules.size)
        assertEquals("oquee", rules.first().original)
        assertEquals("Ocoee", rules.first().corrected)

        val exported = prefs.exportCorrectionsJson()
        assertTrue(exported.contains("Ocoee"))

        prefs.removeCorrectionRule("oquee")
        assertTrue(prefs.loadCorrectionRules().isEmpty())
    }
}
