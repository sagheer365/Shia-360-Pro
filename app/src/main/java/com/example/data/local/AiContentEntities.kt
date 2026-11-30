package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

object AiContentCategory {
    const val DUA = "DUA"
    const val ZIARAT = "ZIARAT"
    const val QURAN_TRANSLATION = "QURAN_TRANSLATION"
    const val QURAN_TAFSEER = "QURAN_TAFSEER"
    const val QURAN_EXPLANATION = "QURAN_EXPLANATION"
    const val ISLAMIC_EVENT = "ISLAMIC_EVENT"
    const val MASUM_BIO = "MASUM_BIO"
}

object AiQueueStatus {
    const val PENDING = "PENDING"
    const val TRANSLATING = "TRANSLATING"
    const val VALIDATING = "VALIDATING"
    const val SAVING_OFFLINE = "SAVING_OFFLINE"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
    const val PAUSED = "PAUSED"
}

object AiVerificationStatus {
    const val AI_GENERATED = "AI_GENERATED"
    const val AUTOMATICALLY_VALIDATED = "AUTOMATICALLY_VALIDATED"
    const val HUMAN_REVIEWED = "HUMAN_REVIEWED"
    const val SCHOLAR_APPROVED = "SCHOLAR_APPROVED"
}

/**
 * Centralized persistent Room queue tracking every detected missing or incomplete
 * Urdu translation, Tafseer, or Islamic explanation across the entire app in exact priority order.
 */
@Entity(
    tableName = "ai_content_queue",
    indices = [
        Index(value = ["status", "sequenceOrder"]),
        Index(value = ["category"])
    ]
)
data class AiContentQueueEntity(
    @PrimaryKey val contentId: String,
    val parentId: String,
    val itemIndex: Int,
    val category: String,
    val sequenceOrder: Int,
    val titleEn: String,
    val titleUr: String,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0,
    val originalArabic: String,
    val existingEnglish: String = "",
    val status: String = AiQueueStatus.PENDING,
    val retryCount: Int = 0,
    val lastError: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Permanent offline Room storage for every AI-completed Urdu translation, Tafseer,
 * and historical explanation. Never overwrites original JSON assets or authentic Arabic text.
 */
@Entity(
    tableName = "ai_completed_content",
    indices = [
        Index(value = ["category"]),
        Index(value = ["parentId"]),
        Index(value = ["verificationStatus"])
    ]
)
data class AiCompletedContentEntity(
    @PrimaryKey val contentId: String,
    val parentId: String,
    val itemIndex: Int,
    val category: String,
    val titleEn: String,
    val titleUr: String,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0,
    val originalArabic: String,
    val urduTranslation: String = "",
    val englishTranslation: String = "",
    val urduTafseer: String = "",
    val aiProvider: String,
    val modelName: String,
    val sourceReferences: String,
    val verificationStatus: String = AiVerificationStatus.AI_GENERATED,
    val processedAtMillis: Long = System.currentTimeMillis(),
    val reviewNotes: String = ""
)

/**
 * Provider-specific daily & monthly usage counter for budget and cost control.
 */
@Entity(
    tableName = "ai_usage_metrics",
    primaryKeys = ["periodKey", "providerId"]
)
data class AiUsageMetricEntity(
    val periodKey: String, // e.g. "DAY:2026-11-29" or "MONTH:2026-11"
    val providerId: String,
    val requestCount: Int = 0,
    val estimatedChars: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface AiContentDao {

    @Query("SELECT * FROM ai_content_queue ORDER BY sequenceOrder ASC")
    fun observeAllQueueItems(): Flow<List<AiContentQueueEntity>>

    @Query("SELECT * FROM ai_content_queue ORDER BY sequenceOrder ASC")
    suspend fun getAllQueueItems(): List<AiContentQueueEntity>

    @Query("SELECT * FROM ai_content_queue WHERE status IN ('PENDING', 'TRANSLATING', 'VALIDATING', 'SAVING_OFFLINE') ORDER BY sequenceOrder ASC LIMIT 1")
    suspend fun getNextPendingItem(): AiContentQueueEntity?

    @Query("SELECT * FROM ai_content_queue WHERE status = 'PENDING' AND category IN (:categories) ORDER BY sequenceOrder ASC LIMIT 1")
    suspend fun getNextPendingItemInCategories(categories: List<String>): AiContentQueueEntity?

    @Query("SELECT * FROM ai_content_queue WHERE status IN ('TRANSLATING', 'VALIDATING', 'SAVING_OFFLINE') ORDER BY updatedAtMillis DESC LIMIT 1")
    fun observeCurrentlyProcessingItem(): Flow<AiContentQueueEntity?>

    @Query("SELECT * FROM ai_content_queue WHERE status = 'FAILED' ORDER BY updatedAtMillis DESC")
    fun observeFailedItems(): Flow<List<AiContentQueueEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQueueItemsIgnoreExisting(items: List<AiContentQueueEntity>)

    @Query("UPDATE ai_content_queue SET status = :status, lastError = :error, retryCount = :retryCount, updatedAtMillis = :nowMillis WHERE contentId = :contentId")
    suspend fun updateQueueItemStatus(
        contentId: String,
        status: String,
        error: String = "",
        retryCount: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    )

    @Query("UPDATE ai_content_queue SET status = 'PENDING', lastError = '', updatedAtMillis = :nowMillis WHERE status = 'FAILED'")
    suspend fun resetFailedItemsToPending(nowMillis: Long = System.currentTimeMillis()): Int

    @Query("UPDATE ai_content_queue SET status = 'PENDING', updatedAtMillis = :nowMillis WHERE status IN ('TRANSLATING', 'VALIDATING', 'SAVING_OFFLINE', 'PAUSED')")
    suspend fun recoverInFlightItems(nowMillis: Long = System.currentTimeMillis())

    @Query("SELECT contentId FROM ai_completed_content")
    suspend fun getAllCompletedIds(): List<String>

    @Query("SELECT * FROM ai_completed_content ORDER BY processedAtMillis DESC")
    fun observeAllCompleted(): Flow<List<AiCompletedContentEntity>>

    @Query("SELECT * FROM ai_completed_content")
    suspend fun getAllCompleted(): List<AiCompletedContentEntity>

    @Query("SELECT * FROM ai_completed_content WHERE parentId = :parentId ORDER BY itemIndex ASC")
    suspend fun getCompletedForParent(parentId: String): List<AiCompletedContentEntity>

    @Query("SELECT * FROM ai_completed_content WHERE category = 'QURAN_TAFSEER' AND surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getCompletedTafseerForAyah(surahNumber: Int, ayahNumber: Int): AiCompletedContentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletedContent(item: AiCompletedContentEntity)

    @Query("UPDATE ai_completed_content SET verificationStatus = :status, reviewNotes = :notes WHERE contentId = :contentId")
    suspend fun updateVerificationStatus(contentId: String, status: String, notes: String = "")

    // Usage & Budget tracking
    @Query("SELECT * FROM ai_usage_metrics WHERE periodKey = :periodKey")
    suspend fun getUsageForPeriod(periodKey: String): List<AiUsageMetricEntity>

    @Query("SELECT * FROM ai_usage_metrics WHERE periodKey = :periodKey AND providerId = :providerId LIMIT 1")
    suspend fun getUsage(periodKey: String, providerId: String): AiUsageMetricEntity?

    @Query("SELECT * FROM ai_usage_metrics ORDER BY updatedAtMillis DESC")
    fun observeAllUsageMetrics(): Flow<List<AiUsageMetricEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsageMetric(metric: AiUsageMetricEntity)
}
