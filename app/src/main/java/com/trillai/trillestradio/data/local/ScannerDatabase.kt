package com.trillai.trillestradio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        FeedEntity::class,
        TranscriptEntity::class,
        CustomMapMarkerEntity::class,
        GeocodeCacheEntity::class,
        TriggerRuleEntity::class,
        TriggerAlertEntity::class,
        RadioRecordingEntity::class,
        JailReportRecordEntity::class,
        JailReportDayEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class ScannerDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun markerDao(): CustomMarkerDao
    abstract fun geocodeCacheDao(): GeocodeCacheDao
    abstract fun triggerDao(): TriggerDao
    abstract fun recordingDao(): RecordingDao
    abstract fun jailReportDao(): JailReportDao

    companion object {
        private const val DATABASE_NAME = "trillest_radio.db"
        private const val LEGACY_DATABASE_NAME = "police_scanner.db"

        private val migration4To5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE transcripts ADD COLUMN originalText TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioRecordingId TEXT")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioFilePath TEXT")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioStartMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioEndMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterId TEXT")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterTitle TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterStartMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterEndMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterNotes TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterTranscriptCount INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val migration5To6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE transcripts ADD COLUMN locationMatchQuality TEXT NOT NULL DEFAULT 'NONE'")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN possibleMatchedAddress TEXT NOT NULL DEFAULT ''")
            }
        }

        private val migration6To7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS jail_report_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateKey TEXT NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        name TEXT NOT NULL,
                        bookingNumber TEXT NOT NULL,
                        bookDateTime TEXT NOT NULL,
                        age TEXT NOT NULL,
                        address TEXT NOT NULL,
                        arrestingAgency TEXT NOT NULL,
                        arrestingOfficer TEXT NOT NULL,
                        arrestDateTime TEXT NOT NULL,
                        sex TEXT NOT NULL,
                        race TEXT NOT NULL,
                        height TEXT NOT NULL,
                        weight TEXT NOT NULL,
                        eyeColor TEXT NOT NULL,
                        hairColor TEXT NOT NULL,
                        complexion TEXT NOT NULL,
                        bond TEXT NOT NULL,
                        charges TEXT NOT NULL,
                        details TEXT NOT NULL,
                        pageIndex INTEGER NOT NULL,
                        imagePath TEXT NOT NULL,
                        pageImagePath TEXT NOT NULL,
                        hasIndividualPhoto INTEGER NOT NULL,
                        syncedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS jail_report_days (
                        dateKey TEXT NOT NULL PRIMARY KEY,
                        status TEXT NOT NULL,
                        recordCount INTEGER NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        checkedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun build(context: Context): ScannerDatabase {
            val appContext = context.applicationContext
            // Carry forward the previous app's database once, then use the Trill Safe Hood name.
            val legacy = File(appContext.getDatabasePath(LEGACY_DATABASE_NAME).absolutePath)
            val current = File(appContext.getDatabasePath(DATABASE_NAME).absolutePath)
            if (!current.exists() && legacy.exists()) {
                runCatching { legacy.copyTo(current, overwrite = true) }
            }
            return Room.databaseBuilder(appContext, ScannerDatabase::class.java, DATABASE_NAME)
                .addMigrations(migration4To5, migration5To6, migration6To7)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
