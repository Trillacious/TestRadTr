package com.trillai.trillestradio.data.network

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.trillai.trillestradio.R
import com.trillai.trillestradio.data.model.ForumComment
import com.trillai.trillestradio.data.model.ForumConfig
import com.trillai.trillestradio.data.model.ForumPost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

enum class ForumOperationType {
    CREATE, UPDATE, DELETE, LIST, GET
}

/**
 * Structured error logger for Firestore operations.
 */
fun handleFirestoreError(
    error: Exception,
    operationType: ForumOperationType,
    path: String,
) {
    val auth = Firebase.auth
    val payload = runCatching {
        JSONObject()
            .put("error", error.message ?: error.toString())
            .put("operationType", operationType.name.lowercase())
            .put("path", path)
            .put("uid", auth.currentUser?.uid ?: "")
            .toString()
    }.getOrDefault(error.message ?: "Firestore error")
    Log.e("ForumFirestore", payload, error)
}

/**
 * Authenticated repository for the moderated Trill Mini Forum.
 * ALWAYS uses the named Firestore database ID from R.string.firestore_database_id.
 */
class ForumRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in with Google to use the Mini Forum.")

    fun currentUserEmail(): String? = auth.currentUser?.email

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun checkIsAdmin(): Boolean {
        if (isCurrentUserBootstrappedAdmin()) return true
        val uid = auth.currentUser?.uid ?: return false
        return try {
            val bootstrap = db.collection("app_meta").document("bootstrap").get().await()
            if (bootstrap.exists() && bootstrap.getString("adminUid") == uid) return true
            val userDoc = db.collection("users").document(uid).get().await()
            val role = userDoc.getString("role")
            if (role == "admin" || role == "moderator") return true
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.GET, "users/$uid")
            false
        }
    }

    fun observeApprovedPosts(): Flow<List<ForumPost>> = flow {
        val uid = requireUserId()
        val path = "forum_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "approved")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ForumPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, ForumOperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeMyPosts(): Flow<List<ForumPost>> = flow {
        val uid = requireUserId()
        val path = "forum_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorUid", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ForumPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, ForumOperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observePendingPostsForAdmin(): Flow<List<ForumPost>> = flow {
        val uid = requireUserId()
        val path = "forum_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "pending")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ForumPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, ForumOperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeApprovedComments(postId: String): Flow<List<ForumComment>> = flow {
        val uid = requireUserId()
        val path = "forum_posts/$postId/comments"
        emitAll(
            db.collection("forum_posts").document(postId).collection("comments")
                .whereEqualTo("status", "approved")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ForumComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, ForumOperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeConfig(): Flow<ForumConfig?> = flow {
        val uid = requireUserId()
        val path = "forum_meta/config"
        emitAll(
            db.collection("forum_meta").document("config")
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        ForumConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, ForumOperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    suspend fun createPost(
        authorName: String,
        body: String,
        mediaThumbnail: String? = null,
    ): Result<Unit> {
        val path = "forum_posts"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            require(cleanBody.length in 1..2000) { "Post must be 1 to 2,000 characters." }
            val cleanName = authorName.trim().ifBlank { "Anonymous" }.take(60)
            val safeThumb = mediaThumbnail?.takeIf { it.isNotBlank() && it.length <= 16_000 }
            val docRef = db.collection(path).document()
            val payload = linkedMapOf<String, Any?>(
                "authorUid" to uid,
                "authorName" to cleanName,
                "body" to cleanBody,
                "mediaThumbnail" to safeThumb,
                "status" to "pending",
                "ratingCount" to 0L,
                "ratingSum" to 0L,
                "commentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderatePost(postId: String, newStatus: String): Result<Unit> {
        val path = "forum_posts/$postId"
        return try {
            requireUserId()
            require(newStatus in setOf("pending", "approved", "rejected")) { "Invalid status" }
            db.collection("forum_posts").document(postId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, authorName: String, body: String): Result<Unit> {
        val path = "forum_posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            require(cleanBody.length in 1..800) { "Comment must be 1 to 800 characters." }
            val cleanName = authorName.trim().ifBlank { "Anonymous" }.take(60)
            val docRef = db.collection("forum_posts").document(postId).collection("comments").document()
            val payload = mapOf(
                "authorUid" to uid,
                "authorName" to cleanName,
                "body" to cleanBody,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ratePost(post: ForumPost, score: Int): Result<Unit> {
        val path = "forum_posts/${post.id}/ratings"
        return try {
            val uid = requireUserId()
            require(score in 1..10) { "Rating must be 1 to 10." }
            val postRef = db.collection("forum_posts").document(post.id)
            val ratingRef = postRef.collection("ratings").document(uid)
            val existingRatingSnap = ratingRef.get().await()
            val previousScore = (existingRatingSnap.get("score") as? Number)?.toLong()
            val newCount = if (previousScore == null) post.ratingCount + 1L else post.ratingCount
            val newSum = if (previousScore == null) {
                post.ratingSum + score.toLong()
            } else {
                (post.ratingSum - previousScore + score.toLong()).coerceAtLeast(0L)
            }

            val batch = db.batch()
            batch.set(
                ratingRef,
                mapOf(
                    "userId" to uid,
                    "score" to score.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                postRef,
                mapOf(
                    "ratingCount" to newCount,
                    "ratingSum" to newSum,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUrgencyAlert(
        level: Int,
        message: String,
        passcodeSalt: String? = null,
        passcodeHash: String? = null,
    ): Result<Unit> {
        val path = "forum_meta/config"
        return try {
            requireUserId()
            require(level in 0..3) { "Alert level must be 0..3." }
            val cleanMsg = message.trim().take(280)
            val payload = linkedMapOf<String, Any?>(
                "activeAlertLevel" to level.toLong(),
                "activeAlertMessage" to cleanMsg,
                "passcodeSalt" to passcodeSalt,
                "passcodeHash" to passcodeHash,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("forum_meta").document("config").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "putyourfacewhereitbelongs@gmail.com"

        fun generateSalt(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun hashPasscode(salt: String, passcode: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$salt:$passcode".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
