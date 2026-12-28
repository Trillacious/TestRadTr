package com.trillai.trillestradio.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trillai.trillestradio.data.model.CodeGroup
import com.trillai.trillestradio.data.model.RadioCode
import com.trillai.trillestradio.data.model.TranscriptCorrectionRule
import com.trillai.trillestradio.data.model.TranscriptSegment
import com.trillai.trillestradio.data.model.TriggerRule
import com.trillai.trillestradio.data.repository.RadioCodesData
import com.trillai.trillestradio.stt.IncidentMention
import com.trillai.trillestradio.stt.IncidentMentionCategory
import com.trillai.trillestradio.stt.IncidentMentionClassifier
import com.trillai.trillestradio.ui.state.SessionStats
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import com.trillai.trillestradio.ui.theme.TranscriptDensity
import com.trillai.trillestradio.ui.theme.TranscriptTextSize
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranscriptSegmentTrillRow(
    segment: TranscriptSegment,
    textSize: TranscriptTextSize,
    density: TranscriptDensity,
    distanceMode: Boolean,
    learnedRules: List<TranscriptCorrectionRule>,
    onCorrect: (segmentId: String, corrected: String, saveRule: Boolean) -> Unit,
    onJumpToMarker: (String) -> Unit,
    onPlayAudio: (TranscriptSegment) -> Unit,
    onShareAudio: (TranscriptSegment) -> Unit,
    onInspectCode: (RadioCode) -> Unit,
) {
    val palette = LocalTrillPalette.current
    var showCorrectionDialog by remember(segment.id) { mutableStateOf(false) }
    val timeLabel = remember(segment.timestampMs) {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(segment.timestampMs))
    }
    val hasAlert = segment.matchedTriggers.isNotEmpty()
    val vPad = when {
        distanceMode -> 16.dp
        density == TranscriptDensity.COMPACT -> 8.dp
        else -> 12.dp
    }
    val bodySp = (textSize.scaleSp + if (distanceMode) 2f else 0f).sp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (hasAlert) palette.danger.copy(alpha = 0.08f) else palette.card2,
        border = BorderStroke(
            if (hasAlert) 1.5.dp else 1.dp,
            if (hasAlert) palette.danger.copy(alpha = 0.65f) else palette.line,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showCorrectionDialog = true }
            .testTag("trill_transcript_row_${segment.id}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = vPad),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = segment.feedName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (segment.linkedMarkerId != null) {
                        IconButton(
                            onClick = { onJumpToMarker(segment.linkedMarkerId) },
                            modifier = Modifier.testTag("jump_marker_${segment.id}"),
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = "View pin on map", tint = palette.accent2, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { onPlayAudio(segment) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play transcript audio", tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showCorrectionDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Correct transcript", tint = palette.dim, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onShareAudio(segment) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share clip", tint = palette.dim2, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Clickable words for quick correction & code inspection
            val words = remember(segment.text) { segment.text.split(Regex("\\s+")).filter { it.isNotBlank() } }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                words.forEach { word ->
                    val cleaned = word.trim(',', '.', ';', ':', '!', '?', '"', '\'')
                    val matchedCode = RadioCodesData.allCodes.firstOrNull {
                        it.code.equals(cleaned, ignoreCase = true)
                    }
                    val isKeyword = segment.matchedTriggers.any {
                        it.equals(cleaned, ignoreCase = true) || cleaned.contains(it, ignoreCase = true)
                    }
                    Text(
                        text = word,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = bodySp,
                            lineHeight = (bodySp.value * 1.38f).sp,
                            fontWeight = if (matchedCode != null || isKeyword) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = when {
                            isKeyword -> palette.danger
                            matchedCode != null -> palette.accent
                            else -> palette.txt
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    isKeyword -> palette.danger.copy(alpha = 0.16f)
                                    matchedCode != null -> palette.accent.copy(alpha = 0.14f)
                                    else -> androidx.compose.ui.graphics.Color.Transparent
                                },
                            )
                            .clickable {
                                if (matchedCode != null) onInspectCode(matchedCode)
                                else showCorrectionDialog = true
                            }
                            .padding(horizontal = if (matchedCode != null || isKeyword) 4.dp else 0.dp),
                    )
                }
            }

            if (segment.plainEnglishSummary.isNotBlank() || segment.resolvedLocationLabel.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (segment.resolvedLocationLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accent2.copy(alpha = 0.15f),
                        ) {
                            Text(
                                text = "Pin: ${segment.resolvedLocationLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent2,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (segment.plainEnglishSummary.isNotBlank()) {
                        Text(
                            text = segment.plainEnglishSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.dim2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (showCorrectionDialog) {
        var edited by remember(segment.text) { mutableStateOf(segment.text) }
        var saveRule by remember { mutableStateOf(true) }
        val suggested = remember(segment.text, learnedRules) {
            learnedRules.filter { segment.text.contains(it.original, ignoreCase = true) }.take(4)
        }
        AlertDialog(
            onDismissRequest = { showCorrectionDialog = false },
            containerColor = palette.bg2,
            titleContentColor = palette.txt,
            textContentColor = palette.dim,
            title = { Text("Correct Transcript") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = segment.originalText.ifBlank { segment.text },
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                        color = palette.dim2,
                    )
                    OutlinedTextField(
                        value = edited,
                        onValueChange = { edited = it },
                        label = { Text("Corrected text") },
                        modifier = Modifier.fillMaxWidth().testTag("correction_popover_input"),
                    )
                    if (suggested.isNotEmpty()) {
                        Text("Learned suggestions:", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            suggested.forEach { rule ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        edited = edited.replace(rule.original, rule.corrected, ignoreCase = true)
                                    },
                                    label = { Text("${rule.original} → ${rule.corrected}") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = saveRule,
                            onCheckedChange = { saveRule = it },
                            modifier = Modifier.testTag("correction_save_rule_checkbox"),
                        )
                        Text("Save in local correction log", style = MaterialTheme.typography.bodySmall, color = palette.txt)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCorrect(segment.id, edited, saveRule)
                        showCorrectionDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("correction_apply_button"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCorrectionDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Cancel", color = palette.dim) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TenCodesSidebarPanel(
    triggerRules: List<TriggerRule>,
    onAddAll10Codes: () -> Unit,
    onRemoveAll10Codes: () -> Unit,
    onInspectCode: (RadioCode) -> Unit,
) {
    val palette = LocalTrillPalette.current
    var query by remember { mutableStateOf("") }
    val tenCodes = remember(query) {
        RadioCodesData.allCodes
            .filter { it.group == CodeGroup.TEN_CODES }
            .filter { code ->
                query.isBlank() ||
                    code.code.contains(query, ignoreCase = true) ||
                    code.meaning.contains(query, ignoreCase = true)
            }
    }
    val activePhrases = remember(triggerRules) {
        triggerRules.filter { it.isEnabled }.map { it.phrase.lowercase() }.toSet()
    }

    SidebarPanelCard(title = "10-Codes (${tenCodes.size})") {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search 10-codes…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("sidebar_10code_search"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onAddAll10Codes,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_all_10codes_button"),
            ) { Text("Add All", maxLines = 1) }
            OutlinedButton(
                onClick = onRemoveAll10Codes,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("remove_all_10codes_button"),
            ) { Text("Remove All", maxLines = 1) }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tenCodes.take(18).forEach { code ->
                val active = code.code.lowercase() in activePhrases
                FilterChip(
                    selected = active,
                    onClick = { onInspectCode(code) },
                    label = { Text(code.code, fontFamily = FontFamily.Monospace) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                        selectedLabelColor = palette.accent,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnedCorrectionsPanel(
    rules: List<TranscriptCorrectionRule>,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    SidebarPanelCard(title = "What It's Learned (${rules.size})") {
        if (rules.isEmpty()) {
            Text(
                text = "Tap any transcript word to correct it. Corrections are learned automatically for future broadcasts.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim2,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rules.take(24).forEach { rule ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent2.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.accent2.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                        ) {
                            Text(
                                text = "${rule.original} → ${rule.corrected}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.txt,
                            )
                            IconButton(onClick = { onRemove(rule.original) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove correction", tint = palette.dim, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            TextButton(onClick = onClearAll, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear learned rules", color = palette.danger)
            }
        }
    }
}

@Composable
fun KeywordAlertsPanel(
    rules: List<TriggerRule>,
    caseSensitive: Boolean,
    wholeWord: Boolean,
    onBulkAdd: (String) -> Unit,
    onToggleRule: (TriggerRule) -> Unit,
    onDeleteRule: (String) -> Unit,
    onToggleCaseSensitive: (Boolean) -> Unit,
    onToggleWholeWord: (Boolean) -> Unit,
    onTestTone: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    var draft by remember { mutableStateOf("") }

    SidebarPanelCard(title = "Keyword Alerts (${rules.count { it.isEnabled }} active)") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Add word or comma list…") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("keyword_alert_input"),
            )
            Button(
                onClick = {
                    onBulkAdd(draft)
                    draft = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.heightIn(min = 48.dp).testTag("keyword_alert_add_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add keyword alerts")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = caseSensitive, onCheckedChange = onToggleCaseSensitive)
                Text("Case", style = MaterialTheme.typography.labelSmall, color = palette.dim)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = wholeWord, onCheckedChange = onToggleWholeWord)
                Text("Whole word", style = MaterialTheme.typography.labelSmall, color = palette.dim)
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = onTestTone,
                modifier = Modifier.heightIn(min = 48.dp).testTag("test_alert_tone_button"),
            ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Test")
            }
        }
        rules.take(10).forEach { rule ->
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(checked = rule.isEnabled, onCheckedChange = { onToggleRule(rule) })
                Spacer(Modifier.size(8.dp))
                Text(
                    text = rule.phrase,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.txt,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onDeleteRule(rule.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete keyword", tint = palette.dim2, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun SessionStatsPanel(stats: SessionStats) {
    val palette = LocalTrillPalette.current
    SidebarPanelCard(title = "Session Stats") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatTile("Transmissions", stats.transmissions.toString(), palette.accent)
            StatTile("Words", stats.words.toString(), palette.accent2)
            StatTile("Corrections", stats.corrections.toString(), palette.violet)
            StatTile("Speech", "${stats.speechSeconds}s", palette.warning)
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    val palette = LocalTrillPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace), color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.dim2)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncidentMentionLogCard(
    mentions: List<IncidentMention>,
    onViewSource: (String) -> Unit,
) {
    val palette = LocalTrillPalette.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<IncidentMentionCategory?>(null) }
    val filtered = remember(mentions, search, selectedCategory) {
        mentions.filter { mention ->
            val matchesCat = selectedCategory == null || selectedCategory in mention.categories
            val q = search.trim()
            val matchesSearch = q.isEmpty() ||
                mention.text.contains(q, ignoreCase = true) ||
                mention.matchedTerms.any { it.contains(q, ignoreCase = true) } ||
                mention.locationLabel.contains(q, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    SidebarPanelCard(title = "Incident Mention Log (${filtered.size})") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = palette.warning, modifier = Modifier.size(16.dp))
            Text(
                text = IncidentMentionClassifier.DISCLAIMER,
                style = MaterialTheme.typography.labelSmall,
                color = palette.warning,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = {
                    val arr = JSONArray()
                    filtered.forEach { m ->
                        arr.put(
                            JSONObject()
                                .put("timestampMs", m.timestampMs)
                                .put("feedName", m.feedName)
                                .put("location", m.locationLabel)
                                .put("categories", JSONArray(m.categories.map { it.key }))
                                .put("text", m.text),
                        )
                    }
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "Trill Incident Mention Log")
                        putExtra(Intent.EXTRA_TEXT, arr.toString(2))
                    }
                    runCatching { context.startActivity(Intent.createChooser(share, "Export Incident Log JSON")) }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("export_incident_log_button"),
            ) { Text("JSON") }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Filter mentions…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("incident_log_search"),
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All") },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            IncidentMentionCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mention_filter_${cat.key}"),
                )
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = "No matching incident mentions logged yet.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim2,
            )
        } else {
            filtered.take(25).forEach { mention ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.card2,
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            mention.categories.forEach { cat ->
                                Surface(shape = RoundedCornerShape(4.dp), color = palette.warning.copy(alpha = 0.16f)) {
                                    Text(
                                        text = cat.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.warning,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (mention.locationLabel.isNotBlank()) {
                                Text(mention.locationLabel, style = MaterialTheme.typography.labelSmall, color = palette.accent2)
                            }
                        }
                        Text(mention.text, style = MaterialTheme.typography.bodySmall, color = palette.txt)
                        TextButton(
                            onClick = { onViewSource(mention.transcriptId) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("View source", color = palette.accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SidebarPanelCard(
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
