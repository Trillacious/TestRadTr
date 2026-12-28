package com.trillai.trillestradio.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.AlertTone
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.data.model.TranscriptCorrectionLearner
import com.trillai.trillestradio.data.model.TranscriptCorrectionRule
import com.trillai.trillestradio.ui.theme.AppThemeId
import com.trillai.trillestradio.ui.theme.TranscriptDensity
import com.trillai.trillestradio.ui.theme.TranscriptTextSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.scannerDataStore by preferencesDataStore(name = "scanner_prefs")

data class ScannerSettings(
    val customGeoJsonUrl: String = "",
    val sttProvider: SttProvider = SttProvider.LOCAL_ONNX_PARAKEET_TDT_V3_Q4,
    val customWhisperUrl: String = "",
    val alertIntensity: AlertIntensity = AlertIntensity.MEDIUM,
    val autoClipOnTrigger: Boolean = true,
    val autoPinLocations: Boolean = true,
    val autoSquelchTranscribe: Boolean = true,
    val bandpassEnabled: Boolean = true,
    val compressorEnabled: Boolean = true,
    val autoReconnect: Boolean = true,
    val showOnlineOnly: Boolean = false,
    val scanIntervalSeconds: Int = 12,
    val defaultSleepMinutes: Int = 30,
    val termsAccepted: Boolean = false,
    val alertTone: AlertTone = AlertTone.DISPATCH_CHIME,
    // Trill workspace display & controls
    val appTheme: AppThemeId = AppThemeId.TRILL_DARK,
    val textSize: TranscriptTextSize = TranscriptTextSize.MEDIUM,
    val density: TranscriptDensity = TranscriptDensity.COMFORTABLE,
    val distanceMode: Boolean = false,
    val showPublicPlaces: Boolean = true,
    val showTranscriptMarkers: Boolean = true,
    val showGpsMarker: Boolean = true,
    val autoScroll: Boolean = true,
    val autoScrollAlways: Boolean = false,
    val keywordCaseSensitive: Boolean = false,
    val keywordWholeWord: Boolean = true,
    val historyLimit: Int = 220,
    val maxChunkSeconds: Int = 24,
    val hangoverMs: Int = 600,
    val preRollMs: Int = 400,
    val micSensitivity: Int = 100,
    val retryUncertain: Boolean = true,
    val audioCleanup: Boolean = true,
    val listenOnly: Boolean = false,
    val recordFormat: String = "WAV",
    /** True only after DataStore has emitted the persisted settings once. */
    val preferencesLoaded: Boolean = false,
)

class ScannerPreferences(private val context: Context) {

    private object Keys {
        val CUSTOM_GEOJSON_URL = stringPreferencesKey("custom_geojson_url")
        val STT_PROVIDER = stringPreferencesKey("stt_provider")
        val CUSTOM_WHISPER_URL = stringPreferencesKey("custom_whisper_url")
        val ALERT_INTENSITY = stringPreferencesKey("alert_intensity")
        val AUTO_CLIP_ON_TRIGGER = booleanPreferencesKey("auto_clip_on_trigger")
        val AUTO_PIN_LOCATIONS = booleanPreferencesKey("auto_pin_locations")
        val AUTO_SQUELCH_TRANSCRIBE = booleanPreferencesKey("auto_squelch_transcribe")
        val BANDPASS_ENABLED = booleanPreferencesKey("bandpass_enabled")
        val COMPRESSOR_ENABLED = booleanPreferencesKey("compressor_enabled")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val SHOW_ONLINE_ONLY = booleanPreferencesKey("show_online_only")
        val SCAN_INTERVAL_SECONDS = intPreferencesKey("scan_interval_seconds")
        val DEFAULT_SLEEP_MINUTES = intPreferencesKey("default_sleep_minutes")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val ALERT_TONE = stringPreferencesKey("alert_tone")
        val TRANSCRIPT_CORRECTION_RULES = stringPreferencesKey("transcript_correction_rules")

