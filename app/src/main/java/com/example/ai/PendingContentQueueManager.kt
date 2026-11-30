package com.example.ai

import android.content.Context
import com.example.data.local.AiContentCategory
import com.example.data.local.AiContentDao
import com.example.data.local.AiContentQueueEntity
import com.example.data.local.AiQueueStatus
import com.example.data.local.ShiaAppDatabase
import com.example.data.repository.MohsinAliNajafiTafsirProvider
import com.example.data.repository.OfflineContentRepository
import com.example.data.repository.ShiaIslamicEventsRepository
import com.example.data.repository.TafsirAlMizanProvider
import com.example.data.repository.TafsirNoorAlThaqalaynProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContentScanReport(
    val newlyQueuedCount: Int,
    val totalQueueItems: Int,
    val missingDuasCount: Int,
    val missingZiaratCount: Int,
    val missingQuranTranslationCount: Int,
    val missingQuranTafseerCount: Int,
    val missingOtherCount: Int
)

/**
 * Automatic Content Detection & Prioritized Queue Builder.
 *
 * Scans the entire Shia app offline library (Duas, Ziyarats, Quran Ayahs, Quran Tafseer,
 * Islamic Events, and 14 Masoomeen Biographies) for missing Urdu translations, missing Urdu
 * Tafseer, or "Coming Soon" placeholders, and populates the Room `ai_content_queue` in the
 * exact priority order required by the application.
 *
 * NEVER overwrites existing verified Urdu translations or original Arabic text.
 */
