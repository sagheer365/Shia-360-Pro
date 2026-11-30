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
        AiContentQueueEntity::class,
        AiCompletedContentEntity::class,
        AiUsageMetricEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ShiaAppDatabase : RoomDatabase() {
    abstract fun astronomicalForecastDao(): AstronomicalForecastDao
    abstract fun searchDao(): SearchDao
    abstract fun smartDiscoveryDao(): SmartDiscoveryDao
    abstract fun aiContentDao(): AiContentDao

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

        fun getInstance(context: Context): ShiaAppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShiaAppDatabase::class.java,
                    "shia_astronomical_cache.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
