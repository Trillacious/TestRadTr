package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.CloudRadioSource
import com.trillai.trillestradio.data.model.CloudUserProfile
import com.trillai.trillestradio.data.model.ModWriteUp
import com.trillai.trillestradio.data.model.UserRole
import com.trillai.trillestradio.data.network.SafetyCloudRepository
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import kotlinx.coroutines.launch

private val WRITE_UP_CATEGORIES = listOf(
    "Harassment",
    "Spam",
    "False Report",
    "Misinformation",
    "Abuse",
    "Other",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModerationPanelSection(
    currentProfile: CloudUserProfile?,
    allUsers: List<CloudUserProfile>,
    writeUps: List<ModWriteUp>,
    radioSources: List<CloudRadioSource>,
    safetyCloudRepository: SafetyCloudRepository,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTrillPalette.current
    val scope = rememberCoroutineScope()
    val role = currentProfile?.userRole ?: UserRole.USER
    if (role == UserRole.USER) return

    var selectedTarget by remember { mutableStateOf<CloudUserProfile?>(null) }
    var writeUpCategory by remember { mutableStateOf(WRITE_UP_CATEGORIES.first()) }
    var writeUpReason by remember { mutableStateOf("") }
    var directBanReason by remember { mutableStateOf("") }

    var newStationName by remember { mutableStateOf("") }
    var newStationUrl by remember { mutableStateOf("") }
    var newStationCategory by remember { mutableStateOf("Police") }
    var newStationLocation by remember { mutableStateOf("Cleveland, TN") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Role Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.card.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, if (role == UserRole.ADMIN) palette.accent else palette.warning),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (role == UserRole.ADMIN) Icons.Filled.AdminPanelSettings else Icons.Filled.Shield,
                    contentDescription = null,
                    tint = if (role == UserRole.ADMIN) palette.accent else palette.warning,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (role == UserRole.ADMIN) "ADMIN CONTROL DECK" else "MODERATOR DECK",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (role == UserRole.ADMIN) palette.accent else palette.warning,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (role == UserRole.ADMIN) {
                            "Manage moderators, approve bans, hide/remove posts, and sync global radios."
                        } else {
                            "Approve/deny posts and submit user write-ups for Admin ban approval."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim,
                    )
                }
            }
        }

        // Moderator / Admin Write-Up Interface
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.card.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, palette.line),
            modifier = Modifier.fillMaxWidth().testTag("moderator_write_up_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = palette.warning, modifier = Modifier.size(18.dp))
                    Text("Submit User Write-Up", style = MaterialTheme.typography.titleSmall, color = palette.txt, fontWeight = FontWeight.Bold)
                }
                Text("Write-ups go to the Admin queue. A ban only happens after Admin approval.", style = MaterialTheme.typography.labelSmall, color = palette.dim)

                val candidateUsers = allUsers.filter { it.uid != currentProfile?.uid && it.userRole != UserRole.ADMIN }
                if (candidateUsers.isEmpty()) {
                    Text("No non-admin users loaded yet.", style = MaterialTheme.typography.bodySmall, color = palette.dim2)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        candidateUsers.take(12).forEach { u ->
                            val picked = selectedTarget?.uid == u.uid
                            FilterChip(
                                selected = picked,
                                onClick = { selectedTarget = u },
                                label = { Text(u.displayName.ifBlank { u.email.substringBefore('@') }) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WRITE_UP_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = writeUpCategory == cat,
                            onClick = { writeUpCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = writeUpReason,
                    onValueChange = { writeUpReason = it },
                    label = { Text("Write-up details / evidence") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("write_up_reason_input"),
                )
                Button(
                    onClick = {
                        val target = selectedTarget ?: return@Button
                        scope.launch {
                            val res = safetyCloudRepository.submitWriteUp(
                                targetUid = target.uid,
                                targetName = target.displayName,
                                reporterName = currentProfile?.displayName ?: "Moderator",
                                category = writeUpCategory,
                                reason = writeUpReason,
                            )
                            res.onSuccess {
                                writeUpReason = ""
                                selectedTarget = null
                                onStatusMessage("Write-up submitted for Admin review.")
                            }.onFailure {
                                onStatusMessage(it.localizedMessage ?: "Failed to submit write-up.")
                            }
                        }
                    },
                    enabled = selectedTarget != null && writeUpReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.warning, contentColor = palette.bg),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_write_up_button"),
                ) {
                    Text("Send Write-Up to Admin")
                }
            }
        }

        // Admin-only sections
        if (role == UserRole.ADMIN) {
            // Pending Write-Ups Approval Queue
            val pendingWriteUps = writeUps.filter { it.status == "pending" }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.card.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_write_ups_queue"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pending Ban Write-Ups (${pendingWriteUps.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.txt,
                        fontWeight = FontWeight.Bold,
                    )
                    if (pendingWriteUps.isEmpty()) {
                        Text("All caught up — no pending write-ups.", style = MaterialTheme.typography.bodySmall, color = palette.dim2)
                    } else {
                        pendingWriteUps.forEach { w ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.card2,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${w.targetName} · ${w.category}", style = MaterialTheme.typography.labelLarge, color = palette.danger, fontWeight = FontWeight.Bold)
                                    Text("By ${w.reporterName}", style = MaterialTheme.typography.labelSmall, color = palette.dim2)
                                    Text(w.reason, style = MaterialTheme.typography.bodySmall, color = palette.txt)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    safetyCloudRepository.resolveWriteUp(w, approveBan = true)
                                                        .onSuccess { onStatusMessage("Approved ban for ${w.targetName}.") }
                                                        .onFailure { onStatusMessage(it.localizedMessage ?: "Ban failed.") }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = palette.txt),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Approve Ban")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    safetyCloudRepository.resolveWriteUp(w, approveBan = false)
                                                        .onSuccess { onStatusMessage("Dismissed write-up.") }
                                                }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Admin User Role & Ban Manager
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.card.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.line),
                modifier = Modifier.fillMaxWidth().testTag("admin_user_manager_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Users & Roles (${allUsers.size})", style = MaterialTheme.typography.titleSmall, color = palette.txt, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = directBanReason,
                        onValueChange = { directBanReason = it },
                        label = { Text("Ban reason (used when tapping Ban)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    allUsers.filter { it.uid != currentProfile?.uid }.forEach { u ->
                        HorizontalDivider(color = palette.line.copy(alpha = 0.4f))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.bodyMedium, color = palette.txt, fontWeight = FontWeight.SemiBold)
                                    Text("${u.email} · ${u.userRole.displayLabel}${if (u.isBanned) " · BANNED" else ""}", style = MaterialTheme.typography.labelSmall, color = if (u.isBanned) palette.danger else palette.dim)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (u.userRole != UserRole.ADMIN) {
                                    val nextRole = if (u.userRole == UserRole.MODERATOR) UserRole.USER else UserRole.MODERATOR
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                safetyCloudRepository.setUserRole(u.uid, nextRole)
                                                    .onSuccess { onStatusMessage("${u.displayName} is now ${nextRole.displayLabel}.") }
                                                    .onFailure { onStatusMessage(it.localizedMessage ?: "Role update failed.") }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Text(if (u.userRole == UserRole.MODERATOR) "Demote Mod" else "Make Mod")
                                    }
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                val banNow = !u.isBanned
                                                safetyCloudRepository.setUserBanned(u.uid, banNow, directBanReason)
                                                    .onSuccess {
                                                        onStatusMessage(if (banNow) "${u.displayName} banned." else "${u.displayName} unbanned.")
                                                    }
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Filled.Block, contentDescription = null, tint = if (u.isBanned) palette.accent else palette.danger, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (u.isBanned) "Unban" else "Ban", color = if (u.isBanned) palette.accent else palette.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Admin Global Cloud Radio Sources Manager
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.card.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_radio_sources_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Radio, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Global Radio Sources (${radioSources.size})", style = MaterialTheme.typography.titleSmall, color = palette.txt, fontWeight = FontWeight.Bold)
                    }
                    Text("Every station you add here syncs live to all signed-in users' apps.", style = MaterialTheme.typography.labelSmall, color = palette.dim)
                    OutlinedTextField(value = newStationName, onValueChange = { newStationName = it }, label = { Text("Station name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_radio_name_input"))
                    OutlinedTextField(value = newStationUrl, onValueChange = { newStationUrl = it }, label = { Text("HLS stream URL (https://…)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_radio_url_input"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newStationCategory, onValueChange = { newStationCategory = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = newStationLocation, onValueChange = { newStationLocation = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                safetyCloudRepository.addRadioSource(newStationName, newStationUrl, newStationCategory, newStationLocation)
                                    .onSuccess {
                                        newStationName = ""
                                        newStationUrl = ""
                                        onStatusMessage("Radio source published to all signed-in apps.")
                                    }
                                    .onFailure { onStatusMessage(it.localizedMessage ?: "Unable to add radio source.") }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_add_radio_button"),
                    ) {
                        Text("Publish Radio Source to All Users")
                    }
                    radioSources.forEach { src ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src.name, style = MaterialTheme.typography.bodySmall, color = palette.txt, fontWeight = FontWeight.SemiBold)
                                Text("${src.category} · ${src.location}", style = MaterialTheme.typography.labelSmall, color = palette.dim2)
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        safetyCloudRepository.deleteRadioSource(src.id)
                                            .onSuccess { onStatusMessage("Removed ${src.name}.") }
                                    }
                                },
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove ${src.name}", tint = palette.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}
