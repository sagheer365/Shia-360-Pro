package com.example.data.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SpiritualJournalDao_Impl(
    __db: RoomDatabase,
) : SpiritualJournalDao {
    private val __db: RoomDatabase = __db

    private val __insertAdapterOfJournalDiaryEntity: EntityInsertAdapter<JournalDiaryEntity> =
        object : EntityInsertAdapter<JournalDiaryEntity>() {
            override fun createQuery(): String =
                "INSERT OR REPLACE INTO `journal_diary_entries` (`id`,`title`,`content`,`moodKey`,`dateIso`,`createdAtMillis`,`updatedAtMillis`) VALUES (nullif(?, 0),?,?,?,?,?,?)"

            override fun bind(statement: SQLiteStatement, entity: JournalDiaryEntity) {
                statement.bindLong(1, entity.id)
                statement.bindText(2, entity.title)
                statement.bindText(3, entity.content)
                statement.bindText(4, entity.moodKey)
                statement.bindText(5, entity.dateIso)
                statement.bindLong(6, entity.createdAtMillis)
                statement.bindLong(7, entity.updatedAtMillis)
            }
        }

    private val __insertAdapterOfPersonalDuaEntity: EntityInsertAdapter<PersonalDuaEntity> =
        object : EntityInsertAdapter<PersonalDuaEntity>() {
            override fun createQuery(): String =
                "INSERT OR REPLACE INTO `personal_duas` (`id`,`title`,`arabicText`,`personalText`,`category`,`isFavorite`,`createdAtMillis`,`updatedAtMillis`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)"

            override fun bind(statement: SQLiteStatement, entity: PersonalDuaEntity) {
                statement.bindLong(1, entity.id)
                statement.bindText(2, entity.title)
                statement.bindText(3, entity.arabicText)
                statement.bindText(4, entity.personalText)
                statement.bindText(5, entity.category)
                statement.bindLong(6, if (entity.isFavorite) 1L else 0L)
                statement.bindLong(7, entity.createdAtMillis)
                statement.bindLong(8, entity.updatedAtMillis)
            }
        }

    private val __insertAdapterOfDailyPrayerTrackEntity: EntityInsertAdapter<DailyPrayerTrackEntity> =
        object : EntityInsertAdapter<DailyPrayerTrackEntity>() {
            override fun createQuery(): String =
                "INSERT OR REPLACE INTO `daily_prayer_tracker` (`dateIso`,`fajrCompleted`,`dhuhrCompleted`,`asrCompleted`,`maghribCompleted`,`ishaCompleted`,`updatedAtMillis`) VALUES (?,?,?,?,?,?,?)"

            override fun bind(statement: SQLiteStatement, entity: DailyPrayerTrackEntity) {
                statement.bindText(1, entity.dateIso)
                statement.bindLong(2, if (entity.fajrCompleted) 1L else 0L)
                statement.bindLong(3, if (entity.dhuhrCompleted) 1L else 0L)
                statement.bindLong(4, if (entity.asrCompleted) 1L else 0L)
                statement.bindLong(5, if (entity.maghribCompleted) 1L else 0L)
                statement.bindLong(6, if (entity.ishaCompleted) 1L else 0L)
                statement.bindLong(7, entity.updatedAtMillis)
            }
        }

    private val __insertAdapterOfQuranReadingLogEntity: EntityInsertAdapter<QuranReadingLogEntity> =
        object : EntityInsertAdapter<QuranReadingLogEntity>() {
            override fun createQuery(): String =
                "INSERT OR REPLACE INTO `quran_reading_logs` (`id`,`dateIso`,`surahNumber`,`surahName`,`startAyah`,`endAyah`,`versesReadCount`,`notes`,`createdAtMillis`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)"

            override fun bind(statement: SQLiteStatement, entity: QuranReadingLogEntity) {
                statement.bindLong(1, entity.id)
                statement.bindText(2, entity.dateIso)
                statement.bindLong(3, entity.surahNumber.toLong())
                statement.bindText(4, entity.surahName)
                statement.bindLong(5, entity.startAyah.toLong())
                statement.bindLong(6, entity.endAyah.toLong())
                statement.bindLong(7, entity.versesReadCount.toLong())
                statement.bindText(8, entity.notes)
                statement.bindLong(9, entity.createdAtMillis)
            }
        }

    private val __insertAdapterOfDailyMoodEntity: EntityInsertAdapter<DailyMoodEntity> =
        object : EntityInsertAdapter<DailyMoodEntity>() {
            override fun createQuery(): String =
                "INSERT OR REPLACE INTO `daily_mood_logs` (`dateIso`,`moodKey`,`note`,`updatedAtMillis`) VALUES (?,?,?,?)"

            override fun bind(statement: SQLiteStatement, entity: DailyMoodEntity) {
                statement.bindText(1, entity.dateIso)
                statement.bindText(2, entity.moodKey)
                statement.bindText(3, entity.note)
                statement.bindLong(4, entity.updatedAtMillis)
            }
        }

    private val __insertAdapterOfGoodDeedEntity: EntityInsertAdapter<GoodDeedEntity> =
        object : EntityInsertAdapter<GoodDeedEntity>() {
            override fun createQuery(): String =
                "INSERT OR REPLACE INTO `daily_good_deeds` (`id`,`dateIso`,`title`,`details`,`createdAtMillis`,`updatedAtMillis`) VALUES (nullif(?, 0),?,?,?,?,?)"

            override fun bind(statement: SQLiteStatement, entity: GoodDeedEntity) {
                statement.bindLong(1, entity.id)
                statement.bindText(2, entity.dateIso)
                statement.bindText(3, entity.title)
                statement.bindText(4, entity.details)
                statement.bindLong(5, entity.createdAtMillis)
                statement.bindLong(6, entity.updatedAtMillis)
            }
        }

    // A. Personal Diary
    override fun observeAllDiaryEntries(): Flow<List<JournalDiaryEntity>> {
        val sql = "SELECT * FROM journal_diary_entries ORDER BY createdAtMillis DESC"
        return createFlow(__db, false, arrayOf("journal_diary_entries")) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readDiaryList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getAllDiaryEntries(): List<JournalDiaryEntity> {
        val sql = "SELECT * FROM journal_diary_entries ORDER BY createdAtMillis DESC"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readDiaryList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun insertOrReplaceDiaryEntry(entry: JournalDiaryEntity): Long =
        performSuspending(__db, false, true) { connection ->
            __insertAdapterOfJournalDiaryEntity.insertAndReturnId(connection, entry)
        }

    override suspend fun deleteDiaryEntryById(id: Long) {
        val sql = "DELETE FROM journal_diary_entries WHERE id = ?"
        performSuspending(__db, false, true) { connection ->
            val stmt = connection.prepare(sql)
            try {
                stmt.bindLong(1, id)
                stmt.step()
            } finally {
                stmt.close()
            }
        }
    }

    // B. My Duas
    override fun observeAllPersonalDuas(): Flow<List<PersonalDuaEntity>> {
        val sql = "SELECT * FROM personal_duas ORDER BY isFavorite DESC, updatedAtMillis DESC"
        return createFlow(__db, false, arrayOf("personal_duas")) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readPersonalDuaList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getAllPersonalDuas(): List<PersonalDuaEntity> {
        val sql = "SELECT * FROM personal_duas ORDER BY isFavorite DESC, updatedAtMillis DESC"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readPersonalDuaList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun insertOrReplacePersonalDua(dua: PersonalDuaEntity): Long =
        performSuspending(__db, false, true) { connection ->
            __insertAdapterOfPersonalDuaEntity.insertAndReturnId(connection, dua)
        }

    override suspend fun deletePersonalDuaById(id: Long) {
        val sql = "DELETE FROM personal_duas WHERE id = ?"
        performSuspending(__db, false, true) { connection ->
            val stmt = connection.prepare(sql)
            try {
                stmt.bindLong(1, id)
                stmt.step()
            } finally {
                stmt.close()
            }
        }
    }

    // C. Prayer Tracker
    override fun observeAllPrayerTracks(): Flow<List<DailyPrayerTrackEntity>> {
        val sql = "SELECT * FROM daily_prayer_tracker ORDER BY dateIso DESC"
        return createFlow(__db, false, arrayOf("daily_prayer_tracker")) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readPrayerTrackList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getAllPrayerTracks(): List<DailyPrayerTrackEntity> {
        val sql = "SELECT * FROM daily_prayer_tracker ORDER BY dateIso DESC"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readPrayerTrackList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getPrayerTrackForDate(dateIso: String): DailyPrayerTrackEntity? {
        val sql = "SELECT * FROM daily_prayer_tracker WHERE dateIso = ? LIMIT 1"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                stmt.bindText(1, dateIso)
                readPrayerTrackList(stmt).firstOrNull()
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun upsertPrayerTrack(track: DailyPrayerTrackEntity) {
        performSuspending(__db, false, true) { connection ->
            __insertAdapterOfDailyPrayerTrackEntity.insert(connection, track)
        }
    }

    // D. Quran Tracker
    override fun observeAllQuranLogs(): Flow<List<QuranReadingLogEntity>> {
        val sql = "SELECT * FROM quran_reading_logs ORDER BY dateIso DESC, createdAtMillis DESC"
        return createFlow(__db, false, arrayOf("quran_reading_logs")) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readQuranLogList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getAllQuranLogs(): List<QuranReadingLogEntity> {
        val sql = "SELECT * FROM quran_reading_logs ORDER BY dateIso DESC, createdAtMillis DESC"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readQuranLogList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun insertOrReplaceQuranLog(log: QuranReadingLogEntity): Long =
        performSuspending(__db, false, true) { connection ->
            __insertAdapterOfQuranReadingLogEntity.insertAndReturnId(connection, log)
        }

    override suspend fun deleteQuranLogById(id: Long) {
        val sql = "DELETE FROM quran_reading_logs WHERE id = ?"
        performSuspending(__db, false, true) { connection ->
            val stmt = connection.prepare(sql)
            try {
                stmt.bindLong(1, id)
                stmt.step()
            } finally {
                stmt.close()
            }
        }
    }

    // E. Mood Tracker
    override fun observeAllMoodLogs(): Flow<List<DailyMoodEntity>> {
        val sql = "SELECT * FROM daily_mood_logs ORDER BY dateIso DESC"
        return createFlow(__db, false, arrayOf("daily_mood_logs")) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readMoodList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getAllMoodLogs(): List<DailyMoodEntity> {
        val sql = "SELECT * FROM daily_mood_logs ORDER BY dateIso DESC"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readMoodList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun upsertMoodLog(mood: DailyMoodEntity) {
        performSuspending(__db, false, true) { connection ->
            __insertAdapterOfDailyMoodEntity.insert(connection, mood)
        }
    }

    override suspend fun deleteMoodLogForDate(dateIso: String) {
        val sql = "DELETE FROM daily_mood_logs WHERE dateIso = ?"
        performSuspending(__db, false, true) { connection ->
            val stmt = connection.prepare(sql)
            try {
                stmt.bindText(1, dateIso)
                stmt.step()
            } finally {
                stmt.close()
            }
        }
    }

    // F. Daily Good Deeds
    override fun observeAllGoodDeeds(): Flow<List<GoodDeedEntity>> {
        val sql = "SELECT * FROM daily_good_deeds ORDER BY dateIso DESC, createdAtMillis DESC"
        return createFlow(__db, false, arrayOf("daily_good_deeds")) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readGoodDeedList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun getAllGoodDeeds(): List<GoodDeedEntity> {
        val sql = "SELECT * FROM daily_good_deeds ORDER BY dateIso DESC, createdAtMillis DESC"
        return performSuspending(__db, true, false) { connection ->
            val stmt = connection.prepare(sql)
            try {
                readGoodDeedList(stmt)
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun insertOrReplaceGoodDeed(deed: GoodDeedEntity): Long =
        performSuspending(__db, false, true) { connection ->
            __insertAdapterOfGoodDeedEntity.insertAndReturnId(connection, deed)
        }

    override suspend fun deleteGoodDeedById(id: Long) {
        val sql = "DELETE FROM daily_good_deeds WHERE id = ?"
        performSuspending(__db, false, true) { connection ->
            val stmt = connection.prepare(sql)
            try {
                stmt.bindLong(1, id)
                stmt.step()
            } finally {
                stmt.close()
            }
        }
    }

    private fun readDiaryList(stmt: SQLiteStatement): List<JournalDiaryEntity> {
        val idxId = getColumnIndexOrThrow(stmt, "id")
        val idxTitle = getColumnIndexOrThrow(stmt, "title")
        val idxContent = getColumnIndexOrThrow(stmt, "content")
        val idxMood = getColumnIndexOrThrow(stmt, "moodKey")
        val idxDate = getColumnIndexOrThrow(stmt, "dateIso")
        val idxCreated = getColumnIndexOrThrow(stmt, "createdAtMillis")
        val idxUpdated = getColumnIndexOrThrow(stmt, "updatedAtMillis")
        val list = mutableListOf<JournalDiaryEntity>()
        while (stmt.step()) {
            list.add(
                JournalDiaryEntity(
                    id = stmt.getLong(idxId),
                    title = stmt.getText(idxTitle),
                    content = stmt.getText(idxContent),
                    moodKey = stmt.getText(idxMood),
                    dateIso = stmt.getText(idxDate),
                    createdAtMillis = stmt.getLong(idxCreated),
                    updatedAtMillis = stmt.getLong(idxUpdated)
                )
            )
        }
        return list
    }

    private fun readPersonalDuaList(stmt: SQLiteStatement): List<PersonalDuaEntity> {
        val idxId = getColumnIndexOrThrow(stmt, "id")
        val idxTitle = getColumnIndexOrThrow(stmt, "title")
        val idxArabic = getColumnIndexOrThrow(stmt, "arabicText")
        val idxPersonal = getColumnIndexOrThrow(stmt, "personalText")
        val idxCategory = getColumnIndexOrThrow(stmt, "category")
        val idxFav = getColumnIndexOrThrow(stmt, "isFavorite")
        val idxCreated = getColumnIndexOrThrow(stmt, "createdAtMillis")
        val idxUpdated = getColumnIndexOrThrow(stmt, "updatedAtMillis")
        val list = mutableListOf<PersonalDuaEntity>()
        while (stmt.step()) {
            list.add(
                PersonalDuaEntity(
                    id = stmt.getLong(idxId),
                    title = stmt.getText(idxTitle),
                    arabicText = stmt.getText(idxArabic),
                    personalText = stmt.getText(idxPersonal),
                    category = stmt.getText(idxCategory),
                    isFavorite = stmt.getLong(idxFav) != 0L,
                    createdAtMillis = stmt.getLong(idxCreated),
                    updatedAtMillis = stmt.getLong(idxUpdated)
                )
            )
        }
        return list
    }

    private fun readPrayerTrackList(stmt: SQLiteStatement): List<DailyPrayerTrackEntity> {
        val idxDate = getColumnIndexOrThrow(stmt, "dateIso")
        val idxFajr = getColumnIndexOrThrow(stmt, "fajrCompleted")
        val idxDhuhr = getColumnIndexOrThrow(stmt, "dhuhrCompleted")
        val idxAsr = getColumnIndexOrThrow(stmt, "asrCompleted")
        val idxMaghrib = getColumnIndexOrThrow(stmt, "maghribCompleted")
        val idxIsha = getColumnIndexOrThrow(stmt, "ishaCompleted")
        val idxUpdated = getColumnIndexOrThrow(stmt, "updatedAtMillis")
        val list = mutableListOf<DailyPrayerTrackEntity>()
        while (stmt.step()) {
            list.add(
                DailyPrayerTrackEntity(
                    dateIso = stmt.getText(idxDate),
                    fajrCompleted = stmt.getLong(idxFajr) != 0L,
                    dhuhrCompleted = stmt.getLong(idxDhuhr) != 0L,
                    asrCompleted = stmt.getLong(idxAsr) != 0L,
                    maghribCompleted = stmt.getLong(idxMaghrib) != 0L,
                    ishaCompleted = stmt.getLong(idxIsha) != 0L,
                    updatedAtMillis = stmt.getLong(idxUpdated)
                )
            )
        }
        return list
    }

    private fun readQuranLogList(stmt: SQLiteStatement): List<QuranReadingLogEntity> {
        val idxId = getColumnIndexOrThrow(stmt, "id")
        val idxDate = getColumnIndexOrThrow(stmt, "dateIso")
        val idxSurahNum = getColumnIndexOrThrow(stmt, "surahNumber")
        val idxSurahName = getColumnIndexOrThrow(stmt, "surahName")
        val idxStartAyah = getColumnIndexOrThrow(stmt, "startAyah")
        val idxEndAyah = getColumnIndexOrThrow(stmt, "endAyah")
        val idxVersesCount = getColumnIndexOrThrow(stmt, "versesReadCount")
        val idxNotes = getColumnIndexOrThrow(stmt, "notes")
        val idxCreated = getColumnIndexOrThrow(stmt, "createdAtMillis")
        val list = mutableListOf<QuranReadingLogEntity>()
        while (stmt.step()) {
            list.add(
                QuranReadingLogEntity(
                    id = stmt.getLong(idxId),
                    dateIso = stmt.getText(idxDate),
                    surahNumber = stmt.getLong(idxSurahNum).toInt(),
                    surahName = stmt.getText(idxSurahName),
                    startAyah = stmt.getLong(idxStartAyah).toInt(),
                    endAyah = stmt.getLong(idxEndAyah).toInt(),
                    versesReadCount = stmt.getLong(idxVersesCount).toInt(),
                    notes = stmt.getText(idxNotes),
                    createdAtMillis = stmt.getLong(idxCreated)
                )
            )
        }
        return list
    }

    private fun readMoodList(stmt: SQLiteStatement): List<DailyMoodEntity> {
        val idxDate = getColumnIndexOrThrow(stmt, "dateIso")
        val idxMood = getColumnIndexOrThrow(stmt, "moodKey")
        val idxNote = getColumnIndexOrThrow(stmt, "note")
        val idxUpdated = getColumnIndexOrThrow(stmt, "updatedAtMillis")
        val list = mutableListOf<DailyMoodEntity>()
        while (stmt.step()) {
            list.add(
                DailyMoodEntity(
                    dateIso = stmt.getText(idxDate),
                    moodKey = stmt.getText(idxMood),
                    note = stmt.getText(idxNote),
                    updatedAtMillis = stmt.getLong(idxUpdated)
                )
            )
        }
        return list
    }

    private fun readGoodDeedList(stmt: SQLiteStatement): List<GoodDeedEntity> {
        val idxId = getColumnIndexOrThrow(stmt, "id")
        val idxDate = getColumnIndexOrThrow(stmt, "dateIso")
        val idxTitle = getColumnIndexOrThrow(stmt, "title")
        val idxDetails = getColumnIndexOrThrow(stmt, "details")
        val idxCreated = getColumnIndexOrThrow(stmt, "createdAtMillis")
        val idxUpdated = getColumnIndexOrThrow(stmt, "updatedAtMillis")
        val list = mutableListOf<GoodDeedEntity>()
        while (stmt.step()) {
            list.add(
                GoodDeedEntity(
                    id = stmt.getLong(idxId),
                    dateIso = stmt.getText(idxDate),
                    title = stmt.getText(idxTitle),
                    details = stmt.getText(idxDetails),
                    createdAtMillis = stmt.getLong(idxCreated),
                    updatedAtMillis = stmt.getLong(idxUpdated)
                )
            )
        }
        return list
    }

    public companion object {
        public fun getRequiredConverters(): List<KClass<*>> = emptyList()
    }
}
