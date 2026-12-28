package com.trillai.trillestradio

import com.trillai.trillestradio.data.local.GeocodeCacheDao
import com.trillai.trillestradio.data.local.GeocodeCacheEntity
import com.trillai.trillestradio.data.network.HybridLocationGeocoder
import com.trillai.trillestradio.data.repository.ClevelandPublicPlaces
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridGeocoderExtractionTest {

    private class InMemoryGeocodeDao : GeocodeCacheDao {
        private val map = mutableMapOf<String, GeocodeCacheEntity>()
        override suspend fun get(query: String): GeocodeCacheEntity? = map[query]
        override suspend fun upsert(entry: GeocodeCacheEntity) {
            map[entry.normalizedQuery] = entry
        }
    }

    private fun makeGeocoder(): HybridLocationGeocoder =
        HybridLocationGeocoder(OkHttpClient(), InMemoryGeocodeDao())

    @Test
    fun `cleveland public places geojson contains expected landmarks`() {
        val json = ClevelandPublicPlaces.toGeoJson()
        assertTrue(json.contains("Cleveland City Hall"))
        assertTrue(json.contains("Walmart Supercenter"))
        assertTrue(json.contains("The Home Depot"))
        assertTrue(json.contains("Lowe's"))
        assertTrue(json.contains("Cleveland State Community College"))
        assertTrue(json.contains("FeatureCollection"))
    }

    @Test
    fun `resolves direct decimal gps coordinates`() = runBlocking {
        val geocoder = makeGeocoder()
        val loc = geocoder.resolveFromTranscript("last ping at 35.1606, -84.8750 near downtown")
        assertNotNull(loc)
        assertEquals("COORDS", loc!!.source)
        assertEquals(35.1606, loc.latitude, 0.001)
        assertEquals(-84.8750, loc.longitude, 0.001)
    }

    @Test
    fun `resolves multiple Cleveland businesses in one transcript`() = runBlocking {
        val geocoder = makeGeocoder()
        val results = geocoder.resolveAllFromTranscript(
            "suspect fled from Walmart toward Home Depot past Lowe's",
        )
        assertTrue("Expected >= 3 resolved locations, got ${results.map { it.queryLabel }}", results.size >= 3)
        val labels = results.map { it.queryLabel }
        assertTrue(labels.contains("Walmart Supercenter"))
        assertTrue(labels.contains("The Home Depot"))
        assertTrue(labels.contains("Lowe's"))
    }

    @Test
    fun `resolves manual query for curated place or coordinates`() = runBlocking {
        val geocoder = makeGeocoder()
        val cityHall = geocoder.resolveManualQuery("City Hall")
        assertNotNull(cityHall)
        assertEquals("Cleveland City Hall", cityHall!!.queryLabel)

        val coords = geocoder.resolveManualQuery("35.2055, -84.8866")
        assertNotNull(coords)
        assertEquals("COORDS", coords!!.source)
    }
}