        val APP_THEME = stringPreferencesKey("app_theme")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val DENSITY = stringPreferencesKey("density")
        val DISTANCE_MODE = booleanPreferencesKey("distance_mode")
        val SHOW_PUBLIC_PLACES = booleanPreferencesKey("show_public_places")
        val SHOW_TRANSCRIPT_MARKERS = booleanPreferencesKey("show_transcript_markers")
        val SHOW_GPS_MARKER = booleanPreferencesKey("show_gps_marker")
        val AUTO_SCROLL = booleanPreferencesKey("auto_scroll")
        val AUTO_SCROLL_ALWAYS = booleanPreferencesKey("auto_scroll_always")
        val KEYWORD_CASE_SENSITIVE = booleanPreferencesKey("keyword_case_sensitive")
        val KEYWORD_WHOLE_WORD = booleanPreferencesKey("keyword_whole_word")
        val HISTORY_LIMIT = intPreferencesKey("history_limit")
        val MAX_CHUNK_SECONDS = intPreferencesKey("max_chunk_seconds")
        val HANGOVER_MS = intPreferencesKey("hangover_ms")
        val PRE_ROLL_MS = intPreferencesKey("pre_roll_ms")
        val MIC_SENSITIVITY = intPreferencesKey("mic_sensitivity")
        val RETRY_UNCERTAIN = booleanPreferencesKey("retry_uncertain")
        val AUDIO_CLEANUP = booleanPreferencesKey("audio_cleanup")
        val LISTEN_ONLY = booleanPreferencesKey("listen_only")
        val RECORD_FORMAT = stringPreferencesKey("record_format")
    }

    val settings: Flow<ScannerSettings> = context.scannerDataStore.data.map { prefs ->
        ScannerSettings(
            customGeoJsonUrl = prefs[Keys.CUSTOM_GEOJSON_URL].orEmpty(),
            sttProvider = SttProvider.fromKey(prefs[Keys.STT_PROVIDER].orEmpty()),
            customWhisperUrl = prefs[Keys.CUSTOM_WHISPER_URL].orEmpty(),
            alertIntensity = AlertIntensity.fromKey(prefs[Keys.ALERT_INTENSITY].orEmpty()),
            autoClipOnTrigger = prefs[Keys.AUTO_CLIP_ON_TRIGGER] ?: true,
            autoPinLocations = prefs[Keys.AUTO_PIN_LOCATIONS] ?: true,
            autoSquelchTranscribe = prefs[Keys.AUTO_SQUELCH_TRANSCRIBE] ?: true,
            bandpassEnabled = prefs[Keys.BANDPASS_ENABLED] ?: true,
            compressorEnabled = prefs[Keys.COMPRESSOR_ENABLED] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            showOnlineOnly = prefs[Keys.SHOW_ONLINE_ONLY] ?: false,
            scanIntervalSeconds = prefs[Keys.SCAN_INTERVAL_SECONDS] ?: 12,
            defaultSleepMinutes = prefs[Keys.DEFAULT_SLEEP_MINUTES] ?: 30,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            alertTone = AlertTone.fromKey(prefs[Keys.ALERT_TONE].orEmpty()),
            appTheme = AppThemeId.fromKey(prefs[Keys.APP_THEME].orEmpty()),
            textSize = TranscriptTextSize.fromKey(prefs[Keys.TEXT_SIZE].orEmpty()),
            density = TranscriptDensity.fromKey(prefs[Keys.DENSITY].orEmpty()),
            distanceMode = prefs[Keys.DISTANCE_MODE] ?: false,
            showPublicPlaces = prefs[Keys.SHOW_PUBLIC_PLACES] ?: true,
            showTranscriptMarkers = prefs[Keys.SHOW_TRANSCRIPT_MARKERS] ?: true,
            showGpsMarker = prefs[Keys.SHOW_GPS_MARKER] ?: true,
            autoScroll = prefs[Keys.AUTO_SCROLL] ?: true,
            autoScrollAlways = prefs[Keys.AUTO_SCROLL_ALWAYS] ?: false,
            keywordCaseSensitive = prefs[Keys.KEYWORD_CASE_SENSITIVE] ?: false,
            keywordWholeWord = prefs[Keys.KEYWORD_WHOLE_WORD] ?: true,
            historyLimit = prefs[Keys.HISTORY_LIMIT] ?: 220,
            maxChunkSeconds = prefs[Keys.MAX_CHUNK_SECONDS] ?: 24,
            hangoverMs = prefs[Keys.HANGOVER_MS] ?: 600,
            preRollMs = prefs[Keys.PRE_ROLL_MS] ?: 400,
            micSensitivity = prefs[Keys.MIC_SENSITIVITY] ?: 100,
            retryUncertain = prefs[Keys.RETRY_UNCERTAIN] ?: true,
            audioCleanup = prefs[Keys.AUDIO_CLEANUP] ?: true,
            listenOnly = prefs[Keys.LISTEN_ONLY] ?: false,
            recordFormat = prefs[Keys.RECORD_FORMAT] ?: "WAV",
            preferencesLoaded = true,
        )
    }

