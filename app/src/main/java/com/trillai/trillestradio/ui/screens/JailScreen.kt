package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.trillai.trillestradio.data.model.JailReportRecord
import com.trillai.trillestradio.data.model.JailReportState
import com.trillai.trillestradio.ui.components.JailCardSharer
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun JailScreen(
    state: JailReportState,
    onRefresh: () -> Unit,
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onToday: () -> Unit = {},
    onSyncArchive: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalTrillPalette.current
    var selected by remember { mutableStateOf<JailReportRecord?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val report = state.report

    val filteredRecords = remember(report?.records, searchQuery) {
        val list = report?.records.orEmpty()
        val q = searchQuery.trim()
        if (q.isEmpty()) list
        else list.filter { rec ->
            rec.name.contains(q, ignoreCase = true) ||
                rec.bookingNumber.contains(q, ignoreCase = true) ||
                rec.arrestingAgency.contains(q, ignoreCase = true) ||
                rec.charges.contains(q, ignoreCase = true) ||
                rec.bond.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + Refresh + 12-Month Archive Sync
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "JUST BUSTED  ·  FULL COLOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Bradley County Arrests",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.txt,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (!state.isToday) {
                TextButton(
                    onClick = onToday,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("jail_today_button"),
                ) {
                    Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                    Spacer(Modifier.size(4.dp))
                    Text("Today", color = palette.accent)
                }
            }
            IconButton(
                onClick = onRefresh,
                enabled = !state.isLoading,
                modifier = Modifier.testTag("jail_refresh_button"),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh jail report", tint = palette.accent)
                }
            }
        }

        // 12-Month Archive Sync Status Bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.card.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.isArchiveSyncing) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            Icons.Filled.CloudSync,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = state.archiveStatusText.ifBlank {
                            if (state.archiveSyncedDatesCount > 0) {
                                "12-mo archive: ${state.archiveSyncedDatesCount} days · ${state.archiveRecordCount} profiles cached"
                            } else {
                                "12-mo cloud & local archive ready"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onSyncArchive,
                    enabled = !state.isArchiveSyncing,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("jail_sync_archive_button"),
                ) {
                    Text(
                        text = if (state.isArchiveSyncing) "Syncing…" else "Sync 12 Mo",
                        color = palette.accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Date Navigator Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.card.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, palette.line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onPreviousDay,
                    enabled = !state.isLoading,
                    modifier = Modifier.testTag("jail_prev_day_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day", tint = palette.txt)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = report?.dateLabel ?: "Select date",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.txt,
                        fontWeight = FontWeight.Bold,
                    )
                    if (report != null) {
                        Text(
                            text = buildString {
                                append(report.filename)
                                append(" · ")
                                append("${report.records.size} profiles")
                                if (report.isFallbackDate && report.daysBackFromToday > 0) {
                                    append(" · latest")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (report.isFallbackDate) palette.warning else palette.accent2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onNextDay,
                    enabled = !state.isLoading && !state.isToday,
                    modifier = Modifier.testTag("jail_next_day_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next day",
                        tint = if (state.isToday) palette.dim2.copy(alpha = 0.4f) else palette.txt,
                    )
                }
            }
        }

        if (state.error != null) {
            Surface(
                color = palette.card.copy(alpha = 0.94f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = palette.warning)
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.txt,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (report != null && report.records.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, booking #, agency, charge, or bond…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = palette.dim) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = palette.dim)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("jail_search_input"),
            )
        }

        if (state.isLoading && report == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = palette.accent)
                Text(
                    text = "Fetching arrest PDF and extracting color photos…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dim,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        } else if (report == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = palette.dim2, modifier = Modifier.size(48.dp))
                Text(
                    text = "No arrest report loaded for this date",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.txt,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Button(
                    onClick = onRefresh,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp).testTag("jail_load_button"),
                ) {
                    Text("Load Latest Report")
                }
            }
        } else if (filteredRecords.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (report.records.isEmpty()) {
                        "No profiles could be parsed from this PDF."
                    } else {
                        "No profiles match \"$searchQuery\"."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dim,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Text(
                text = "Public information as published. Tap any profile for full-color zoom & share card.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.dim2,
            )

            // 2-Column Full-Color Photo + Name Profile Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize().testTag("jail_profile_grid"),
            ) {
                items(filteredRecords, key = { it.id }) { record ->
                    JailProfileCard(
                        record = record,
                        onClick = { selected = record },
                    )
                }
            }
        }
    }

    selected?.let { record ->
        JailProfileDetailDialog(
            record = record,
            sourceFilename = report?.filename.orEmpty(),
            onDismiss = { selected = null },
        )
    }
}

@Composable
private fun JailProfileCard(
    record: JailReportRecord,
    onClick: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.card.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("jail_profile_card_${record.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0D253F), Color(0xFF1F163D), Color(0xFF0D2F3A)),
                        ),
                    ),
            ) {
                if (record.imagePath.isNotBlank()) {
                    AsyncImage(
                        model = File(record.imagePath),
                        contentDescription = "Full-color photo of ${record.name}",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "No photo available for ${record.name}",
                        tint = palette.accent,
                        modifier = Modifier.size(64.dp).align(Alignment.Center),
                    )
                }

                // Colorful sapphire bottom scrim so booking & bond badges pop over full-color photo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC0A1B36)),
                            ),
                        ),
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (record.bookingNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xDD0B2447),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.75f)),
                        ) {
                            Text(
                                text = "#${record.bookingNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (record.bond.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xF0FFB300),
                        ) {
                            Text(
                                text = record.bond,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0A1628),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = record.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.txt,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildList {
                    if (record.age.isNotBlank()) add("Age ${record.age}")
                    if (record.bookDateTime.isNotBlank()) add(record.bookDateTime.substringBefore(' '))
                }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JailProfileDetailDialog(
    record: JailReportRecord,
    sourceFilename: String,
    onDismiss: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showOriginalPage by remember { mutableStateOf(false) }
    var showFullPortrait by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = palette.bg,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.line),
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .testTag("jail_profile_detail_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Dialog Top Bar with Share Card button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bg2)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = record.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.txt,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (record.bookingNumber.isNotBlank()) {
                            Text(
                                text = "Booking #${record.bookingNumber}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = palette.accent,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (isSharing) return@IconButton
                            isSharing = true
                            shareError = null
                            scope.launch {
                                val res = JailCardSharer.shareRecordCard(context, record, sourceFilename)
                                isSharing = false
                                res.onFailure { shareError = it.localizedMessage ?: "Unable to share card." }
                            }
                        },
                        enabled = !isSharing,
                        modifier = Modifier.testTag("jail_share_card_button"),
                    ) {
                        if (isSharing) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(Icons.Filled.Share, contentDescription = "Share color profile card", tint = palette.accent)
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("jail_detail_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close profile", tint = palette.txt)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!shareError.isNullOrBlank()) {
                        Text(shareError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = palette.danger)
                    }

                    // Clickable Big Color Portrait Hero (tap to blow up full-screen portrait!)
                    val photoPath = record.imagePath.ifBlank { record.pageImagePath }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 300.dp, max = 460.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A223D), Color(0xFF1D133B), Color(0xFF0A2D36)),
                                ),
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(listOf(palette.accent, Color(0xFF9C7CFF), palette.warning)),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable(enabled = photoPath.isNotBlank()) { showFullPortrait = true }
                            .testTag("jail_portrait_hero"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (photoPath.isNotBlank()) {
                            AsyncImage(
                                model = File(photoPath),
                                contentDescription = "Large full-color photo of ${record.name}. Tap to zoom.",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 300.dp, max = 460.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xCC0D294D),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.ZoomIn, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    Text("Tap to enlarge", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE6FAFF))
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "No photo available",
                                tint = palette.accent,
                                modifier = Modifier.size(96.dp),
                            )
                        }
                    }

                    // Prominent Bond Banner when present
                    if (record.bond.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.warning.copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, palette.warning),
                            modifier = Modifier.fillMaxWidth().testTag("jail_bond_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("BOND", style = MaterialTheme.typography.labelMedium, color = palette.warning, fontWeight = FontWeight.Bold)
                                Text(record.bond, style = MaterialTheme.typography.titleLarge, color = palette.txt, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Share Card CTA button
                    Button(
                        onClick = {
                            if (isSharing) return@Button
                            isSharing = true
                            shareError = null
                            scope.launch {
                                val res = JailCardSharer.shareRecordCard(context, record, sourceFilename)
                                isSharing = false
                                res.onFailure { shareError = it.localizedMessage ?: "Unable to share card." }
                            }
                        },
                        enabled = !isSharing,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("jail_share_cta_button"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(if (isSharing) "Rendering Color Card…" else "Share Color Screenshot Card")
                    }

                    // Booking & Arrest Details
                    DetailSection(title = "Booking & Arrest Details") {
                        DetailRow("Name", record.name)
                        if (record.bookingNumber.isNotBlank()) DetailRow("Booking #", record.bookingNumber)
                        if (record.bookDateTime.isNotBlank()) DetailRow("Booked", record.bookDateTime)
                        if (record.arrestDateTime.isNotBlank()) DetailRow("Arrested", record.arrestDateTime)
                        if (record.bond.isNotBlank()) DetailRow("Bond", record.bond)
                        if (record.age.isNotBlank()) DetailRow("Age", record.age)
                        if (record.address.isNotBlank()) DetailRow("Address", record.address)
                        if (record.arrestingAgency.isNotBlank()) DetailRow("Agency", record.arrestingAgency)
                        if (record.arrestingOfficer.isNotBlank()) DetailRow("Officer", record.arrestingOfficer)
                    }

                    // Physical Features Chips
                    val features = listOf(
                        "Sex" to record.sex,
                        "Race" to record.race,
                        "Height" to record.height,
                        "Weight" to if (record.weight.isNotBlank()) "${record.weight} lbs" else "",
                        "Eyes" to record.eyeColor,
                        "Hair" to record.hairColor,
                        "Complexion" to record.complexion,
                    ).filter { it.second.isNotBlank() }

                    if (features.isNotEmpty()) {
                        DetailSection(title = "Physical Features") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                features.forEach { (label, value) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.card2,
                                        border = BorderStroke(1.dp, palette.line),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.dim2)
                                            Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.txt, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Charges
                    if (record.charges.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.warning.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (record.bond.isNotBlank()) "CURRENT CHARGES & BOND" else "CURRENT CHARGES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.warning,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = record.charges,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.txt,
                                )
                            }
                        }
                    }

                    // Optional full PDF page toggle
                    if (record.pageImagePath.isNotBlank()) {
                        OutlinedButton(
                            onClick = { showOriginalPage = !showOriginalPage },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("jail_toggle_pdf_page_button"),
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (showOriginalPage) "Hide Original PDF Page" else "View Original PDF Page")
                        }
                        if (showOriginalPage) {
                            AsyncImage(
                                model = File(record.pageImagePath),
                                contentDescription = "Original PDF page ${record.pageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 320.dp, max = 620.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.card2),
                            )
                        }
                    }

                    if (record.details.isNotBlank()) {
                        DetailSection(title = "Full Extracted Record") {
                            Text(
                                text = record.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.dim,
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append("Page ${record.pageIndex + 1}")
                            if (sourceFilename.isNotBlank()) append(" · $sourceFilename")
                            append(" · Public information; an arrest or charge is not a conviction.")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim2,
                    )

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    // Full-Screen Portrait Color Zoom Viewer
    if (showFullPortrait) {
        FullScreenColorPortraitDialog(
            imagePath = record.imagePath.ifBlank { record.pageImagePath },
            personName = record.name,
            bond = record.bond,
            onDismiss = { showFullPortrait = false },
        )
    }
}

@Composable
private fun FullScreenColorPortraitDialog(
    imagePath: String,
    personName: String,
    bond: String,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF071A33), Color(0xFF140E2E), Color(0xFF071D2E)),
                    ),
                )
                .testTag("jail_fullscreen_portrait_dialog"),
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Full screen portrait color photo of $personName",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = newScale
                            offset = if (newScale > 1.05f) offset + pan else Offset.Zero
                        }
                    },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color(0xCC0A1F3D))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(personName, style = MaterialTheme.typography.titleMedium, color = Color(0xFFE6FAFF), fontWeight = FontWeight.Bold)
                    if (bond.isNotBlank()) {
                        Text("Bond: $bond", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFD54F))
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("jail_fullscreen_close_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close full-screen photo", tint = Color(0xFF66F0FF))
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC0A1F3D),
                border = BorderStroke(1.dp, Color(0x8800E5FF)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp),
            ) {
                Text(
                    text = "Pinch to zoom · Drag to pan",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9DF5FF),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalTrillPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun DetailRow(label: String, value: String) {
    val palette = LocalTrillPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.dim2,
            modifier = Modifier.weight(0.36f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.txt,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.64f),
        )
    }
}
