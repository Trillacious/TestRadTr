package com.trillai.trillestradio.data.network

import com.trillai.trillestradio.data.local.GeocodeCacheDao
import com.trillai.trillestradio.data.local.GeocodeCacheEntity
import com.trillai.trillestradio.data.repository.ClevelandPublicPlaces
import com.trillai.trillestradio.data.repository.LocalAgenciesData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.Locale

data class ResolvedLocation(
    val queryLabel: String,
    val latitude: Double,
    val longitude: Double,
    val osmDisplayName: String,
    val source: String, // "COORDS" | "LOCAL" | "CACHE" | "NOMINATIM" | "ROAD_FALLBACK"
    val isRoadFallback: Boolean = false,
    val possibleMatchedAddress: String = "",
)

private data class LocalCorridor(
    val keywords: List<String>,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val context: String,
)

/**
 * Advanced hybrid location extraction & geocoder for live radio transcripts:
 * 1) Direct decimal GPS coordinates ("35.1606, -84.8750")
 * 2) Verified Cleveland / Bradley County public places, businesses & corridors (instant, offline)
 * 3) Persistent Room GeocodeCache
 * 4) Rate-limited (1 req/sec), bounded OpenStreetMap Nominatim lookup
 * 5) Road-center fallback when a numbered house address cannot be matched exactly
 */