    val correctionRules: Flow<List<TranscriptCorrectionRule>> = context.scannerDataStore.data.map { prefs ->
        decodeCorrectionRules(prefs[Keys.TRANSCRIPT_CORRECTION_RULES].orEmpty())
    }

    suspend fun setCustomGeoJsonUrl(url: String) {
        context.scannerDataStore.edit { it[Keys.CUSTOM_GEOJSON_URL] = url.trim() }
    }

    suspend fun setSttProvider(provider: SttProvider) {
        context.scannerDataStore.edit { it[Keys.STT_PROVIDER] = provider.name }
    }

    suspend fun setCustomWhisperUrl(url: String) {
        context.scannerDataStore.edit { it[Keys.CUSTOM_WHISPER_URL] = url.trim() }
    }

    suspend fun setAlertIntensity(intensity: AlertIntensity) {
        context.scannerDataStore.edit { it[Keys.ALERT_INTENSITY] = intensity.name }
    }

    suspend fun setAutoClipOnTrigger(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_CLIP_ON_TRIGGER] = enabled }
    }

    suspend fun setAutoPinLocations(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_PIN_LOCATIONS] = enabled }
    }

    suspend fun setAutoSquelchTranscribe(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_SQUELCH_TRANSCRIBE] = enabled }
    }

    suspend fun setBandpassEnabled(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.BANDPASS_ENABLED] = enabled }
    }

    suspend fun setCompressorEnabled(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.COMPRESSOR_ENABLED] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setShowOnlineOnly(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.SHOW_ONLINE_ONLY] = enabled }
    }

    suspend fun setScanIntervalSeconds(seconds: Int) {
        context.scannerDataStore.edit { it[Keys.SCAN_INTERVAL_SECONDS] = seconds.coerceIn(5, 60) }
    }

    suspend fun setDefaultSleepMinutes(minutes: Int) {
        context.scannerDataStore.edit { it[Keys.DEFAULT_SLEEP_MINUTES] = minutes.coerceIn(5, 180) }
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.scannerDataStore.edit { it[Keys.TERMS_ACCEPTED] = accepted }
    }

    suspend fun setAlertTone(tone: AlertTone) {
        context.scannerDataStore.edit { it[Keys.ALERT_TONE] = tone.name }
    }

    suspend fun setAppTheme(theme: AppThemeId) {
        context.scannerDataStore.edit { it[Keys.APP_THEME] = theme.name }
    }

    suspend fun setTextSize(size: TranscriptTextSize) {
        context.scannerDataStore.edit { it[Keys.TEXT_SIZE] = size.name }
    }

    suspend fun setDensity(density: TranscriptDensity) {
        context.scannerDataStore.edit { it[Keys.DENSITY] = density.name }
    }

    suspend fun setDistanceMode(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.DISTANCE_MODE] = enabled }
    }

    suspend fun setShowPublicPlaces(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.SHOW_PUBLIC_PLACES] = enabled }
    }

    suspend fun setShowTranscriptMarkers(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.SHOW_TRANSCRIPT_MARKERS] = enabled }
    }

    suspend fun setShowGpsMarker(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.SHOW_GPS_MARKER] = enabled }
    }

    suspend fun setAutoScroll(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_SCROLL] = enabled }
    }

    suspend fun setAutoScrollAlways(always: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_SCROLL_ALWAYS] = always }
    }

    suspend fun setKeywordCaseSensitive(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.KEYWORD_CASE_SENSITIVE] = enabled }
    }

    suspend fun setKeywordWholeWord(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.KEYWORD_WHOLE_WORD] = enabled }
    }

    suspend fun setHistoryLimit(limit: Int) {
        context.scannerDataStore.edit { it[Keys.HISTORY_LIMIT] = limit.coerceIn(50, 1000) }
    }

    suspend fun setMaxChunkSeconds(seconds: Int) {
        context.scannerDataStore.edit { it[Keys.MAX_CHUNK_SECONDS] = seconds.coerceIn(10, 30) }
    }

    suspend fun setHangoverMs(ms: Int) {
        context.scannerDataStore.edit { it[Keys.HANGOVER_MS] = ms.coerceIn(150, 1500) }
    }

    suspend fun setPreRollMs(ms: Int) {
        context.scannerDataStore.edit { it[Keys.PRE_ROLL_MS] = ms.coerceIn(0, 1200) }
    }

    suspend fun setMicSensitivity(value: Int) {
        context.scannerDataStore.edit { it[Keys.MIC_SENSITIVITY] = value.coerceIn(30, 200) }
    }

    suspend fun setRetryUncertain(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.RETRY_UNCERTAIN] = enabled }
    }

    suspend fun setAudioCleanup(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUDIO_CLEANUP] = enabled }
    }

    suspend fun setListenOnly(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.LISTEN_ONLY] = enabled }
    }

    suspend fun setRecordFormat(format: String) {
        context.scannerDataStore.edit { it[Keys.RECORD_FORMAT] = format }
    }

    suspend fun loadCorrectionRules(): List<TranscriptCorrectionRule> {
        val encoded = context.scannerDataStore.data.first()[Keys.TRANSCRIPT_CORRECTION_RULES].orEmpty()
        return decodeCorrectionRules(encoded)
    }

    suspend fun learnCorrection(original: String, corrected: String) {
        val current = loadCorrectionRules()
        val updated = TranscriptCorrectionLearner.learn(current, original, corrected)
        if (updated === current) return
        saveCorrectionRules(updated)
    }

    suspend fun removeCorrectionRule(original: String) {
        val updated = loadCorrectionRules().filterNot { it.original.equals(original, ignoreCase = true) }
        saveCorrectionRules(updated)
    }

    suspend fun clearCorrectionRules() {
        context.scannerDataStore.edit { it[Keys.TRANSCRIPT_CORRECTION_RULES] = "" }
    }

    suspend fun exportCorrectionsJson(): String = encodeCorrectionRules(loadCorrectionRules())

    private suspend fun saveCorrectionRules(rules: List<TranscriptCorrectionRule>) {
        context.scannerDataStore.edit {
            it[Keys.TRANSCRIPT_CORRECTION_RULES] = encodeCorrectionRules(rules)
        }
    }

    private fun encodeCorrectionRules(rules: List<TranscriptCorrectionRule>): String {
        val array = JSONArray()
        rules.forEach { rule ->
            array.put(
                JSONObject()
                    .put("original", rule.original)
                    .put("corrected", rule.corrected)
                    .put("hitCount", rule.hitCount)
                    .put("createdAtMs", rule.createdAtMs)
                    .put("updatedAtMs", rule.updatedAtMs),
            )
        }
        return array.toString()
    }

    private fun decodeCorrectionRules(encoded: String): List<TranscriptCorrectionRule> {
        if (encoded.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(encoded)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val original = item.optString("original").trim()
                    val corrected = item.optString("corrected").trim()
                    if (original.isNotEmpty() && corrected.isNotEmpty()) {
                        add(
                            TranscriptCorrectionRule(
                                original = original,
                                corrected = corrected,
                                hitCount = item.optInt("hitCount", 0),
                                createdAtMs = item.optLong("createdAtMs", 0L),
                                updatedAtMs = item.optLong("updatedAtMs", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
