package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "journal_diary_entries",
    indices = [Index(value = ["dateIso"]), Index(value = ["createdAtMillis"])]
)
data class JournalDiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val moodKey: String = "",
    val dateIso: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "personal_duas",
    indices = [Index(value = ["updatedAtMillis"])]
)
data class PersonalDuaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val arabicText: String = "",
    val personalText: String,
    val category: String = "Personal",
    val isFavorite: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "daily_prayer_tracker")
data class DailyPrayerTrackEntity(
    @PrimaryKey val dateIso: String,
    val fajrCompleted: Boolean = false,
    val dhuhrCompleted: Boolean = false,
    val asrCompleted: Boolean = false,
    val maghribCompleted: Boolean = false,
    val ishaCompleted: Boolean = false,
    val updatedAtMillis: Long = 0L
) {
    val completedCount: Int
        get() = listOf(
            fajrCompleted,
            dhuhrCompleted,
            asrCompleted,
            maghribCompleted,
            ishaCompleted
        ).count { it }
}

@Entity(
    tableName = "quran_reading_logs",
    indices = [Index(value = ["dateIso"])]
)
data class QuranReadingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val surahNumber: Int,
    val surahName: String,
    val startAyah: Int,
    val endAyah: Int,
    val versesReadCount: Int,
    val notes: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "daily_mood_logs")
data class DailyMoodEntity(
    @PrimaryKey val dateIso: String,
    val moodKey: String,
    val note: String = "",
    val updatedAtMillis: Long
)

@Entity(
    tableName = "daily_good_deeds",
    indices = [Index(value = ["dateIso"])]
)
data class GoodDeedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val title: String,
    val details: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface SpiritualJournalDao {

    // A. Personal Diary
    @Query("SELECT * FROM journal_diary_entries ORDER BY createdAtMillis DESC")
    fun observeAllDiaryEntries(): Flow<List<JournalDiaryEntity>>

    @Query("SELECT * FROM journal_diary_entries ORDER BY createdAtMillis DESC")
    suspend fun getAllDiaryEntries(): List<JournalDiaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceDiaryEntry(entry: JournalDiaryEntity): Long

    @Query("DELETE FROM journal_diary_entries WHERE id = :id")
    suspend fun deleteDiaryEntryById(id: Long)

    // B. My Duas
    @Query("SELECT * FROM personal_duas ORDER BY isFavorite DESC, updatedAtMillis DESC")
    fun observeAllPersonalDuas(): Flow<List<PersonalDuaEntity>>

    @Query("SELECT * FROM personal_duas ORDER BY isFavorite DESC, updatedAtMillis DESC")
    suspend fun getAllPersonalDuas(): List<PersonalDuaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplacePersonalDua(dua: PersonalDuaEntity): Long

    @Query("DELETE FROM personal_duas WHERE id = :id")
    suspend fun deletePersonalDuaById(id: Long)

    // C. Prayer Tracker
    @Query("SELECT * FROM daily_prayer_tracker ORDER BY dateIso DESC")
    fun observeAllPrayerTracks(): Flow<List<DailyPrayerTrackEntity>>

    @Query("SELECT * FROM daily_prayer_tracker ORDER BY dateIso DESC")
    suspend fun getAllPrayerTracks(): List<DailyPrayerTrackEntity>

    @Query("SELECT * FROM daily_prayer_tracker WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getPrayerTrackForDate(dateIso: String): DailyPrayerTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerTrack(track: DailyPrayerTrackEntity)

    // D. Quran Tracker
    @Query("SELECT * FROM quran_reading_logs ORDER BY dateIso DESC, createdAtMillis DESC")
    fun observeAllQuranLogs(): Flow<List<QuranReadingLogEntity>>

    @Query("SELECT * FROM quran_reading_logs ORDER BY dateIso DESC, createdAtMillis DESC")
    suspend fun getAllQuranLogs(): List<QuranReadingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceQuranLog(log: QuranReadingLogEntity): Long

    @Query("DELETE FROM quran_reading_logs WHERE id = :id")
    suspend fun deleteQuranLogById(id: Long)

    // E. Mood Tracker
    @Query("SELECT * FROM daily_mood_logs ORDER BY dateIso DESC")
    fun observeAllMoodLogs(): Flow<List<DailyMoodEntity>>

    @Query("SELECT * FROM daily_mood_logs ORDER BY dateIso DESC")
    suspend fun getAllMoodLogs(): List<DailyMoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMoodLog(mood: DailyMoodEntity)

    @Query("DELETE FROM daily_mood_logs WHERE dateIso = :dateIso")
    suspend fun deleteMoodLogForDate(dateIso: String)

    // F. Daily Good Deeds
    @Query("SELECT * FROM daily_good_deeds ORDER BY dateIso DESC, createdAtMillis DESC")
    fun observeAllGoodDeeds(): Flow<List<GoodDeedEntity>>

    @Query("SELECT * FROM daily_good_deeds ORDER BY dateIso DESC, createdAtMillis DESC")
    suspend fun getAllGoodDeeds(): List<GoodDeedEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceGoodDeed(deed: GoodDeedEntity): Long

    @Query("DELETE FROM daily_good_deeds WHERE id = :id")
    suspend fun deleteGoodDeedById(id: Long)
}