class PendingContentQueueManager(
    context: Context,
    private val contentRepo: OfflineContentRepository = OfflineContentRepository(context),
    private val aiDao: AiContentDao = ShiaAppDatabase.getInstance(context).aiContentDao()
) {
    private val appContext = context.applicationContext

    private val duaPriorityKeywords = listOf(
        listOf("tawassul", "توسل"),
        listOf("kumayl", "kumail", "کمیل"),
        listOf("abu hamza", "thumali", "ابوحمزہ", "ثمالی"),
        listOf("jawshan kabeer", "joshane kabeer", "jawshan kabir", "جوشن کبیر"),
        listOf("jawshan saghir", "jawshan sagheer", "joshane saghir", "جوشن صغیر"),
        listOf("mashlool", "mashlul", "مشلول")
    )

    private val ziaratPriorityKeywords = listOf(
        listOf("ashura", "عاشورہ"),
        listOf("waritha", "warisa", "وارثہ"),
        listOf("aminullah", "aminallah", "امین اللہ"),
        listOf("ale yasin", "aal e yasin", "aale yasin", "آل یس", "آلِ یٰس"),
        listOf("jamia kabeera", "jami'a kabeera", "jamia kabira", "جامعہ کبیرہ")
    )

    /**
     * High-priority Quran Surahs scanned first for AI Urdu Tafseer completion where
     * specific ayah-level Tafseer is not yet authored in the offline Tafsir providers.
     */
    private val priorityTafseerSurahs = listOf(
        1, 2, 3, 4, 5, 18, 19, 20, 27, 28, 33, 36, 42, 55, 56, 67, 76, 89, 97, 108, 112, 113, 114
    )

    suspend fun scanAppAndEnqueueMissing(maxNewTafseerItems: Int = 120): ContentScanReport =
        withContext(Dispatchers.IO) {
            val completedIds = aiDao.getAllCompletedIds().toHashSet()
            val existingQueueIds = aiDao.getAllQueueItems().map { it.contentId }.toHashSet()
            val toInsert = mutableListOf<AiContentQueueEntity>()

            var missingDuas = 0
            var missingZiarat = 0
            var missingQuranTr = 0
            var missingQuranTafseer = 0
            var missingOther = 0

            // 1. DUAS — Exact priority order (Tawassul -> Kumayl -> Abu Hamza -> Jawshan Kabeer -> Jawshan Saghir -> Mashlool -> Remaining)
            val allEntries = runCatching { contentRepo.getDuaZiaratEntries() }.getOrDefault(emptyList())
            val sortedDuas = allEntries
                .filter { it.type.equals("DUA", ignoreCase = true) }
                .sortedWith(
                    compareBy<com.example.data.model.DuaZiaratEntry> { rankByKeywords(it.id, it.title, it.urduTitle, duaPriorityKeywords) }
                        .thenBy { it.title }
                )

            var seq = 1_000
            for (dua in sortedDuas) {
                dua.verses.forEachIndexed { idx, verse ->
                    val arabic = verse.arabic.trim()
                    if (arabic.isNotBlank() && isMissingOrPlaceholder(verse.urduTranslation)) {
                        missingDuas++
                        val contentId = "dua:${dua.id}:v$idx"
                        if (contentId !in completedIds && contentId !in existingQueueIds) {
                            toInsert.add(
                                AiContentQueueEntity(
                                    contentId = contentId,
                                    parentId = dua.id,
                                    itemIndex = idx,
                                    category = AiContentCategory.DUA,
                                    sequenceOrder = seq,
                                    titleEn = "${dua.title} • Part ${idx + 1}",
                                    titleUr = "${dua.urduTitle.ifBlank { dua.title }} (حصہ ${idx + 1})",
                                    originalArabic = arabic,
                                    existingEnglish = verse.translation.takeUnless { isMissingOrPlaceholder(it) }.orEmpty(),
                                    status = AiQueueStatus.PENDING
                                )
                            )
                        }
                        seq++
                    }
                }
            }

            // 2. ZIYARATS — Exact priority order (Ashura -> Waritha -> Aminullah -> Ale Yasin -> Jami'a Kabeera -> Remaining)
            val sortedZiarats = allEntries
                .filter { it.type.equals("ZIARAT", ignoreCase = true) }
                .sortedWith(
                    compareBy<com.example.data.model.DuaZiaratEntry> { rankByKeywords(it.id, it.title, it.urduTitle, ziaratPriorityKeywords) }
                        .thenBy { it.title }
                )

            seq = 100_000
            for (ziarat in sortedZiarats) {
                ziarat.verses.forEachIndexed { idx, verse ->
                    val arabic = verse.arabic.trim()
                    if (arabic.isNotBlank() && isMissingOrPlaceholder(verse.urduTranslation)) {
                        missingZiarat++
                        val contentId = "ziarat:${ziarat.id}:v$idx"
                        if (contentId !in completedIds && contentId !in existingQueueIds) {
                            toInsert.add(
                                AiContentQueueEntity(
                                    contentId = contentId,
                                    parentId = ziarat.id,
                                    itemIndex = idx,
                                    category = AiContentCategory.ZIARAT,
                                    sequenceOrder = seq,
                                    titleEn = "${ziarat.title} • Part ${idx + 1}",
                                    titleUr = "${ziarat.urduTitle.ifBlank { ziarat.title }} (حصہ ${idx + 1})",
                                    originalArabic = arabic,
                                    existingEnglish = verse.translation.takeUnless { isMissingOrPlaceholder(it) }.orEmpty(),
                                    status = AiQueueStatus.PENDING
                                )
                            )
                        }
                        seq++
                    }
                }
            }

            // 3. QURAN — Missing Urdu Translations FIRST, then Missing Urdu Tafseer
            val surahs = runCatching { contentRepo.getQuranSurahs() }.getOrDefault(emptyList())
            seq = 200_000
            for (surah in surahs) {
                for (ayah in surah.ayahs) {
                    if (ayah.arabic.isNotBlank() && isMissingOrPlaceholder(ayah.urduTranslation)) {
                        missingQuranTr++
                        val contentId = "quran_tr:${surah.number}:${ayah.number}"
                        if (contentId !in completedIds && contentId !in existingQueueIds) {
                            toInsert.add(
                                AiContentQueueEntity(
                                    contentId = contentId,
                                    parentId = "surah_${surah.number}",
                                    itemIndex = ayah.number,
                                    category = AiContentCategory.QURAN_TRANSLATION,
                                    sequenceOrder = seq,
                                    titleEn = "Surah ${surah.englishName} (${surah.number}:${ayah.number})",
                                    titleUr = "سورہ ${surah.arabicName} • آیت ${ayah.number}",
                                    surahNumber = surah.number,
                                    ayahNumber = ayah.number,
                                    originalArabic = ayah.arabic.trim(),
                                    existingEnglish = ayah.translation.takeUnless { isMissingOrPlaceholder(it) }.orEmpty(),
                                    status = AiQueueStatus.PENDING
                                )
                            )
                        }
                        seq++
                    }
                }
            }

            // 4. QURAN TAFSEER — Queue missing specific Urdu Tafseer starting with priority Surahs
            seq = 300_000
            var addedTafseerCount = 0
            val orderedSurahsForTafseer = surahs.sortedWith(
                compareBy<com.example.data.model.Surah> { s ->
                    val idx = priorityTafseerSurahs.indexOf(s.number)
                    if (idx >= 0) idx else 1000 + s.number
                }
            )
            for (surah in orderedSurahsForTafseer) {
                if (addedTafseerCount >= maxNewTafseerItems) break
                for (ayah in surah.ayahs) {
                    if (addedTafseerCount >= maxNewTafseerItems) break
                    val hasSpecificAuthored =
                        MohsinAliNajafiTafsirProvider.getSpecificTafsirOrNull(surah.number, ayah.number) != null ||
                            TafsirAlMizanProvider.getSpecificTafsirOrNull(surah.number, ayah.number) != null ||
                            TafsirNoorAlThaqalaynProvider.getSpecificTafsirOrNull(surah.number, ayah.number) != null
                    if (!hasSpecificAuthored && ayah.arabic.isNotBlank()) {
                        val contentId = "quran_tafsir:${surah.number}:${ayah.number}"
                        if (contentId !in completedIds && contentId !in existingQueueIds) {
                            missingQuranTafseer++
                            toInsert.add(
                                AiContentQueueEntity(
                                    contentId = contentId,
                                    parentId = "surah_${surah.number}",
                                    itemIndex = ayah.number,
                                    category = AiContentCategory.QURAN_TAFSEER,
                                    sequenceOrder = seq,
                                    titleEn = "Tafseer: Surah ${surah.englishName} (${surah.number}:${ayah.number})",
                                    titleUr = "تفسیرِ سورہ ${surah.arabicName} • آیت ${ayah.number}",
                                    surahNumber = surah.number,
                                    ayahNumber = ayah.number,
                                    originalArabic = ayah.arabic.trim(),
                                    existingEnglish = ayah.translation.takeUnless { isMissingOrPlaceholder(it) }.orEmpty(),
                                    status = AiQueueStatus.PENDING
                                )
                            )
                            addedTafseerCount++
                        }
                        seq++
                    }
                }
            }

            // 5. OTHER ISLAMIC CONTENT — Incomplete Islamic Event explanations & Masoomeen Urdu biographies
            seq = 400_000
            for (event in ShiaIslamicEventsRepository.allEvents) {
                val needsUrdu = isMissingOrPlaceholder(event.historicalInfoUr) || event.historicalInfoUr.trim().length < 25
                if (needsUrdu && (event.historicalInfoEn.isNotBlank() || event.shortBiographyEn.isNotBlank())) {
                    missingOther++
                    val contentId = "event_ur:${event.id}"
                    if (contentId !in completedIds && contentId !in existingQueueIds) {
                        toInsert.add(
                            AiContentQueueEntity(
                                contentId = contentId,
                                parentId = event.id,
                                itemIndex = 0,
                                category = AiContentCategory.ISLAMIC_EVENT,
                                sequenceOrder = seq,
                                titleEn = "Event Explanation: ${event.personalityNameEn}",
                                titleUr = "تاریخی وضاحت: ${event.personalityNameUr.ifBlank { event.personalityNameEn }}",
                                originalArabic = event.personalityNameAr.ifBlank { event.personalityNameEn },
                                existingEnglish = listOf(event.shortBiographyEn, event.historicalInfoEn)
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n\n"),
                                status = AiQueueStatus.PENDING
                            )
                        )
                    }
                    seq++
                }
            }

            val biographies = runCatching { contentRepo.getMasumeenBiographies() }.getOrDefault(emptyList())
            for (bio in biographies) {
                if (isMissingOrPlaceholder(bio.biography.urdu) && bio.biography.english.isNotBlank()) {
                    missingOther++
                    val contentId = "masum_bio:${bio.order}"
                    if (contentId !in completedIds && contentId !in existingQueueIds) {
                        toInsert.add(
                            AiContentQueueEntity(
                                contentId = contentId,
                                parentId = "masum_${bio.order}",
                                itemIndex = bio.order,
                                category = AiContentCategory.MASUM_BIO,
                                sequenceOrder = seq,
                                titleEn = "Biography: ${bio.name_en}",
                                titleUr = "سیرتِ طیبہ: ${bio.name_ur.ifBlank { bio.name_en }}",
                                originalArabic = bio.biography.arabic.ifBlank { bio.name_ar },
                                existingEnglish = bio.biography.english,
                                status = AiQueueStatus.PENDING
                            )
                        )
                    }
                    seq++
                }
            }

            if (toInsert.isNotEmpty()) {
                // Insert in safe SQLite chunks
                toInsert.chunked(250).forEach { batch ->
                    aiDao.insertQueueItemsIgnoreExisting(batch)
                }
            }

            val finalQueueCount = aiDao.getAllQueueItems().size
            ContentScanReport(
                newlyQueuedCount = toInsert.size,
                totalQueueItems = finalQueueCount,
                missingDuasCount = missingDuas,
                missingZiaratCount = missingZiarat,
                missingQuranTranslationCount = missingQuranTr,
                missingQuranTafseerCount = missingQuranTafseer,
                missingOtherCount = missingOther
            )
        }

    private fun rankByKeywords(
        id: String,
        titleEn: String,
        titleUr: String,
        priorityGroups: List<List<String>>
    ): Int {
        val haystack = "${id.lowercase()} ${titleEn.lowercase()} $titleUr"
        priorityGroups.forEachIndexed { idx, group ->
            if (group.any { kw -> haystack.contains(kw) }) return idx
        }
        return 100
    }

    companion object {
        fun isMissingOrPlaceholder(text: String?): Boolean {
            if (text.isNullOrBlank()) return true
            val t = text.trim().lowercase()
            return t == "coming soon" ||
                t.startsWith("coming soon") ||
                t == "n/a" ||
                t == "tbd" ||
                t == "todo" ||
                t == "translation coming soon" ||
                t == "urdu translation coming soon" ||
                t == "-"
        }
    }
}
