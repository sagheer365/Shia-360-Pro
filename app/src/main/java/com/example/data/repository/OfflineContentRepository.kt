package com.example.data.repository

import android.content.Context
import com.example.ai.PendingContentQueueManager
import com.example.data.local.AiCompletedContentEntity
import com.example.data.local.AiContentCategory
import com.example.data.local.ShiaAppDatabase
import com.example.data.model.AmalEntry
import com.example.data.model.AmalNamazCatalog
import com.example.data.model.DuaZiaratCatalog
import com.example.data.model.DuaZiaratEntry
import com.example.data.model.IslamicOccasion
import com.example.data.model.LibraryCompletenessReport
import com.example.data.model.MasumBiography
import com.example.data.model.MasumInfo
import com.example.data.model.NamazGuide
import com.example.data.model.QuranCatalog
import com.example.data.model.Surah
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

/**
 * Process-wide cached, thread-safe repository for offline Islamic JSON libraries.
 * Uses KSP-generated Moshi adapters (@JsonClass(generateAdapter = true)) for zero-reflection parsing
 * and per-catalog Mutex locks to guarantee each JSON asset is parsed at most once per process.
 */
class OfflineContentRepository(context: Context) {

    private val appContext: Context = context.applicationContext

    fun peekCachedQuran(): List<Surah>? = cachedQuran
    fun peekCachedDuaZiarat(): List<DuaZiaratEntry>? = cachedDuaZiarat
    fun peekCachedDuas(): List<DuaZiaratEntry>? = cachedDuasOnly
    fun peekCachedZiarat(): List<DuaZiaratEntry>? = cachedZiaratOnly
    fun peekCachedAmalNamaz(): AmalNamazCatalog? = cachedAmalNamaz
    fun peekCachedMasumeenBiographies(): List<MasumBiography>? = cachedMasumeenBiographies

    fun isAllContentCachedInMemory(): Boolean =
        cachedQuran != null &&
            cachedDuaZiarat != null &&
            cachedAmalNamaz != null &&
            cachedMasumeenBiographies != null

    internal fun clearMemoryCacheForTesting() {
        cachedQuran = null
        surahByNumberMap = emptyMap()
        cachedDuaZiarat = null
        cachedDuasOnly = null
        cachedZiaratOnly = null
        duaZiaratByIdMap = emptyMap()
        cachedAmalNamaz = null
        namazByIdMap = emptyMap()
        amalByIdMap = emptyMap()
        cachedMasumeenBiographies = null
        biographyByOrderMap = emptyMap()
        cachedCompletenessReport = null
    }

