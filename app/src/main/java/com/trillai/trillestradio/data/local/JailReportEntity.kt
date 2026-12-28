package com.trillai.trillestradio.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.trillai.trillestradio.data.model.JailReportRecord
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "jail_report_records")
data class JailReportRecordEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val sourceUrl: String,
    val name: String,
    val bookingNumber: String,
    val bookDateTime: String,
    val age: String,
    val address: String,
    val arrestingAgency: String,
    val arrestingOfficer: String,
    val arrestDateTime: String,
    val sex: String,
    val race: String,
    val height: String,
    val weight: String,
    val eyeColor: String,
    val hairColor: String,
    val complexion: String,
    val bond: String,
    val charges: String,
    val details: String,
    val pageIndex: Int,
    val imagePath: String,
    val pageImagePath: String,
    val hasIndividualPhoto: Boolean,
    val syncedAtMs: Long,
) {
    fun toDomain(): JailReportRecord = JailReportRecord(
        id = id,
        name = name,
        bookingNumber = bookingNumber,
        bookDateTime = bookDateTime,
        age = age,
        address = address,
        arrestingAgency = arrestingAgency,
        arrestingOfficer = arrestingOfficer,
        arrestDateTime = arrestDateTime,
        sex = sex,
        race = race,
        height = height,
        weight = weight,
        eyeColor = eyeColor,
        hairColor = hairColor,
        complexion = complexion,
        bond = bond,
        charges = charges,
        details = details,
        pageIndex = pageIndex,
        imagePath = imagePath,
        pageImagePath = pageImagePath,
        hasIndividualPhoto = hasIndividualPhoto,
        dateKey = dateKey,
    )

    companion object {
        fun fromDomain(record: JailReportRecord, dateKey: String, sourceUrl: String): JailReportRecordEntity =
            JailReportRecordEntity(
                id = record.id,
                dateKey = dateKey,
                sourceUrl = sourceUrl,
                name = record.name,
                bookingNumber = record.bookingNumber,
                bookDateTime = record.bookDateTime,
                age = record.age,
                address = record.address,
                arrestingAgency = record.arrestingAgency,
                arrestingOfficer = record.arrestingOfficer,
                arrestDateTime = record.arrestDateTime,
                sex = record.sex,
                race = record.race,
                height = record.height,
                weight = record.weight,
                eyeColor = record.eyeColor,
                hairColor = record.hairColor,
                complexion = record.complexion,
                bond = record.bond,
                charges = record.charges,
                details = record.details,
                pageIndex = record.pageIndex,
                imagePath = record.imagePath,
                pageImagePath = record.pageImagePath,
                hasIndividualPhoto = record.hasIndividualPhoto,
                syncedAtMs = System.currentTimeMillis(),
            )
    }
}

@Entity(tableName = "jail_report_days")
data class JailReportDayEntity(
    @PrimaryKey val dateKey: String,
    val status: String, // "found" or "missing"
    val recordCount: Int,
    val sourceUrl: String,
    val checkedAtMs: Long,
)

@Dao
interface JailReportDao {
    @Query("SELECT * FROM jail_report_records WHERE dateKey = :dateKey ORDER BY pageIndex ASC, id ASC")
    suspend fun getRecordsForDate(dateKey: String): List<JailReportRecordEntity>

    @Query("SELECT * FROM jail_report_records ORDER BY dateKey DESC, pageIndex ASC LIMIT 400")
    fun observeRecentRecords(): Flow<List<JailReportRecordEntity>>

    @Query(
        "SELECT * FROM jail_report_records " +
            "WHERE name LIKE '%' || :q || '%' OR charges LIKE '%' || :q || '%' OR bookingNumber LIKE '%' || :q || '%' OR arrestingAgency LIKE '%' || :q || '%' " +
            "ORDER BY dateKey DESC LIMIT 120",
    )
    suspend fun searchArchive(q: String): List<JailReportRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<JailReportRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: JailReportDayEntity)

    @Query("SELECT * FROM jail_report_days WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDay(dateKey: String): JailReportDayEntity?

    @Query("SELECT COUNT(*) FROM jail_report_days WHERE status = 'found'")
    fun observeFoundDaysCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM jail_report_records")
    fun observeTotalRecordsCount(): Flow<Int>

    @Query("DELETE FROM jail_report_records WHERE dateKey < :oldestDateKey")
    suspend fun pruneOlderThan(oldestDateKey: String)

    @Query("DELETE FROM jail_report_days WHERE dateKey < :oldestDateKey")
    suspend fun pruneDaysOlderThan(oldestDateKey: String)
}
