package com.trillai.trillestradio.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ForumPost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "Anonymous",
    val body: String = "",
    val mediaThumbnail: String? = null,
    val status: String = "pending",
    val ratingCount: Long = 0L,
    val ratingSum: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val averageRating: Double
        get() = if (ratingCount > 0L) ratingSum.toDouble() / ratingCount.toDouble() else 0.0
}

@Keep
@IgnoreExtraProperties
data class ForumComment(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "Anonymous",
    val body: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ForumRating(
    @DocumentId val id: String = "",
    val userId: String = "",
    val score: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ForumConfig(
    @DocumentId val id: String = "",
    val activeAlertLevel: Long = 0L,
    val activeAlertMessage: String = "",
    val passcodeSalt: String? = null,
    val passcodeHash: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface ForumUiState<out T> {
    data object Loading : ForumUiState<Nothing>
    data class Success<T>(val data: T) : ForumUiState<T>
    data class Error(val message: String) : ForumUiState<Nothing>
}
