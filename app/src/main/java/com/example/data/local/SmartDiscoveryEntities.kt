package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

object PendingSearchStatus {
    const val WAITING_FOR_INTERNET = "WAITING_FOR_INTERNET"
    const val SEARCHING_ONLINE = "SEARCHING_ONLINE"
    const val DOWNLOADING = "DOWNLOADING"
    const val SAVED_OFFLINE = "SAVED_OFFLINE"
    const val CONFIRMED = "CONFIRMED"
    const val NEEDS_REFINEMENT = "NEEDS_REFINEMENT"
    const val FAILED = "FAILED"
}

/**
 * Room table storing searches that were missing or incomplete offline so WorkManager
 * can automatically discover, verify, and download them when internet becomes available.
 */
@Entity(
    tableName = "pending_search_queue",
    indices = [Index(value = ["status"])]
)
data class PendingSearchEntity(
    @PrimaryKey val normalizedQuery: String,
    val originalQuery: String,
    val createdAtMillis: Long,
    val preferredLanguage: String,
    val contentType: String = "QURAN_TOPIC",
    val status: String = PendingSearchStatus.WAITING_FOR_INTERNET,
    val retryCount: Int = 0,
    val lastAttemptMillis: Long = 0L,
    val resultCount: Int = 0,
    val sourceSummary: String = "",
    val userConfirmed: Boolean = false,
    val userDismissed: Boolean = false,
    val errorMessage: String = ""
)

/**
 * Room table persisting verified online-discovered Quranic topics, Surah:Ayah references,
 * historical context, and Tafseer summaries so they remain 100% available offline forever
 * across app restarts and reboots without re-downloading.
 */
@Entity(tableName = "offline_discovered_topics")
data class OfflineDiscoveredTopicEntity(
    @PrimaryKey val normalizedQuery: String,
    val originalQuery: String,
    val displayTitleEn: String,
    val displayTitleUr: String,
    val displayTitleAr: String,
    val sectionCategory: String, // HISTORICAL_EVENT, PROPHET_PERSONALITY, RELATED_TOPIC, TAFSEER_EXPLANATION
    val isDirectQuranMention: Boolean,
    val mentionNoteEn: String,
    val mentionNoteUr: String,
    val contextSummaryEn: String,
    val contextSummaryUr: String,
    val tafseerNotes: String,
    val verifiedReferencesJson: String,
    val relatedTopicsCsv: String,
    val sourcesUsed: String,
    val downloadedAtMillis: Long,
    val userConfirmed: Boolean = false,
    val needsReview: Boolean = true
)

@Dao
interface SmartDiscoveryDao {

    @Query("SELECT * FROM pending_search_queue ORDER BY createdAtMillis DESC")
    fun observePendingQueue(): Flow<List<PendingSearchEntity>>

    @Query("SELECT * FROM pending_search_queue WHERE status IN ('WAITING_FOR_INTERNET', 'FAILED', 'SEARCHING_ONLINE', 'DOWNLOADING') ORDER BY createdAtMillis ASC")
    suspend fun getActionablePendingSearches(): List<PendingSearchEntity>

    @Query("SELECT * FROM pending_search_queue WHERE normalizedQuery = :normalizedQuery LIMIT 1")
    suspend fun getPendingSearch(normalizedQuery: String): PendingSearchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingSearch(item: PendingSearchEntity)

    @Query("UPDATE pending_search_queue SET status = :status, lastAttemptMillis = :attemptMillis, retryCount = :retryCount, errorMessage = :errorMessage WHERE normalizedQuery = :normalizedQuery")
    suspend fun updatePendingStatus(
        normalizedQuery: String,
        status: String,
        attemptMillis: Long,
        retryCount: Int,
        errorMessage: String = ""
    )

    @Query("UPDATE pending_search_queue SET status = :status, resultCount = :resultCount, sourceSummary = :sourceSummary, lastAttemptMillis = :attemptMillis, errorMessage = '' WHERE normalizedQuery = :normalizedQuery")
    suspend fun markPendingCompleted(
        normalizedQuery: String,
        status: String,
        resultCount: Int,
        sourceSummary: String,
        attemptMillis: Long
    )

    @Query("UPDATE pending_search_queue SET status = :status, userConfirmed = :confirmed, userDismissed = :dismissed WHERE normalizedQuery = :normalizedQuery")
    suspend fun updatePendingUserFeedback(
        normalizedQuery: String,
        status: String,
        confirmed: Boolean,
        dismissed: Boolean
    )

    @Query("DELETE FROM pending_search_queue WHERE normalizedQuery = :normalizedQuery")
    suspend fun deletePendingSearch(normalizedQuery: String)

    // Verified Offline Discovered Topics
    @Query("SELECT * FROM offline_discovered_topics ORDER BY downloadedAtMillis DESC")
    fun observeDiscoveredTopics(): Flow<List<OfflineDiscoveredTopicEntity>>

    @Query("SELECT * FROM offline_discovered_topics WHERE needsReview = 1 ORDER BY downloadedAtMillis DESC LIMIT 1")
    fun observeNextUnreviewedTopic(): Flow<OfflineDiscoveredTopicEntity?>

    @Query("SELECT * FROM offline_discovered_topics WHERE normalizedQuery = :normalizedQuery LIMIT 1")
    suspend fun getDiscoveredTopic(normalizedQuery: String): OfflineDiscoveredTopicEntity?

    @Query("SELECT * FROM offline_discovered_topics")
    suspend fun getAllDiscoveredTopics(): List<OfflineDiscoveredTopicEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscoveredTopic(topic: OfflineDiscoveredTopicEntity)

    @Query("UPDATE offline_discovered_topics SET userConfirmed = :confirmed, needsReview = 0 WHERE normalizedQuery = :normalizedQuery")
    suspend fun updateTopicReview(normalizedQuery: String, confirmed: Boolean)

    @Query("DELETE FROM offline_discovered_topics WHERE normalizedQuery = :normalizedQuery")
    suspend fun deleteDiscoveredTopic(normalizedQuery: String)
}
