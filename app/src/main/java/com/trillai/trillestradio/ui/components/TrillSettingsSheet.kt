package com.trillai.trillestradio.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.permissions.AppPermissions
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.AppThemeId
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import com.trillai.trillestradio.ui.theme.TranscriptDensity
import com.trillai.trillestradio.ui.theme.TranscriptTextSize
import com.trillai.trillestradio.ui.theme.paletteFor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrillSettingsSheet(
    state: ScannerUiState,
    onDismiss: () -> Unit,
    onSelectTheme: (AppThemeId) -> Unit,
    onSelectTextSize: (TranscriptTextSize) -> Unit,
    onSelectDensity: (TranscriptDensity) -> Unit,
    onToggleDistanceMode: (Boolean) -> Unit,
    onToggleAutoPin: (Boolean) -> Unit,
    onTogglePublicPlaces: (Boolean) -> Unit,
    onToggleTranscriptMarkers: (Boolean) -> Unit,
    onToggleGpsMarker: (Boolean) -> Unit,
    onOpenAddStream: () -> Unit,
    onTuneFeed: (ScannerFeed) -> Unit,
    onSelectSttProvider: (SttProvider) -> Unit,
    onSaveCustomWhisperUrl: (String) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onToggleAutoScrollAlways: (Boolean) -> Unit,
    onToggleAudioCleanup: (Boolean) -> Unit,
    onToggleRetryUncertain: (Boolean) -> Unit,
    onToggleKeywordCaseSensitive: (Boolean) -> Unit,
    onToggleKeywordWholeWord: (Boolean) -> Unit,
    onSetHistoryLimit: (Int) -> Unit,
    onSetMaxChunkSeconds: (Int) -> Unit,
    onSetHangoverMs: (Int) -> Unit,
    onSetPreRollMs: (Int) -> Unit,
    onSetMicSensitivity: (Int) -> Unit,
    onExportCorrections: suspend () -> String,
    onClearCorrections: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customWhisperDraft by remember(state.settings.customWhisperUrl) {
        mutableStateOf(state.settings.customWhisperUrl)
    }
    var permSnapshot by remember { mutableStateOf(AppPermissions.snapshot(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permSnapshot = AppPermissions.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { permSnapshot = AppPermissions.snapshot(context) }

    val locLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permSnapshot = AppPermissions.snapshot(context) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bg2,
        contentColor = palette.txt,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Workspace Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.txt,
                    )
                    Text(
                        text = "Themes, audio, map layers, streams & permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.dim2,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close settings", tint = palette.dim)
                }
            }

            // Permissions & Battery Status
            SettingsSectionCard(title = "Permissions & Background Reliability") {
                PermissionStatusRow(
                    icon = Icons.Filled.Notifications,
                    label = "Notifications & Alerts",
                    status = if (permSnapshot.notificationsGranted) "Granted" else "Not granted",
                    ok = permSnapshot.notificationsGranted,
                    actionLabel = if (permSnapshot.notificationsGranted) "Settings" else "Allow",
                    onClick = {
                        if (!permSnapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            AppPermissions.openNotificationSettings(context)
                        }
                    },
                    testTag = "perm_notifications_button",
                )
                PermissionStatusRow(
                    icon = Icons.Filled.LocationOn,
                    label = "Location (HUD & Map)",
                    status = permSnapshot.locationModeLabel,
                    ok = permSnapshot.anyLocationGranted,
                    actionLabel = if (permSnapshot.anyLocationGranted) "Manage" else "Allow",
                    onClick = {
                        if (!permSnapshot.anyLocationGranted) {
                            locLauncher.launch(AppPermissions.locationPermissionsToRequest())
                        } else {
                            AppPermissions.openAppSettings(context)
                        }
                    },
                    testTag = "perm_location_button",
                )
                PermissionStatusRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    label = "Battery Optimization",
                    status = if (permSnapshot.ignoringBatteryOptimizations) "Unrestricted" else "Optimized",
                    ok = permSnapshot.ignoringBatteryOptimizations,
                    actionLabel = if (permSnapshot.ignoringBatteryOptimizations) "Done" else "Fix",
                    onClick = { AppPermissions.requestIgnoreBatteryOptimizations(context) },
                    testTag = "perm_battery_button",
                )
                Text(
                    text = "Audio is captured from your HLS stream buffer (zero mic or storage permissions required).",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dim2,
                )
            }

            // 7 Themes
            SettingsSectionCard(title = "Theme (${state.settings.appTheme.label})") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppThemeId.entries.forEach { themeId ->
                        val preview = paletteFor(themeId)
                        val selected = state.settings.appTheme == themeId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.card,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) palette.accent else palette.line,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onSelectTheme(themeId) }
                                .testTag("theme_chip_${themeId.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(preview.accent)
                                        .border(1.dp, preview.txt.copy(alpha = 0.5f), CircleShape),
                                )
                                Text(
                                    text = themeId.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.accent else palette.txt,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            // Display Controls
            SettingsSectionCard(title = "Display & Readability") {
                Text("Transcript Text Size", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TranscriptTextSize.entries.forEach { sz ->
                        FilterChip(
                            selected = state.settings.textSize == sz,
                            onClick = { onSelectTextSize(sz) },
                            label = { Text(sz.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                                selectedLabelColor = palette.accent,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("text_size_${sz.name.lowercase()}"),
                        )
                    }
                }
                Text("Density", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TranscriptDensity.entries.forEach { dens ->
                        FilterChip(
                            selected = state.settings.density == dens,
                            onClick = { onSelectDensity(dens) },
                            label = { Text(dens.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent2.copy(alpha = 0.2f),
                                selectedLabelColor = palette.accent2,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("density_${dens.name.lowercase()}"),
                        )
                    }
                }
                SettingsToggleRow(
                    title = "Distance-friendly mode",
                    subtitle = "Larger spacing & high-contrast transcript display",
                    checked = state.settings.distanceMode,
                    onCheckedChange = onToggleDistanceMode,
                    testTag = "toggle_distance_mode",
                )
            }

            // Manual Streams
            SettingsSectionCard(title = "HLS Streams (${state.feeds.size})") {
                Text(
                    text = "Starts blank by design. Add each HTTP(S) .m3u8 HLS stream manually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim2,
                )
                Button(
                    onClick = {
                        onDismiss()
                        onOpenAddStream()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_add_stream_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("Add HLS Stream (.m3u8)")
                }
                state.feeds.forEach { feed ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.card)
                            .clickable {
                                onTuneFeed(feed)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feed.name, style = MaterialTheme.typography.bodyMedium, color = palette.txt)
                            Text(feed.streamUrl, style = MaterialTheme.typography.labelSmall, color = palette.dim2, maxLines = 1)
                        }
                        Text(
                            text = if (state.playerState.activeFeed?.id == feed.id) "ACTIVE" else "TUNE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.playerState.activeFeed?.id == feed.id) palette.accent2 else palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Map Layers
            SettingsSectionCard(title = "Map & Auto-Pinning") {
                SettingsToggleRow(
                    title = "Auto-pin transcript locations",
                    subtitle = "Addresses, intersections, businesses, GPS & roads",
                    checked = state.settings.autoPinLocations,
                    onCheckedChange = onToggleAutoPin,
                    testTag = "settings_toggle_autopin",
                )
                SettingsToggleRow(
                    title = "Show Cleveland public places",
                    subtitle = "Toggle curated civic, school, medical & retail pins",
                    checked = state.settings.showPublicPlaces,
                    onCheckedChange = onTogglePublicPlaces,
                    testTag = "settings_toggle_public_places",
                )
                SettingsToggleRow(
                    title = "Show transcript & added markers",
                    subtitle = "Display auto-pinned and manual markers on maps",
                    checked = state.settings.showTranscriptMarkers,
                    onCheckedChange = onToggleTranscriptMarkers,
                    testTag = "settings_toggle_transcript_markers",
                )
                SettingsToggleRow(
                    title = "Show GPS marker",
                    subtitle = "Render your live device position dot",
                    checked = state.settings.showGpsMarker,
                    onCheckedChange = onToggleGpsMarker,
                    testTag = "settings_toggle_gps_marker",
                )
            }

            // STT Engine
            SettingsSectionCard(title = "Transcription Engine") {
                SttProvider.entries.forEach { provider ->
                    val selected = state.settings.sttProvider == provider
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) palette.accent.copy(alpha = 0.14f) else palette.card,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSttProvider(provider) }
                            .testTag("stt_provider_${provider.name.lowercase()}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(provider.label, style = MaterialTheme.typography.bodyMedium, color = palette.txt, fontWeight = FontWeight.SemiBold)
                            Text(provider.description, style = MaterialTheme.typography.labelSmall, color = palette.dim2)
                        }
                    }
                }
                if (state.settings.sttProvider == SttProvider.CUSTOM_WHISPER) {
                    OutlinedTextField(
                        value = customWhisperDraft,
                        onValueChange = { customWhisperDraft = it },
                        label = { Text("Custom Whisper URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_whisper_url_input"),
                    )
                    OutlinedButton(
                        onClick = { onSaveCustomWhisperUrl(customWhisperDraft) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Save Whisper Endpoint") }
                }
            }

            // Transcript & Audio Tuning
            SettingsSectionCard(title = "Transcript, Keywords & Audio Tuning") {
                SettingsToggleRow(
                    title = "Auto-scroll transcript",
                    subtitle = "Follow incoming live transmissions automatically",
                    checked = state.settings.autoScroll,
                    onCheckedChange = onToggleAutoScroll,
                    testTag = "toggle_autoscroll",
                )
                SettingsToggleRow(
                    title = "Always jump to latest",
                    subtitle = "Force scroll even while browsing older lines",
                    checked = state.settings.autoScrollAlways,
                    onCheckedChange = onToggleAutoScrollAlways,
                    testTag = "toggle_autoscroll_always",
                )
                SettingsToggleRow(
                    title = "Audio cleanup (bandpass + AGC)",
                    subtitle = "Filter static and level dispatch audio",
                    checked = state.settings.audioCleanup,
                    onCheckedChange = onToggleAudioCleanup,
                    testTag = "toggle_audio_cleanup",
                )
                SettingsToggleRow(
                    title = "Retry uncertain chunks",
                    subtitle = "Re-evaluate low-confidence bursts automatically",
                    checked = state.settings.retryUncertain,
                    onCheckedChange = onToggleRetryUncertain,
                    testTag = "toggle_retry_uncertain",
                )
                SettingsToggleRow(
                    title = "Keyword case-sensitive",
                    subtitle = "Require exact letter casing for alert rules",
                    checked = state.settings.keywordCaseSensitive,
                    onCheckedChange = onToggleKeywordCaseSensitive,
                    testTag = "toggle_kw_case",
                )
                SettingsToggleRow(
                    title = "Keyword whole-word match",
                    subtitle = "Match complete words and radio codes only",
                    checked = state.settings.keywordWholeWord,
                    onCheckedChange = onToggleKeywordWholeWord,
                    testTag = "toggle_kw_word",
                )

                Text("History limit: ${state.settings.historyLimit}", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100, 220, 500, 1000).forEach { limit ->
                        FilterChip(
                            selected = state.settings.historyLimit == limit,
                            onClick = { onSetHistoryLimit(limit) },
                            label = { Text("$limit") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Text("Max chunk seconds: ${state.settings.maxChunkSeconds}s", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 24, 30).forEach { secs ->
                        FilterChip(
                            selected = state.settings.maxChunkSeconds == secs,
                            onClick = { onSetMaxChunkSeconds(secs) },
                            label = { Text("${secs}s") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Text("Hangover: ${state.settings.hangoverMs} ms", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                Slider(
                    value = state.settings.hangoverMs.toFloat(),
                    onValueChange = { onSetHangoverMs(it.roundToInt()) },
                    valueRange = 150f..1500f,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                )

                Text("Pre-roll buffer: ${state.settings.preRollMs} ms", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                Slider(
                    value = state.settings.preRollMs.toFloat(),
                    onValueChange = { onSetPreRollMs(it.roundToInt()) },
                    valueRange = 0f..1200f,
                    colors = SliderDefaults.colors(thumbColor = palette.accent2, activeTrackColor = palette.accent2),
                )

                Text("Input sensitivity: ${state.settings.micSensitivity}%", style = MaterialTheme.typography.labelMedium, color = palette.dim)
                Slider(
                    value = state.settings.micSensitivity.toFloat(),
                    onValueChange = { onSetMicSensitivity(it.roundToInt()) },
                    valueRange = 30f..200f,
                    colors = SliderDefaults.colors(thumbColor = palette.violet, activeTrackColor = palette.violet),
                )
            }

            // Learned Corrections Export/Reset
            SettingsSectionCard(title = "Learned Corrections (${state.correctionRules.size})") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportCorrections()
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Trill Radio Learned Corrections")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                runCatching { context.startActivity(Intent.createChooser(send, "Export Corrections JSON")) }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_corrections_button"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = onClearCorrections,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("clear_corrections_button"),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Reset")
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalTrillPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
            )
            HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val palette = LocalTrillPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.txt)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.dim2)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent2,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    status: String,
    ok: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalTrillPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (ok) palette.accent2 else palette.warning, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.txt)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = if (ok) palette.accent2 else palette.warning,
                    modifier = Modifier.size(13.dp),
                )
                Text(status, style = MaterialTheme.typography.labelSmall, color = if (ok) palette.accent2 else palette.warning)
            }
        }
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
        ) {
            Text(actionLabel)
        }
    }
}
