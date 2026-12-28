package com.trillai.trillestradio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.data.model.RadioCode
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.data.model.TranscriptSegment
import com.trillai.trillestradio.data.model.TriggerRule
import com.trillai.trillestradio.data.network.ForumRepository
import com.trillai.trillestradio.data.network.SafetyCloudRepository
import com.trillai.trillestradio.data.repository.ClevelandPublicPlaces
import com.trillai.trillestradio.stt.OnnxModelStatus
import com.trillai.trillestradio.ui.components.IncidentMentionLogCard
import com.trillai.trillestradio.ui.components.KeywordAlertsPanel
import com.trillai.trillestradio.ui.components.LearnedCorrectionsPanel
import com.trillai.trillestradio.ui.components.SessionStatsPanel
import com.trillai.trillestradio.ui.components.SidebarPanelCard
import com.trillai.trillestradio.ui.components.TenCodesSidebarPanel
import com.trillai.trillestradio.ui.components.TranscriptSegmentTrillRow
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.AppThemeId
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import kotlinx.coroutines.launch

@Composable
fun TrillWorkspaceScreen(
    state: ScannerUiState,
    forumRepository: ForumRepository,
    safetyCloudRepository: SafetyCloudRepository? = null,
    onStatusMessage: (String) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAddStream: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenFullMap: () -> Unit,
    onToggleThemeQuick: () -> Unit,
    onToggleCast: () -> Unit,
    onTuneFeed: (ScannerFeed) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopStream: () -> Unit,
    onChangeGain: (Float) -> Unit,
    onToggleListenOnly: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onSaveLastClip: () -> Unit,
    onSetRecordFormat: (String) -> Unit,
    onCaptureTranscribe: () -> Unit,
    onImportAudioFile: (android.net.Uri) -> Unit,
    onRetryModelDownload: () -> Unit,
    onClearTranscripts: () -> Unit,
    onCorrectTranscript: (String, String, Boolean) -> Unit,
    onJumpToMarker: (String) -> Unit,
    onPlayTranscriptAudio: (TranscriptSegment) -> Unit,
    onShareTranscriptAudio: (TranscriptSegment) -> Unit,
    onRemoveCorrection: (String) -> Unit,
    onClearCorrections: () -> Unit,
    onBulkAddTriggers: (String) -> Unit,
    onAddAll10Codes: () -> Unit,
    onRemoveAll10Codes: () -> Unit,
    onToggleTriggerRule: (TriggerRule) -> Unit,
    onDeleteTriggerRule: (String) -> Unit,
    onToggleKeywordCase: (Boolean) -> Unit,
    onToggleKeywordWord: (Boolean) -> Unit,
    onTestAlert: () -> Unit,
    onManualAddMapPlace: (String) -> Unit,
    onTogglePublicPlaces: (Boolean) -> Unit,
    onToggleTranscriptMarkers: (Boolean) -> Unit,
    onToggleGpsMarker: (Boolean) -> Unit,
    onClearAutoPins: () -> Unit,
    onFocusPublicPlace: (String) -> Unit,
    onFocusBradleyCounty: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTrillPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var inspectedCode by remember { mutableStateOf<RadioCode?>(null) }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportAudioFile(uri)
    }

    LaunchedEffect(state.transcripts.size, state.settings.autoScroll) {
        if (state.settings.autoScroll && state.transcripts.isNotEmpty()) {
            if (state.settings.autoScrollAlways || listState.firstVisibleItemIndex <= 2) {
                listState.animateScrollToItem(0)
            }
        }
    }

    val isLive = state.playerState.status == PlaybackStatus.LIVE
    val activeFeed = state.playerState.activeFeed

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
    ) {
        val isWide = maxWidth >= 840.dp

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().testTag("trill_workspace_list"),
        ) {
            // Header matching Trill Radio Transcript design
            item {
                TrillHeaderBar(
                    isLive = isLive,
                    streamLabel = activeFeed?.name ?: "No stream",
                    engineBadge = state.settings.sttProvider.shortBadge,
                    isLightTheme = state.settings.appTheme.isLight,
                    isCastRunning = state.castState.isRunning,
                    onToggleCast = onToggleCast,
                    onToggleThemeQuick = onToggleThemeQuick,
                    onOpenSettings = onOpenSettings,
                )
            }

            // Local ONNX Model Status Banner if downloading or error
            if (state.settings.sttProvider.isLocalOnnx && state.onnxModelState.status != OnnxModelStatus.READY) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${state.onnxModelState.modelName} · ${state.onnxModelState.status.name.lowercase().replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                )
                                if (state.onnxModelState.status == OnnxModelStatus.ERROR || state.onnxModelState.status == OnnxModelStatus.NOT_DOWNLOADED) {
                                    TextButton(onClick = onRetryModelDownload, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Download", color = palette.accent2)
                                    }
                                }
                            }
                            if (state.onnxModelState.status == OnnxModelStatus.DOWNLOADING) {
                                LinearProgressIndicator(
                                    progress = { state.onnxModelState.progressFraction },
                                    color = palette.accent,
                                    trackColor = palette.card2,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            // Player Card + Level Meter + Blank Stream Prompt
            item {
                TrillPlayerCard(
                    state = state,
                    onOpenAddStream = onOpenAddStream,
                    onOpenChannels = onOpenChannels,
                    onTuneFeed = onTuneFeed,
                    onTogglePlayPause = onTogglePlayPause,
                    onStopStream = onStopStream,
                    onChangeGain = onChangeGain,
                    onToggleListenOnly = onToggleListenOnly,
                    onToggleRecording = onToggleRecording,
                    onSaveLastClip = onSaveLastClip,
                    onSetRecordFormat = onSetRecordFormat,
                    onCaptureTranscribe = onCaptureTranscribe,
                    onPickAudioFile = { audioFilePicker.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*")) },
                )
            }

            // Responsive Transcript + Sidebar Grid
            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1.45f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TranscriptHeaderRow(
                                count = state.transcripts.size,
                                onClear = onClearTranscripts,
                            )
                            if (state.transcripts.isEmpty()) {
                                EmptyTranscriptCard(hasStreams = state.feeds.isNotEmpty(), onOpenAddStream = onOpenAddStream)
                            } else {
                                state.transcripts.take(state.settings.historyLimit).forEach { seg ->
                                    TranscriptSegmentTrillRow(
                                        segment = seg,
                                        textSize = state.settings.textSize,
                                        density = state.settings.density,
                                        distanceMode = state.settings.distanceMode,
                                        learnedRules = state.correctionRules,
                                        onCorrect = onCorrectTranscript,
                                        onJumpToMarker = onJumpToMarker,
                                        onPlayAudio = onPlayTranscriptAudio,
                                        onShareAudio = onShareTranscriptAudio,
                                        onInspectCode = { inspectedCode = it },
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SessionStatsPanel(stats = state.sessionStats)
                            KeywordAlertsPanel(
                                rules = state.triggerRules,
                                caseSensitive = state.settings.keywordCaseSensitive,
                                wholeWord = state.settings.keywordWholeWord,
                                onBulkAdd = onBulkAddTriggers,
                                onToggleRule = onToggleTriggerRule,
                                onDeleteRule = onDeleteTriggerRule,
                                onToggleCaseSensitive = onToggleKeywordCase,
                                onToggleWholeWord = onToggleKeywordWord,
                                onTestTone = onTestAlert,
                            )
                            TenCodesSidebarPanel(
                                triggerRules = state.triggerRules,
                                onAddAll10Codes = onAddAll10Codes,
                                onRemoveAll10Codes = onRemoveAll10Codes,
                                onInspectCode = { inspectedCode = it },
                            )
                            LearnedCorrectionsPanel(
                                rules = state.correctionRules,
                                onRemove = onRemoveCorrection,
                                onClearAll = onClearCorrections,
                            )
                        }
                    }
                }
            } else {
                item {
                    TranscriptHeaderRow(
                        count = state.transcripts.size,
                        onClear = onClearTranscripts,
                    )
                }
                if (state.transcripts.isEmpty()) {
                    item {
                        EmptyTranscriptCard(hasStreams = state.feeds.isNotEmpty(), onOpenAddStream = onOpenAddStream)
                    }
                } else {
                    items(
                        items = state.transcripts.take(state.settings.historyLimit),
                        key = { it.id },
                    ) { seg ->
                        TranscriptSegmentTrillRow(
                            segment = seg,
                            textSize = state.settings.textSize,
                            density = state.settings.density,
                            distanceMode = state.settings.distanceMode,
                            learnedRules = state.correctionRules,
                            onCorrect = onCorrectTranscript,
                            onJumpToMarker = onJumpToMarker,
                            onPlayAudio = onPlayTranscriptAudio,
                            onShareAudio = onShareTranscriptAudio,
                            onInspectCode = { inspectedCode = it },
                        )
                    }
                }
                item { SessionStatsPanel(stats = state.sessionStats) }
                item {
                    KeywordAlertsPanel(
                        rules = state.triggerRules,
                        caseSensitive = state.settings.keywordCaseSensitive,
                        wholeWord = state.settings.keywordWholeWord,
                        onBulkAdd = onBulkAddTriggers,
                        onToggleRule = onToggleTriggerRule,
                        onDeleteRule = onDeleteTriggerRule,
                        onToggleCaseSensitive = onToggleKeywordCase,
                        onToggleWholeWord = onToggleKeywordWord,
                        onTestTone = onTestAlert,
                    )
                }
                item {
                    TenCodesSidebarPanel(
                        triggerRules = state.triggerRules,
                        onAddAll10Codes = onAddAll10Codes,
                        onRemoveAll10Codes = onRemoveAll10Codes,
                        onInspectCode = { inspectedCode = it },
                    )
                }
                item {
                    LearnedCorrectionsPanel(
                        rules = state.correctionRules,
                        onRemove = onRemoveCorrection,
                        onClearAll = onClearCorrections,
                    )
                }
            }

            // Embedded Cleveland Quick Map Controls Card
            item {
                ClevelandQuickMapCard(
                    state = state,
                    onOpenFullMap = onOpenFullMap,
                    onManualAddPlace = onManualAddMapPlace,
                    onTogglePublicPlaces = onTogglePublicPlaces,
                    onToggleTranscriptMarkers = onToggleTranscriptMarkers,
                    onToggleGpsMarker = onToggleGpsMarker,
                    onClearAutoPins = onClearAutoPins,
                    onFocusPublicPlace = onFocusPublicPlace,
                    onFocusBradleyCounty = onFocusBradleyCounty,
                )
            }

            // Incident Mention Log
            item {
                IncidentMentionLogCard(
                    mentions = state.incidentMentions,
                    onViewSource = { transcriptId ->
                        val idx = state.transcripts.indexOfFirst { it.id == transcriptId }
                        if (idx >= 0) {
                            scope.launch { listState.animateScrollToItem((idx + 3).coerceAtLeast(0)) }
                        }
                    },
                )
            }

            // Firestore-synced Moderated Mini Forum
            item {
                MiniForumSection(
                    forumRepository = forumRepository,
                    safetyCloudRepository = safetyCloudRepository,
                    onStatusMessage = onStatusMessage,
                )
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    inspectedCode?.let { code ->
        val alreadyTracked = state.triggerRules.any { it.phrase.equals(code.code, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { inspectedCode = null },
            containerColor = palette.bg2,
            titleContentColor = palette.accent,
            textContentColor = palette.txt,
            title = { Text("${code.code} · ${code.meaning}") },
            text = { Text(code.detail, style = MaterialTheme.typography.bodyMedium, color = palette.dim) },
            confirmButton = {
                Button(
                    onClick = {
                        if (!alreadyTracked) onBulkAddTriggers(code.code)
                        inspectedCode = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (alreadyTracked) "Already Tracked" else "Add Keyword Alert") }
            },
            dismissButton = {
                TextButton(onClick = { inspectedCode = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Close", color = palette.dim)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrillHeaderBar(
    isLive: Boolean,
    streamLabel: String,
    engineBadge: String,
    isLightTheme: Boolean,
    isCastRunning: Boolean,
    onToggleCast: () -> Unit,
    onToggleThemeQuick: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRILL PRODUCTIONS · PRIVATE RADIO WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isLive) palette.accent2 else palette.dim2),
                        )
                        Text(
                            text = "Trill Safe Hood",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.txt,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Row {
                    IconButton(onClick = onToggleCast, modifier = Modifier.testTag("header_cast_button")) {
                        Icon(
                            Icons.Filled.Cast,
                            contentDescription = "Share LAN Transcript Cast",
                            tint = if (isCastRunning) palette.accent2 else palette.dim,
                        )
                    }
                    IconButton(onClick = onToggleThemeQuick, modifier = Modifier.testTag("header_theme_button")) {
                        Icon(
                            if (isLightTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = "Toggle theme",
                            tint = palette.accent,
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("header_settings_button")) {
                        Icon(Icons.Filled.Settings, contentDescription = "Open settings", tint = palette.txt)
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusPill(if (isLive) "LIVE" else "STANDBY", if (isLive) palette.accent2 else palette.dim2)
                StatusPill(streamLabel, palette.accent)
                StatusPill(engineBadge, palette.violet)
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrillPlayerCard(
    state: ScannerUiState,
    onOpenAddStream: () -> Unit,
    onOpenChannels: () -> Unit,
    onTuneFeed: (ScannerFeed) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopStream: () -> Unit,
    onChangeGain: (Float) -> Unit,
    onToggleListenOnly: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onSaveLastClip: () -> Unit,
    onSetRecordFormat: (String) -> Unit,
    onCaptureTranscribe: () -> Unit,
    onPickAudioFile: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    val isLive = state.playerState.status == PlaybackStatus.LIVE
    val activeFeed = state.playerState.activeFeed
    val level = state.playerState.rmsLevel.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, if (isLive) palette.accent2.copy(alpha = 0.65f) else palette.line),
        modifier = Modifier.fillMaxWidth().testTag("trill_player_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.feeds.isEmpty()) {
                // Blank server list onboarding card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("blank_stream_prompt_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Radio, contentDescription = null, tint = palette.accent)
                            Text("No streams configured yet", style = MaterialTheme.typography.titleSmall, color = palette.txt, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Add your authorized HTTP(S) HLS (.m3u8) scanner stream manually to start live monitoring, digit normalization, and auto-pinning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim,
                        )
                        Button(
                            onClick = onOpenAddStream,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("player_add_hls_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Add HLS Stream")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            if (activeFeed != null) onTogglePlayPause()
                            else onTuneFeed(state.feeds.first())
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLive) palette.accent2 else palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("player_start_stop_button"),
                    ) {
                        Icon(if (isLive) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (isLive) "Pause stream" else "Start stream")
                        Spacer(Modifier.size(6.dp))
                        Text(if (isLive) "Live" else "Start")
                    }
                    if (activeFeed != null) {
                        IconButton(onClick = onStopStream, modifier = Modifier.testTag("player_stop_button")) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop stream", tint = palette.danger)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeFeed?.name ?: state.feeds.first().name,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.txt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.sttNotice ?: state.playerState.status.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.dim2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenChannels,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("player_channels_button"),
                    ) { Text("Streams (${state.feeds.size})") }
                }
            }

            // 22-bar signal level meter
            Row(
                modifier = Modifier.fillMaxWidth().height(22.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in 0 until 22) {
                    val threshold = (i + 1) / 22f
                    val active = isLive && level >= threshold * 0.85f
                    val barColor = when {
                        !active -> palette.line
                        i >= 18 -> palette.danger
                        i >= 13 -> palette.warning
                        else -> palette.accent2
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((6 + (i % 6) * 2).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(barColor),
                    )
                }
            }

            // Volume & Listen-Only
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.VolumeUp, contentDescription = "Volume", tint = palette.dim, modifier = Modifier.size(18.dp))
                Slider(
                    value = state.playerState.gain.coerceIn(0f, 1.5f),
                    onValueChange = onChangeGain,
                    valueRange = 0f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = state.settings.listenOnly,
                    onClick = { onToggleListenOnly(!state.settings.listenOnly) },
                    label = { Text("Listen only") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("listen_only_chip"),
                )
            }

            // Recording, Format, Capture & Offline Audio File
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onToggleRecording,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("player_record_button"),
                ) {
                    Icon(
                        Icons.Filled.FiberManualRecord,
                        contentDescription = null,
                        tint = if (state.isRecording) palette.danger else palette.dim,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(if (state.isRecording) "REC ${state.recordingDurationMs / 1000}s" else "Record")
                }
                OutlinedButton(
                    onClick = onSaveLastClip,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("player_clip_button"),
                ) { Text("Save Clip") }
                OutlinedButton(
                    onClick = onCaptureTranscribe,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("player_transcribe_now_button"),
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (state.isTranscribing) "Working…" else "Transcribe")
                }
                OutlinedButton(
                    onClick = onPickAudioFile,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("player_audio_file_button"),
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("WAV File")
                }
                FilterChip(
                    selected = true,
                    onClick = { onSetRecordFormat(if (state.settings.recordFormat == "WAV") "M4A" else "WAV") },
                    label = { Text(state.settings.recordFormat) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun TranscriptHeaderRow(
    count: Int,
    onClear: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "LIVE TRANSCRIPT ($count)",
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent,
            fontWeight = FontWeight.Bold,
        )
        if (count > 0) {
            TextButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp).testTag("clear_transcripts_button")) {
                Icon(Icons.Filled.Delete, contentDescription = "Clear transcripts", tint = palette.dim2, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Clear", color = palette.dim2)
            }
        }
    }
}

@Composable
private fun EmptyTranscriptCard(hasStreams: Boolean, onOpenAddStream: () -> Unit) {
    val palette = LocalTrillPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (hasStreams) "Listening for radio traffic…" else "Ready for your first HLS stream",
                style = MaterialTheme.typography.titleSmall,
                color = palette.txt,
            )
            Text(
                text = "Spoken numbers automatically normalize to real digits (e.g. 1234567890, 1500, 10-33) and locations auto-pin to the map.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim2,
            )
            if (!hasStreams) {
                TextButton(onClick = onOpenAddStream, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("+ Add HLS Stream", color = palette.accent)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClevelandQuickMapCard(
    state: ScannerUiState,
    onOpenFullMap: () -> Unit,
    onManualAddPlace: (String) -> Unit,
    onTogglePublicPlaces: (Boolean) -> Unit,
    onToggleTranscriptMarkers: (Boolean) -> Unit,
    onToggleGpsMarker: (Boolean) -> Unit,
    onClearAutoPins: () -> Unit,
    onFocusPublicPlace: (String) -> Unit,
    onFocusBradleyCounty: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    var placeQuery by remember { mutableStateOf("") }

    SidebarPanelCard(title = "Cleveland / Bradley County Quick Map (${state.customMarkers.size} pins)") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = placeQuery,
                onValueChange = { placeQuery = it },
                placeholder = { Text("Address, business, or lat, lon…") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("quick_map_place_input"),
            )
            Button(
                onClick = {
                    onManualAddPlace(placeQuery)
                    placeQuery = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent2, contentColor = palette.onAccent),
                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_map_pin_button"),
            ) { Text("Pin") }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(onClick = onOpenFullMap, modifier = Modifier.heightIn(min = 48.dp).testTag("open_full_map_button")) {
                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Full Map")
            }
            OutlinedButton(onClick = onFocusBradleyCounty, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Cleveland")
            }
            OutlinedButton(onClick = onClearAutoPins, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear auto-pins")
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = state.settings.showPublicPlaces,
                onClick = { onTogglePublicPlaces(!state.settings.showPublicPlaces) },
                label = { Text("Public Places") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent2.copy(alpha = 0.2f), selectedLabelColor = palette.accent2),
                modifier = Modifier.heightIn(min = 48.dp),
            )
            FilterChip(
                selected = state.settings.showTranscriptMarkers,
                onClick = { onToggleTranscriptMarkers(!state.settings.showTranscriptMarkers) },
                label = { Text("Transcript Pins") },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            FilterChip(
                selected = state.settings.showGpsMarker,
                onClick = { onToggleGpsMarker(!state.settings.showGpsMarker) },
                label = { Text("GPS Dot") },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
        AnimatedVisibility(visible = state.settings.showPublicPlaces) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ClevelandPublicPlaces.allPlaces.forEach { place ->
                    FilterChip(
                        selected = false,
                        onClick = { onFocusPublicPlace(place.id) },
                        label = { Text(place.name) },
                        leadingIcon = { Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}