    suspend fun getQuranSurahs(): List<Surah> {
        cachedQuran?.let { return it }
        return quranMutex.withLock {
            cachedQuran?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                val adapter = moshi.adapter(QuranCatalog::class.java)
                val parsed = appContext.assets.open("quran.json").source().buffer().use { source ->
                    adapter.fromJson(source)?.surahs.orEmpty()
                }
                val aiQuranMap = runCatching {
                    ShiaAppDatabase.getInstance(appContext).aiContentDao().getAllCompleted()
                        .filter { it.category == AiContentCategory.QURAN_TRANSLATION && it.urduTranslation.isNotBlank() }
                        .associateBy { "${it.surahNumber}:${it.ayahNumber}" }
                }.getOrDefault(emptyMap())

                val merged = if (aiQuranMap.isEmpty()) {
                    parsed
                } else {
                    parsed.map { surah ->
                        val updatedAyahs = surah.ayahs.map { ayah ->
                            if (PendingContentQueueManager.isMissingOrPlaceholder(ayah.urduTranslation)) {
                                val ai = aiQuranMap["${surah.number}:${ayah.number}"]
                                if (ai != null) ayah.copy(urduTranslation = ai.urduTranslation) else ayah
                            } else {
                                ayah
                            }
                        }
                        surah.copy(ayahs = updatedAyahs)
                    }
                }
                if (merged.isNotEmpty()) {
                    surahByNumberMap = merged.associateBy { it.number }
                    cachedQuran = merged
                }
                merged
            }
        }
    }

    suspend fun getDuaZiaratEntries(): List<DuaZiaratEntry> {
        cachedDuaZiarat?.let { return it }
        return duaZiaratMutex.withLock {
            cachedDuaZiarat?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                val adapter = moshi.adapter(DuaZiaratCatalog::class.java)
                val parsed = appContext.assets.open("dua_ziarat.json").source().buffer().use { source ->
                    adapter.fromJson(source)?.entries.orEmpty()
                }
                val aiOverlayMap = runCatching {
                    ShiaAppDatabase.getInstance(appContext).aiContentDao().getAllCompleted()
                        .filter {
                            (it.category == AiContentCategory.DUA || it.category == AiContentCategory.ZIARAT) &&
                                it.urduTranslation.isNotBlank()
                        }
                        .associateBy { "${it.parentId}:${it.itemIndex}" }
                }.getOrDefault(emptyMap())

                val merged = if (aiOverlayMap.isEmpty()) {
                    parsed
                } else {
                    parsed.map { entry ->
                        val updatedVerses = entry.verses.mapIndexed { idx, verse ->
                            if (PendingContentQueueManager.isMissingOrPlaceholder(verse.urduTranslation)) {
                                val ai = aiOverlayMap["${entry.id}:$idx"]
                                if (ai != null) verse.copy(urduTranslation = ai.urduTranslation) else verse
                            } else {
                                verse
                            }
                        }
                        entry.copy(verses = updatedVerses)
                    }
                }
                if (merged.isNotEmpty()) {
                    cachedDuasOnly = merged.filter { it.type == "DUA" }
                    cachedZiaratOnly = merged.filter { it.type == "ZIARAT" }
                    duaZiaratByIdMap = merged.associateBy { it.id }
                    cachedDuaZiarat = merged
                }
                merged
            }
        }
    }

    suspend fun getAiTafseerForAyah(surahNumber: Int, ayahNumber: Int): AiCompletedContentEntity? =
        withContext(Dispatchers.IO) {
            runCatching {
                ShiaAppDatabase.getInstance(appContext).aiContentDao()
                    .getCompletedTafseerForAyah(surahNumber, ayahNumber)
            }.getOrNull()
        }

    suspend fun getDuasOnly(): List<DuaZiaratEntry> {
        cachedDuasOnly?.let { return it }
        getDuaZiaratEntries()
        return cachedDuasOnly.orEmpty()
    }

    suspend fun getZiaratOnly(): List<DuaZiaratEntry> {
        cachedZiaratOnly?.let { return it }
        getDuaZiaratEntries()
        return cachedZiaratOnly.orEmpty()
    }

    suspend fun getAmalNamazCatalog(): AmalNamazCatalog {
        cachedAmalNamaz?.let { return it }
        return amalNamazMutex.withLock {
            cachedAmalNamaz?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                val adapter = moshi.adapter(AmalNamazCatalog::class.java)
                val parsed = appContext.assets.open("amal_namaz.json").source().buffer().use { source ->
                    adapter.fromJson(source)
                } ?: AmalNamazCatalog(
                    namazGuides = emptyList(),
                    amalList = emptyList(),
                    masumeen = emptyList(),
                    occasions = emptyList()
                )
                if (parsed.namazGuides.isNotEmpty() || parsed.amalList.isNotEmpty()) {
                    namazByIdMap = parsed.namazGuides.associateBy { it.id }
                    amalByIdMap = parsed.amalList.associateBy { it.id }
                    cachedAmalNamaz = parsed
                }
                parsed
            }
        }
    }

    suspend fun getMasumeenBiographies(): List<MasumBiography> {
        cachedMasumeenBiographies?.let { return it }
        return biographiesMutex.withLock {
            cachedMasumeenBiographies?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                val adapter = moshi.adapter(MasumBiography::class.java)
                val list = masumeenAssetFiles.mapNotNull { path ->
                    runCatching {
                        appContext.assets.open(path).source().buffer().use { source ->
                            adapter.fromJson(source)
                        }
                    }.getOrNull()
                }.sortedBy { it.order }
                if (list.isNotEmpty()) {
                    biographyByOrderMap = list.associateBy { it.order }
                    cachedMasumeenBiographies = list
                }
                list
            }
        }
    }

    suspend fun getMasumBiographyByOrder(order: Int): MasumBiography? {
        biographyByOrderMap[order]?.let { return it }
        getMasumeenBiographies()
        return biographyByOrderMap[order]
    }

    suspend fun getCompletenessReport(): LibraryCompletenessReport? {
        cachedCompletenessReport?.let { return it }
        return completenessMutex.withLock {
            cachedCompletenessReport?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                runCatching {
                    val json = appContext.assets.open("data/completeness_report.json").bufferedReader().use { it.readText() }
                    moshi.adapter(LibraryCompletenessReport::class.java).fromJson(json)?.also {
                        cachedCompletenessReport = it
                    }
                }.getOrNull()
            }
        }
    }

    suspend fun getSurahByNumber(number: Int): Surah? {
        surahByNumberMap[number]?.let { return it }
        getQuranSurahs()
        return surahByNumberMap[number]
    }

    suspend fun getDuaZiaratById(id: String): DuaZiaratEntry? {
        duaZiaratByIdMap[id]?.let { return it }
        getDuaZiaratEntries()
        return duaZiaratByIdMap[id]
    }

    suspend fun getNamazById(id: String): NamazGuide? {
        namazByIdMap[id]?.let { return it }
        getAmalNamazCatalog()
        return namazByIdMap[id]
    }

    suspend fun getAmalById(id: String): AmalEntry? {
        amalByIdMap[id]?.let { return it }
        getAmalNamazCatalog()
        return amalByIdMap[id]
    }

    suspend fun getMasumeen(): List<MasumInfo> =
        getAmalNamazCatalog().masumeen

    suspend fun getOccasions(): List<IslamicOccasion> =
        getAmalNamazCatalog().occasions

    companion object {
        // KSP-generated adapters (@JsonClass(generateAdapter = true)) need no Kotlin reflection factory
        private val moshi: Moshi = Moshi.Builder().build()

        private val quranMutex = Mutex()
        private val duaZiaratMutex = Mutex()
        private val amalNamazMutex = Mutex()
        private val biographiesMutex = Mutex()
        private val completenessMutex = Mutex()

        @Volatile
        private var cachedQuran: List<Surah>? = null

        @Volatile
        private var surahByNumberMap: Map<Int, Surah> = emptyMap()

        @Volatile
        private var cachedDuaZiarat: List<DuaZiaratEntry>? = null

        @Volatile
        private var cachedDuasOnly: List<DuaZiaratEntry>? = null

        @Volatile
        private var cachedZiaratOnly: List<DuaZiaratEntry>? = null

        @Volatile
        private var duaZiaratByIdMap: Map<String, DuaZiaratEntry> = emptyMap()

        @Volatile
        private var cachedAmalNamaz: AmalNamazCatalog? = null

        @Volatile
        private var namazByIdMap: Map<String, NamazGuide> = emptyMap()

        @Volatile
        private var amalByIdMap: Map<String, AmalEntry> = emptyMap()

        @Volatile
        private var cachedMasumeenBiographies: List<MasumBiography>? = null

        @Volatile
        private var biographyByOrderMap: Map<Int, MasumBiography> = emptyMap()

        @Volatile
        private var cachedCompletenessReport: LibraryCompletenessReport? = null

        private val masumeenAssetFiles = listOf(
            "data/masumeen/prophet_muhammad.json",
            "data/masumeen/imam_ali.json",
            "data/masumeen/bibi_fatima.json",
            "data/masumeen/imam_hasan.json",
            "data/masumeen/imam_hussain.json",
            "data/masumeen/imam_zain_ul_abideen.json",
            "data/masumeen/imam_baqir.json",
            "data/masumeen/imam_jafar_sadiq.json",
            "data/masumeen/imam_musa_kazim.json",
            "data/masumeen/imam_ali_reza.json",
            "data/masumeen/imam_muhammad_taqi.json",
            "data/masumeen/imam_ali_naqi.json",
            "data/masumeen/imam_hasan_askari.json",
            "data/masumeen/imam_mahdi.json"
        )
        fun invalidateCachesForAiUpdate() {
            cachedQuran = null
            surahByNumberMap = emptyMap()
            cachedDuaZiarat = null
            cachedDuasOnly = null
            cachedZiaratOnly = null
            duaZiaratByIdMap = emptyMap()
        }
    }
}
