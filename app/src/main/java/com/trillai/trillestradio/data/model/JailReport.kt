package com.trillai.trillestradio.data.model

data class JailReportRecord(
    val id: String,
    val name: String,
    val bookingNumber: String = "",
    val bookDateTime: String = "",
    val age: String = "",
    val address: String = "",
    val arrestingAgency: String = "",
    val arrestingOfficer: String = "",
    val arrestDateTime: String = "",
    val sex: String = "",
    val race: String = "",
    val height: String = "",
    val weight: String = "",
    val eyeColor: String = "",
    val hairColor: String = "",
    val complexion: String = "",
    val bond: String = "",
    val charges: String = "",
    /** The complete extracted record block, retained for the detail view. */
    val details: String = "",
    val pageIndex: Int = 0,
    /** Extracted mugshot photo path, or cropped/page fallback when unavailable. */
    val imagePath: String = "",
    val pageImagePath: String = "",
    /** True when imagePath is an individual portrait/crop rather than a full PDF page. */
    val hasIndividualPhoto: Boolean = false,
    /** YYYY-MM-DD key used by the 12-month archive index. */
    val dateKey: String = "",
)

data class JailReport(
    val sourceUrl: String,
    val dateLabel: String,
    val records: List<JailReportRecord>,
    val pageImagePaths: List<String> = emptyList(),
    val year: Int = 0,
    val month: Int = 0,
    val day: Int = 0,
    val isFallbackDate: Boolean = false,
    val daysBackFromToday: Int = 0,
) {
    val filename: String
        get() = sourceUrl.substringAfterLast('/').ifBlank { sourceUrl }
}

data class JailReportResult(
    val report: JailReport? = null,
    val error: String? = null,
)

data class JailReportState(
    val isLoading: Boolean = false,
    val report: JailReport? = null,
    val error: String? = null,
    val selectedYear: Int? = null,
    val selectedMonth: Int? = null,
    val selectedDay: Int? = null,
    val isToday: Boolean = true,
    val isArchiveSyncing: Boolean = false,
    val archiveSyncedDatesCount: Int = 0,
    val archiveRecordCount: Int = 0,
    val archiveStatusText: String = "",
)
