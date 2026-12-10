package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DailyAstronomicalEntity::class,
        SearchIndexEntity::class,
        SearchIndexFtsEntity::class,
        SearchIndexMetaEntity::class,
        SearchHistoryEntity::class,
        PendingSearchEntity::class,
        OfflineDiscoveredTopicEntity::class,
        JournalDiaryEntity::class,
        PersonalDuaEntity::class,
        DailyPrayerTrackEntity::class,
        QuranReadingLogEntity::class,
        DailyMoodEntity::class,
        GoodDeedEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class ShiaAppDatabase : RoomDatabase() {
    abstract fun astronomicalForecastDao(): AstronomicalForecastDao
    abstract fun searchDao(): SearchDao
    abstract fun smartDiscoveryDao(): SmartDiscoveryDao
    abstract fun spiritualJournalDao(): SpiritualJournalDao

    companion object {
        @Volatile
        private var INSTANCE: ShiaAppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_search_queue` (
                        `normalizedQuery` TEXT NOT NULL,
                        `originalQuery` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `preferredLanguage` TEXT NOT NULL,
                        `contentType` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastAttemptMillis` INTEGER NOT NULL,
                        `resultCount` INTEGER NOT NULL,
                        `sourceSummary` TEXT NOT NULL,
                        `userConfirmed` INTEGER NOT NULL,
                        `userDismissed` INTEGER NOT NULL,
                        `errorMessage` TEXT NOT NULL,
                        PRIMARY KEY(`normalizedQuery`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pending_search_queue_status` ON `pending_search_queue` (`status`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `offline_discovered_topics` (
                        `normalizedQuery` TEXT NOT NULL,
                        `originalQuery` TEXT NOT NULL,
                        `displayTitleEn` TEXT NOT NULL,
                        `displayTitleUr` TEXT NOT NULL,
                        `displayTitleAr` TEXT NOT NULL,
                        `sectionCategory` TEXT NOT NULL,
                        `isDirectQuranMention` INTEGER NOT NULL,
                        `mentionNoteEn` TEXT NOT NULL,
                        `mentionNoteUr` TEXT NOT NULL,
                        `contextSummaryEn` TEXT NOT NULL,
                        `contextSummaryUr` TEXT NOT NULL,
                        `tafseerNotes` TEXT NOT NULL,
                        `verifiedReferencesJson` TEXT NOT NULL,
                        `relatedTopicsCsv` TEXT NOT NULL,
                        `sourcesUsed` TEXT NOT NULL,
                        `downloadedAtMillis` INTEGER NOT NULL,
                        `userConfirmed` INTEGER NOT NULL,
                        `needsReview` INTEGER NOT NULL,
                        PRIMARY KEY(`normalizedQuery`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_content_queue` (
                        `contentId` TEXT NOT NULL,
                        `parentId` TEXT NOT NULL,
                        `itemIndex` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `sequenceOrder` INTEGER NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `titleUr` TEXT NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `ayahNumber` INTEGER NOT NULL,
                        `originalArabic` TEXT NOT NULL,
                        `existingEnglish` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`contentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_content_queue_status_sequenceOrder` ON `ai_content_queue` (`status`, `sequenceOrder`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_content_queue_category` ON `ai_content_queue` (`category`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_completed_content` (
                        `contentId` TEXT NOT NULL,
                        `parentId` TEXT NOT NULL,
                        `itemIndex` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `titleUr` TEXT NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `ayahNumber` INTEGER NOT NULL,
                        `originalArabic` TEXT NOT NULL,
                        `urduTranslation` TEXT NOT NULL,
                        `englishTranslation` TEXT NOT NULL,
                        `urduTafseer` TEXT NOT NULL,
                        `aiProvider` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `sourceReferences` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `processedAtMillis` INTEGER NOT NULL,
                        `reviewNotes` TEXT NOT NULL,
                        PRIMARY KEY(`contentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_completed_content_category` ON `ai_completed_content` (`category`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_completed_content_parentId` ON `ai_completed_content` (`parentId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_completed_content_verificationStatus` ON `ai_completed_content` (`verificationStatus`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_usage_metrics` (
                        `periodKey` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `requestCount` INTEGER NOT NULL,
                        `estimatedChars` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`periodKey`, `providerId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema version 5 aligned table metadata
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_diary_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `moodKey` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_diary_entries_dateIso` ON `journal_diary_entries` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_diary_entries_createdAtMillis` ON `journal_diary_entries` (`createdAtMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personal_duas` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        `personalText` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_personal_duas_updatedAtMillis` ON `personal_duas` (`updatedAtMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_prayer_tracker` (
                        `dateIso` TEXT NOT NULL,
                        `fajrCompleted` INTEGER NOT NULL,
                        `dhuhrCompleted` INTEGER NOT NULL,
                        `asrCompleted` INTEGER NOT NULL,
                        `maghribCompleted` INTEGER NOT NULL,
                        `ishaCompleted` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_reading_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `surahName` TEXT NOT NULL,
                        `startAyah` INTEGER NOT NULL,
                        `endAyah` INTEGER NOT NULL,
                        `versesReadCount` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quran_reading_logs_dateIso` ON `quran_reading_logs` (`dateIso`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_mood_logs` (
                        `dateIso` TEXT NOT NULL,
                        `moodKey` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_good_deeds` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_good_deeds_dateIso` ON `daily_good_deeds` (`dateIso`)")
            }
        }

        fun getInstance(context: Context): ShiaAppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShiaAppDatabase::class.java,
                    "shia_astronomical_cache.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
