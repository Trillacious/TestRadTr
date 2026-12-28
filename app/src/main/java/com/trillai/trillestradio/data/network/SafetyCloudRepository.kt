package com.trillai.trillestradio.data.network

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.trillai.trillestradio.R
import com.trillai.trillestradio.data.model.CloudMapReport
import com.trillai.trillestradio.data.model.CloudRadioSource
import com.trillai.trillestradio.data.model.CloudUserProfile
import com.trillai.trillestradio.data.model.JailReportRecord
import com.trillai.trillestradio.data.model.ModWriteUp
import com.trillai.trillestradio.data.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud repository for Trill Safe Hood:
 *  - First-login Admin bootstrap (/app_meta/bootstrap)
 *  - User profiles, roles (user / moderator / admin), and ban lockout status
 *  - Moderator write-ups awaiting Admin ban approval
 *  - Admin-managed live radio sources synced to every signed-in device
 *  - 12-month Just Busted JSON metadata archive sync
 *  - Community GPS + optional photo map reports
 */
class SafetyCloudRepository(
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
            ?: throw IllegalStateException("Please sign in to access cloud features.")

    /**
     * Atomically claims Admin if this is the very first account ever signed in,
     * otherwise creates/refreshes the user profile as `user` (preserving existing role/ban).
     */
    suspend fun ensureProfileAndBootstrapAdmin(): Result<CloudUserProfile> {
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
            val uid = user.uid
            val email = user.email.orEmpty().take(160)
            val displayName = (user.displayName ?: email.substringBefore('@')).ifBlank { "Member" }.take(80)

            val bootstrapRef = db.collection("app_meta").document("bootstrap")
            val userRef = db.collection("users").document(uid)

            // Step 1: Attempt first-login Admin claim if bootstrap doc doesn't exist yet
            var claimedAdmin = false
            val bootstrapSnap = bootstrapRef.get().await()
            if (!bootstrapSnap.exists()) {
                runCatching {
                    bootstrapRef.set(
                        mapOf(
                            "adminUid" to uid,
                            "adminEmail" to email,
                            "claimedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                    claimedAdmin = true
                }
            } else {
                claimedAdmin = bootstrapSnap.getString("adminUid") == uid
            }

            // Step 2: Create user profile if missing, or refresh displayName/email
            val existingSnap = userRef.get().await()
            if (!existingSnap.exists()) {
                val initialRole = if (claimedAdmin) UserRole.ADMIN.key else UserRole.USER.key
                userRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to email,
                        "displayName" to displayName,
                        "role" to initialRole,
                        "isBanned" to false,
                        "banReason" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "email" to email,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }

            val updated = userRef.get().await()
            val profile = updated.toObject(
                CloudUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: CloudUserProfile(uid = uid, email = email, displayName = displayName, role = if (claimedAdmin) "admin" else "user")
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.UPDATE, "users/bootstrap")
            Result.failure(e)
        }
    }

    fun observeCurrentUserProfile(uid: String): Flow<CloudUserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null) handleFirestoreError(fsErr, ForumOperationType.GET, path)
                    emit(null)
                },
        )
    }

    fun observeAllUsers(): Flow<List<CloudUserProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("users")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null) handleFirestoreError(fsErr, ForumOperationType.LIST, "users")
                    emit(emptyList())
                },
        )
    }

    suspend fun setUserRole(targetUid: String, newRole: UserRole): Result<Unit> = runCatchingMutation("users/$targetUid") {
        requireUserId()
        db.collection("users").document(targetUid).update(
            mapOf(
                "role" to newRole.key,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun setUserBanned(targetUid: String, banned: Boolean, reason: String): Result<Unit> =
        runCatchingMutation("users/$targetUid") {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "isBanned" to banned,
                    "banReason" to if (banned) reason.trim().ifBlank { "Violation of community rules." }.take(400) else "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }

    fun observeWriteUps(): Flow<List<ModWriteUp>> = flow {
        requireUserId()
        emitAll(
            db.collection("write_ups")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ModWriteUp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null) handleFirestoreError(fsErr, ForumOperationType.LIST, "write_ups")
                    emit(emptyList())
                },
        )
    }

    suspend fun submitWriteUp(
        targetUid: String,
        targetName: String,
        reporterName: String,
        category: String,
        reason: String,
        postId: String? = null,
    ): Result<Unit> = runCatchingMutation("write_ups") {
        val reporterUid = requireUserId()
        val cleanReason = reason.trim()
        require(cleanReason.isNotBlank() && cleanReason.length <= 1000) { "Write-up reason must be 1–1,000 characters." }
        val payload = linkedMapOf<String, Any?>(
            "targetUid" to targetUid.take(128),
            "targetName" to targetName.ifBlank { "User" }.take(80),
            "reporterUid" to reporterUid,
            "reporterName" to reporterName.ifBlank { "Moderator" }.take(80),
            "category" to category.ifBlank { "Conduct" }.take(60),
            "reason" to cleanReason,
            "postId" to postId?.takeIf { it.isNotBlank() }?.take(128),
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        db.collection("write_ups").document().set(payload).await()
    }

    suspend fun resolveWriteUp(writeUp: ModWriteUp, approveBan: Boolean): Result<Unit> =
        runCatchingMutation("write_ups/${writeUp.id}") {
            requireUserId()
            val newStatus = if (approveBan) "approved_ban" else "dismissed"
            db.collection("write_ups").document(writeUp.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            if (approveBan && writeUp.targetUid.isNotBlank()) {
                db.collection("users").document(writeUp.targetUid).update(
                    mapOf(
                        "isBanned" to true,
                        "banReason" to "${writeUp.category}: ${writeUp.reason}".take(400),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }

    fun observeRadioSources(): Flow<List<CloudRadioSource>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("radio_sources")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudRadioSource::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null) handleFirestoreError(fsErr, ForumOperationType.LIST, "radio_sources")
                    emit(emptyList())
                },
        )
    }

    suspend fun addRadioSource(
        name: String,
        streamUrl: String,
        category: String,
        location: String,
    ): Result<Unit> = runCatchingMutation("radio_sources") {
        val uid = requireUserId()
        val cleanName = name.trim().take(120)
        val cleanUrl = streamUrl.trim().take(600)
        require(cleanName.isNotBlank()) { "Station name is required." }
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Enter a valid http:// or https:// HLS stream URL."
        }
        db.collection("radio_sources").document().set(
            mapOf(
                "name" to cleanName,
                "streamUrl" to cleanUrl,
                "category" to category.ifBlank { "Police" }.take(40),
                "location" to location.ifBlank { "Cleveland, TN" }.take(120),
                "addedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun deleteRadioSource(sourceId: String): Result<Unit> = runCatchingMutation("radio_sources/$sourceId") {
        requireUserId()
        db.collection("radio_sources").document(sourceId).delete().await()
    }

    suspend fun setForumPostStatus(postId: String, status: String): Result<Unit> =
        runCatchingMutation("forum_posts/$postId") {
            requireUserId()
            db.collection("forum_posts").document(postId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }

    suspend fun deleteForumPost(postId: String): Result<Unit> =
        runCatchingMutation("forum_posts/$postId") {
            requireUserId()
            db.collection("forum_posts").document(postId).delete().await()
        }

    suspend fun syncJailRecordsToCloud(
        dateKey: String,
        sourceUrl: String,
        records: List<JailReportRecord>,
    ): Result<Unit> = runCatchingMutation("jail_reports/$dateKey") {
        if (auth.currentUser == null || records.isEmpty()) return@runCatchingMutation
        val batch = db.batch()
        val col = db.collection("jail_reports").document(dateKey).collection("records")
        records.take(120).forEach { rec ->
            val safeId = rec.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            batch.set(
                col.document(safeId),
                mapOf(
                    "dateKey" to dateKey,
                    "sourceUrl" to sourceUrl.take(400),
                    "name" to rec.name.ifBlank { "Unknown" }.take(140),
                    "bookingNumber" to rec.bookingNumber.take(60),
                    "bookDateTime" to rec.bookDateTime.take(80),
                    "arrestingAgency" to rec.arrestingAgency.take(120),
                    "bond" to rec.bond.take(80),
                    "charges" to rec.charges.take(1600),
                    "details" to rec.details.take(4000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.commit().await()
    }

    fun observeMapReports(): Flow<List<CloudMapReport>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("map_reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudMapReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null) handleFirestoreError(fsErr, ForumOperationType.LIST, "map_reports")
                    emit(emptyList())
                },
        )
    }

    suspend fun addMapReport(
        authorName: String,
        category: String,
        notes: String,
        latitude: Double,
        longitude: Double,
        photoThumbnailBase64: String? = null,
    ): Result<Unit> = runCatchingMutation("map_reports") {
        val uid = requireUserId()
        val payload = linkedMapOf<String, Any?>(
            "authorUid" to uid,
            "authorName" to authorName.ifBlank { "Neighbor" }.take(80),
            "category" to category.ifBlank { "Other" }.take(60),
            "notes" to notes.trim().take(600),
            "latitude" to latitude,
            "longitude" to longitude,
            "photoThumbnail" to photoThumbnailBase64?.takeIf { it.length <= 24_000 },
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        db.collection("map_reports").document().set(payload).await()
    }

    suspend fun deleteMapReport(reportId: String): Result<Unit> = runCatchingMutation("map_reports/$reportId") {
        requireUserId()
        db.collection("map_reports").document(reportId).delete().await()
    }

    private suspend fun runCatchingMutation(path: String, block: suspend () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, ForumOperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun Throwable.findFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
