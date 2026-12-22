package com.example.search

import android.content.Context
import com.example.data.local.OfflineDiscoveredTopicEntity
import com.example.data.local.PendingSearchEntity
import com.example.data.local.PendingSearchStatus
import com.example.data.local.SearchDao
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SearchIndexEntity
import com.example.data.local.SearchIndexMetaEntity
import com.example.data.local.ShiaAppDatabase
import com.example.data.local.SmartDiscoveryDao
import com.example.data.repository.MohsinAliNajafiTafsirProvider
import com.example.data.repository.OfflineContentRepository
import com.example.data.repository.ShiaEventCategory
import com.example.data.repository.ShiaIslamicEventsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Offline-First Intelligent Multilingual Quran & Shia Library Search Engine backed by an
 * In-Memory Inverted + Vocabulary Index, Room SQLite FTS4, curated Quranic Topic Knowledge Base,
 * and Automatic Online Discovery & Offline Verification Queue.
 */
class UniversalSearchRepository(
    context: Context,
    private val contentRepo: OfflineContentRepository = OfflineContentRepository(context),
    private val searchDao: SearchDao = ShiaAppDatabase.getInstance(context).searchDao(),
    private val smartDiscoveryDao: SmartDiscoveryDao = ShiaAppDatabase.getInstance(context).smartDiscoveryDao()
) {
    private val appContext = context.applicationContext
    private val onlineDiscoveryEngine by lazy { OnlineQuranDiscoveryEngine(appContext, contentRepo) }

    val popularQueries: List<SearchSuggestionItem>
        get() = POPULAR_QUERIES

    private val phraseCompletionCatalog: List<SearchSuggestionItem> = listOf(
        SearchSuggestionItem("Shahadat", "Martyrdom, witness & Karbala records", true),
        SearchSuggestionItem("Shahadat-e-Imam Hussain", "10 Muharram Ashura & Karbala", true),
        SearchSuggestionItem("Shahadat-e-Imam Ali", "21 Ramadan Masjid-e-Kufa", true),
        SearchSuggestionItem("Shuhada-e-Karbala", "Companions & Ahlul Bayt in Karbala", true),
        SearchSuggestionItem("Dua for forgiveness", "Dua Kumayl, Tawassul, Abu Hamza", true),
        SearchSuggestionItem("Dua for parents", "Quran & Mafatih supplications for parents", true),
        SearchSuggestionItem("Dua for protection", "Ayat al-Kursi, Hirz & refuge prayers", true),
        SearchSuggestionItem("Dua for health", "Shifa & recovery supplications", true),
        SearchSuggestionItem("Dua for rizq", "Sustenance, barakah & debt relief", true),
        SearchSuggestionItem("Biography of Imam Ali (ع)", "1st Imam • Birth, Caliphate & Nahj al-Balaghah", true),
        SearchSuggestionItem("Shahadat of Imam Ali (ع)", "Ibn Muljam attack & Najaf shrine", true),
        SearchSuggestionItem("Duas narrated from Imam Ali (ع)", "Dua Kumayl, Dua Sabah & Munajat", true),
        SearchSuggestionItem("Ziyarat of Imam Ali (ع)", "Ziyarat Aminullah & Najaf Ziyarat", true),
        SearchSuggestionItem("Famous sayings of Imam Ali (ع)", "Hadith & Nahj al-Balaghah wisdom", true),
        SearchSuggestionItem("Pareshani door karne ki dua", "Relief from distress, hardship & worry", true),
        SearchSuggestionItem("Allah se madad", "Seeking divine help & reliance on Allah", true),
        SearchSuggestionItem("Namaz Fajr", "Obligatory morning prayer steps & Niyyat", true),
        SearchSuggestionItem("Namaz Shab", "Midnight recommended prayer (11 Rakats)", true),
        SearchSuggestionItem("Ziyarat Ashura", "Salutation to Imam Hussain (ع)", true),
        SearchSuggestionItem("Dua Tawassul", "Supplication through the 14 Masumeen (ع)", true),
        SearchSuggestionItem("Hadith-e-Kisa", "Tradition of the Cloak (حدیثِ کساء)", true),
        SearchSuggestionItem("14 Masumeen", "Complete biographies & Hadith of Infallibles", true),
        SearchSuggestionItem("Safar mein roza?", "مسافر کے روزے کا حکم • Verified Masala (Page 321)", true),
        SearchSuggestionItem("Musafir ka roza", "حکمِ روزہ در سفر • توضیح المسائل", true),
        SearchSuggestionItem("Agar safar mein hon tu roza rakh sakty hain?", "Natural language Fiqh search • Verified Masala", true),
        SearchSuggestionItem("سفر میں روزہ رکھ سکتے ہیں؟", "مسافر کے روزوں کے احکام • مسئلہ ۱۷۲۳", true),
        SearchSuggestionItem("احکام تقلید", "توضیح المسائل • مسائل ۱ تا ۱۴ (PDF صفحہ ۱۶)", true)
    )

    private val normalizedPhraseCatalog: List<Pair<SearchSuggestionItem, String>> by lazy {
        phraseCompletionCatalog.map { item ->
            item to SearchTextNormalizer.normalizeForSearch(item.text)
        }
    }

    fun observeHistory(): Flow<List<SearchHistoryRecord>> =
        searchDao.observeHistory().map { list ->
            list.map {
                SearchHistoryRecord(
                    query = it.query,
                    isFavorite = it.isFavorite,
                    lastSearchedAt = it.lastSearchedAt
                )
            }
        }

    suspend fun recordSearchQuery(rawQuery: String) = withContext(Dispatchers.IO) {
        val clean = rawQuery.trim()
        if (clean.length < 2) return@withContext
        val existing = searchDao.getHistoryItem(clean)
        searchDao.upsertHistory(
            SearchHistoryEntity(
                query = clean,
                normalizedQuery = SearchTextNormalizer.normalizeForSearch(clean),
                isFavorite = existing?.isFavorite ?: false,
                lastSearchedAt = System.currentTimeMillis(),
                hitCount = (existing?.hitCount ?: 0) + 1
            )
        )
    }

    suspend fun toggleFavoriteHistory(query: String) = withContext(Dispatchers.IO) {
        val existing = searchDao.getHistoryItem(query) ?: return@withContext
        searchDao.setFavorite(query, !existing.isFavorite)
    }

    suspend fun deleteHistoryItem(query: String) = withContext(Dispatchers.IO) {
        searchDao.deleteHistoryItem(query)
    }

    suspend fun clearSearchHistory(keepFavorites: Boolean = true) = withContext(Dispatchers.IO) {
        if (keepFavorites) {
            searchDao.clearNonFavoriteHistory()
        } else {
            searchDao.clearAllHistory()
        }
    }

    fun observePendingQueue(): Flow<List<PendingSearchRecord>> =
        smartDiscoveryDao.observePendingQueue().map { list ->
            list.filterNot { it.userDismissed }.map {
                PendingSearchRecord(
                    normalizedQuery = it.normalizedQuery,
                    originalQuery = it.originalQuery,
                    status = it.status,
                    resultCount = it.resultCount,
                    sourceSummary = it.sourceSummary,
                    createdAtMillis = it.createdAtMillis,
                    errorMessage = it.errorMessage
                )
            }
        }

    fun observeDiscoveredTopicsCount(): Flow<Int> =
        smartDiscoveryDao.observeDiscoveredTopics().map { it.size }

    fun observeNextUnreviewedTopic(): Flow<UnreviewedTopicReview?> =
        smartDiscoveryDao.observeNextUnreviewedTopic().map { entity ->
            entity?.let {
                val refs = OnlineQuranDiscoveryEngine.parseVerifiedRefsJson(it.verifiedReferencesJson)
                UnreviewedTopicReview(
                    normalizedQuery = it.normalizedQuery,
                    originalQuery = it.originalQuery,
                    displayTitleEn = it.displayTitleEn,
                    displayTitleUr = it.displayTitleUr,
                    verseCount = refs.size,
                    isDirectQuranMention = it.isDirectQuranMention,
                    mentionNoteUr = it.mentionNoteUr,
                    availableTranslations = "Arabic Mushaf • Urdu Translation • English Translation • Offline Tafseer",
                    sourceLabel = it.sourcesUsed
                )
            }
        }

    /**
     * Step 2 & Step 4 of Smart Offline-Online Discovery:
     * - If already cached offline in Room, returns SAVED_OFFLINE without duplicate downloads.
     * - If offline, persists into `pending_search_queue` and schedules WorkManager for when network returns.
     * - If online, immediately queries trusted APIs, verifies against local Mushaf, and saves to Room.
     */
    suspend fun enqueueOrDiscoverOnline(
        rawQuery: String,
        preferredLanguage: String,
        isOnline: Boolean,
        forceOnline: Boolean = false
    ): SearchSyncStatus = withContext(Dispatchers.IO) {
        val clean = rawQuery.trim()
        val norm = SearchTextNormalizer.normalizeForSearch(clean)
        if (clean.length < 2 || norm.isBlank()) return@withContext SearchSyncStatus.AVAILABLE_OFFLINE

        val alreadySaved = smartDiscoveryDao.getDiscoveredTopic(norm)
        if (alreadySaved != null && !forceOnline) {
            return@withContext SearchSyncStatus.SAVED_OFFLINE
        }

        val existingPending = smartDiscoveryDao.getPendingSearch(norm)
        val initialStatus = if (isOnline) PendingSearchStatus.SEARCHING_ONLINE else PendingSearchStatus.WAITING_FOR_INTERNET
        smartDiscoveryDao.upsertPendingSearch(
            PendingSearchEntity(
                normalizedQuery = norm,
                originalQuery = clean,
                createdAtMillis = existingPending?.createdAtMillis ?: System.currentTimeMillis(),
                preferredLanguage = preferredLanguage.ifBlank { "URDU" },
                contentType = "QURAN_TOPIC",
                status = initialStatus,
                retryCount = if (forceOnline) 0 else (existingPending?.retryCount ?: 0),
                lastAttemptMillis = System.currentTimeMillis(),
                userConfirmed = false,
                userDismissed = false
            )
        )

        if (!isOnline) {
            PendingSearchSyncScheduler.enqueueWhenConnected(appContext)
            PendingSearchSyncScheduler.schedulePeriodicSafetySync(appContext)
            return@withContext SearchSyncStatus.WAITING_FOR_INTERNET
        }

        // Online right now: discover, verify against local authentic Mushaf, and persist offline
        val outcome = runCatching {
            onlineDiscoveryEngine.discoverVerifyAndSave(
                originalQuery = clean,
                normalizedQuery = norm,
                preferredLanguage = preferredLanguage
            )
        }.getOrElse { err ->
            OnlineDiscoveryOutcome(success = false, errorMessage = err.localizedMessage ?: "Sync error")
        }

        if (outcome.success) {
            invalidateDiscoveredTopicsAndQueryCache()
            SearchSyncStatus.SAVED_OFFLINE
        } else {
            smartDiscoveryDao.updatePendingStatus(
                normalizedQuery = norm,
                status = PendingSearchStatus.WAITING_FOR_INTERNET,
                attemptMillis = System.currentTimeMillis(),
                retryCount = (existingPending?.retryCount ?: 0) + 1,
                errorMessage = outcome.errorMessage
            )
            PendingSearchSyncScheduler.enqueueWhenConnected(appContext)
            SearchSyncStatus.WAITING_FOR_INTERNET
        }
    }

    suspend fun confirmDiscoveredTopic(normalizedQuery: String) = withContext(Dispatchers.IO) {
        smartDiscoveryDao.updateTopicReview(normalizedQuery, confirmed = true)
        smartDiscoveryDao.updatePendingUserFeedback(
            normalizedQuery = normalizedQuery,
            status = PendingSearchStatus.CONFIRMED,
            confirmed = true,
            dismissed = true
        )
        invalidateDiscoveredTopicsAndQueryCache()
    }

    suspend fun rejectDiscoveredTopicForRefinement(normalizedQuery: String) = withContext(Dispatchers.IO) {
        smartDiscoveryDao.updateTopicReview(normalizedQuery, confirmed = false)
        smartDiscoveryDao.updatePendingUserFeedback(
            normalizedQuery = normalizedQuery,
            status = PendingSearchStatus.NEEDS_REFINEMENT,
            confirmed = false,
            dismissed = true
        )
        invalidateDiscoveredTopicsAndQueryCache()
    }

    suspend fun dismissPendingSearch(normalizedQuery: String) = withContext(Dispatchers.IO) {
        smartDiscoveryDao.deletePendingSearch(normalizedQuery)
    }

    suspend fun prewarmSearchIndex(): Int {
        return ensureMemoryIndexReady().allDocs.size
    }

    fun isMemoryIndexWarm(): Boolean {
        val mem = cachedMemoryIndex
        return mem != null && mem.allDocs.size > 6400
    }

    suspend fun getExistingIndexCountFast(): Int = withContext(Dispatchers.IO) {
        val mem = cachedMemoryIndex
        if (mem != null && mem.allDocs.size > 6400) {
            return@withContext mem.allDocs.size
        }
        val existingMeta = searchDao.getMeta()
        val existingCount = searchDao.countDocuments()
        if (existingMeta != null && existingCount > 6400 &&
            existingMeta.contentHash.startsWith("v5_114_6236_")
        ) {
            verifiedIndexedHash = existingMeta.contentHash
            verifiedIndexedCount = existingCount
            existingCount
        } else {
            0
        }
    }

    /**
     * Builds or returns the instant In-Memory Inverted & Vocabulary Search Index.
     * Runs independently of Room FTS4 disk writes so searches never block or time out.
     */
    private suspend fun ensureMemoryIndexReady(): InMemorySearchIndex = memoryMutex.withLock {
        val current = cachedMemoryIndex
        if (current != null && current.allDocs.size > 6400) {
            return@withLock current
        }
        withContext(Dispatchers.Default) {
            buildInMemoryIndexInternal().also { built ->
                cachedMemoryIndex = built
                verifiedIndexedHash = built.fingerprint
                verifiedIndexedCount = built.allDocs.size
            }
        }
    }

    /**
     * Ensures both the In-Memory Search Index and Room FTS4 index are up to date.
     * In-memory index is made available immediately before Room persistence runs.
     */
    suspend fun ensureIndexBuilt(): Int {
        val memIndex = ensureMemoryIndexReady()
        indexMutex.withLock {
            withContext(Dispatchers.IO) {
                val existingMeta = searchDao.getMeta()
                val existingCount = searchDao.countDocuments()
                val docCount = memIndex.allDocs.size
                if (existingMeta != null &&
                    existingMeta.contentHash == memIndex.fingerprint &&
                    existingCount == docCount
                ) {
                    verifiedIndexedHash = memIndex.fingerprint
                    verifiedIndexedCount = existingCount
                    return@withContext existingCount
                }

                val entities = memIndex.allDocs.map { it.toEntity() }
                val meta = SearchIndexMetaEntity(
                    metaId = "singleton",
                    contentHash = memIndex.fingerprint,
                    documentCount = entities.size,
                    indexedAtMillis = System.currentTimeMillis()
                )
                searchDao.replaceAllDocumentsAndMeta(entities, meta)
                verifiedIndexedHash = memIndex.fingerprint
                verifiedIndexedCount = entities.size
                entities.size
            }
        }
        return memIndex.allDocs.size
    }

    private suspend fun buildInMemoryIndexInternal(): InMemorySearchIndex {
        val surahs = contentRepo.getQuranSurahs()
        val duaZiarat = contentRepo.getDuaZiaratEntries()
        val amalNamaz = contentRepo.getAmalNamazCatalog()
        val biographies = contentRepo.getMasumeenBiographies()
        val events = ShiaIslamicEventsRepository.allEvents

        val fingerprint = buildContentFingerprint(
            surahs = surahs,
            duaZiarat = duaZiarat,
            namazGuides = amalNamaz.namazGuides,
            amalList = amalNamaz.amalList,
            biographies = biographies,
            eventsCount = events.size,
            occasionsCount = amalNamaz.occasions.size
        )

        val indexedDocsMap = LinkedHashMap<String, IndexedDoc>(9500)
        // Transient token interning pool so shared Arabic/Urdu/English words reuse a single String instance
        val tokenPool = HashMap<String, String>(32768)

        fun addDoc(doc: IndexedDoc) {
            if (!indexedDocsMap.containsKey(doc.docKey)) {
                indexedDocsMap[doc.docKey] = doc
            }
        }

        // 1. Complete Quran: Surah metadata + all 6,236 Ayahs
        for (surah in surahs) {
            addDoc(
                buildDoc(
                    docKey = "surah_meta_${surah.number}",
                    category = SearchCategory.QURAN_AYAT,
                    titleEn = "Surah ${surah.number}: ${surah.englishName} (${surah.englishMeaning})",
                    titleAr = surah.arabicName,
                    titleUr = "سورہ ${surah.englishName}",
                    bodyText = "Surah ${surah.englishName} • ${surah.revelationType} • ${surah.ayahCount} Ayahs • ${surah.englishMeaning}",
                    arabicText = surah.arabicName,
                    urduTranslation = "سورہ ${surah.englishName} • ${surah.ayahCount} آیات",
                    englishTranslation = "${surah.englishName} (${surah.englishMeaning}) — ${surah.revelationType}",
                    referenceLabel = "Quran Surah ${surah.number} • ${surah.ayahCount} Ayahs",
                    targetType = "QURAN_AYAT",
                    targetId = surah.number.toString(),
                    targetSubIndex = 1,
                    targetSectionKey = "SURAH_META"
                )
            )

            for (ayah in surah.ayahs) {
                val specificTafsir = MohsinAliNajafiTafsirProvider.getAllSpecificTafasirForSearch(surah.number, ayah.number)
                val topicKeywords = QuranTopicKnowledgeBase.verseTopicSearchKeywords["${surah.number}_${ayah.number}"].orEmpty()
                val combinedBody = buildString(ayah.arabic.length + ayah.translation.length + ayah.urduTranslation.length + topicKeywords.length + 32) {
                    append(ayah.arabic)
                    if (ayah.translation.isNotBlank()) append(" — ").append(ayah.translation)
                    if (ayah.urduTranslation.isNotBlank()) append(" — ").append(ayah.urduTranslation)
                    if (ayah.transliteration.isNotBlank()) append(" (").append(ayah.transliteration).append(")")
                    if (topicKeywords.isNotBlank()) append(" — ").append(topicKeywords)
                    if (specificTafsir.isNotBlank()) append(" — ").append(specificTafsir)
                }
                addDoc(
                    buildDoc(
                        docKey = "quran_${surah.number}_${ayah.number}",
                        category = SearchCategory.QURAN_AYAT,
                        titleEn = "${surah.englishName} (${surah.number}:${ayah.number})",
                        titleAr = "${surah.arabicName} (${ayah.number})",
                        titleUr = "${surah.englishName} آیت ${ayah.number}",
                        bodyText = combinedBody,
                        arabicText = ayah.arabic,
                        urduTranslation = ayah.urduTranslation,
                        englishTranslation = ayah.translation,
                        referenceLabel = "Quran ${surah.number}:${ayah.number} • Surah ${surah.englishName}",
                        targetType = "QURAN_AYAT",
                        targetId = surah.number.toString(),
                        targetSubIndex = ayah.number,
                        targetSectionKey = "AYAH",
                        tokenPool = tokenPool
                    )
                )
            }
        }

        // 2 & 3. All Duas & Ziyarat (overview + every verse/section)
        for (entry in duaZiarat) {
            val cat = if (entry.type.equals("ZIARAT", ignoreCase = true)) {
                SearchCategory.ZIARAT
            } else {
                SearchCategory.DUAS
            }
            val urduRef = entry.urduSource.ifBlank { entry.source }
            val urduSummary = listOf(entry.urduTitle, entry.urduOccasion, entry.urduDescription, urduRef)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            addDoc(
                buildDoc(
                    docKey = "dz_summary_${entry.id}",
                    category = cat,
                    titleEn = entry.title,
                    titleAr = entry.arabicTitle,
                    titleUr = entry.urduTitle,
                    bodyText = "${entry.title} ${entry.urduTitle} ${entry.arabicTitle} • ${entry.occasion} • ${entry.description} • $urduSummary",
                    arabicText = entry.arabicTitle,
                    urduTranslation = urduSummary.ifBlank { entry.urduTitle },
                    englishTranslation = "${entry.occasion} • ${entry.source}".trim(' ', '•'),
                    referenceLabel = urduRef.ifBlank { entry.occasion },
                    targetType = "DUA_ZIARAT",
                    targetId = entry.id,
                    targetSubIndex = 0,
                    targetSectionKey = "SUMMARY"
                )
            )

            // Batch Dua/Ziyarat verses into memory-efficient chunks (8 verses per doc)
            // so all 150+ Duas remain 100% searchable offline without exhausting JVM heap.
            val verseChunkSize = 8
            var chunkStart = 0
            while (chunkStart < entry.verses.size) {
                val chunkEnd = minOf(chunkStart + verseChunkSize, entry.verses.size)
                val chunkVerses = entry.verses.subList(chunkStart, chunkEnd)
                val arabicJoined = chunkVerses.mapNotNull { it.arabic.takeIf { s -> s.isNotBlank() } }.joinToString(" ")
                val enJoined = chunkVerses.mapNotNull { v ->
                    v.translation.takeUnless { it.isBlank() || it.equals("Coming Soon", true) }
                }.joinToString(" ")
                val urJoined = chunkVerses.mapNotNull { v ->
                    v.urduTranslation.takeUnless { it.isBlank() || it.equals("Coming Soon", true) }
                }.joinToString(" ")
                val translitJoined = chunkVerses.mapNotNull { it.transliteration.takeIf { s -> s.isNotBlank() } }.joinToString(" ")

                val body = buildString(arabicJoined.length + enJoined.length + urJoined.length + 32) {
                    if (arabicJoined.isNotBlank()) append(arabicJoined)
                    if (enJoined.isNotBlank()) append(" — ").append(enJoined)
                    if (urJoined.isNotBlank()) append(" — ").append(urJoined)
                    if (translitJoined.isNotBlank()) append(" (").append(translitJoined).append(")")
                }
                addDoc(
                    buildDoc(
                        docKey = "dz_${entry.id}_v_$chunkStart",
                        category = cat,
                        titleEn = "${entry.title} — Section ${chunkStart + 1}",
                        titleAr = entry.arabicTitle,
                        titleUr = "${entry.urduTitle.ifBlank { entry.title }} • حصہ ${chunkStart + 1}",
                        bodyText = body,
                        arabicText = arabicJoined.take(420),
                        urduTranslation = urJoined.take(420),
                        englishTranslation = enJoined.take(420),
                        referenceLabel = "${entry.title} • Paragraph ${chunkStart + 1} (${entry.source})",
                        targetType = "DUA_ZIARAT",
                        targetId = entry.id,
                        targetSubIndex = chunkStart,
                        targetSectionKey = "VERSE",
                        tokenPool = tokenPool
                    )
                )
                chunkStart = chunkEnd
            }

            // Index "Urdu Translation 2" paragraphs for Duas that carry a second Urdu translation
            if (com.example.data.repository.DuaUrduTranslationRepository.hasSecondUrduTranslation(entry.id)) {
                val structuredUr2 = com.example.data.repository.DuaUrduTranslationRepository.getStructuredUrduForEntry(appContext, entry.id)
                if (structuredUr2 != null && structuredUr2.paragraphs.isNotEmpty()) {
                    val paraChunkSize = 6
                    var pStart = 0
                    while (pStart < structuredUr2.paragraphs.size) {
                        val pEnd = minOf(pStart + paraChunkSize, structuredUr2.paragraphs.size)
                        val chunkParas = structuredUr2.paragraphs.subList(pStart, pEnd)
                        val ur2Joined = chunkParas.joinToString(" ") { it.text }
                        addDoc(
                            buildDoc(
                                docKey = "dz_${entry.id}_ur2_$pStart",
                                category = cat,
                                titleEn = "${entry.title} — Urdu Translation 2",
                                titleAr = entry.arabicTitle,
                                titleUr = "${entry.urduTitle.ifBlank { entry.title }} • اردو ترجمہ 2",
                                bodyText = "${entry.title} ${entry.urduTitle} Urdu Translation 2 اردو ترجمہ 2 — $ur2Joined",
                                arabicText = entry.arabicTitle,
                                urduTranslation = ur2Joined.take(420),
                                englishTranslation = "Urdu Translation 2 • ${entry.title}",
                                referenceLabel = "${entry.title} • Urdu Translation 2 (${entry.source})",
                                targetType = "DUA_ZIARAT",
                                targetId = entry.id,
                                targetSubIndex = pStart,
                                targetSectionKey = "URDU_2",
                                tokenPool = tokenPool
                            )
                        )
                        pStart = pEnd
                    }
                }
            }
        }

        // 4. All Namaz Guides (overview + steps)
        for (guide in amalNamaz.namazGuides) {
            val extraNotes = (guide.fiqhNotes + guide.commonMistakes).joinToString(" • ")
            val overviewBody = listOf(
                guide.title,
                guide.urduTitle,
                guide.arabicTitle,
                guide.rakats,
                guide.summary,
                guide.urduSummary,
                guide.niyyatArabic,
                guide.niyyatUrdu,
                guide.niyyatEnglish,
                guide.bestTime,
                guide.importance,
                extraNotes
            ).filter { it.isNotBlank() && !it.equals("Coming Soon", true) }.joinToString(" — ")

            addDoc(
                buildDoc(
                    docKey = "namaz_summary_${guide.id}",
                    category = SearchCategory.NAMAZ,
                    titleEn = guide.title,
                    titleAr = guide.arabicTitle,
                    titleUr = guide.urduTitle.ifBlank { guide.title },
                    bodyText = overviewBody,
                    arabicText = guide.niyyatArabic,
                    urduTranslation = guide.urduSummary.ifBlank { guide.niyyatUrdu },
                    englishTranslation = guide.summary.ifBlank { guide.niyyatEnglish },
                    referenceLabel = "${guide.category} • ${guide.rakats}",
                    targetType = "NAMAZ",
                    targetId = guide.id,
                    targetSubIndex = -1,
                    targetSectionKey = "OVERVIEW"
                )
            )

            guide.steps.forEachIndexed { idx, step ->
                val cleanEn = step.translation.takeUnless { it.equals("Coming Soon", true) }.orEmpty()
                val cleanUr = step.urduTranslation.takeUnless { it.equals("Coming Soon", true) }.orEmpty()
                val stepBody = listOf(
                    step.title,
                    step.urduTitle,
                    step.rulingType,
                    step.instruction,
                    step.urduInstruction,
                    step.arabic,
                    step.transliteration,
                    cleanEn,
                    cleanUr
                ).filter { it.isNotBlank() && !it.equals("Coming Soon", true) }.joinToString(" — ")

                addDoc(
                    buildDoc(
                        docKey = "namaz_${guide.id}_step_${step.stepNumber}",
                        category = SearchCategory.NAMAZ,
                        titleEn = "${guide.title}: Step ${step.stepNumber} (${step.title})",
                        titleAr = guide.arabicTitle,
                        titleUr = "${guide.urduTitle} — مرحلہ ${step.stepNumber}: ${step.urduTitle}",
                        bodyText = stepBody,
                        arabicText = step.arabic,
                        urduTranslation = listOf(step.urduInstruction, cleanUr).filter { it.isNotBlank() }.joinToString(" — "),
                        englishTranslation = listOf(step.instruction, cleanEn).filter { it.isNotBlank() }.joinToString(" — "),
                        referenceLabel = "${guide.title} • Step ${step.stepNumber} (${step.rulingType})",
                        targetType = "NAMAZ",
                        targetId = guide.id,
                        targetSubIndex = idx,
                        targetSectionKey = "STEP"
                    )
                )
            }
        }

        // 5. All Amaal: Existing Amaal guides + Extracted 15-page Tozih ul Masail PDF Index
        for (amal in amalNamaz.amalList) {
            val overviewUrdu = listOf(
                amal.urduTiming,
                amal.urduDescription,
                amal.urduHowToPerform,
                amal.urduWhyPerform
            ).filter { it.isNotBlank() && !it.equals("Coming Soon", true) }.joinToString(" — ")

            addDoc(
                buildDoc(
                    docKey = "amal_summary_${amal.id}",
                    category = SearchCategory.AMAAL,
                    titleEn = amal.title,
                    titleAr = amal.arabicTitle,
                    titleUr = amal.urduTitle,
                    bodyText = "${amal.title} • ${amal.timing} • ${amal.description} • $overviewUrdu • ${amal.source}",
                    arabicText = amal.arabicTitle,
                    urduTranslation = overviewUrdu,
                    englishTranslation = amal.description,
                    referenceLabel = "${amal.category} • ${amal.urduTiming.ifBlank { amal.timing }}",
                    targetType = "AMAAL",
                    targetId = amal.id,
                    targetSubIndex = -1,
                    targetSectionKey = "OVERVIEW",
                    tokenPool = tokenPool
                )
            )
            amal.items.forEachIndexed { idx, item ->
                val cleanEn = item.translation.takeUnless { it.equals("Coming Soon", true) }.orEmpty()
                val cleanUr = item.urduTranslation.takeUnless { it.equals("Coming Soon", true) }.orEmpty()
                val itemBody = listOf(
                    item.heading,
                    item.urduHeading,
                    item.instruction,
                    item.urduInstruction,
                    item.urduWhyPerform,
                    item.arabic,
                    item.transliteration,
                    cleanEn,
                    cleanUr
                ).filter { it.isNotBlank() && !it.equals("Coming Soon", true) }.joinToString(" — ")

                addDoc(
                    buildDoc(
                        docKey = "amal_${amal.id}_item_$idx",
                        category = SearchCategory.AMAAL,
                        titleEn = "${amal.title}: ${item.heading}",
                        titleAr = amal.arabicTitle,
                        titleUr = "${amal.urduTitle.ifBlank { amal.title }} • ${item.urduHeading}",
                        bodyText = itemBody,
                        arabicText = item.arabic,
                        urduTranslation = listOf(item.urduInstruction, item.urduWhyPerform, cleanUr).filter { it.isNotBlank() }.joinToString(" — "),
                        englishTranslation = listOf(item.instruction, cleanEn).filter { it.isNotBlank() }.joinToString(" — "),
                        referenceLabel = "${amal.urduTitle.ifBlank { amal.title }} • عمل ${idx + 1} (${amal.source})",
                        targetType = "AMAAL",
                        targetId = amal.id,
                        targetSubIndex = idx,
                        targetSectionKey = "ITEM",
                        tokenPool = tokenPool
                    )
                )
            }
        }

        val amalTozihItems = com.example.data.AmalTozihRepository.loadAllItems(appContext)
        for (item in amalTozihItems) {
            addDoc(
                buildDoc(
                    docKey = "amal_tozih_${item.id}",
                    category = SearchCategory.AMAAL,
                    titleEn = item.question,
                    titleAr = "",
                    titleUr = "عنوان: ${item.title}",
                    bodyText = "${item.title} — ${item.question} — ${item.answer} — صفحہ ${item.pdfPageNumber}",
                    arabicText = "",
                    urduTranslation = item.answer,
                    englishTranslation = "PDF Page ${item.pdfPageNumber} • ${item.category}",
                    referenceLabel = "PDF صفحہ نمبر ${item.pdfPageNumber}",
                    targetType = "AMAL_PDF_PAGE",
                    targetId = item.id,
                    targetSubIndex = item.pdfPageNumber,
                    targetSectionKey = item.title,
                    tokenPool = tokenPool
                )
            )
        }

        // 5b. Verified Islamic Masail (Ayatollah Sayyid Ali al-Sistani — Tozih ul Masail & authenticated rulings)
        val verifiedMasail = com.example.data.VerifiedMasailRepository.loadAllVerifiedMasail(appContext)
        for (masala in verifiedMasail) {
            addDoc(
                buildDoc(
                    docKey = "verified_masala_${masala.id}",
                    category = SearchCategory.MASAIL,
                    titleEn = masala.originalQuestion,
                    titleAr = "",
                    titleUr = "${masala.chapter} • ${masala.masalaNumber}",
                    bodyText = "${masala.chapter} — ${masala.masalaNumber} — ${masala.originalQuestion} — ${masala.verifiedAnswer} — ${masala.searchAliases} — ${masala.bookName} — صفحہ ${masala.pageNumber}",
                    arabicText = "",
                    urduTranslation = masala.verifiedAnswer,
                    englishTranslation = "${masala.bookName} • ${masala.sourceName} • PDF Page ${masala.pageNumber}",
                    referenceLabel = "${masala.masalaNumber} • PDF صفحہ ${masala.pageNumber} (${masala.verificationStatus})",
                    targetType = "VERIFIED_MASALA",
                    targetId = masala.id,
                    targetSubIndex = masala.pageNumber,
                    targetSectionKey = masala.chapter,
                    tokenPool = tokenPool
                )
            )
        }

        // 6 & 7. 14 Masumeen Biographies + Historical Events + Teachings + Hadith
        for (bio in biographies) {
            val aliases = (bio.titles + bio.kunyat + bio.famous_names + listOf(
                bio.name_en,
                bio.name_ur,
                bio.name_ar,
                bio.burial_shrine.english,
                bio.burial_shrine.urdu
            )).joinToString(" • ")

            addDoc(
                buildDoc(
                    docKey = "masum_${bio.order}_bio",
                    category = SearchCategory.MASUMEEN,
                    titleEn = "${bio.order}. ${bio.name_en} (${bio.respectful_title})",
                    titleAr = bio.name_ar,
                    titleUr = bio.name_ur,
                    bodyText = "$aliases — Father: ${bio.father.name_en} • Mother: ${bio.mother.name_en} — Birth: ${bio.birth.date_hijri} (${bio.birth.place_en}) — ${bio.biography.english} — ${bio.biography.urdu} — ${bio.biography.arabic}",
                    arabicText = bio.biography.arabic,
                    urduTranslation = bio.biography.urdu,
                    englishTranslation = bio.biography.english,
                    referenceLabel = bio.sources.firstOrNull() ?: "14 Masumeen Biography",
                    targetType = "MASUM_BIO",
                    targetId = bio.order.toString(),
                    targetSubIndex = 0,
                    targetSectionKey = "bio"
                )
            )

            addDoc(
                buildDoc(
                    docKey = "masum_${bio.order}_childhood_character",
                    category = SearchCategory.MASUMEEN,
                    titleEn = "${bio.name_en}: Early Life & Character",
                    titleAr = bio.name_ar,
                    titleUr = "${bio.name_ur} — سیرت و کردار",
                    bodyText = "${bio.childhood.english} ${bio.childhood.urdu} — ${bio.education.english} ${bio.education.urdu} — ${bio.character.english} ${bio.character.urdu} — ${bio.family_life.english}",
                    urduTranslation = "${bio.childhood.urdu} ${bio.character.urdu}".trim(),
                    englishTranslation = "${bio.childhood.english} ${bio.character.english}".trim(),
                    referenceLabel = "${bio.name_en} • Childhood & Character",
                    targetType = "MASUM_BIO",
                    targetId = bio.order.toString(),
                    targetSubIndex = 0,
                    targetSectionKey = "character"
                )
            )

            addDoc(
                buildDoc(
                    docKey = "masum_${bio.order}_martyrdom",
                    category = SearchCategory.MASUMEEN,
                    titleEn = "Martyrdom / Wafat of ${bio.name_en}",
                    titleAr = bio.name_ar,
                    titleUr = "شہادت / وصال: ${bio.name_ur}",
                    bodyText = "${bio.death.date_hijri} (${bio.death.date_gregorian}) at ${bio.death.place_en} — Cause: ${bio.death.cause_en} (${bio.death.cause_ur}) — Shrine: ${bio.burial_shrine.english} — ${bio.martyrdom.english} — ${bio.martyrdom.urdu}",
                    urduTranslation = bio.martyrdom.urdu,
                    englishTranslation = bio.martyrdom.english,
                    referenceLabel = "${bio.death.date_hijri} • ${bio.burial_shrine.english}",
                    targetType = "MASUM_BIO",
                    targetId = bio.order.toString(),
                    targetSubIndex = 0,
                    targetSectionKey = "martyrdom"
                )
            )

            bio.historical_events.forEachIndexed { idx, ev ->
                addDoc(
                    buildDoc(
                        docKey = "masum_${bio.order}_hist_$idx",
                        category = SearchCategory.MASUMEEN,
                        titleEn = "${bio.name_en}: ${ev.title_en}",
                        titleAr = bio.name_ar,
                        titleUr = "${bio.name_ur} — ${ev.title_ur}",
                        bodyText = "${ev.title_en} — ${ev.description_en} — ${ev.title_ur} — ${ev.description_ur}",
                        urduTranslation = "${ev.title_ur}: ${ev.description_ur}",
                        englishTranslation = "${ev.title_en}: ${ev.description_en}",
                        referenceLabel = "${bio.name_en} • Historical Event",
                        targetType = "MASUM_BIO",
                        targetId = bio.order.toString(),
                        targetSubIndex = idx,
                        targetSectionKey = "events"
                    )
                )
            }

            bio.teachings.forEachIndexed { idx, teach ->
                addDoc(
                    buildDoc(
                        docKey = "masum_${bio.order}_teach_$idx",
                        category = SearchCategory.HADITH,
                        titleEn = "Teaching of ${bio.name_en}",
                        titleAr = bio.name_ar,
                        titleUr = "تعلیماتِ ${bio.name_ur}",
                        bodyText = "${teach.english} — ${teach.urdu}",
                        urduTranslation = teach.urdu,
                        englishTranslation = teach.english,
                        referenceLabel = "${bio.name_en} • Teachings",
                        targetType = "MASUM_BIO",
                        targetId = bio.order.toString(),
                        targetSubIndex = idx,
                        targetSectionKey = "teachings"
                    )
                )
            }

            bio.famous_hadith.forEachIndexed { idx, h ->
                addDoc(
                    buildDoc(
                        docKey = "masum_${bio.order}_hadith_$idx",
                        category = SearchCategory.HADITH,
                        titleEn = "Hadith from ${bio.name_en}",
                        titleAr = bio.name_ar,
                        titleUr = "حدیثِ ${bio.name_ur}",
                        bodyText = "${h.arabic} — ${h.english} — ${h.urdu}",
                        arabicText = h.arabic,
                        urduTranslation = h.urdu,
                        englishTranslation = h.english,
                        referenceLabel = "${bio.name_en} • ${h.reference}",
                        targetType = "MASUM_BIO",
                        targetId = bio.order.toString(),
                        targetSubIndex = idx,
                        targetSectionKey = "hadith"
                    )
                )
            }

            bio.sermons_duas_verses.forEachIndexed { idx, item ->
                addDoc(
                    buildDoc(
                        docKey = "masum_${bio.order}_sermon_$idx",
                        category = SearchCategory.MASUMEEN,
                        titleEn = "${bio.name_en}: ${item.title_en}",
                        titleAr = bio.name_ar,
                        titleUr = "${bio.name_ur} — ${item.title_ur}",
                        bodyText = "${item.title_en} — ${item.description_en} — ${item.title_ur} — ${item.description_ur}",
                        urduTranslation = item.description_ur,
                        englishTranslation = item.description_en,
                        referenceLabel = "${bio.name_en} • Sermons & Supplications",
                        targetType = "MASUM_BIO",
                        targetId = bio.order.toString(),
                        targetSubIndex = idx,
                        targetSectionKey = "sermons"
                    )
                )
            }
        }

        // 8. Shuhada-e-Karbala & Islamic Calendar Events
        for (ev in events) {
            val cat = if (ev.category == ShiaEventCategory.SHUHADA_KARBALA) {
                SearchCategory.SHUHADA_KARBALA
            } else {
                SearchCategory.ISLAMIC_CALENDAR
            }
            val body = listOf(
                ev.personalityNameEn,
                ev.personalityNameUr,
                ev.personalityNameAr,
                ev.hijriDateFormattedEn(),
                ev.hijriDateFormattedUr(),
                ev.hijriYearText,
                ev.shortBiographyEn,
                ev.shortBiographyUr,
                ev.historicalInfoEn,
                ev.historicalInfoUr,
                ev.referenceSources
            ).filter { it.isNotBlank() }.joinToString(" — ")

            addDoc(
                buildDoc(
                    docKey = "event_${ev.id}",
                    category = cat,
                    titleEn = ev.personalityNameEn,
                    titleAr = ev.personalityNameAr,
                    titleUr = ev.personalityNameUr,
                    bodyText = body,
                    urduTranslation = ev.shortBiographyUr.ifBlank { ev.historicalInfoUr },
                    englishTranslation = ev.shortBiographyEn.ifBlank { ev.historicalInfoEn },
                    referenceLabel = "${ev.hijriDateFormattedEn()} (${ev.eventType.labelEn})",
                    targetType = "ISLAMIC_EVENT",
                    targetId = ev.id,
                    targetSubIndex = 0,
                    targetSectionKey = ev.eventType.name
                )
            )
        }

        // 9. Masum quick quotes + Occasions (Other Content)
        for (info in amalNamaz.masumeen) {
            addDoc(
                buildDoc(
                    docKey = "masum_quote_${info.order}",
                    category = SearchCategory.HADITH,
                    titleEn = "Saying of ${info.name} (${info.title})",
                    titleAr = info.arabicName,
                    titleUr = info.urduName,
                    bodyText = "${info.name} • ${info.restingPlace} • ${info.quote}",
                    englishTranslation = info.quote,
                    referenceLabel = "${info.name} • Golden Saying",
                    targetType = "MASUM_BIO",
                    targetId = info.order.toString(),
                    targetSubIndex = 0,
                    targetSectionKey = "bio"
                )
            )
        }

        amalNamaz.occasions.forEachIndexed { idx, occ ->
            val matchingEvent = events.firstOrNull {
                it.personalityNameEn.contains(occ.title.take(12), ignoreCase = true)
            }
            val targetType = if (matchingEvent != null) "ISLAMIC_EVENT" else "AMAAL"
            val targetId = matchingEvent?.id ?: amalNamaz.amalList.firstOrNull()?.id.orEmpty()
            if (targetId.isNotBlank()) {
                addDoc(
                    buildDoc(
                        docKey = "occasion_$idx",
                        category = SearchCategory.OTHER,
                        titleEn = "${occ.title} (${occ.hijriDate})",
                        titleAr = "",
                        titleUr = occ.hijriDate,
                        bodyText = "${occ.title} — ${occ.type} — ${occ.hijriDate} — ${occ.summary}",
                        englishTranslation = occ.summary,
                        referenceLabel = "Islamic Occasion • ${occ.hijriDate}",
                        targetType = targetType,
                        targetId = targetId,
                        targetSubIndex = 0,
                        targetSectionKey = "OCCASION"
                    )
                )
            }
        }

        val allDocs = indexedDocsMap.values.toList()

        // Build full Inverted Token Index, Stem Index, Concept Index & Vocabulary Lookup Tables
        val tokenToDocIndices = HashMap<String, IntArrayList>(24000)
        val stemToDocIndices = HashMap<String, IntArrayList>(14000)
        val conceptToDocIndices = HashMap<String, IntArrayList>(16)

        val vocabList = ArrayList<String>(24000)
        val vocabIndexMap = HashMap<String, Int>(24000)
        val prefix2ToVocabIndices = HashMap<String, IntArrayList>(2048)
        val skeletonToVocabIndices = HashMap<String, IntArrayList>(12000)
        val urduPhoneticSkeletonToVocabIndices = HashMap<String, IntArrayList>(12000)
        val charBucketToVocabIndices = HashMap<Char, IntArrayList>(128)

        fun registerVocab(tok: String) {
            if (tok.length < 2 || vocabIndexMap.containsKey(tok)) return
            val vIdx = vocabList.size
            vocabList.add(tok)
            vocabIndexMap[tok] = vIdx
            val p2 = tok.substring(0, 2)
            prefix2ToVocabIndices.getOrPut(p2) { IntArrayList(16) }.addUniqueLast(vIdx)
            charBucketToVocabIndices.getOrPut(tok[0]) { IntArrayList(64) }.addUniqueLast(vIdx)
            if (tok[0] in 'a'..'z' && tok.length >= 3) {
                val skel = SearchTextNormalizer.romanPhoneticSkeleton(tok)
                if (skel.length >= 2) {
                    skeletonToVocabIndices.getOrPut(skel) { IntArrayList(4) }.addUniqueLast(vIdx)
                }
            } else if (RomanUrduSearchBridge.isUrduOrArabicToken(tok) && tok.length >= 3) {
                val urSkel = RomanUrduSearchBridge.urduToPhoneticSkeleton(tok)
                if (urSkel.length >= 3) {
                    urduPhoneticSkeletonToVocabIndices.getOrPut(urSkel) { IntArrayList(6) }.addUniqueLast(vIdx)
                }
            }
        }

        for (docIdx in allDocs.indices) {
            val idxDoc = allDocs[docIdx]

            if (idxDoc.semanticTags.isNotEmpty()) {
                for (tag in idxDoc.semanticTags.split(' ')) {
                    if (tag.isNotEmpty()) {
                        conceptToDocIndices.getOrPut(tag) { IntArrayList(64) }.addUniqueLast(docIdx)
                    }
                }
            }

            for (tok in idxDoc.allTokens) {
                if (tok.length >= 2) {
                    tokenToDocIndices.getOrPut(tok) { IntArrayList(8) }.addUniqueLast(docIdx)
                    registerVocab(tok)
                }
            }

            for (stem in idxDoc.stemTokens) {
                if (stem.length >= 3) {
                    stemToDocIndices.getOrPut(stem) { IntArrayList(8) }.addUniqueLast(docIdx)
                    registerVocab(stem)
                }
            }
        }

        val surahByNumber = surahs.associateBy { it.number }
        val suggestionSurahs = surahs.map { s ->
            PreNormalizedSurahSuggestion(
                englishName = s.englishName,
                arabicName = s.arabicName,
                ayahCount = s.ayahCount,
                enNorm = SearchTextNormalizer.normalizeForSearch(s.englishName),
                arNorm = SearchTextNormalizer.normalizeArabicAndUrdu(s.arabicName)
            )
        }
        val suggestionDuas = duaZiarat.map { entry ->
            PreNormalizedDuaSuggestion(
                title = entry.title,
                urduTitle = entry.urduTitle,
                type = entry.type,
                enNorm = SearchTextNormalizer.normalizeForSearch(entry.title),
                urNorm = SearchTextNormalizer.normalizeArabicAndUrdu(entry.urduTitle)
            )
        }

        return InMemorySearchIndex(
            fingerprint = fingerprint,
            allDocs = allDocs,
            surahs = surahs,
            surahByNumber = surahByNumber,
            suggestionSurahs = suggestionSurahs,
            suggestionDuas = suggestionDuas,
            tokenToDocIndices = tokenToDocIndices,
            stemToDocIndices = stemToDocIndices,
            conceptToDocIndices = conceptToDocIndices,
            vocabList = vocabList,
            prefix2ToVocabIndices = prefix2ToVocabIndices,
            skeletonToVocabIndices = skeletonToVocabIndices,
            urduPhoneticSkeletonToVocabIndices = urduPhoneticSkeletonToVocabIndices,
            charBucketToVocabIndices = charBucketToVocabIndices
        )
    }

    suspend fun search(rawQuery: String): UniversalSearchResponse = withContext(Dispatchers.Default) {
        val startTime = System.currentTimeMillis()
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) {
            return@withContext UniversalSearchResponse(query = rawQuery)
        }

        val cacheKey = trimmed.lowercase()
        getCachedResponse(cacheKey)?.let { cached ->
            return@withContext cached.copy(
                query = trimmed,
                elapsedMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            )
        }

        try {
            val memIndex = ensureMemoryIndexReady()
            currentCoroutineContext().ensureActive()

            val surahs = memIndex.surahs
            val surahByNumber = memIndex.surahByNumber
            var parsedRef = QuranReferenceParser.parse(trimmed, surahs)

            val directRefResults = ArrayList<UniversalSearchResult>()
            if (parsedRef != null && parsedRef.isValid && parsedRef.surah != null && parsedRef.ayahNumber != null) {
                val s = parsedRef.surah
                val aNum = parsedRef.ayahNumber
                val ayah = s.ayahs.firstOrNull { it.number == aNum }
                if (ayah != null) {
                    directRefResults.add(
                        UniversalSearchResult(
                            docKey = "direct_ref_${s.number}_$aNum",
                            category = SearchCategory.QURAN_AYAT,
                            titleEn = "Surah ${s.englishName} (${s.number}:$aNum) — Open Exact Ayat",
                            titleAr = s.arabicName,
                            titleUr = "سورہ ${s.englishName} • آیت $aNum",
                            previewSnippet = "${ayah.arabic}\n${ayah.urduTranslation}\n${ayah.translation}".trim(),
                            referenceLabel = "Quran ${s.number}:$aNum • ${s.revelationType}",
                            matchedTerms = listOf(s.englishName, "$aNum"),
                            matchType = MatchType.QURAN_REFERENCE,
                            relevanceScore = 10_000,
                            target = SearchNavigationTarget.QuranAyat(s.number, aNum),
                            arabicText = ayah.arabic,
                            urduTranslation = ayah.urduTranslation,
                            englishTranslation = ayah.translation
                        )
                    )
                }
            }

            val isPureNumericRef = PURE_NUMERIC_REF_REGEX.matches(SearchTextNormalizer.normalizeDigits(trimmed))
            if (isPureNumericRef && parsedRef != null) {
                val catCounts = directRefResults.groupingBy { it.category }.eachCount()
                val filterCounts = mapOf(
                    SearchFilterGroup.ALL to directRefResults.size,
                    SearchFilterGroup.QURAN to directRefResults.size
                )
                return@withContext UniversalSearchResponse(
                    query = trimmed,
                    parsedQuranRef = parsedRef,
                    results = directRefResults,
                    categoryCounts = catCounts,
                    filterCounts = filterCounts,
                    elapsedMs = System.currentTimeMillis() - startTime
                ).also { putCachedResponse(cacheKey, it) }
            }

            val normQuery = SearchTextNormalizer.normalizeForSearch(trimmed)
            val allRawTokens = SearchTextNormalizer.tokenizeRawNormalized(trimmed)

            // Auto-correct misspelled Roman-Urdu, English, Surah, Dua & Islamic terms (skipping words already well-indexed)
            val (correctedAllTokens, tokenCorrections) = RomanUrduSearchBridge.autoCorrectTokens(allRawTokens) { tok ->
                (memIndex.tokenToDocIndices[tok]?.size ?: 0) >= 3 ||
                    (tok.length >= 3 && RomanUrduSearchBridge.expandRomanUrduToScriptTokens(tok).any {
                        (memIndex.tokenToDocIndices[it]?.size ?: 0) > 0
                    })
            }
            val autoCorrectedQueryText: String? = if (tokenCorrections.isNotEmpty()) {
                correctedAllTokens.joinToString(" ")
            } else {
                null
            }

            // Re-check direct Quran reference & phrase intents on auto-corrected query (e.g., "sruah bqaarah ki ayt 255")
            if (parsedRef == null && autoCorrectedQueryText != null) {
                val fixedRef = QuranReferenceParser.parse(autoCorrectedQueryText, surahs)
                if (fixedRef != null && fixedRef.isValid && fixedRef.surah != null && fixedRef.ayahNumber != null) {
                    parsedRef = fixedRef
                    val s = fixedRef.surah
                    val aNum = fixedRef.ayahNumber
                    val ayah = s.ayahs.firstOrNull { it.number == aNum }
                    if (ayah != null) {
                        directRefResults.add(
                            UniversalSearchResult(
                                docKey = "direct_ref_${s.number}_$aNum",
                                category = SearchCategory.QURAN_AYAT,
                                titleEn = "Surah ${s.englishName} (${s.number}:$aNum) — Open Exact Ayat",
                                titleAr = s.arabicName,
                                titleUr = "سورہ ${s.englishName} • آیت $aNum",
                                previewSnippet = "${ayah.arabic}\n${ayah.urduTranslation}\n${ayah.translation}".trim(),
                                referenceLabel = "Quran ${s.number}:$aNum • ${s.revelationType}",
                                matchedTerms = listOf(s.englishName, "$aNum"),
                                matchType = MatchType.QURAN_REFERENCE,
                                relevanceScore = 10_000,
                                target = SearchNavigationTarget.QuranAyat(s.number, aNum),
                                arabicText = ayah.arabic,
                                urduTranslation = ayah.urduTranslation,
                                englishTranslation = ayah.translation
                            )
                        )
                    }
                }
            }

            val workingTokens = if (tokenCorrections.isNotEmpty()) correctedAllTokens else allRawTokens
            val nonStopTokens = workingTokens.filterNot { SearchTextNormalizer.isStopWord(it) }
                .ifEmpty { workingTokens }
            val meaningfulRawTokens = SearchTextNormalizer.filterGenericQueryModifiers(nonStopTokens)
            val romanAwareTokens = RomanUrduSearchBridge.filterRomanUrduFillers(meaningfulRawTokens)
            val effectiveNormQuery = romanAwareTokens.joinToString(" ").ifBlank { normQuery }

            val expandedForConcepts = SearchTextNormalizer.expandMultilingualTokens(romanAwareTokens)
            val concepts = SearchSemanticEngine.resolveQueryConcepts(
                queryTokens = expandedForConcepts.toList(),
                normalizedQuery = effectiveNormQuery
            )
            val expandedSignals = SearchSemanticEngine.buildExpandedSignalTokens(concepts)

            // Resolve query tokens ONCE against the Vocabulary (~20K tokens) rather than scanning documents
            val resolvedPerToken = romanAwareTokens.map { rawTok ->
                resolveQueryTokenBuckets(rawTok, memIndex)
            }

            val candidateIndices = LinkedHashSet<Int>(512)
            fun addAllFromList(list: IntArrayList?, cap: Int = Int.MAX_VALUE) {
                if (list == null) return
                val count = minOf(list.size, cap)
                for (i in 0 until count) {
                    candidateIndices.add(list.data[i])
                }
            }

            // Collect candidate document indices cleanly: Exact -> Translation -> Partial/Stem -> Fuzzy/Concept (only when needed)
            for (buckets in resolvedPerToken) {
                for (t in buckets.exactTokens) {
                    addAllFromList(memIndex.tokenToDocIndices[t])
                }
                for (t in buckets.translationTokens) {
                    addAllFromList(memIndex.tokenToDocIndices[t], cap = 550)
                    addAllFromList(memIndex.stemToDocIndices[t], cap = 450)
                }
                for (t in buckets.partialAndStemTokens) {
                    addAllFromList(memIndex.tokenToDocIndices[t], cap = 280)
                    addAllFromList(memIndex.stemToDocIndices[t], cap = 280)
                }
            }

            // Only pull fuzzy typo candidates when exact/translation/partial hits are sparse
            if (candidateIndices.size < 25) {
                for (buckets in resolvedPerToken) {
                    for (t in buckets.fuzzyTokens) {
                        addAllFromList(memIndex.tokenToDocIndices[t], cap = 160)
                        addAllFromList(memIndex.stemToDocIndices[t], cap = 160)
                    }
                }
            }

            // Include semantic concept docs only when direct hits are modest or to surface thematic hits cleanly
            if (concepts.isNotEmpty() && candidateIndices.size < 220) {
                val conceptCap = if (candidateIndices.size < 30) 120 else 60
                for (concept in concepts.take(3)) {
                    addAllFromList(memIndex.conceptToDocIndices[concept.id], cap = conceptCap)
                }
            }

            currentCoroutineContext().ensureActive()

            val matchedOfflineTopics = QuranTopicKnowledgeBase.matchTopics(trimmed)
            val savedOnlineTopics = runCatching {
                matchSavedDiscoveredTopics(trimmed, normQuery, meaningfulRawTokens)
            }.getOrDefault(emptyList())

            val candidates = ArrayList<RankedSearchCandidate>(480)
            val seenDocKeys = HashSet<String>(512)
            val topicInsights = ArrayList<SmartTopicInsight>()
            val relatedTopicSuggestions = LinkedHashSet<String>()

            directRefResults.forEach { r ->
                val target = r.target as SearchNavigationTarget.QuranAyat
                val s = surahByNumber[target.surahNumber]
                val tafsir = MohsinAliNajafiTafsirProvider.getAllSpecificTafasirForSearch(target.surahNumber, target.ayahNumber)
                val ready = r.copy(
                    surahNumber = target.surahNumber,
                    ayahNumber = target.ayahNumber,
                    surahNameAr = s?.arabicName.orEmpty(),
                    surahNameUr = s?.let { "سورہ ${it.englishName}" }.orEmpty(),
                    surahNameEn = s?.englishName.orEmpty(),
                    shortTafseer = tafsir.take(420),
                    isDirectQuranMention = true
                )
                candidates.add(
                    RankedSearchCandidate(
                        relevanceScore = ready.relevanceScore,
                        matchType = ready.matchType,
                        category = ready.category,
                        surahNumber = target.surahNumber,
                        ayahNumber = target.ayahNumber,
                        parentId = target.surahNumber.toString(),
                        subIndex = target.ayahNumber,
                        sectionKey = "AYAH",
                        isSummaryDoc = false,
                        isDirectQuranTier = true,
                        preBuiltResult = ready
                    )
                )
                seenDocKeys.add("quran_${target.surahNumber}_${target.ayahNumber}")
            }

            // Additive Roman-Urdu partial translation / saying ("baat") / reference intents (also matches auto-corrected query)
            val intentQueryText = autoCorrectedQueryText?.let { SearchTextNormalizer.normalizeForSearch(it) } ?: normQuery
            val romanPhraseIntents = buildList {
                addAll(RomanUrduSearchBridge.matchRomanUrduPhraseIntents(normQuery, meaningfulRawTokens))
                if (intentQueryText != normQuery) {
                    val existingIds = map { it.id }.toHashSet()
                    RomanUrduSearchBridge.matchRomanUrduPhraseIntents(intentQueryText, meaningfulRawTokens).forEach {
                        if (existingIds.add(it.id)) add(it)
                    }
                }
            }
            for (intent in romanPhraseIntents) {
                for ((sNum, aNum) in intent.verses) {
                    val key = "quran_${sNum}_$aNum"
                    if (seenDocKeys.contains(key)) continue
                    val surah = surahByNumber[sNum] ?: continue
                    val ayah = surah.ayahs.firstOrNull { it.number == aNum } ?: continue
                    val localTafsir = MohsinAliNajafiTafsirProvider.getAllSpecificTafasirForSearch(sNum, aNum)
                    val ready = UniversalSearchResult(
                        docKey = key,
                        category = SearchCategory.QURAN_AYAT,
                        titleEn = "Surah ${surah.englishName} (${surah.number}:${ayah.number}) — ${intent.labelEn}",
                        titleAr = "${surah.arabicName} (${ayah.number})",
                        titleUr = "سورہ ${surah.englishName} • آیت ${ayah.number} — ${intent.labelUr}",
                        previewSnippet = "${ayah.arabic}\n${ayah.urduTranslation}\n${ayah.translation}".trim(),
                        referenceLabel = "Quran ${surah.number}:${ayah.number} • Surah ${surah.englishName}",
                        matchedTerms = listOf(trimmed) + intent.urduKeywords,
                        matchType = MatchType.EXACT_PHRASE,
                        relevanceScore = 9_200,
                        target = SearchNavigationTarget.QuranAyat(surah.number, ayah.number),
                        arabicText = ayah.arabic,
                        urduTranslation = ayah.urduTranslation,
                        englishTranslation = ayah.translation,
                        surahNumber = surah.number,
                        ayahNumber = ayah.number,
                        surahNameAr = surah.arabicName,
                        surahNameUr = "سورہ ${surah.englishName}",
                        surahNameEn = surah.englishName,
                        shortTafseer = localTafsir.take(420),
                        eventContext = intent.labelUr,
                        isDirectQuranMention = true
                    )
                    candidates.add(
                        RankedSearchCandidate(
                            relevanceScore = 9_200,
                            matchType = MatchType.EXACT_PHRASE,
                            category = SearchCategory.QURAN_AYAT,
                            surahNumber = surah.number,
                            ayahNumber = ayah.number,
                            parentId = surah.number.toString(),
                            subIndex = ayah.number,
                            sectionKey = "AYAH",
                            isSummaryDoc = false,
                            isDirectQuranTier = true,
                            isTopicPrimaryVerse = true,
                            preBuiltResult = ready
                        )
                    )
                    seenDocKeys.add(key)
                }
            }

            // Inject curated offline topic knowledge base insights & ALL verified topic verses
            val verseContextByKey = HashMap<String, Pair<Boolean, String>>()
            val topicRelatedByKey = HashMap<String, List<String>>()

            for (topic in matchedOfflineTopics) {
                val allTopicRefStrings = topic.primaryVerses.map { "${it.surahNumber}:${it.ayahNumber}" }
                topicInsights.add(
                    SmartTopicInsight(
                        id = topic.id,
                        titleEn = topic.titleEn,
                        titleUr = topic.titleUr,
                        titleAr = topic.titleAr,
                        sectionKind = topic.kind,
                        isDirectQuranMention = topic.isExplicitlyNamedInQuran,
                        mentionClarityEn = topic.mentionClarityEn,
                        mentionClarityUr = topic.mentionClarityUr,
                        summaryEn = topic.summaryEn,
                        summaryUr = topic.summaryUr,
                        tafseerSummaryEn = topic.tafseerSummaryEn,
                        tafseerSummaryUr = topic.tafseerSummaryUr,
                        relatedTopics = topic.relatedTopics,
                        verseCount = topic.primaryVerses.size,
                        sourceLabel = topic.sourceLabel,
                        isFromOnlineCache = false
                    )
                )
                relatedTopicSuggestions.addAll(topic.relatedTopics)

                for (vRef in topic.primaryVerses) {
                    val key = "quran_${vRef.surahNumber}_${vRef.ayahNumber}"
                    val ctxText = listOf(vRef.eventContextUr, vRef.eventContextEn).filter { it.isNotBlank() }.joinToString(" • ")
                    verseContextByKey[key] = vRef.isDirectMention to ctxText
                    val siblings = allTopicRefStrings.filterNot { it == "${vRef.surahNumber}:${vRef.ayahNumber}" }.take(4)
                    topicRelatedByKey[key] = siblings

                    if (!seenDocKeys.contains(key)) {
                        val surah = surahByNumber[vRef.surahNumber]
                        val ayah = surah?.ayahs?.firstOrNull { it.number == vRef.ayahNumber }
                        if (surah != null && ayah != null) {
                            val localTafsir = MohsinAliNajafiTafsirProvider.getAllSpecificTafasirForSearch(surah.number, ayah.number)
                                .ifBlank { topic.tafseerSummaryUr.ifBlank { topic.tafseerSummaryEn } }
                            val matchType = if (vRef.isDirectMention) MatchType.EXACT_PHRASE else MatchType.SEMANTIC_CONCEPT
                            val relScore = if (vRef.isDirectMention) 8_800 else 8_400
                            val ready = UniversalSearchResult(
                                docKey = key,
                                category = SearchCategory.QURAN_AYAT,
                                titleEn = "Surah ${surah.englishName} (${surah.number}:${ayah.number})",
                                titleAr = "${surah.arabicName} (${ayah.number})",
                                titleUr = "سورہ ${surah.englishName} • آیت ${ayah.number}",
                                previewSnippet = "${ayah.arabic}\n${ayah.urduTranslation}\n${ayah.translation}".trim(),
                                referenceLabel = "Quran ${surah.number}:${ayah.number} • Surah ${surah.englishName}",
                                matchedTerms = listOf(trimmed, topic.titleEn),
                                matchType = matchType,
                                relevanceScore = relScore,
                                target = SearchNavigationTarget.QuranAyat(surah.number, ayah.number),
                                arabicText = ayah.arabic,
                                urduTranslation = ayah.urduTranslation,
                                englishTranslation = ayah.translation,
                                surahNumber = surah.number,
                                ayahNumber = ayah.number,
                                surahNameAr = surah.arabicName,
                                surahNameUr = "سورہ ${surah.englishName}",
                                surahNameEn = surah.englishName,
                                shortTafseer = localTafsir.take(440),
                                eventContext = ctxText,
                                isDirectQuranMention = vRef.isDirectMention,
                                relatedReferences = siblings
                            )
                            candidates.add(
                                RankedSearchCandidate(
                                    relevanceScore = relScore,
                                    matchType = matchType,
                                    category = SearchCategory.QURAN_AYAT,
                                    surahNumber = surah.number,
                                    ayahNumber = ayah.number,
                                    parentId = surah.number.toString(),
                                    subIndex = ayah.number,
                                    sectionKey = "AYAH",
                                    isSummaryDoc = false,
                                    isDirectQuranTier = true,
                                    isTopicPrimaryVerse = true,
                                    preBuiltResult = ready
                                )
                            )
                            seenDocKeys.add(key)
                        }
                    }
                }
            }

            // Inject verified Room-persisted online-discovered topics & their verified local Mushaf verses
            for (saved in savedOnlineTopics) {
                val refs = OnlineQuranDiscoveryEngine.parseVerifiedRefsJson(saved.verifiedReferencesJson)
                val relTopics = saved.relatedTopicsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }
                relatedTopicSuggestions.addAll(relTopics)
                val kind = when (saved.sectionCategory) {
                    "PROPHET_PERSONALITY" -> TopicSectionKind.PROPHET_PERSONALITY
                    "HISTORICAL_EVENT" -> TopicSectionKind.HISTORICAL_EVENT
                    else -> TopicSectionKind.NATION_PLACE
                }
                topicInsights.add(
                    SmartTopicInsight(
                        id = "saved_${saved.normalizedQuery}",
                        titleEn = saved.displayTitleEn,
                        titleUr = saved.displayTitleUr,
                        titleAr = saved.displayTitleAr,
                        sectionKind = kind,
                        isDirectQuranMention = saved.isDirectQuranMention,
                        mentionClarityEn = saved.mentionNoteEn,
                        mentionClarityUr = saved.mentionNoteUr,
                        summaryEn = saved.contextSummaryEn,
                        summaryUr = saved.contextSummaryUr,
                        tafseerSummaryEn = saved.tafseerNotes,
                        tafseerSummaryUr = saved.mentionNoteUr,
                        relatedTopics = relTopics,
                        verseCount = refs.size,
                        sourceLabel = saved.sourcesUsed,
                        isFromOnlineCache = true,
                        normalizedQuery = saved.normalizedQuery,
                        needsReview = saved.needsReview
                    )
                )

                val allRefStrings = refs.map { "${it.surahNumber}:${it.ayahNumber}" }
                for (r in refs) {
                    val key = "quran_${r.surahNumber}_${r.ayahNumber}"
                    if (seenDocKeys.contains(key)) continue
                    val surah = surahByNumber[r.surahNumber] ?: continue
                    val ayah = surah.ayahs.firstOrNull { it.number == r.ayahNumber } ?: continue
                    val localTafsir = MohsinAliNajafiTafsirProvider.getAllSpecificTafasirForSearch(surah.number, ayah.number)
                        .ifBlank { saved.tafseerNotes }
                    val ctxText = listOf(r.contextNoteUr, r.contextNoteEn).filter { it.isNotBlank() }.joinToString(" • ")
                    val matchType = if (r.isDirectMention) MatchType.EXACT_PHRASE else MatchType.SEMANTIC_CONCEPT
                    val relScore = if (r.isDirectMention) 4_200 else 3_900
                    val ready = UniversalSearchResult(
                        docKey = key,
                        category = SearchCategory.QURAN_AYAT,
                        titleEn = "Surah ${surah.englishName} (${surah.number}:${ayah.number})",
                        titleAr = "${surah.arabicName} (${ayah.number})",
                        titleUr = "سورہ ${surah.englishName} • آیت ${ayah.number}",
                        previewSnippet = "${ayah.arabic}\n${ayah.urduTranslation}\n${ayah.translation}".trim(),
                        referenceLabel = "Quran ${surah.number}:${ayah.number} • Surah ${surah.englishName}",
                        matchedTerms = listOf(trimmed, saved.originalQuery),
                        matchType = matchType,
                        relevanceScore = relScore,
                        target = SearchNavigationTarget.QuranAyat(surah.number, ayah.number),
                        arabicText = ayah.arabic,
                        urduTranslation = ayah.urduTranslation,
                        englishTranslation = ayah.translation,
                        surahNumber = surah.number,
                        ayahNumber = ayah.number,
                        surahNameAr = surah.arabicName,
                        surahNameUr = "سورہ ${surah.englishName}",
                        surahNameEn = surah.englishName,
                        shortTafseer = localTafsir.take(420),
                        eventContext = ctxText,
                        isDirectQuranMention = r.isDirectMention,
                        relatedReferences = allRefStrings.filterNot { it == "${r.surahNumber}:${r.ayahNumber}" }.take(4)
                    )
                    candidates.add(
                        RankedSearchCandidate(
                            relevanceScore = relScore,
                            matchType = matchType,
                            category = SearchCategory.QURAN_AYAT,
                            surahNumber = surah.number,
                            ayahNumber = ayah.number,
                            parentId = surah.number.toString(),
                            subIndex = ayah.number,
                            sectionKey = "AYAH",
                            isSummaryDoc = false,
                            isDirectQuranTier = r.isDirectMention,
                            preBuiltResult = ready
                        )
                    )
                    seenDocKeys.add(key)
                }
            }

            // Score all inverted-index candidate docs cheaply first, then order cleanly & enrich ONLY top winners
            var processedCount = 0
            for (docIdx in candidateIndices) {
                if ((processedCount and 63) == 0) {
                    currentCoroutineContext().ensureActive()
                }
                processedCount++
                val idxDoc = memIndex.allDocs[docIdx]
                if (seenDocKeys.contains(idxDoc.docKey)) continue
                val light = scoreIndexedDocumentLightweight(
                    idxDoc = idxDoc,
                    normQuery = effectiveNormQuery,
                    resolvedTokens = resolvedPerToken,
                    concepts = concepts,
                    expandedSignals = expandedSignals
                )
                if (light != null) {
                    candidates.add(light)
                    seenDocKeys.add(idxDoc.docKey)
                }
            }

            // Also run direct Urdu partial-word / title / question / answer matching on the 15-page Amal PDF dataset
            val directAmalMatches = com.example.data.AmalTozihRepository.searchExtractedItems(appContext, trimmed)
            directAmalMatches.forEachIndexed { rankIdx, item ->
                val docKey = "amal_tozih_${item.id}"
                if (!seenDocKeys.contains(docKey)) {
                    val score = (2_600 - rankIdx * 25).coerceAtLeast(1_500)
                    val ready = UniversalSearchResult(
                        docKey = docKey,
                        category = SearchCategory.AMAAL,
                        titleEn = item.question,
                        titleAr = "",
                        titleUr = "عنوان: ${item.title}",
                        previewSnippet = item.answer,
                        referenceLabel = "PDF صفحہ نمبر ${item.pdfPageNumber}",
                        matchedTerms = listOf(trimmed),
                        matchType = MatchType.EXACT_PHRASE,
                        relevanceScore = score,
                        target = SearchNavigationTarget.AmalPdfPage(
                            itemId = item.id,
                            pdfPageNumber = item.pdfPageNumber,
                            titleUr = item.title,
                            questionUr = item.question
                        ),
                        urduTranslation = item.answer,
                        englishTranslation = "PDF Page ${item.pdfPageNumber} • ${item.category}",
                        masalaBookName = "توضیح المسائل (اردو) — آیت اللہ العظمیٰ سید علی حسینی سیستانی",
                        masalaChapter = item.title,
                        masalaPdfPageNumber = item.pdfPageNumber,
                        masalaVerificationStatus = "Verified"
                    )
                    candidates.add(
                        RankedSearchCandidate(
                            relevanceScore = score,
                            matchType = MatchType.EXACT_PHRASE,
                            category = SearchCategory.AMAAL,
                            surahNumber = null,
                            ayahNumber = null,
                            parentId = item.title,
                            subIndex = item.pdfPageNumber,
                            sectionKey = item.title,
                            isSummaryDoc = false,
                            isDirectQuranTier = false,
                            preBuiltResult = ready
                        )
                    )
                    seenDocKeys.add(docKey)
                }
            }

            // Natural language & multilingual matching across Verified Masail (Urdu, Roman Urdu, English)
            val allVerifiedMasail = com.example.data.VerifiedMasailRepository.loadAllVerifiedMasail(appContext)
            val masailSearchTerms = (meaningfulRawTokens + expandedForConcepts).filter { it.length >= 2 }.toSet()
            val scoredMasail = allVerifiedMasail.mapNotNull { masala ->
                val normCombined = SearchTextNormalizer.normalizeForSearch(
                    "${masala.chapter} ${masala.masalaNumber} ${masala.originalQuestion} ${masala.verifiedAnswer} ${masala.searchAliases}"
                )
                var mScore = 0
                if (effectiveNormQuery.length >= 3 && normCombined.contains(effectiveNormQuery)) {
                    mScore += 2_800
                }
                var meaningfulHits = 0
                for (rawTok in meaningfulRawTokens) {
                    val tokEquivs = SearchTextNormalizer.expandMultilingualTokens(listOf(rawTok))
                    if (tokEquivs.any { eq -> eq.length >= 2 && normCombined.contains(eq) }) {
                        meaningfulHits++
                        mScore += 420
                    }
                }
                if (meaningfulRawTokens.isNotEmpty() && meaningfulHits == meaningfulRawTokens.size) {
                    mScore += 1_400
                } else if (meaningfulRawTokens.size >= 2 && meaningfulHits < 2 && mScore < 2_000) {
                    mScore = 0
                }
                if (mScore > 0) masala to mScore else null
            }.sortedByDescending { it.second }.take(20)

            for ((masala, mScore) in scoredMasail) {
                val docKey = "verified_masala_${masala.id}"
                seenDocKeys.add(docKey)
                val ready = UniversalSearchResult(
                    docKey = docKey,
                    category = SearchCategory.MASAIL,
                    titleEn = masala.originalQuestion,
                    titleAr = "",
                    titleUr = "${masala.chapter} • ${masala.masalaNumber}",
                    previewSnippet = masala.verifiedAnswer,
                    referenceLabel = "${masala.masalaNumber} • PDF صفحہ ${masala.pageNumber}",
                    matchedTerms = masailSearchTerms.take(6),
                    matchType = if (mScore >= 2_500) MatchType.EXACT_PHRASE else MatchType.SEMANTIC_CONCEPT,
                    relevanceScore = mScore,
                    target = SearchNavigationTarget.AmalPdfPage(
                        itemId = masala.id,
                        pdfPageNumber = masala.pageNumber,
                        titleUr = masala.chapter,
                        questionUr = masala.originalQuestion
                    ),
                    urduTranslation = masala.verifiedAnswer,
                    englishTranslation = "${masala.bookName} • ${masala.sourceName} • PDF Page ${masala.pageNumber}",
                    masalaSourceName = masala.sourceName,
                    masalaBookName = masala.bookName,
                    masalaChapter = masala.chapter,
                    masalaNumberLabel = masala.masalaNumber,
                    masalaPdfPageNumber = masala.pageNumber,
                    masalaOfficialUrl = masala.officialSourceUrl,
                    masalaVerificationStatus = masala.verificationStatus
                )
                candidates.removeAll { it.idxDoc?.docKey == docKey }
                candidates.add(
                    RankedSearchCandidate(
                        relevanceScore = mScore,
                        matchType = ready.matchType,
                        category = SearchCategory.MASAIL,
                        surahNumber = null,
                        ayahNumber = null,
                        parentId = masala.chapter,
                        subIndex = masala.pageNumber,
                        sectionKey = masala.chapter,
                        isSummaryDoc = false,
                        isDirectQuranTier = false,
                        preBuiltResult = ready
                    )
                )
            }

            val totalMatchedQuranVerses = candidates.count {
                it.category == SearchCategory.QURAN_AYAT && it.sectionKey != "SURAH_META"
            }

            val topCandidates = orderAndSelectCandidatesInTarteeb(candidates)

            val sorted = ArrayList<UniversalSearchResult>(topCandidates.size)
            for (cand in topCandidates) {
                val ready = cand.preBuiltResult ?: materializeCandidateResult(
                    cand = cand,
                    surahByNumber = surahByNumber,
                    verseContextByKey = verseContextByKey,
                    topicRelatedByKey = topicRelatedByKey
                )
                sorted.add(ready)
            }

            // Update topic insights with actual matched Quranic verse count so e.g. Firaun shows all 70+ found verses!
            val updatedInsights = topicInsights.map { insight ->
                if (insight.isDirectQuranMention && totalMatchedQuranVerses > insight.verseCount) {
                    insight.copy(verseCount = totalMatchedQuranVerses)
                } else {
                    insight
                }
            }

            val categoryCounts = sorted.groupingBy { it.category }.eachCount()
            val filterCounts = LinkedHashMap<SearchFilterGroup, Int>().apply {
                put(SearchFilterGroup.ALL, sorted.size)
                for (group in SearchFilterGroup.entries) {
                    if (group != SearchFilterGroup.ALL) {
                        put(group, sorted.count { it.category.filterGroup == group })
                    }
                }
            }

            val isIncomplete = trimmed.length >= 3 &&
                sorted.size < 3 &&
                updatedInsights.isEmpty() &&
                parsedRef == null

            UniversalSearchResponse(
                query = trimmed,
                parsedQuranRef = parsedRef,
                results = sorted,
                categoryCounts = categoryCounts,
                filterCounts = filterCounts,
                expandedConcepts = concepts.map { it.displayTitle },
                topicInsights = updatedInsights,
                relatedTopicSuggestions = relatedTopicSuggestions.toList().take(8),
                isOfflineIncomplete = isIncomplete,
                hasSavedOnlineTopic = savedOnlineTopics.isNotEmpty(),
                elapsedMs = System.currentTimeMillis() - startTime,
                autoCorrectedQuery = autoCorrectedQueryText
            ).also { putCachedResponse(cacheKey, it) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            UniversalSearchResponse(
                query = trimmed,
                elapsedMs = System.currentTimeMillis() - startTime,
                errorMessage = "Unable to complete search: ${t.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    private suspend fun matchSavedDiscoveredTopics(
        rawQuery: String,
        normQuery: String,
        meaningfulTokens: List<String>
    ): List<OfflineDiscoveredTopicEntity> {
        val all = cachedDiscoveredTopics ?: withContext(Dispatchers.IO) {
            smartDiscoveryDao.getAllDiscoveredTopics()
        }.also { cachedDiscoveredTopics = it }
        if (all.isEmpty()) return emptyList()
        return all.filter { item ->
            val itemNorm = item.normalizedQuery
            val titleNorm = SearchTextNormalizer.normalizeForSearch(item.displayTitleEn)
            itemNorm == normQuery ||
                (normQuery.length >= 3 && (itemNorm.contains(normQuery) || titleNorm.contains(normQuery))) ||
                (itemNorm.length >= 3 && normQuery.contains(itemNorm)) ||
                meaningfulTokens.any { tok ->
                    tok.length >= 4 && SearchTextNormalizer.fuzzyTokenSimilarity(tok, itemNorm) >= 0.80f
                }
        }
    }

    private fun resolveQueryTokenBuckets(
        rawTok: String,
        memIndex: InMemorySearchIndex
    ): ResolvedTokenBuckets {
        val exactTokens = LinkedHashSet<String>(4)
        val partialAndStemTokens = LinkedHashSet<String>(24)
        val translationTokens = LinkedHashSet<String>(48)
        val fuzzyTokens = LinkedHashSet<String>(24)

        // 1. Exact token
        exactTokens.add(rawTok)

        // 2. Partial & Stem tokens (vocabulary prefix + Arabic/Urdu/English stems)
        for (stem in SearchTextNormalizer.extractStems(rawTok)) {
            if (stem.length >= 3) partialAndStemTokens.add(stem)
        }
        if (rawTok.length >= 3) {
            val p2List = memIndex.prefix2ToVocabIndices[rawTok.substring(0, 2)]
            if (p2List != null) {
                var added = 0
                for (i in 0 until p2List.size) {
                    val v = memIndex.vocabList[p2List.data[i]]
                    if (v != rawTok && (v.startsWith(rawTok) || (rawTok.length >= 4 && v.contains(rawTok)))) {
                        partialAndStemTokens.add(v)
                        added++
                        if (added >= 40) break
                    }
                }
            }
        }

        // 3. Cross-language / Translation & Canonical equivalents (e.g. sbr -> صبر/patience, shahadat -> شهادة/martyr/witness)
        val expanded = SearchTextNormalizer.expandMultilingualTokens(listOf(rawTok))
        for (eq in expanded) {
            if (!exactTokens.contains(eq)) {
                translationTokens.add(eq)
                for (stem in SearchTextNormalizer.extractStems(eq)) {
                    if (stem.length >= 3) translationTokens.add(stem)
                }
                // Only grab short inflections when base token has modest hits, avoiding candidate explosion
                val baseFreq = memIndex.tokenToDocIndices[eq]?.size ?: 0
                if (eq.length >= 4 && baseFreq < 120) {
                    val p2 = memIndex.prefix2ToVocabIndices[eq.substring(0, 2)]
                    if (p2 != null) {
                        var added = 0
                        for (i in 0 until p2.size) {
                            val v = memIndex.vocabList[p2.data[i]]
                            if (v.startsWith(eq) && v.length <= eq.length + 5) {
                                translationTokens.add(v)
                                added++
                                if (added >= 10) break
                            }
                        }
                    }
                }
            }
        }

        // 3b. Additive Roman-Urdu -> Urdu/English dictionary & cross-script phonetic skeleton bridge
        if (RomanUrduSearchBridge.isLatinToken(rawTok)) {
            val romanMapped = RomanUrduSearchBridge.expandRomanUrduToScriptTokens(rawTok)
            for (eq in romanMapped) {
                if (!exactTokens.contains(eq)) {
                    translationTokens.add(eq)
                    for (stem in SearchTextNormalizer.extractStems(eq)) {
                        if (stem.length >= 3) translationTokens.add(stem)
                    }
                }
            }
            if (rawTok.length >= 3) {
                val urSkel = RomanUrduSearchBridge.romanToUrduPhoneticSkeleton(rawTok)
                if (urSkel.length >= 3) {
                    val urList = memIndex.urduPhoneticSkeletonToVocabIndices[urSkel]
                    if (urList != null) {
                        val cap = if (urSkel.length >= 4) 12 else 6
                        val limit = minOf(urList.size, cap)
                        for (i in 0 until limit) {
                            val v = memIndex.vocabList[urList.data[i]]
                            if (!exactTokens.contains(v)) {
                                translationTokens.add(v)
                            }
                        }
                    }
                }
            }
        }

        // 4. Fuzzy & Typo-tolerant lookup against the vocabulary (O(1) phonetic skeleton + bounded first-char bucket)
        val hasStrongDirectHits = (memIndex.tokenToDocIndices[rawTok]?.size ?: 0) >= 12 ||
            translationTokens.count { (memIndex.tokenToDocIndices[it]?.size ?: 0) > 0 } >= 2
        if (rawTok.length >= 3 && !hasStrongDirectHits) {
            if (rawTok[0] in 'a'..'z') {
                val skel = SearchTextNormalizer.romanPhoneticSkeleton(rawTok)
                if (skel.length >= 2) {
                    val skelList = memIndex.skeletonToVocabIndices[skel]
                    if (skelList != null) {
                        for (i in 0 until minOf(skelList.size, 20)) {
                            val v = memIndex.vocabList[skelList.data[i]]
                            if (!exactTokens.contains(v) && !partialAndStemTokens.contains(v)) {
                                fuzzyTokens.add(v)
                            }
                        }
                    }
                }
            }

            // Bounded edit distance across vocabulary tokens starting with the same character
            val hasDirectTokenHits = memIndex.tokenToDocIndices.containsKey(rawTok) ||
                fuzzyTokens.isNotEmpty() ||
                partialAndStemTokens.size >= 3 ||
                translationTokens.size >= 3
            if (!hasDirectTokenHits) {
                val bucket = memIndex.charBucketToVocabIndices[rawTok[0]]
                if (bucket != null) {
                    var added = 0
                    val scanLimit = minOf(bucket.size, 1200)
                    for (i in 0 until scanLimit) {
                        val v = memIndex.vocabList[bucket.data[i]]
                        if (abs(v.length - rawTok.length) > 2) continue
                        if (exactTokens.contains(v) || partialAndStemTokens.contains(v) || fuzzyTokens.contains(v)) continue
                        val sim = SearchTextNormalizer.fuzzyTokenSimilarity(rawTok, v)
                        if (sim >= 0.72f) {
                            fuzzyTokens.add(v)
                            added++
                            if (added >= 16) break
                        }
                    }
                }
            }
        }

        return ResolvedTokenBuckets(
            rawToken = rawTok,
            exactTokens = exactTokens,
            partialAndStemTokens = partialAndStemTokens,
            translationTokens = translationTokens,
            fuzzyTokens = fuzzyTokens
        )
    }

    private fun scoreIndexedDocumentLightweight(
        idxDoc: IndexedDoc,
        normQuery: String,
        resolvedTokens: List<ResolvedTokenBuckets>,
        concepts: List<SearchSemanticEngine.SemanticConcept>,
        expandedSignals: Set<String>
    ): RankedSearchCandidate? {
        val titleTokens = idxDoc.titleTokens
        val allTokens = idxDoc.allTokens
        val stemTokens = idxDoc.stemTokens

        var score = 0
        var bestTierRank = 0
        var bestMatchType: MatchType? = null
        val matchedTerms = LinkedHashSet<String>(8)

        fun promoteTier(type: MatchType) {
            if (type.rankWeight > bestTierRank) {
                bestTierRank = type.rankWeight
                bestMatchType = type
            }
        }

        // Per-token scoring across exact, partial/stem, translation, and fuzzy tiers using O(1) Set.contains()
        var exactHits = 0
        var partialHits = 0
        var translationHits = 0
        var fuzzyHits = 0
        var titleHits = 0

        for (bucket in resolvedTokens) {
            var tokenMatched = false

            // 1. Exact Word hit
            for (t in bucket.exactTokens) {
                if (titleTokens.contains(t)) {
                    exactHits++
                    titleHits++
                    score += 280
                    promoteTier(MatchType.TOKEN_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                } else if (allTokens.contains(t)) {
                    exactHits++
                    score += 170
                    promoteTier(MatchType.TOKEN_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                }
            }
            if (tokenMatched) continue

            // 2. Partial / Stem hit
            for (t in bucket.partialAndStemTokens) {
                if (titleTokens.contains(t) || idxDoc.titleStemTokens.contains(t)) {
                    partialHits++
                    titleHits++
                    score += 195
                    promoteTier(MatchType.PARTIAL_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                } else if (allTokens.contains(t) || stemTokens.contains(t)) {
                    partialHits++
                    score += 120
                    promoteTier(MatchType.PARTIAL_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                }
            }
            if (tokenMatched) continue

            // 3. Translation / Cross-Script Equivalent hit
            for (t in bucket.translationTokens) {
                if (titleTokens.contains(t) || idxDoc.titleStemTokens.contains(t)) {
                    translationHits++
                    titleHits++
                    score += 155
                    promoteTier(MatchType.TRANSLATION_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                } else if (allTokens.contains(t) || stemTokens.contains(t)) {
                    translationHits++
                    score += 95
                    promoteTier(MatchType.TRANSLATION_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                }
            }
            if (tokenMatched) continue

            // 4. Fuzzy & Typo-tolerant hit
            for (t in bucket.fuzzyTokens) {
                if (titleTokens.contains(t)) {
                    fuzzyHits++
                    titleHits++
                    score += 110
                    promoteTier(MatchType.FUZZY_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                } else if (allTokens.contains(t) || stemTokens.contains(t)) {
                    fuzzyHits++
                    score += 65
                    promoteTier(MatchType.FUZZY_MATCH)
                    matchedTerms.add(t)
                    tokenMatched = true
                    break
                }
            }
        }

        // Tier 1 / 2: Exact Phrase / Title match (skip expensive body scan unless query has multi-word exact/partial hits)
        if (normQuery.length >= 2) {
            if ((titleHits > 0 || resolvedTokens.size >= 2) && idxDoc.normTitle.contains(normQuery)) {
                score += MatchType.EXACT_PHRASE.rankWeight + 350 + (if (idxDoc.isSummaryDoc) 220 else 0)
                promoteTier(MatchType.EXACT_PHRASE)
                matchedTerms.add(normQuery)
            } else if (resolvedTokens.size >= 2 && (exactHits + partialHits) >= 2 && idxDoc.normBody.contains(normQuery)) {
                score += MatchType.EXACT_PHRASE.rankWeight + 120
                promoteTier(MatchType.EXACT_PHRASE)
                matchedTerms.add(normQuery)
            }
        }

        val totalMatchedTokens = exactHits + partialHits + translationHits + fuzzyHits
        if (resolvedTokens.isNotEmpty() && totalMatchedTokens > 0) {
            val baseWeight = bestMatchType?.rankWeight ?: MatchType.TOKEN_MATCH.rankWeight
            score += (baseWeight * totalMatchedTokens) / resolvedTokens.size
            if (totalMatchedTokens == resolvedTokens.size) {
                score += 180
                if (titleHits == resolvedTokens.size) {
                    score += 260 + (if (idxDoc.isSummaryDoc) 180 else 0)
                }
            }
            if (titleHits > 0 && idxDoc.isSummaryDoc) {
                score += 110
            }
        }

        // 5. Semantic Concept enrichment / fallback
        if (concepts.isNotEmpty() && idxDoc.semanticTags.isNotEmpty()) {
            val conceptTagHits = concepts.count { idxDoc.semanticTags.contains(it.id) }
            if (conceptTagHits > 0) {
                var authenticSignalHits = 0
                for (sig in expandedSignals) {
                    if (allTokens.contains(sig) || stemTokens.contains(sig) ||
                        (sig.contains(' ') && idxDoc.normBody.contains(sig))
                    ) {
                        authenticSignalHits++
                        if (matchedTerms.size < 6) matchedTerms.add(sig)
                    }
                }
                if (authenticSignalHits > 0) {
                    score += if (bestMatchType == null) {
                        MatchType.SEMANTIC_CONCEPT.rankWeight + conceptTagHits * 45 + (authenticSignalHits.coerceAtMost(5) * 20)
                    } else {
                        conceptTagHits * 30 + (authenticSignalHits.coerceAtMost(4) * 14)
                    }
                    if (bestMatchType == null) {
                        promoteTier(MatchType.SEMANTIC_CONCEPT)
                    }
                }
            }
        }

        val finalMatchType = bestMatchType ?: return null
        if (score <= 0) return null

        val category = idxDoc.category
        if (category == SearchCategory.HADITH && totalMatchedTokens > 0) score += 20

        val isQuran = category == SearchCategory.QURAN_AYAT
        val surahNum = if (isQuran) idxDoc.targetId.toIntOrNull() else null
        val ayahNum = if (isQuran) idxDoc.targetSubIndex.coerceAtLeast(1) else null
        val isDirectQuran = isQuran && finalMatchType != MatchType.SEMANTIC_CONCEPT && finalMatchType != MatchType.FUZZY_MATCH

        return RankedSearchCandidate(
            relevanceScore = score,
            matchType = finalMatchType,
            category = category,
            surahNumber = surahNum,
            ayahNumber = ayahNum,
            parentId = idxDoc.targetId,
            subIndex = idxDoc.targetSubIndex,
            sectionKey = idxDoc.targetSectionKey,
            isSummaryDoc = idxDoc.isSummaryDoc,
            isDirectQuranTier = isDirectQuran,
            idxDoc = idxDoc,
            matchedTerms = matchedTerms.toList()
        )
    }

    /**
     * Organizes all scored candidates into clear, deterministic Islamic ordering (Tarteeb):
     * - Groups by SearchCategory ordered by strongest category relevance for the query
     * - Quran Ayat: Direct Reference -> Surah Title matches -> Direct/Literal Ayahs in canonical Surah:Ayah order -> Contextual Ayahs in Surah:Ayah order
     * - Duas / Ziyarat / Namaz / Amaal: Grouped by parent entry (best matching parent first), Summary/Overview ALWAYS first, then Section/Step 1, 2, 3...
     * - 14 Masumeen: Grouped by Masoom (best match, tie-break Masoom 1..14), Bio -> Character -> Martyrdom -> Events -> Sermons
     */
    private fun orderAndSelectCandidatesInTarteeb(
        candidates: List<RankedSearchCandidate>
    ): List<RankedSearchCandidate> {
        if (candidates.isEmpty()) return emptyList()

        val byCategory = candidates.groupBy { it.category }

        fun sectionRankMasoom(sectionKey: String): Int = when (sectionKey) {
            "bio" -> 0
            "character" -> 1
            "martyrdom" -> 2
            "events" -> 3
            "sermons" -> 4
            else -> 5
        }

        val orderedCategories = byCategory.entries
            .sortedWith(
                compareByDescending<Map.Entry<SearchCategory, List<RankedSearchCandidate>>> { entry ->
                    entry.value.maxOf { it.relevanceScore }
                }.thenBy { it.key.ordinal }
            )

        val finalSelection = ArrayList<RankedSearchCandidate>(180)
        val totalCap = 180

        for ((category, catList) in orderedCategories) {
            if (finalSelection.size >= totalCap) break

            val sortedCat: List<RankedSearchCandidate> = when (category) {
                SearchCategory.QURAN_AYAT -> {
                    catList.sortedWith(
                        compareBy<RankedSearchCandidate> { cand ->
                            when {
                                cand.matchType == MatchType.QURAN_REFERENCE -> 0
                                cand.isTopicPrimaryVerse -> 1
                                cand.sectionKey == "SURAH_META" && cand.matchType.rankWeight >= MatchType.TOKEN_MATCH.rankWeight -> 2
                                cand.isDirectQuranTier && cand.sectionKey != "SURAH_META" -> 3
                                cand.sectionKey != "SURAH_META" -> 4
                                else -> 5
                            }
                        }
                            .thenByDescending { it.relevanceScore / 200 }
                            .thenBy { it.surahNumber ?: Int.MAX_VALUE }
                            .thenBy { it.ayahNumber ?: Int.MAX_VALUE }
                            .thenByDescending { it.relevanceScore }
                    )
                }

                SearchCategory.DUAS,
                SearchCategory.ZIARAT,
                SearchCategory.NAMAZ,
                SearchCategory.AMAAL,
                SearchCategory.MASAIL -> {
                    val parentBestScore = HashMap<String, Int>(catList.size)
                    for (c in catList) {
                        val cur = parentBestScore[c.parentId] ?: Int.MIN_VALUE
                        if (c.relevanceScore > cur) parentBestScore[c.parentId] = c.relevanceScore
                    }
                    catList.sortedWith(
                        compareByDescending<RankedSearchCandidate> { parentBestScore[it.parentId] ?: it.relevanceScore }
                            .thenBy { it.parentId }
                            .thenBy { if (it.isSummaryDoc) 0 else 1 }
                            .thenBy { it.subIndex }
                            .thenByDescending { it.relevanceScore }
                    )
                }

                SearchCategory.MASUMEEN -> {
                    val parentBestScore = HashMap<String, Int>(16)
                    for (c in catList) {
                        val cur = parentBestScore[c.parentId] ?: Int.MIN_VALUE
                        if (c.relevanceScore > cur) parentBestScore[c.parentId] = c.relevanceScore
                    }
                    catList.sortedWith(
                        compareByDescending<RankedSearchCandidate> { parentBestScore[it.parentId] ?: it.relevanceScore }
                            .thenBy { it.parentId.toIntOrNull() ?: Int.MAX_VALUE }
                            .thenBy { sectionRankMasoom(it.sectionKey) }
                            .thenBy { it.subIndex }
                            .thenByDescending { it.relevanceScore }
                    )
                }

                SearchCategory.HADITH -> {
                    catList.sortedWith(
                        compareByDescending<RankedSearchCandidate> { it.relevanceScore }
                            .thenBy { it.parentId.toIntOrNull() ?: Int.MAX_VALUE }
                            .thenBy { it.subIndex }
                    )
                }

                else -> {
                    catList.sortedWith(
                        compareByDescending<RankedSearchCandidate> { it.relevanceScore }
                            .thenByDescending { it.matchType.rankWeight }
                            .thenBy { it.subIndex }
                    )
                }
            }

            val categoryCap = if (category == SearchCategory.QURAN_AYAT) 110 else 28
            val remainingGlobal = totalCap - finalSelection.size
            val takeCount = minOf(sortedCat.size, categoryCap, remainingGlobal)
            for (i in 0 until takeCount) {
                finalSelection.add(sortedCat[i])
            }
        }

        return finalSelection
    }

    private fun materializeCandidateResult(
        cand: RankedSearchCandidate,
        surahByNumber: Map<Int, com.example.data.model.Surah>,
        verseContextByKey: Map<String, Pair<Boolean, String>>,
        topicRelatedByKey: Map<String, List<String>>
    ): UniversalSearchResult {
        val idxDoc = cand.idxDoc!!
        val category = cand.category
        val matchedTerms = cand.matchedTerms
        val target = buildNavigationTarget(idxDoc, matchedTerms)
        val preview = buildRichPreviewSnippet(idxDoc, matchedTerms)

        return if (category == SearchCategory.QURAN_AYAT && target is SearchNavigationTarget.QuranAyat) {
            val sNum = target.surahNumber
            val aNum = target.ayahNumber
            val surah = surahByNumber[sNum]
            val key = "quran_${sNum}_$aNum"
            val ctxPair = verseContextByKey[key]
            val localTafsir = MohsinAliNajafiTafsirProvider.getAllSpecificTafasirForSearch(sNum, aNum)
            val isDirect = ctxPair?.first ?: cand.isDirectQuranTier
            UniversalSearchResult(
                docKey = idxDoc.docKey,
                category = category,
                titleEn = idxDoc.titleEn,
                titleAr = idxDoc.titleAr,
                titleUr = idxDoc.titleUr,
                previewSnippet = preview,
                referenceLabel = idxDoc.referenceLabel,
                matchedTerms = matchedTerms,
                matchType = cand.matchType,
                relevanceScore = cand.relevanceScore,
                target = target,
                arabicText = idxDoc.arabicText,
                urduTranslation = idxDoc.urduTranslation,
                englishTranslation = idxDoc.englishTranslation,
                surahNumber = sNum,
                ayahNumber = aNum,
                surahNameAr = surah?.arabicName.orEmpty(),
                surahNameUr = surah?.let { "سورہ ${it.englishName}" }.orEmpty(),
                surahNameEn = surah?.englishName.orEmpty(),
                shortTafseer = localTafsir.take(380),
                eventContext = ctxPair?.second.orEmpty(),
                isDirectQuranMention = isDirect,
                relatedReferences = topicRelatedByKey[key].orEmpty()
            )
        } else {
            val verifiedMasala = if (idxDoc.targetType == "VERIFIED_MASALA") {
                com.example.data.VerifiedMasailRepository.findById(appContext, idxDoc.targetId)
            } else {
                null
            }
            UniversalSearchResult(
                docKey = idxDoc.docKey,
                category = category,
                titleEn = idxDoc.titleEn,
                titleAr = idxDoc.titleAr,
                titleUr = idxDoc.titleUr,
                previewSnippet = preview,
                referenceLabel = idxDoc.referenceLabel,
                matchedTerms = matchedTerms,
                matchType = cand.matchType,
                relevanceScore = cand.relevanceScore,
                target = target,
                arabicText = idxDoc.arabicText,
                urduTranslation = idxDoc.urduTranslation,
                englishTranslation = idxDoc.englishTranslation,
                masalaSourceName = verifiedMasala?.sourceName.orEmpty(),
                masalaBookName = verifiedMasala?.bookName.orEmpty(),
                masalaChapter = verifiedMasala?.chapter.orEmpty(),
                masalaNumberLabel = verifiedMasala?.masalaNumber.orEmpty(),
                masalaPdfPageNumber = verifiedMasala?.pageNumber,
                masalaOfficialUrl = verifiedMasala?.officialSourceUrl.orEmpty(),
                masalaVerificationStatus = verifiedMasala?.verificationStatus.orEmpty()
            )
        }
    }

    private fun buildRichPreviewSnippet(idxDoc: IndexedDoc, matchedTerms: List<String>): String {
        val parts = ArrayList<String>(3)
        if (idxDoc.arabicText.isNotBlank()) parts.add(idxDoc.arabicText.trim())
        if (idxDoc.urduTranslation.isNotBlank()) parts.add(idxDoc.urduTranslation.trim())
        if (idxDoc.englishTranslation.isNotBlank()) parts.add(idxDoc.englishTranslation.trim())
        if (parts.isNotEmpty()) {
            val joined = parts.joinToString("\n")
            if (joined.length <= 420) return joined
            return parts.joinToString("\n") { p ->
                if (p.length <= 160) p else extractBestSnippet(p, matchedTerms, maxLen = 155)
            }
        }
        return extractBestSnippet(idxDoc.bodyText, matchedTerms, maxLen = 220)
    }

    private fun extractBestSnippet(
        text: String,
        matchedTerms: List<String>,
        maxLen: Int = 210
    ): String {
        val clean = text.trim()
        if (clean.length <= maxLen) return clean

        val lower = clean.lowercase()
        var bestPos = -1
        for (term in matchedTerms) {
            val idx = lower.indexOf(term.lowercase())
            if (idx >= 0) {
                bestPos = idx
                break
            }
        }
        if (bestPos < 0 && matchedTerms.isNotEmpty()) {
            val normBody = SearchTextNormalizer.normalizeForSearch(clean)
            for (term in matchedTerms) {
                val normIdx = normBody.indexOf(term)
                if (normIdx >= 0 && normBody.isNotEmpty()) {
                    bestPos = ((normIdx.toFloat() / normBody.length.toFloat()) * clean.length).toInt()
                    break
                }
            }
        }
        if (bestPos < 0) return clean.take(maxLen - 10) + "..."

        val start = (bestPos - 60).coerceAtLeast(0)
        val end = (start + maxLen).coerceAtMost(clean.length)
        val prefix = if (start > 0) "..." else ""
        val suffix = if (end < clean.length) "..." else ""
        return prefix + clean.substring(start, end) + suffix
    }

    suspend fun buildSuggestions(
        partialQuery: String,
        history: List<SearchHistoryRecord>
    ): List<SearchSuggestionItem> = withContext(Dispatchers.Default) {
        val trimmed = partialQuery.trim()
        if (trimmed.isBlank()) {
            val favAndRecent = history.take(4).map {
                SearchSuggestionItem(
                    text = it.query,
                    subtitle = if (it.isFavorite) "Favorite search" else "Recent search",
                    isCompletion = false
                )
            }
            return@withContext (favAndRecent + popularQueries).distinctBy { it.text.lowercase() }.take(10)
        }

        val norm = SearchTextNormalizer.normalizeForSearch(trimmed)
        val tokens = SearchTextNormalizer.tokenize(trimmed)
        val expandedTokens = SearchTextNormalizer.expandMultilingualTokens(tokens)
        val out = ArrayList<SearchSuggestionItem>(10)

        history.asSequence().filter {
            SearchTextNormalizer.normalizeForSearch(it.query).contains(norm)
        }.take(3).forEach {
            out.add(SearchSuggestionItem(it.query, if (it.isFavorite) "Favorite search" else "Recent search", false))
        }

        for ((item, itemNorm) in normalizedPhraseCatalog) {
            if (itemNorm.startsWith(norm) ||
                itemNorm.contains(norm) ||
                (tokens.isNotEmpty() && tokens.all { t -> itemNorm.contains(t) || SearchTextNormalizer.fuzzyTokenSimilarity(t, itemNorm) >= 0.78f })
            ) {
                out.add(item)
                if (out.size >= 8) break
            }
        }

        val mem = cachedMemoryIndex
        if (mem != null) {
            var sMatches = 0
            for (surah in mem.suggestionSurahs) {
                if (surah.enNorm.contains(norm) ||
                    surah.arNorm.contains(norm) ||
                    expandedTokens.any { t -> t.length >= 3 && (surah.enNorm.contains(t) || surah.arNorm.contains(t)) }
                ) {
                    out.add(
                        SearchSuggestionItem(
                            text = "Surah ${surah.englishName} 1",
                            subtitle = "${surah.arabicName} • Open Quran (${surah.ayahCount} Ayahs)",
                            isCompletion = true
                        )
                    )
                    sMatches++
                    if (sMatches >= 3) break
                }
            }
            var dMatches = 0
            for (entry in mem.suggestionDuas) {
                if (entry.enNorm.contains(norm) ||
                    entry.urNorm.contains(norm) ||
                    expandedTokens.any { t -> t.length >= 3 && (entry.enNorm.contains(t) || entry.urNorm.contains(t)) }
                ) {
                    out.add(
                        SearchSuggestionItem(
                            text = entry.title,
                            subtitle = "${entry.urduTitle} • ${entry.type}",
                            isCompletion = true
                        )
                    )
                    dMatches++
                    if (dMatches >= 3) break
                }
            }
        } else {
            val cachedSurahs = contentRepo.peekCachedQuran().orEmpty()
            var sMatches = 0
            for (surah in cachedSurahs) {
                val enNorm = SearchTextNormalizer.normalizeForSearch(surah.englishName)
                val arNorm = SearchTextNormalizer.normalizeArabicAndUrdu(surah.arabicName)
                if (enNorm.contains(norm) || arNorm.contains(norm) || expandedTokens.any { t -> t.length >= 3 && (enNorm.contains(t) || arNorm.contains(t)) }) {
                    out.add(
                        SearchSuggestionItem(
                            text = "Surah ${surah.englishName} 1",
                            subtitle = "${surah.arabicName} • Open Quran (${surah.ayahCount} Ayahs)",
                            isCompletion = true
                        )
                    )
                    sMatches++
                    if (sMatches >= 3) break
                }
            }
            val cachedDuas = contentRepo.peekCachedDuaZiarat().orEmpty()
            var dMatches = 0
            for (entry in cachedDuas) {
                val enNorm = SearchTextNormalizer.normalizeForSearch(entry.title)
                val urNorm = SearchTextNormalizer.normalizeArabicAndUrdu(entry.urduTitle)
                if (enNorm.contains(norm) || urNorm.contains(norm) || expandedTokens.any { t -> t.length >= 3 && (enNorm.contains(t) || urNorm.contains(t)) }) {
                    out.add(
                        SearchSuggestionItem(
                            text = entry.title,
                            subtitle = "${entry.urduTitle} • ${entry.type}",
                            isCompletion = true
                        )
                    )
                    dMatches++
                    if (dMatches >= 3) break
                }
            }
        }

        out.distinctBy { it.text.lowercase() }.take(8)
    }

    private fun buildNavigationTarget(
        doc: IndexedDoc,
        matchedTerms: List<String>
    ): SearchNavigationTarget {
        return when (doc.targetType) {
            "QURAN_AYAT" -> SearchNavigationTarget.QuranAyat(
                surahNumber = doc.targetId.toIntOrNull() ?: 1,
                ayahNumber = doc.targetSubIndex.coerceAtLeast(1)
            )
            "DUA_ZIARAT" -> {
                val hasAsciiMatch = matchedTerms.any { term -> term.any { it in 'a'..'z' } }
                val hasUrduScriptMatch = matchedTerms.any { term -> term.any { it in '\u0600'..'\u06FF' } }
                val prefTab = when {
                    doc.targetSectionKey == "URDU_2" -> "URDU_2"
                    hasAsciiMatch && !hasUrduScriptMatch -> "ENGLISH"
                    else -> ""
                }
                SearchNavigationTarget.DuaZiarat(
                    entryId = doc.targetId,
                    verseIndex = doc.targetSubIndex,
                    preferredTab = prefTab
                )
            }
            "NAMAZ" -> SearchNavigationTarget.Namaz(
                namazId = doc.targetId,
                stepIndex = doc.targetSubIndex
            )
            "AMAL_PDF_PAGE" -> {
                val item = com.example.data.AmalTozihRepository.findById(appContext, doc.targetId)
                SearchNavigationTarget.AmalPdfPage(
                    itemId = doc.targetId,
                    pdfPageNumber = item?.pdfPageNumber ?: doc.targetSubIndex.coerceAtLeast(1),
                    titleUr = item?.title ?: doc.targetSectionKey,
                    questionUr = item?.question ?: doc.titleEn
                )
            }
            "VERIFIED_MASALA" -> {
                val masala = com.example.data.VerifiedMasailRepository.findById(appContext, doc.targetId)
                SearchNavigationTarget.AmalPdfPage(
                    itemId = doc.targetId,
                    pdfPageNumber = masala?.pageNumber ?: doc.targetSubIndex.coerceAtLeast(1),
                    titleUr = masala?.chapter ?: doc.targetSectionKey,
                    questionUr = masala?.originalQuestion ?: doc.titleEn
                )
            }
            "AMAAL" -> SearchNavigationTarget.Amal(
                amalId = doc.targetId,
                itemIndex = doc.targetSubIndex
            )
            "MASUM_BIO" -> SearchNavigationTarget.MasumBiography(
                masumOrder = doc.targetId.toIntOrNull() ?: 1,
                sectionKey = doc.targetSectionKey.ifBlank { "bio" }
            )
            else -> SearchNavigationTarget.IslamicEvent(eventId = doc.targetId)
        }
    }

    private fun buildDoc(
        docKey: String,
        category: SearchCategory,
        titleEn: String,
        titleAr: String,
        titleUr: String,
        bodyText: String,
        arabicText: String = "",
        urduTranslation: String = "",
        englishTranslation: String = "",
        referenceLabel: String,
        targetType: String,
        targetId: String,
        targetSubIndex: Int,
        targetSectionKey: String,
        tokenPool: HashMap<String, String>? = null
    ): IndexedDoc {
        val normTitle = SearchTextNormalizer.normalizeForSearch("$titleEn $titleAr $titleUr")
        val normBody = SearchTextNormalizer.normalizeForSearch("$bodyText $referenceLabel")
        val titleTokens = HashSet<String>(8)
        val titleStemTokens = HashSet<String>(8)
        val bodyTokens = HashSet<String>(24)
        val stemTokens = HashSet<String>(16)

        fun intern(s: String): String = tokenPool?.getOrPut(s) { s } ?: s

        fun collectFromNormalized(text: String, outTok: MutableSet<String>, outStem: MutableSet<String>) {
            var start = -1
            for (i in 0..text.length) {
                val isSep = (i == text.length) || text[i] == ' ' || text[i] == ':' || text[i] == '/' || text[i] == '-'
                if (!isSep) {
                    if (start == -1) start = i
                } else if (start != -1) {
                    val tok = text.substring(start, i)
                    if (tok.length >= 2) {
                        outTok.add(intern(tok))
                        val canon = SearchTextNormalizer.canonicalizeToken(tok)
                        if (canon != tok && canon.length >= 2) outTok.add(intern(canon))
                        for (stem in SearchTextNormalizer.extractStems(tok)) {
                            if (stem.length >= 3) outStem.add(intern(stem))
                        }
                    }
                    start = -1
                }
            }
        }

        collectFromNormalized(normTitle, titleTokens, titleStemTokens)
        collectFromNormalized(normBody, bodyTokens, stemTokens)
        val allTokens = HashSet<String>(titleTokens.size + bodyTokens.size).apply {
            addAll(titleTokens)
            addAll(bodyTokens)
        }
        val allStems = HashSet<String>(titleStemTokens.size + stemTokens.size).apply {
            addAll(titleStemTokens)
            addAll(stemTokens)
        }

        val cappedNormBody = normBody.take(1600)
        val semanticTags = SearchSemanticEngine.extractDocumentConceptTags(
            normalizedText = if (normTitle.length + cappedNormBody.length < 1600) "$normTitle $cappedNormBody" else cappedNormBody,
            rawTokens = allTokens,
            stemTokens = allStems
        )

        val isSummaryDoc = targetSectionKey == "SUMMARY" ||
            targetSectionKey == "OVERVIEW" ||
            targetSectionKey == "SURAH_META" ||
            targetSectionKey == "bio"

        return IndexedDoc(
            docKey = docKey,
            category = category,
            titleEn = titleEn,
            titleAr = titleAr,
            titleUr = titleUr,
            bodyText = bodyText.take(1200),
            semanticTags = semanticTags,
            referenceLabel = referenceLabel,
            targetType = targetType,
            targetId = targetId,
            targetSubIndex = targetSubIndex,
            targetSectionKey = targetSectionKey,
            normTitle = normTitle,
            normBody = cappedNormBody,
            titleTokens = if (titleTokens.isEmpty()) emptySet() else titleTokens,
            titleStemTokens = if (titleStemTokens.isEmpty()) emptySet() else titleStemTokens,
            allTokens = if (allTokens.isEmpty()) emptySet() else allTokens,
            stemTokens = if (allStems.isEmpty()) emptySet() else allStems,
            isSummaryDoc = isSummaryDoc,
            arabicText = arabicText,
            urduTranslation = urduTranslation,
            englishTranslation = englishTranslation
        )
    }

    private fun buildContentFingerprint(
        surahs: List<com.example.data.model.Surah>,
        duaZiarat: List<com.example.data.model.DuaZiaratEntry>,
        namazGuides: List<com.example.data.model.NamazGuide>,
        amalList: List<com.example.data.model.AmalEntry>,
        biographies: List<com.example.data.model.MasumBiography>,
        eventsCount: Int,
        occasionsCount: Int
    ): String {
        val totalAyahs = surahs.sumOf { it.ayahs.size }
        val totalVerses = duaZiarat.sumOf { it.verses.size }
        val totalSteps = namazGuides.sumOf { it.steps.size }
        val totalAmalItems = amalList.sumOf { it.items.size }
        val totalHadith = biographies.sumOf { it.famous_hadith.size }
        return "v8_${surahs.size}_${totalAyahs}_${duaZiarat.size}_${totalVerses}_${namazGuides.size}_${totalSteps}_${amalList.size}_${totalAmalItems}_${biographies.size}_${totalHadith}_${eventsCount}_$occasionsCount"
    }

    private class ResolvedTokenBuckets(
        val rawToken: String,
        val exactTokens: Set<String>,
        val partialAndStemTokens: Set<String>,
        val translationTokens: Set<String>,
        val fuzzyTokens: Set<String>
    )

    private class IndexedDoc(
        val docKey: String,
        val category: SearchCategory,
        val titleEn: String,
        val titleAr: String,
        val titleUr: String,
        val bodyText: String,
        val semanticTags: String,
        val referenceLabel: String,
        val targetType: String,
        val targetId: String,
        val targetSubIndex: Int,
        val targetSectionKey: String,
        val normTitle: String,
        val normBody: String,
        val titleTokens: Set<String>,
        val titleStemTokens: Set<String>,
        val allTokens: Set<String>,
        val stemTokens: Set<String>,
        val isSummaryDoc: Boolean,
        val arabicText: String,
        val urduTranslation: String,
        val englishTranslation: String
    ) {
        fun toEntity(): SearchIndexEntity = SearchIndexEntity(
            docKey = docKey,
            category = category.name,
            filterGroup = category.filterGroup.name,
            titleEn = titleEn,
            titleAr = titleAr,
            titleUr = titleUr,
            bodyText = bodyText,
            normalizedSearchText = "$normTitle $normBody".take(1600),
            semanticTags = semanticTags,
            referenceLabel = referenceLabel,
            targetType = targetType,
            targetId = targetId,
            targetSubIndex = targetSubIndex,
            targetSectionKey = targetSectionKey
        )
    }

    private class IntArrayList(initialCapacity: Int = 8) {
        var data = IntArray(initialCapacity)
        var size = 0

        fun addUniqueLast(value: Int) {
            if (size > 0 && data[size - 1] == value) return
            if (size == data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[size++] = value
        }
    }

    private class RankedSearchCandidate(
        val relevanceScore: Int,
        val matchType: MatchType,
        val category: SearchCategory,
        val surahNumber: Int?,
        val ayahNumber: Int?,
        val parentId: String,
        val subIndex: Int,
        val sectionKey: String,
        val isSummaryDoc: Boolean,
        val isDirectQuranTier: Boolean,
        val isTopicPrimaryVerse: Boolean = false,
        val idxDoc: IndexedDoc? = null,
        val matchedTerms: List<String> = emptyList(),
        val preBuiltResult: UniversalSearchResult? = null
    )

    private class PreNormalizedSurahSuggestion(
        val englishName: String,
        val arabicName: String,
        val ayahCount: Int,
        val enNorm: String,
        val arNorm: String
    )

    private class PreNormalizedDuaSuggestion(
        val title: String,
        val urduTitle: String,
        val type: String,
        val enNorm: String,
        val urNorm: String
    )

    private class InMemorySearchIndex(
        val fingerprint: String,
        val allDocs: List<IndexedDoc>,
        val surahs: List<com.example.data.model.Surah>,
        val surahByNumber: Map<Int, com.example.data.model.Surah>,
        val suggestionSurahs: List<PreNormalizedSurahSuggestion>,
        val suggestionDuas: List<PreNormalizedDuaSuggestion>,
        val tokenToDocIndices: Map<String, IntArrayList>,
        val stemToDocIndices: Map<String, IntArrayList>,
        val conceptToDocIndices: Map<String, IntArrayList>,
        val vocabList: List<String>,
        val prefix2ToVocabIndices: Map<String, IntArrayList>,
        val skeletonToVocabIndices: Map<String, IntArrayList>,
        val urduPhoneticSkeletonToVocabIndices: Map<String, IntArrayList>,
        val charBucketToVocabIndices: Map<Char, IntArrayList>
    )

    companion object {
        val POPULAR_QUERIES: List<SearchSuggestionItem> = listOf(
            SearchSuggestionItem("Firaun", "Pharaoh / فرعون — all Quranic verses & context", false),
            SearchSuggestionItem("Namrood", "نمرود — contextual Quranic references & Tafseer", false),
            SearchSuggestionItem("Saba", "سبا — Queen Bilqis & Prophet Sulaiman (AS)", false),
            SearchSuggestionItem("Qaroon", "قارون — arrogance, wealth & Quranic lesson", false),
            SearchSuggestionItem("Haman", "ہامان — minister of Firaun in the Quran", false),
            SearchSuggestionItem("Hazrat Musa", "موسیٰؑ — complete Quranic story & verses", false),
            SearchSuggestionItem("Hazrat Ibrahim", "ابراہیمؑ — Khalilullah, fire miracle & Kaaba", false),
            SearchSuggestionItem("Ashab-e-Kahf", "اصحابِ کہف — Companions of the Cave", false),
            SearchSuggestionItem("Zulqarnain", "ذوالقرنین — journeys & barrier of Yajooj Majooj", false),
            SearchSuggestionItem("Karbala", "کربلا — thematic Shia Tafseer & Ahlul Bayt refs", false),
            SearchSuggestionItem("Gham", "Grief, sorrow, patience & comfort", false),
            SearchSuggestionItem("Sabr", "Patience in Quran, Duas & Ahlul Bayt Hadith", false),
            SearchSuggestionItem("2:255", "Direct jump to Ayat al-Kursi", false)
        )

        private val PURE_NUMERIC_REF_REGEX = Regex(
            "^\\s*(?:surah|sura|سورة|سورہ)?\\s*\\d{1,3}\\s*[:\\-/\\s]\\s*\\d{1,3}\\s*$",
            RegexOption.IGNORE_CASE
        )

        private val indexMutex = Mutex()
        private val memoryMutex = Mutex()
        private val queryCacheLock = Any()

        private val queryResultCache = object : LinkedHashMap<String, UniversalSearchResponse>(48, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, UniversalSearchResponse>?): Boolean {
                return size > 48
            }
        }

        @Volatile
        private var cachedDiscoveredTopics: List<OfflineDiscoveredTopicEntity>? = null

        @Volatile
        private var cachedMemoryIndex: InMemorySearchIndex? = null

        @Volatile
        private var verifiedIndexedHash: String? = null

        @Volatile
        private var verifiedIndexedCount: Int = 0

        private fun getCachedResponse(key: String): UniversalSearchResponse? = synchronized(queryCacheLock) {
            queryResultCache[key]
        }

        private fun putCachedResponse(key: String, response: UniversalSearchResponse) = synchronized(queryCacheLock) {
            if (response.errorMessage == null) {
                queryResultCache[key] = response
            }
        }

        private fun invalidateDiscoveredTopicsAndQueryCache() {
            cachedDiscoveredTopics = null
            synchronized(queryCacheLock) {
                queryResultCache.clear()
            }
        }

        fun invalidateMemoryIndex() {
            cachedMemoryIndex = null
            verifiedIndexedHash = null
            invalidateDiscoveredTopicsAndQueryCache()
        }

        fun trimMemoryCaches(dropIndex: Boolean) {
            synchronized(queryCacheLock) {
                queryResultCache.clear()
            }
            if (dropIndex) {
                cachedDiscoveredTopics = null
                cachedMemoryIndex = null
            }
        }
    }
}
