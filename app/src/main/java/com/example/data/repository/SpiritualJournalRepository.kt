package com.example.data.repository

import android.content.Context
import com.example.data.local.DailyMoodEntity
import com.example.data.local.DailyPrayerTrackEntity
import com.example.data.local.GoodDeedEntity
import com.example.data.local.JournalDiaryEntity
import com.example.data.local.PersonalDuaEntity
import com.example.data.local.QuranReadingLogEntity
import com.example.data.local.ShiaAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class SpiritualMood(
    val key: String,
    val labelEn: String,
    val labelUr: String,
    val emoji: String
) {
    HAPPY("HAPPY", "Happy", "خوش", "😊"),
    PEACEFUL("PEACEFUL", "Peaceful", "پرسکون", "🌿"),
    SAD("SAD", "Sad", "اداس", "🌧️"),
    WORRIED("WORRIED", "Worried", "فکرمند", "💭"),
    GRATEFUL("GRATEFUL", "Grateful", "شکرگزار", "🤲"),
    HOPEFUL("HOPEFUL", "Hopeful", "پرامید", "✨");

    companion object {
        fun fromKey(key: String): SpiritualMood? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

data class JournalLockPreferences(
    val isLockEnabled: Boolean = false,
    val pinCode: String = "",
    val useBiometricWhenAvailable: Boolean = true
)

data class SpiritualJournalSnapshot(
    val diaryEntries: List<JournalDiaryEntity> = emptyList(),
    val personalDuas: List<PersonalDuaEntity> = emptyList(),
    val prayerTracks: List<DailyPrayerTrackEntity> = emptyList(),
    val quranLogs: List<QuranReadingLogEntity> = emptyList(),
    val moodLogs: List<DailyMoodEntity> = emptyList(),
    val goodDeeds: List<GoodDeedEntity> = emptyList(),
    val lockPreferences: JournalLockPreferences = JournalLockPreferences()
)

class SpiritualJournalRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dao = ShiaAppDatabase.getInstance(appContext).spiritualJournalDao()
    private val privacyPrefs = appContext.getSharedPreferences(
        "spiritual_journal_privacy_prefs",
        Context.MODE_PRIVATE
    )

    private val _lockPreferences = MutableStateFlow(readLockPreferences())
    val lockPreferencesFlow: StateFlow<JournalLockPreferences> = _lockPreferences.asStateFlow()

    val journalSnapshotFlow: Flow<SpiritualJournalSnapshot> = combine(
        combine(
            dao.observeAllDiaryEntries(),
            dao.observeAllPersonalDuas(),
            dao.observeAllPrayerTracks()
        ) { diary, duas, prayers -> Triple(diary, duas, prayers) },
        combine(
            dao.observeAllQuranLogs(),
            dao.observeAllMoodLogs(),
            dao.observeAllGoodDeeds()
        ) { quran, moods, deeds -> Triple(quran, moods, deeds) },
        _lockPreferences
    ) { firstTriple, secondTriple, lockPrefs ->
        SpiritualJournalSnapshot(
            diaryEntries = firstTriple.first,
            personalDuas = firstTriple.second,
            prayerTracks = firstTriple.third,
            quranLogs = secondTriple.first,
            moodLogs = secondTriple.second,
            goodDeeds = secondTriple.third,
            lockPreferences = lockPrefs
        )
    }

    private fun readLockPreferences(): JournalLockPreferences {
        val enabled = privacyPrefs.getBoolean(KEY_LOCK_ENABLED, false)
        val pin = privacyPrefs.getString(KEY_PIN_CODE, "").orEmpty()
        val bio = privacyPrefs.getBoolean(KEY_USE_BIOMETRIC, true)
        return JournalLockPreferences(
            isLockEnabled = enabled && pin.length == 4,
            pinCode = pin,
            useBiometricWhenAvailable = bio
        )
    }

    fun setJournalLock(enabled: Boolean, pinCode: String, useBiometric: Boolean = true) {
        val cleanPin = pinCode.filter { it.isDigit() }.take(4)
        val actualEnabled = enabled && cleanPin.length == 4
        privacyPrefs.edit()
            .putBoolean(KEY_LOCK_ENABLED, actualEnabled)
            .putString(KEY_PIN_CODE, cleanPin)
            .putBoolean(KEY_USE_BIOMETRIC, useBiometric)
            .apply()
        _lockPreferences.value = readLockPreferences()
    }

    fun disableJournalLock() {
        privacyPrefs.edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .apply()
        _lockPreferences.value = readLockPreferences()
    }

    fun verifyPin(inputPin: String): Boolean {
        val current = _lockPreferences.value
        return !current.isLockEnabled || current.pinCode == inputPin.trim()
    }

    // A. Personal Diary (with auto-save support)
    suspend fun saveDiaryEntry(
        id: Long = 0L,
        title: String,
        content: String,
        moodKey: String = "",
        dateIso: String = todayIso(),
        createdAtMillis: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().ifEmpty {
            content.trim().lineSequence().firstOrNull()?.take(48)?.ifEmpty { "Personal Reflection" }
                ?: "Personal Reflection"
        }
        val entity = JournalDiaryEntity(
            id = id,
            title = cleanTitle,
            content = content,
            moodKey = moodKey,
            dateIso = dateIso,
            createdAtMillis = if (id == 0L) now else createdAtMillis,
            updatedAtMillis = now
        )
        dao.insertOrReplaceDiaryEntry(entity)
    }

    suspend fun deleteDiaryEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteDiaryEntryById(id)
    }

    // B. My Duas (Personal Duas separate from main Dua library)
    suspend fun savePersonalDua(
        id: Long = 0L,
        title: String,
        arabicText: String,
        personalText: String,
        category: String = "Personal",
        isFavorite: Boolean = false,
        createdAtMillis: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = PersonalDuaEntity(
            id = id,
            title = title.trim().ifEmpty { "My Personal Dua" },
            arabicText = arabicText.trim(),
            personalText = personalText.trim(),
            category = category.trim().ifEmpty { "Personal" },
            isFavorite = isFavorite,
            createdAtMillis = if (id == 0L) now else createdAtMillis,
            updatedAtMillis = now
        )
        dao.insertOrReplacePersonalDua(entity)
    }

    suspend fun togglePersonalDuaFavorite(dua: PersonalDuaEntity) = withContext(Dispatchers.IO) {
        dao.insertOrReplacePersonalDua(
            dua.copy(
                isFavorite = !dua.isFavorite,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePersonalDua(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePersonalDuaById(id)
    }

    // C. Prayer Tracker (Manual completion only — never auto-marked)
    suspend fun setPrayerCompleted(
        dateIso: String,
        prayerName: String,
        completed: Boolean
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getPrayerTrackForDate(dateIso) ?: DailyPrayerTrackEntity(dateIso = dateIso)
        val updated = when (prayerName.uppercase()) {
            "FAJR" -> existing.copy(fajrCompleted = completed, updatedAtMillis = System.currentTimeMillis())
            "DHUHR" -> existing.copy(dhuhrCompleted = completed, updatedAtMillis = System.currentTimeMillis())
            "ASR" -> existing.copy(asrCompleted = completed, updatedAtMillis = System.currentTimeMillis())
            "MAGHRIB" -> existing.copy(maghribCompleted = completed, updatedAtMillis = System.currentTimeMillis())
            "ISHA" -> existing.copy(ishaCompleted = completed, updatedAtMillis = System.currentTimeMillis())
            else -> existing
        }
        dao.upsertPrayerTrack(updated)
    }

    // D. Quran Tracker
    suspend fun saveQuranReadingLog(
        id: Long = 0L,
        dateIso: String = todayIso(),
        surahNumber: Int,
        surahName: String,
        startAyah: Int,
        endAyah: Int,
        versesReadCount: Int,
        notes: String = "",
        createdAtMillis: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val safeStart = startAyah.coerceAtLeast(1)
        val safeEnd = endAyah.coerceAtLeast(safeStart)
        val computedCount = if (versesReadCount > 0) {
            versesReadCount
        } else {
            (safeEnd - safeStart + 1).coerceAtLeast(1)
        }
        val entity = QuranReadingLogEntity(
            id = id,
            dateIso = dateIso,
            surahNumber = surahNumber.coerceIn(1, 114),
            surahName = surahName.trim().ifEmpty { "Surah $surahNumber" },
            startAyah = safeStart,
            endAyah = safeEnd,
            versesReadCount = computedCount,
            notes = notes.trim(),
            createdAtMillis = if (id == 0L) System.currentTimeMillis() else createdAtMillis
        )
        dao.insertOrReplaceQuranLog(entity)
    }

    suspend fun deleteQuranReadingLog(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteQuranLogById(id)
    }

    // E. Mood Tracker
    suspend fun saveDailyMood(
        dateIso: String = todayIso(),
        moodKey: String,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        dao.upsertMoodLog(
            DailyMoodEntity(
                dateIso = dateIso,
                moodKey = moodKey,
                note = note.trim(),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // F. Daily Good Deeds
    suspend fun saveGoodDeed(
        id: Long = 0L,
        dateIso: String = todayIso(),
        title: String,
        details: String = "",
        createdAtMillis: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = GoodDeedEntity(
            id = id,
            dateIso = dateIso,
            title = title.trim().ifEmpty { "Good Deed" },
            details = details.trim(),
            createdAtMillis = if (id == 0L) now else createdAtMillis,
            updatedAtMillis = now
        )
        dao.insertOrReplaceGoodDeed(entity)
    }

    suspend fun deleteGoodDeed(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteGoodDeedById(id)
    }

    // Offline JSON Backup Export & Import for Spiritual Journal
    suspend fun exportJournalJsonObject(): JSONObject = withContext(Dispatchers.IO) {
        val root = JSONObject()
        val diaryArray = JSONArray()
        dao.getAllDiaryEntries().forEach { item ->
            diaryArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("content", item.content)
                    put("moodKey", item.moodKey)
                    put("dateIso", item.dateIso)
                    put("createdAtMillis", item.createdAtMillis)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        root.put("diaryEntries", diaryArray)

        val duaArray = JSONArray()
        dao.getAllPersonalDuas().forEach { item ->
            duaArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("arabicText", item.arabicText)
                    put("personalText", item.personalText)
                    put("category", item.category)
                    put("isFavorite", item.isFavorite)
                    put("createdAtMillis", item.createdAtMillis)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        root.put("personalDuas", duaArray)

        val prayerArray = JSONArray()
        dao.getAllPrayerTracks().forEach { item ->
            prayerArray.put(
                JSONObject().apply {
                    put("dateIso", item.dateIso)
                    put("fajrCompleted", item.fajrCompleted)
                    put("dhuhrCompleted", item.dhuhrCompleted)
                    put("asrCompleted", item.asrCompleted)
                    put("maghribCompleted", item.maghribCompleted)
                    put("ishaCompleted", item.ishaCompleted)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        root.put("prayerTracks", prayerArray)

        val quranArray = JSONArray()
        dao.getAllQuranLogs().forEach { item ->
            quranArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dateIso", item.dateIso)
                    put("surahNumber", item.surahNumber)
                    put("surahName", item.surahName)
                    put("startAyah", item.startAyah)
                    put("endAyah", item.endAyah)
                    put("versesReadCount", item.versesReadCount)
                    put("notes", item.notes)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        root.put("quranLogs", quranArray)

        val moodArray = JSONArray()
        dao.getAllMoodLogs().forEach { item ->
            moodArray.put(
                JSONObject().apply {
                    put("dateIso", item.dateIso)
                    put("moodKey", item.moodKey)
                    put("note", item.note)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        root.put("moodLogs", moodArray)

        val deedsArray = JSONArray()
        dao.getAllGoodDeeds().forEach { item ->
            deedsArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dateIso", item.dateIso)
                    put("title", item.title)
                    put("details", item.details)
                    put("createdAtMillis", item.createdAtMillis)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        root.put("goodDeeds", deedsArray)
        root
    }

    suspend fun importJournalJsonObject(root: JSONObject) = withContext(Dispatchers.IO) {
        root.optJSONArray("diaryEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                dao.insertOrReplaceDiaryEntry(
                    JournalDiaryEntity(
                        id = obj.optLong("id", 0L),
                        title = obj.optString("title", "Personal Reflection"),
                        content = obj.optString("content", ""),
                        moodKey = obj.optString("moodKey", ""),
                        dateIso = obj.optString("dateIso", todayIso()),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
        root.optJSONArray("personalDuas")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                dao.insertOrReplacePersonalDua(
                    PersonalDuaEntity(
                        id = obj.optLong("id", 0L),
                        title = obj.optString("title", "Personal Dua"),
                        arabicText = obj.optString("arabicText", ""),
                        personalText = obj.optString("personalText", ""),
                        category = obj.optString("category", "Personal"),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
        root.optJSONArray("prayerTracks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateIso = obj.optString("dateIso", "")
                if (dateIso.isNotBlank()) {
                    dao.upsertPrayerTrack(
                        DailyPrayerTrackEntity(
                            dateIso = dateIso,
                            fajrCompleted = obj.optBoolean("fajrCompleted", false),
                            dhuhrCompleted = obj.optBoolean("dhuhrCompleted", false),
                            asrCompleted = obj.optBoolean("asrCompleted", false),
                            maghribCompleted = obj.optBoolean("maghribCompleted", false),
                            ishaCompleted = obj.optBoolean("ishaCompleted", false),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }
        root.optJSONArray("quranLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                dao.insertOrReplaceQuranLog(
                    QuranReadingLogEntity(
                        id = obj.optLong("id", 0L),
                        dateIso = obj.optString("dateIso", todayIso()),
                        surahNumber = obj.optInt("surahNumber", 1),
                        surahName = obj.optString("surahName", "Al-Fatihah"),
                        startAyah = obj.optInt("startAyah", 1),
                        endAyah = obj.optInt("endAyah", 7),
                        versesReadCount = obj.optInt("versesReadCount", 7),
                        notes = obj.optString("notes", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
        root.optJSONArray("moodLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateIso = obj.optString("dateIso", "")
                if (dateIso.isNotBlank()) {
                    dao.upsertMoodLog(
                        DailyMoodEntity(
                            dateIso = dateIso,
                            moodKey = obj.optString("moodKey", SpiritualMood.PEACEFUL.key),
                            note = obj.optString("note", ""),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }
        root.optJSONArray("goodDeeds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                dao.insertOrReplaceGoodDeed(
                    GoodDeedEntity(
                        id = obj.optLong("id", 0L),
                        dateIso = obj.optString("dateIso", todayIso()),
                        title = obj.optString("title", "Good Deed"),
                        details = obj.optString("details", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    companion object {
        private const val KEY_LOCK_ENABLED = "journal_lock_enabled"
        private const val KEY_PIN_CODE = "journal_pin_code"
        private const val KEY_USE_BIOMETRIC = "journal_use_biometric"

        fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

        fun lastNDaysIso(days: Int): List<String> {
            val today = LocalDate.now()
            return (0 until days).map { offset ->
                today.minusDays(offset.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
            }
        }
    }
}
