package com.example.data.repository

import android.content.Context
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
import com.example.data.model.UrduBioBirthInfo
import com.example.data.model.UrduBioChapter
import com.example.data.model.UrduBioMartyrdomInfo
import com.example.data.model.UrduMasumResearchBiography
import com.example.data.model.UrduResearchProjectMetadata
import com.example.data.model.UrduResearchSourceEntry
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source
import org.json.JSONObject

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
    fun peekCachedUrduResearchBiographies(): List<UrduMasumResearchBiography>? = cachedUrduResearchBiographies
    fun peekCachedUrduResearchMetadata(): UrduResearchProjectMetadata? = cachedUrduResearchMetadata

    fun isAllContentCachedInMemory(): Boolean =
        cachedQuran != null &&
            cachedDuaZiarat != null &&
            cachedAmalNamaz != null &&
            cachedMasumeenBiographies != null &&
            cachedUrduResearchBiographies != null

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
        cachedUrduResearchBiographies = null
        urduResearchByIdMap = emptyMap()
        urduResearchByOrderMap = emptyMap()
        cachedUrduResearchMetadata = null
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
                if (parsed.isNotEmpty()) {
                    surahByNumberMap = parsed.associateBy { it.number }
                    cachedQuran = parsed
                }
                parsed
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
                if (parsed.isNotEmpty()) {
                    cachedDuasOnly = parsed.filter { it.type == "DUA" }
                    cachedZiaratOnly = parsed.filter { it.type == "ZIARAT" }
                    duaZiaratByIdMap = parsed.associateBy { it.id }
                    cachedDuaZiarat = parsed
                }
                parsed
            }
        }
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

    suspend fun getUrduMasumeenResearchBiographies(): List<UrduMasumResearchBiography> {
        cachedUrduResearchBiographies?.let { return it }
        return urduResearchMutex.withLock {
            cachedUrduResearchBiographies?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                val list = urduMasumeenResearchAssetFiles.mapNotNull { path ->
                    runCatching {
                        val jsonText = appContext.assets.open(path).bufferedReader().use { it.readText() }
                        parseUrduMasumResearchJson(jsonText)
                    }.getOrNull()
                }.sortedBy { it.order }
                if (list.isNotEmpty()) {
                    urduResearchByOrderMap = list.associateBy { it.order }
                    urduResearchByIdMap = list.associateBy { it.id }
                    cachedUrduResearchBiographies = list
                }
                list
            }
        }
    }

    suspend fun getUrduResearchProjectMetadata(): UrduResearchProjectMetadata? {
        cachedUrduResearchMetadata?.let { return it }
        return urduResearchMetaMutex.withLock {
            cachedUrduResearchMetadata?.let { return@withLock it }
            withContext(NonCancellable + Dispatchers.IO) {
                runCatching {
                    val sourcesText = appContext.assets
                        .open("data/masumeen_urdu_research/research_sources.json")
                        .bufferedReader()
                        .use { it.readText() }
                    val reportText = appContext.assets
                        .open("data/masumeen_urdu_research/verification_report.json")
                        .bufferedReader()
                        .use { it.readText() }
                    val sourcesObj = JSONObject(sourcesText)
                    val reportObj = JSONObject(reportText)
                    val qcObj = reportObj.optJSONObject("quality_control_checks")
                    val sourcesArr = sourcesObj.optJSONArray("primary_sources")
                    val sourcesList = buildList {
                        if (sourcesArr != null) {
                            for (i in 0 until sourcesArr.length()) {
                                val item = sourcesArr.optJSONObject(i) ?: continue
                                add(
                                    UrduResearchSourceEntry(
                                        id = item.optString("id"),
                                        title_en = item.optString("title_en"),
                                        title_ur = item.optString("title_ur"),
                                        author_ur = item.optString("author_ur"),
                                        category_ur = item.optString("category_ur"),
                                        usage_notes_ur = item.optString("usage_notes_ur")
                                    )
                                )
                            }
                        }
                    }
                    UrduResearchProjectMetadata(
                        projectTitleUr = sourcesObj.optString("project_title_ur"),
                        methodologyUr = sourcesObj.optString("methodology_ur"),
                        sources = sourcesList,
                        totalPersonalitiesVerified = qcObj?.optInt("total_personalities_verified", 14) ?: 14,
                        totalChaptersVerified = qcObj?.optInt("total_chapters_verified", 224) ?: 224,
                        verificationStatus = reportObj.optString("overall_status", "VERIFIED_AND_COMPLETE")
                    ).also {
                        cachedUrduResearchMetadata = it
                    }
                }.getOrNull()
            }
        }
    }

    fun matchUrduResearchForBiography(
        biography: MasumBiography,
        urduResearchList: List<UrduMasumResearchBiography>
    ): UrduMasumResearchBiography? {
        if (urduResearchList.isEmpty()) return null
        val mappedId = when (biography.id) {
            "prophet_muhammad" -> "prophet_muhammad"
            "bibi_fatima" -> "fatimah_al_zahra"
            "imam_ali" -> "imam_ali"
            "imam_hasan" -> "imam_hasan"
            "imam_hussain" -> "imam_husayn"
            "imam_zain_ul_abideen" -> "imam_zayn_al_abidin"
            "imam_baqir" -> "imam_muhammad_al_baqir"
            "imam_jafar_sadiq" -> "imam_jafar_al_sadiq"
            "imam_musa_kazim" -> "imam_musa_al_kazim"
            "imam_ali_reza" -> "imam_ali_al_ridha"
            "imam_muhammad_taqi" -> "imam_muhammad_al_jawad"
            "imam_ali_naqi" -> "imam_ali_al_hadi"
            "imam_hasan_askari" -> "imam_hasan_al_askari"
            "imam_mahdi" -> "imam_muhammad_al_mahdi"
            else -> biography.id
        }
        return urduResearchList.firstOrNull { it.id == mappedId }
            ?: urduResearchList.firstOrNull { it.order == biography.order }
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
        private val urduResearchMutex = Mutex()
        private val urduResearchMetaMutex = Mutex()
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
        private var cachedUrduResearchBiographies: List<UrduMasumResearchBiography>? = null

        @Volatile
        private var urduResearchByOrderMap: Map<Int, UrduMasumResearchBiography> = emptyMap()

        @Volatile
        private var urduResearchByIdMap: Map<String, UrduMasumResearchBiography> = emptyMap()

        @Volatile
        private var cachedUrduResearchMetadata: UrduResearchProjectMetadata? = null

        @Volatile
        private var cachedCompletenessReport: LibraryCompletenessReport? = null

        private fun parseUrduMasumResearchJson(jsonText: String): UrduMasumResearchBiography {
            val root = JSONObject(jsonText)
            val birthObj = root.optJSONObject("birth") ?: JSONObject()
            val martyrdomObj = root.optJSONObject("martyrdom") ?: JSONObject()
            val bioArr = root.optJSONArray("biography")
            val refsArr = root.optJSONArray("references")

            val chapters = buildList {
                if (bioArr != null) {
                    for (i in 0 until bioArr.length()) {
                        val ch = bioArr.optJSONObject(i) ?: continue
                        add(
                            UrduBioChapter(
                                id = ch.optString("id"),
                                title_ur = ch.optString("title_ur"),
                                content_ur = ch.optString("content_ur")
                            )
                        )
                    }
                }
            }

            val refs = buildList {
                if (refsArr != null) {
                    for (i in 0 until refsArr.length()) {
                        val ref = refsArr.optString(i)
                        if (ref.isNotBlank()) add(ref)
                    }
                }
            }

            return UrduMasumResearchBiography(
                id = root.optString("id"),
                name_ur = root.optString("name_ur"),
                name_ar = root.optString("name_ar"),
                title_ur = root.optString("title_ur"),
                kunya_ur = root.optString("kunya_ur"),
                order = root.optInt("order"),
                father_ur = root.optString("father_ur"),
                mother_ur = root.optString("mother_ur"),
                birth = UrduBioBirthInfo(
                    date_hijri_ur = birthObj.optString("date_hijri_ur"),
                    date_gregorian_ur = birthObj.optString("date_gregorian_ur"),
                    location_ur = birthObj.optString("location_ur"),
                    disputed_notes_ur = birthObj.optString("disputed_notes_ur")
                ),
                martyrdom = UrduBioMartyrdomInfo(
                    status_ur = martyrdomObj.optString("status_ur"),
                    date_hijri_ur = martyrdomObj.optString("date_hijri_ur"),
                    date_gregorian_ur = martyrdomObj.optString("date_gregorian_ur"),
                    age_ur = martyrdomObj.optString("age_ur"),
                    location_ur = martyrdomObj.optString("location_ur"),
                    cause_ur = martyrdomObj.optString("cause_ur"),
                    burial_place_ur = martyrdomObj.optString("burial_place_ur")
                ),
                biography = chapters,
                references = refs,
                verification_status = root.optString("verification_status", "verified_historical_sources")
            )
        }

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

        private val urduMasumeenResearchAssetFiles = listOf(
            "data/masumeen_urdu_research/01_prophet_muhammad.json",
            "data/masumeen_urdu_research/02_fatimah_al_zahra.json",
            "data/masumeen_urdu_research/03_imam_ali.json",
            "data/masumeen_urdu_research/04_imam_hasan.json",
            "data/masumeen_urdu_research/05_imam_husayn.json",
            "data/masumeen_urdu_research/06_imam_zayn_al_abidin.json",
            "data/masumeen_urdu_research/07_imam_muhammad_al_baqir.json",
            "data/masumeen_urdu_research/08_imam_jafar_al_sadiq.json",
            "data/masumeen_urdu_research/09_imam_musa_al_kazim.json",
            "data/masumeen_urdu_research/10_imam_ali_al_ridha.json",
            "data/masumeen_urdu_research/11_imam_muhammad_al_jawad.json",
            "data/masumeen_urdu_research/12_imam_ali_al_hadi.json",
            "data/masumeen_urdu_research/13_imam_hasan_al_askari.json",
            "data/masumeen_urdu_research/14_imam_muhammad_al_mahdi.json"
        )
    }
}

