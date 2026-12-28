package com.trillai.trillestradio.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val key: String, val displayLabel: String) {
    USER("user", "User"),
    MODERATOR("moderator", "Moderator"),
    ADMIN("admin", "Admin");

    companion object {
        fun fromKey(key: String?): UserRole =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: USER
    }
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "User",
    val role: String = "user",
    val isBanned: Boolean = false,
    val banReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val userRole: UserRole get() = UserRole.fromKey(role)
}

@Keep
@IgnoreExtraProperties
data class ModWriteUp(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val category: String = "",
    val reason: String = "",
    val postId: String? = null,
    val status: String = "pending", // pending | approved_ban | dismissed
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudRadioSource(
    @DocumentId val id: String = "",
    val name: String = "",
    val streamUrl: String = "",
    val category: String = "Police",
    val location: String = "Cleveland, TN",
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudMapReport(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "Neighbor",
    val category: String = "Other",
    val notes: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val photoThumbnail: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class MapReportCategory(val label: String, val colorHex: String, val iconType: MarkerIconType) {
    POLICE_PRESENCE("Police Presence", "#38BDF8", MarkerIconType.SHIELD),
    TRAFFIC_STOP("Traffic Stop", "#F59E0B", MarkerIconType.CAR),
    CRASH("Crash / Wreck", "#EF4444", MarkerIconType.CAR),
    FIRE_SMOKE("Fire / Smoke", "#F97316", MarkerIconType.FIRE),
    MEDICAL("Medical", "#10B981", MarkerIconType.MEDICAL),
    ROAD_HAZARD("Road Hazard", "#EAB308", MarkerIconType.WARNING),
    SUSPICIOUS("Suspicious Activity", "#A855F7", MarkerIconType.CAMERA),
    UTILITY("Utility / Outage", "#64748B", MarkerIconType.WARNING),
    OTHER("Other", "#00E5FF", MarkerIconType.PIN),
}
