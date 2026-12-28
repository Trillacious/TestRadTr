package com.trillai.trillestradio.ui.screens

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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.trillai.trillestradio.data.model.CloudRadioSource
import com.trillai.trillestradio.data.model.CloudUserProfile
import com.trillai.trillestradio.data.model.ForumPost
import com.trillai.trillestradio.data.model.ForumUiState
import com.trillai.trillestradio.data.model.ModWriteUp
import com.trillai.trillestradio.data.model.UserRole
import com.trillai.trillestradio.data.network.ForumRepository
import com.trillai.trillestradio.data.network.SafetyCloudRepository
import com.trillai.trillestradio.ui.components.SidebarPanelCard
import com.trillai.trillestradio.ui.components.attemptAutoGoogleSignIn
import com.trillai.trillestradio.ui.components.launchGoogleSignIn
import com.trillai.trillestradio.ui.components.signOutGoogle
import com.trillai.trillestradio.ui.state.ForumViewModel
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import kotlinx.coroutines.launch

@Composable
fun MiniForumSection(
    forumRepository: ForumRepository,
    safetyCloudRepository: SafetyCloudRepository? = null,
    onStatusMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val palette = LocalTrillPalette.current

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SidebarPanelCard(title = "Community Mini Forum (Firestore Sync)") {
            val user = currentUser
            if (user == null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Forum, contentDescription = null, tint = palette.accent)
                        Text(
                            text = "Sign in with Google to view, post, comment, and rate community updates across devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim,
                        )
                    }
                    if (!authError.isNullOrBlank()) {
                        Text(authError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = palette.danger)
                    }
                    Button(
                        onClick = {
                            isSigningIn = true
                            authError = null
                            launchGoogleSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    currentUser = Firebase.auth.currentUser
                                },
                                onAuthError = { err ->
                                    isSigningIn = false
                                    authError = err
                                },
                                onAuthCancelled = {
                                    isSigningIn = false
                                },
                            )
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("forum_google_signin_button"),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(color = palette.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Continue with Google")
                        }
                    }
                }
            } else {
                key(user.uid) {
                    val forumVm: ForumViewModel = viewModel(
                        key = user.uid,
                        factory = ForumViewModel.Factory(forumRepository),
                    )
                    var currentProfile by remember { mutableStateOf<CloudUserProfile?>(null) }
                    var allUsers by remember { mutableStateOf<List<CloudUserProfile>>(emptyList()) }
                    var writeUps by remember { mutableStateOf<List<ModWriteUp>>(emptyList()) }
                    var radioSources by remember { mutableStateOf<List<CloudRadioSource>>(emptyList()) }

                    LaunchedEffect(user.uid, safetyCloudRepository) {
                        if (safetyCloudRepository != null) {
                            launch {
                                safetyCloudRepository.observeCurrentUserProfile(user.uid).collect { p ->
                                    currentProfile = p
                                }
                            }
                            launch {
                                safetyCloudRepository.observeRadioSources().collect { s ->
                                    radioSources = s
                                }
                            }
                        }
                    }
                    LaunchedEffect(currentProfile?.userRole, safetyCloudRepository) {
                        val role = currentProfile?.userRole ?: UserRole.USER
                        if (safetyCloudRepository != null && role != UserRole.USER) {
                            launch {
                                safetyCloudRepository.observeAllUsers().collect { allUsers = it }
                            }
                            launch {
                                safetyCloudRepository.observeWriteUps().collect { writeUps = it }
                            }
                        }
                    }

                    ForumAuthenticatedContent(
                        email = user.email.orEmpty(),
                        displayName = user.displayName.orEmpty(),
                        currentProfile = currentProfile,
                        forumVm = forumVm,
                        safetyCloudRepository = safetyCloudRepository,
                        onStatusMessage = onStatusMessage,
                        onSignOut = {
                            signOutGoogle(credentialManager, scope) {
                                currentUser = null
                            }
                        },
                    )
                    if (safetyCloudRepository != null && (currentProfile?.userRole ?: UserRole.USER) != UserRole.USER) {
                        Spacer(Modifier.size(12.dp))
                        ModerationPanelSection(
                            currentProfile = currentProfile,
                            allUsers = allUsers,
                            writeUps = writeUps,
                            radioSources = radioSources,
                            safetyCloudRepository = safetyCloudRepository,
                            onStatusMessage = onStatusMessage,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForumAuthenticatedContent(
    email: String,
    displayName: String,
    currentProfile: CloudUserProfile?,
    forumVm: ForumViewModel,
    safetyCloudRepository: SafetyCloudRepository?,
    onStatusMessage: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = LocalTrillPalette.current
    val scope = rememberCoroutineScope()
    val approvedState by forumVm.approvedPosts.collectAsStateWithLifecycle()
    val pendingPosts by forumVm.pendingPosts.collectAsStateWithLifecycle()
    val config by forumVm.config.collectAsStateWithLifecycle()
    val isVmAdmin by forumVm.isAdmin.collectAsStateWithLifecycle()
    val isCloudAdmin = currentProfile?.userRole == UserRole.ADMIN || isVmAdmin
    val isAdmin = isCloudAdmin || currentProfile?.userRole == UserRole.MODERATOR
    val adminUnlocked by forumVm.adminUnlocked.collectAsStateWithLifecycle()
    val statusMsg by forumVm.statusMessage.collectAsStateWithLifecycle()

    var nickname by remember { mutableStateOf("") }
    var postDraft by remember { mutableStateOf("") }
    var passcodeDraft by remember { mutableStateOf("") }
    var showAdminBox by remember { mutableStateOf(false) }
    var alertMsgDraft by remember { mutableStateOf("") }
    var alertLevelDraft by remember { mutableIntStateOf(1) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Active urgency alert banner
        val activeLevel = (config?.activeAlertLevel ?: 0L).toInt()
        if (activeLevel > 0) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.danger.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, palette.danger),
                modifier = Modifier.fillMaxWidth().testTag("forum_urgency_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = "Urgency alert", tint = palette.danger)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "URGENCY ALERT · LEVEL $activeLevel",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = config?.activeAlertMessage.orEmpty().ifBlank { "Community notice issued by admin." },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.txt,
                        )
                    }
                }
            }
        }

        // User chip & admin toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName.ifBlank { email.ifBlank { "Signed in" } },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent2,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(email, style = MaterialTheme.typography.labelSmall, color = palette.dim2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isAdmin) {
                    OutlinedButton(
                        onClick = { showAdminBox = !showAdminBox },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("forum_admin_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (adminUnlocked) Icons.Filled.AdminPanelSettings else Icons.Filled.Lock,
                            contentDescription = "Admin moderation",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(if (adminUnlocked) "Mod (${pendingPosts.size})" else "Admin")
                    }
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("forum_signout_button"),
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = "Sign out", tint = palette.dim, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (!statusMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.accent.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth().clickable { forumVm.clearStatus() },
            ) {
                Text(
                    text = statusMsg.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        // Admin Passcode & Queue
        if (isAdmin && showAdminBox) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.card2,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!adminUnlocked) {
                        Text(
                            text = if (config?.passcodeHash.isNullOrBlank()) {
                                "Create an admin moderation passcode (8+ characters)."
                            } else {
                                "Enter admin moderation passcode to unlock queue."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = passcodeDraft,
                                onValueChange = { passcodeDraft = it },
                                label = { Text("Passcode") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("forum_admin_passcode_input"),
                            )
                            Button(
                                onClick = {
                                    forumVm.unlockAdminWithPasscode(passcodeDraft)
                                    passcodeDraft = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("forum_admin_unlock_button"),
                            ) { Text("Unlock") }
                        }
                    } else {
                        Text(
                            text = "Pending Queue (${pendingPosts.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                        pendingPosts.forEach { post ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(post.authorName.ifBlank { "Anonymous" }, style = MaterialTheme.typography.labelSmall, color = palette.accent2)
                                    Text(post.body, style = MaterialTheme.typography.bodySmall, color = palette.txt)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { forumVm.approvePost(post.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent2, contentColor = palette.onAccent),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Approve")
                                        }
                                        OutlinedButton(
                                            onClick = { forumVm.rejectPost(post.id) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
                        Text("Broadcast Urgency Alert", style = MaterialTheme.typography.labelSmall, color = palette.warning)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3).forEach { lvl ->
                                OutlinedButton(
                                    onClick = { alertLevelDraft = lvl },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (alertLevelDraft == lvl) palette.danger else palette.line,
                                    ),
                                ) { Text("L$lvl") }
                            }
                            TextButton(
                                onClick = { forumVm.triggerUrgencyAlert(0, "") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Clear", color = palette.dim) }
                        }
                        OutlinedTextField(
                            value = alertMsgDraft,
                            onValueChange = { alertMsgDraft = it },
                            label = { Text("Alert message") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                forumVm.triggerUrgencyAlert(alertLevelDraft, alertMsgDraft)
                                alertMsgDraft = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = palette.txt),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text("Send Level $alertLevelDraft Alert") }
                    }
                }
            }
        }

        // New Post Composer
        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it.take(40) },
            label = { Text("Display name (optional · defaults to Anonymous)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("forum_nickname_input"),
        )
        OutlinedTextField(
            value = postDraft,
            onValueChange = { postDraft = it.take(2000) },
            label = { Text("Share a neighborhood update (submitted for approval)") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("forum_post_input"),
        )
        Button(
            onClick = {
                forumVm.submitPost(
                    authorName = nickname.ifBlank { "Anonymous" },
                    body = postDraft,
                    onDone = { postDraft = "" },
                )
            },
            enabled = postDraft.trim().isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("forum_submit_post_button"),
        ) {
            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text("Submit Post")
        }

        HorizontalDivider(color = palette.line.copy(alpha = 0.5f))

        // Approved Posts Feed
        when (val state = approvedState) {
            is ForumUiState.Loading -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = palette.accent)
                    Text("Syncing community forum…", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                }
            }
            is ForumUiState.Error -> {
                Text(state.message, style = MaterialTheme.typography.bodySmall, color = palette.danger)
            }
            is ForumUiState.Success -> {
                if (state.data.isEmpty()) {
                    Text(
                        text = "No approved posts yet. Share an update above to start the thread.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.dim2,
                    )
                } else {
                    state.data.forEach { post ->
                        ForumPostCard(
                            post = post,
                            isCloudAdmin = isCloudAdmin && safetyCloudRepository != null,
                            onRate = { score -> forumVm.ratePost(post, score) },
                            onComment = { body, done ->
                                forumVm.submitComment(post.id, nickname.ifBlank { "Anonymous" }, body, done)
                            },
                            onHidePost = {
                                scope.launch {
                                    safetyCloudRepository?.setForumPostStatus(post.id, "hidden")
                                        ?.onSuccess { onStatusMessage("Post hidden from community feed.") }
                                        ?.onFailure { onStatusMessage(it.localizedMessage ?: "Failed to hide post.") }
                                }
                            },
                            onDeletePost = {
                                scope.launch {
                                    safetyCloudRepository?.deleteForumPost(post.id)
                                        ?.onSuccess { onStatusMessage("Post removed.") }
                                        ?.onFailure { onStatusMessage(it.localizedMessage ?: "Failed to remove post.") }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForumPostCard(
    post: ForumPost,
    isCloudAdmin: Boolean = false,
    onRate: (Int) -> Unit,
    onComment: (String, () -> Unit) -> Unit,
    onHidePost: () -> Unit = {},
    onDeletePost: () -> Unit = {},
) {
    val palette = LocalTrillPalette.current
    var showRateRow by remember { mutableStateOf(false) }
    var showCommentBox by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    val avg = if (post.ratingCount > 0L) {
        String.format(java.util.Locale.US, "%.1f", post.ratingSum.toDouble() / post.ratingCount.toDouble())
    } else "—"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.card2,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = post.authorName.ifBlank { "Anonymous" },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent2,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text("$avg / 10 (${post.ratingCount})", style = MaterialTheme.typography.labelSmall, color = palette.dim)
                }
            }
            Text(post.body, style = MaterialTheme.typography.bodyMedium, color = palette.txt)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = { showRateRow = !showRateRow },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Rate 1–10", color = palette.accent) }
                TextButton(
                    onClick = { showCommentBox = !showCommentBox },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Reply", color = palette.dim) }
                if (isCloudAdmin) {
                    TextButton(
                        onClick = onHidePost,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_hide_post_${post.id}"),
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = palette.warning, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Hide", color = palette.warning)
                    }
                    TextButton(
                        onClick = onDeletePost,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_delete_post_${post.id}"),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = palette.danger, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Remove", color = palette.danger)
                    }
                }
            }
            if (showRateRow) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..10).forEach { score ->
                        OutlinedButton(
                            onClick = {
                                onRate(score)
                                showRateRow = false
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("$score") }
                    }
                }
            }
            if (showCommentBox) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it.take(800) },
                        placeholder = { Text("Write a reply…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            onComment(commentDraft) {
                                commentDraft = ""
                                showCommentBox = false
                            }
                        },
                        enabled = commentDraft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent2, contentColor = palette.onAccent),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Send") }
                }
            }
        }
    }
}
