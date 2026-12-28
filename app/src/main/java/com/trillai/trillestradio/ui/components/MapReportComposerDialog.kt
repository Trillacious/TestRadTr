package com.trillai.trillestradio.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.trillai.trillestradio.data.model.MapReportCategory
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Community GPS incident report dialog with selectable report types and an optional
 * photo via the zero-permission Android Photo Picker (PickVisualMedia).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapReportComposerDialog(
    latitude: Double,
    longitude: Double,
    locationLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (category: MapReportCategory, notes: String, photoThumbnailBase64: String?) -> Unit,
) {
    val palette = LocalTrillPalette.current
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(MapReportCategory.POLICE_PRESENCE) }
    var notes by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) selectedPhotoUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.bg,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("map_report_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "REPORT WHAT YOU SEE",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Pin Live Location",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.txt,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close report dialog", tint = palette.txt)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$locationLabel (${String.format("%.4f, %.4f", latitude, longitude)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.dim,
                        )
                    }
                }

                Text("What are you reporting?", style = MaterialTheme.typography.labelMedium, color = palette.txt, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MapReportCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("report_cat_${cat.name.lowercase()}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Details (optional)") },
                    placeholder = { Text("Describe what you see…") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("map_report_notes_input"),
                )

                // Zero-permission Android Photo Picker (optional)
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("map_report_photo_button"),
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(if (selectedPhotoUri != null) "Change Optional Photo" else "Attach Photo (Optional)")
                }

                selectedPhotoUri?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected report photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }

                Button(
                    onClick = {
                        val thumb = selectedPhotoUri?.let { encodeCompactThumbnail(context, it) }
                        onSubmit(selectedCategory, notes.trim(), thumb)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("map_report_submit_button"),
                ) {
                    Text("Drop Marker & Report")
                }
            }
        }
    }
}

private fun encodeCompactThumbnail(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val original = BitmapFactory.decodeStream(stream) ?: return null
            val maxDim = 240
            val scale = maxDim.toFloat() / max(original.width, original.height).toFloat()
            val w = (original.width * scale).toInt().coerceAtLeast(1)
            val h = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(original, w, h, true) else original
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 65, out)
            if (scaled !== original) scaled.recycle()
            original.recycle()
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded.takeIf { it.length <= 22_000 }
        }
    }.getOrNull()
}