class HybridLocationGeocoder(
    private val httpClient: OkHttpClient,
    private val cacheDao: GeocodeCacheDao,
) {
    private val nominatimMutex = Mutex()
    private var lastNominatimRequestMs = 0L

    private val localCorridors: List<LocalCorridor> = listOf(
        LocalCorridor(
            keywords = listOf("ocoee st", "ocoee street", "north ocoee", "south ocoee", "n ocoee", "s ocoee"),
            label = "Ocoee Street",
            latitude = 35.1660,
            longitude = -84.8732,
            context = "Cleveland, TN (US-11 / Ocoee corridor)",
        ),
        LocalCorridor(
            keywords = listOf("keith street", "keith st", "keith st nw"),
            label = "Keith Street",
            latitude = 35.1748,
            longitude = -84.8887,
            context = "Cleveland, TN (Keith St corridor)",
        ),
        LocalCorridor(
            keywords = listOf("paul huff", "paul huff parkway", "paul huff pkwy"),
            label = "Paul Huff Parkway",
            latitude = 35.2072,
            longitude = -84.8895,
            context = "Cleveland, TN (Exit 27 corridor)",
        ),
        LocalCorridor(
            keywords = listOf("exit 27"),
            label = "I-75 Exit 27",
            latitude = 35.2095,
            longitude = -84.8975,
            context = "I-75 at Paul Huff Pkwy, Cleveland, TN",
        ),
        LocalCorridor(
            keywords = listOf("exit 25", "25th street", "25th st"),
            label = "I-75 Exit 25",
            latitude = 35.1835,
            longitude = -84.9045,
            context = "I-75 at 25th St NW, Cleveland, TN",
        ),
        LocalCorridor(
            keywords = listOf("exit 20", "apd-40", "apd 40", "us-74"),
            label = "I-75 Exit 20 / APD-40",
            latitude = 35.1270,
            longitude = -84.9180,
            context = "I-75 at APD-40 / US-74, Cleveland, TN",
        ),
        LocalCorridor(
            keywords = listOf("georgetown road", "georgetown rd", "georgetown"),
            label = "Georgetown Rd",
            latitude = 35.1848,
            longitude = -84.9380,
            context = "Georgetown / NW Bradley County, TN",
        ),
        LocalCorridor(
            keywords = listOf("blythe ave", "blythe avenue"),
            label = "Blythe Avenue",
            latitude = 35.1333,
            longitude = -84.8832,
            context = "SE Cleveland, TN (Blythe Ave corridor)",
        ),
        LocalCorridor(
            keywords = listOf("church street", "church st"),
            label = "Church Street",
            latitude = 35.1598,
            longitude = -84.8744,
            context = "Downtown Cleveland, TN",
        ),
        LocalCorridor(
            keywords = listOf("charleston"),
            label = "Charleston, TN",
            latitude = 35.2873,
            longitude = -84.7583,
            context = "North Bradley County, TN",
        ),
        LocalCorridor(
            keywords = listOf("mcdonald"),
            label = "McDonald, TN",
            latitude = 35.1187,
            longitude = -84.9772,
            context = "West Bradley County, TN",
        ),
        LocalCorridor(
            keywords = listOf("inman street", "inman st"),
            label = "Inman Street",
            latitude = 35.1566,
            longitude = -84.8748,
            context = "Downtown Cleveland, TN (Inman St)",
        ),
        LocalCorridor(
            keywords = listOf("spring place", "spring place rd", "spring place road"),
            label = "Spring Place Rd",
            latitude = 35.1462,
            longitude = -84.8555,
            context = "SE Cleveland, TN (Spring Place Rd)",
        ),
        LocalCorridor(
            keywords = listOf("stuart rd", "stuart road"),
            label = "Stuart Rd",
            latitude = 35.1972,
            longitude = -84.8780,
            context = "NE Cleveland, TN (Stuart Rd)",
        ),
        LocalCorridor(
            keywords = listOf("mouse creek", "mouse creek rd", "mouse creek road"),
            label = "Mouse Creek Rd",
            latitude = 35.1995,
            longitude = -84.9012,
            context = "NW Cleveland, TN (Mouse Creek Rd)",
        ),
    )

    private val streetSuffixes = "st|street|ave|avenue|rd|road|dr|drive|blvd|boulevard|ln|lane|pkwy|parkway|hwy|highway|ct|court|way|pike|cir|circle"

    private val coordsRegex = Regex(
        "(-?\\d{1,2}\\.\\d{3,7})\\s*[,\\s]+\\s*(-?\\d{1,3}\\.\\d{3,7})",
    )

    private val intersectionRegex = Regex(
        "\\b([A-Za-z0-9]{2,20}(?:\\s+[A-Za-z0-9]{2,18})?\\s+(?:$streetSuffixes))\\s+(?:and|&|at|/)\\s+([A-Za-z0-9]{2,20}(?:\\s+[A-Za-z0-9]{2,18})?\\s+(?:$streetSuffixes))\\b",
        RegexOption.IGNORE_CASE,
    )

    private val addressRegex = Regex(
        "\\b(\\d{2,5}\\s+(?:[NSEW]\\.?\\s+)?[A-Za-z][A-Za-z0-9]{1,18}(?:\\s+[A-Za-z0-9]{1,16})?\\s+(?:$streetSuffixes)(?:\\s+(?:NE|NW|SE|SW))?)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val corridorRegex = Regex(
        "\\b(?:at|on|near|by|around|off)\\s+((?:[NSEW]\\.?\\s+)?[A-Za-z][A-Za-z0-9]{2,18}(?:\\s+[A-Za-z0-9]{1,16})?\\s+(?:$streetSuffixes)(?:\\s+(?:NE|NW|SE|SW))?)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val highwayRegex = Regex(
        "\\b(I-75(?:\\s+(?:north|south|NB|SB|exit\\s+\\d{1,3}))?|US-?(?:11|64|74)|TN-?(?:60|74|312)|Highway\\s+\\d{1,3})\\b",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Resolves the highest-confidence location mentioned in a transcript.
     */
    suspend fun resolveFromTranscript(text: String): ResolvedLocation? =
        resolveAllFromTranscript(text).firstOrNull()

    /**
     * Extracts and resolves up to 3 distinct locations (coords, businesses, addresses, intersections, highways).
     */
    suspend fun resolveAllFromTranscript(text: String): List<ResolvedLocation> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext emptyList()
        val lower = text.lowercase(Locale.US)
        val resolved = mutableListOf<ResolvedLocation>()
        val seenLabels = mutableSetOf<String>()

        fun addUnique(loc: ResolvedLocation) {
            val key = loc.queryLabel.lowercase(Locale.US).trim()
            if (seenLabels.add(key)) resolved.add(loc)
        }

        // 1. Direct decimal coordinates ("35.1606, -84.8750")
        coordsRegex.find(text)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lon = m.groupValues[2].toDoubleOrNull()
            if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                addUnique(
                    ResolvedLocation(
                        queryLabel = String.format(Locale.US, "%.4f, %.4f", lat, lon),
                        latitude = lat,
                        longitude = lon,
                        osmDisplayName = "Exact GPS coordinates",
                        source = "COORDS",
                    ),
                )
            }
        }

        // 2. Curated Cleveland public places & businesses (instant, offline)
        for (place in ClevelandPublicPlaces.allPlaces) {
            if (place.keywords.any { kw -> lower.contains(kw) }) {
                addUnique(
                    ResolvedLocation(
                        queryLabel = place.name,
                        latitude = place.latitude,
                        longitude = place.longitude,
                        osmDisplayName = place.address,
                        source = "LOCAL",
                    ),
                )
                if (resolved.size >= 3) return@withContext resolved
            }
        }

        // 3. Extract street addresses, intersections, corridors, highways
        val candidates = extractAllCandidateQueries(text)
        for (candidate in candidates) {
            if (resolved.size >= 3) break
            val cacheKey = candidate.lowercase(Locale.US).replace(Regex("\\s+"), " ").trim()

            // Check Room cache
            val cached = cacheDao.get(cacheKey)
            if (cached != null) {
                addUnique(
                    ResolvedLocation(
                        queryLabel = cached.label,
                        latitude = cached.latitude,
                        longitude = cached.longitude,
                        osmDisplayName = cached.osmDisplayName,
                        source = "CACHE",
                    ),
                )
                continue
            }

            // Try bounded Nominatim lookup first for exact address/intersection
            val exact = queryNominatimBounded(candidate, cacheKey)
            if (exact != null) {
                addUnique(exact)
                continue
            }

            // Road-center fallback if numbered address failed
            val road = roadCandidate(candidate)
            if (road != null) {
                val roadResult = queryNominatimBounded(
                    candidate = road,
                    cacheKey = "$cacheKey:road",
                    roadFallback = true,
                )
                if (roadResult != null) {
                    addUnique(roadResult)
                    continue
                }
            }
        }

        // 4. Offline corridor fallback if nothing else matched
        if (resolved.isEmpty()) {
            for (corridor in localCorridors) {
                if (corridor.keywords.any { kw -> lower.contains(kw) }) {
                    addUnique(
                        ResolvedLocation(
                            queryLabel = corridor.label,
                            latitude = corridor.latitude,
                            longitude = corridor.longitude,
                            osmDisplayName = corridor.context,
                            source = "LOCAL",
                        ),
                    )
                    if (resolved.size >= 2) break
                }
            }
        }

        resolved
    }

    /**
     * Manual lookup from the map address/coordinate input bar.
     */
    suspend fun resolveManualQuery(query: String): ResolvedLocation? = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext null
        val direct = resolveFromTranscript(clean)
        if (direct != null) return@withContext direct
        queryNominatimBounded(
            candidate = clean,
            cacheKey = "manual:${clean.lowercase(Locale.US)}",
        )
    }

    fun roadCandidate(candidate: String): String? {
        val withoutHouseNumber = candidate.replace(Regex("^\\d{2,5}\\s+"), "").trim()
        return withoutHouseNumber.takeIf { it.isNotBlank() && it != candidate }
    }

    fun extractCandidateQuery(text: String): String? =
        extractAllCandidateQueries(text).firstOrNull()

    fun extractAllCandidateQueries(text: String): List<String> {
        val found = linkedSetOf<String>()
        intersectionRegex.findAll(text).forEach { m ->
            found.add("${m.groupValues[1].trim()} & ${m.groupValues[2].trim()}")
        }
        addressRegex.findAll(text).forEach { m ->
            found.add(m.groupValues[1].trim())
        }
        corridorRegex.findAll(text).forEach { m ->
            val value = m.groupValues[1].trim()
            if (found.none { it.contains(value, ignoreCase = true) }) {
                found.add(value)
            }
        }
        highwayRegex.findAll(text).forEach { m ->
            found.add(m.groupValues[1].trim())
        }
        return found.toList().take(3)
    }

    private suspend fun queryNominatimBounded(
        candidate: String,
        cacheKey: String,
        roadFallback: Boolean = false,
    ): ResolvedLocation? = nominatimMutex.withLock {
        cacheDao.get(cacheKey)?.let { cached ->
            return@withLock ResolvedLocation(
                queryLabel = cached.label,
                latitude = cached.latitude,
                longitude = cached.longitude,
                osmDisplayName = cached.osmDisplayName,
                source = if (roadFallback) "ROAD_FALLBACK" else "CACHE",
                isRoadFallback = roadFallback,
                possibleMatchedAddress = if (roadFallback) cached.osmDisplayName else "",
            )
        }
        val now = System.currentTimeMillis()
        val elapsed = now - lastNominatimRequestMs
        if (elapsed < 1_100L) {
            delay(1_100L - elapsed)
        }
        lastNominatimRequestMs = System.currentTimeMillis()

        val searchQuery = if (candidate.contains("cleveland", ignoreCase = true)) {
            candidate
        } else {
            "$candidate, Cleveland, Bradley County, TN"
        }
        val url = "https://nominatim.openstreetmap.org/search".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", searchQuery)
            ?.addQueryParameter("format", "jsonv2")
            ?.addQueryParameter("limit", "1")
            ?.addQueryParameter("viewbox", LocalAgenciesData.BRADLEY_VIEWBOX)
            ?.addQueryParameter("bounded", "1")
            ?.build() ?: return@withLock null

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "TrillNeighborhoodInformerAndroid/1.0 (ClevelandTNScanner)")
            .header("Accept", "application/json")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                if (arr.length() == 0) return@use null
                val first = arr.getJSONObject(0)
                val lat = first.optString("lat").toDoubleOrNull() ?: return@use null
                val lon = first.optString("lon").toDoubleOrNull() ?: return@use null
                val displayName = first.optString("display_name")

                cacheDao.upsert(
                    GeocodeCacheEntity(
                        normalizedQuery = cacheKey,
                        label = candidate,
                        latitude = lat,
                        longitude = lon,
                        osmDisplayName = displayName,
                        cachedAtMs = System.currentTimeMillis(),
                    ),
                )

                ResolvedLocation(
                    queryLabel = candidate,
                    latitude = lat,
                    longitude = lon,
                    osmDisplayName = displayName,
                    source = if (roadFallback) "ROAD_FALLBACK" else "NOMINATIM",
                    isRoadFallback = roadFallback,
                    possibleMatchedAddress = if (roadFallback) displayName else "",
                )
            }
        }.getOrNull()
    }
}
