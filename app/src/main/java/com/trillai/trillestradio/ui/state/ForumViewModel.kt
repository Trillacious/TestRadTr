package com.trillai.trillestradio.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.trillai.trillestradio.data.model.ForumConfig
import com.trillai.trillestradio.data.model.ForumPost
import com.trillai.trillestradio.data.model.ForumUiState
import com.trillai.trillestradio.data.network.ForumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ForumViewModel(
    private val repository: ForumRepository,
) : ViewModel() {

    val approvedPosts: StateFlow<ForumUiState<List<ForumPost>>> = repository.observeApprovedPosts()
        .map<List<ForumPost>, ForumUiState<List<ForumPost>>> { ForumUiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(ForumUiState.Error((fsErr ?: error).message ?: "Failed to load forum posts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ForumUiState.Loading)

    val myPosts: StateFlow<ForumUiState<List<ForumPost>>> = repository.observeMyPosts()
        .map<List<ForumPost>, ForumUiState<List<ForumPost>>> { ForumUiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(ForumUiState.Error((fsErr ?: error).message ?: "Failed to load your posts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ForumUiState.Loading)

    val config: StateFlow<ForumConfig?> = repository.observeConfig()
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserBootstrappedAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin

    private val _pendingPosts = MutableStateFlow<List<ForumPost>>(emptyList())
    val pendingPosts: StateFlow<List<ForumPost>> = _pendingPosts

    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    init {
        viewModelScope.launch {
            val admin = repository.checkIsAdmin()
            _isAdmin.value = admin
            if (admin) {
                repository.observePendingPostsForAdmin()
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { _pendingPosts.value = it }
            }
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun unlockAdminWithPasscode(passcode: String) {
        val current = config.value
        val clean = passcode.trim()
        if (clean.length < 8) {
            _statusMessage.value = "Admin passcode must be at least 8 characters."
            return
        }
        if (current?.passcodeHash.isNullOrBlank() || current?.passcodeSalt.isNullOrBlank()) {
            if (!_isAdmin.value) {
                _statusMessage.value = "Admin account must initialize the passcode first."
                return
            }
            val salt = ForumRepository.generateSalt()
            val hash = ForumRepository.hashPasscode(salt, clean)
            viewModelScope.launch {
                val res = repository.updateUrgencyAlert(
                    level = (current?.activeAlertLevel ?: 0L).toInt(),
                    message = current?.activeAlertMessage.orEmpty(),
                    passcodeSalt = salt,
                    passcodeHash = hash,
                )
                if (res.isSuccess) {
                    _adminUnlocked.value = true
                    _statusMessage.value = "Admin passcode created & unlocked."
                } else {
                    _statusMessage.value = res.exceptionOrNull()?.message ?: "Unable to save passcode."
                }
            }
        } else {
            val expected = current!!.passcodeHash!!
            val actual = ForumRepository.hashPasscode(current.passcodeSalt!!, clean)
            if (actual == expected && _isAdmin.value) {
                _adminUnlocked.value = true
                _statusMessage.value = "Admin moderation unlocked."
            } else if (!_isAdmin.value) {
                _statusMessage.value = "Signed-in account is not authorized as a moderator."
            } else {
                _statusMessage.value = "Incorrect passcode."
            }
        }
    }

    fun lockAdmin() {
        _adminUnlocked.value = false
    }

    fun submitPost(authorName: String, body: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.createPost(authorName, body)
            if (res.isSuccess) {
                _statusMessage.value = "Post submitted for admin approval."
                onDone()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.message ?: "Failed to post."
            }
        }
    }

    fun submitComment(postId: String, authorName: String, body: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addComment(postId, authorName, body)
            if (res.isSuccess) {
                _statusMessage.value = "Comment submitted for approval."
                onDone()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.message ?: "Failed to submit comment."
            }
        }
    }

    fun ratePost(post: ForumPost, score: Int) {
        viewModelScope.launch {
            val res = repository.ratePost(post, score)
            _statusMessage.value = if (res.isSuccess) "Rated $score/10" else (res.exceptionOrNull()?.message ?: "Rating failed.")
        }
    }

    fun approvePost(postId: String) {
        viewModelScope.launch {
            val res = repository.moderatePost(postId, "approved")
            _statusMessage.value = if (res.isSuccess) "Post approved." else (res.exceptionOrNull()?.message ?: "Approval failed.")
        }
    }

    fun rejectPost(postId: String) {
        viewModelScope.launch {
            val res = repository.moderatePost(postId, "rejected")
            _statusMessage.value = if (res.isSuccess) "Post rejected." else (res.exceptionOrNull()?.message ?: "Rejection failed.")
        }
    }

    fun triggerUrgencyAlert(level: Int, message: String) {
        val current = config.value
        viewModelScope.launch {
            val res = repository.updateUrgencyAlert(
                level = level,
                message = message,
                passcodeSalt = current?.passcodeSalt,
                passcodeHash = current?.passcodeHash,
            )
            _statusMessage.value = if (res.isSuccess) {
                if (level == 0) "Urgency alert cleared." else "Broadcasted Level $level alert."
            } else {
                res.exceptionOrNull()?.message ?: "Alert update failed."
            }
        }
    }

    class Factory(private val repository: ForumRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ForumViewModel(repository) as T
    }
}
