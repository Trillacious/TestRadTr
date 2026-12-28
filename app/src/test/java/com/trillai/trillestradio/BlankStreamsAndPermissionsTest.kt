package com.trillai.trillestradio

import android.Manifest
import com.trillai.trillestradio.data.model.isValidHttpUrl
import com.trillai.trillestradio.data.model.looksLikeHlsUrl
import com.trillai.trillestradio.data.repository.LocalAgenciesData
import com.trillai.trillestradio.permissions.AppPermissions
import com.trillai.trillestradio.permissions.PermissionSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlankStreamsAndPermissionsTest {

    @Test
    fun `server list starts completely blank`() {
        assertTrue("Expected 0 seeded agencies", LocalAgenciesData.seededAgencies().isEmpty())
    }

    @Test
    fun `hls stream validation accepts m3u8 and rejects non-hls`() {
        assertTrue(isValidHttpUrl("https://example.com/live/scanner.m3u8") && looksLikeHlsUrl("https://example.com/live/scanner.m3u8"))
        assertTrue(isValidHttpUrl("http://192.168.1.10:8080/stream/index.m3u8?token=abc") && looksLikeHlsUrl("http://192.168.1.10:8080/stream/index.m3u8?token=abc"))
        assertFalse(looksLikeHlsUrl("https://example.com/stream.mp3"))
        assertFalse(isValidHttpUrl("ftp://example.com/stream.m3u8"))
    }

    @Test
    fun `location permission request includes both fine and coarse`() {
        val perms = AppPermissions.locationPermissionsToRequest().toSet()
        assertTrue(perms.contains(Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue(perms.contains(Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    @Test
    fun `permission snapshot labels approximate and precise properly`() {
        val approx = PermissionSnapshot(
            notificationsGranted = true,
            fineLocationGranted = false,
            coarseLocationGranted = true,
            ignoringBatteryOptimizations = true,
        )
        assertTrue(approx.anyLocationGranted)
        assertTrue(approx.allCoreReady)
        assertEquals("Approximate", approx.locationModeLabel)

        val precise = approx.copy(fineLocationGranted = true)
        assertEquals("Precise", precise.locationModeLabel)

        val none = approx.copy(coarseLocationGranted = false)
        assertFalse(none.anyLocationGranted)
        assertFalse(none.allCoreReady)
        assertEquals("Not granted", none.locationModeLabel)
    }
}
