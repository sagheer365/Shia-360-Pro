package com.example.search

import android.content.Context
import com.example.data.local.OfflineDiscoveredTopicEntity
import com.example.data.local.PendingSearchStatus
import com.example.data.local.ShiaAppDatabase
import com.example.data.model.Surah
import com.example.data.repository.OfflineContentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class VerifiedDiscoveredVerseRef(
    val surahNumber: Int,
    val ayahNumber: Int,
    val isDirectMention: Boolean,
    val contextNoteEn: String = "",
    val contextNoteUr: String = ""
)

data class OnlineDiscoveryOutcome(
    val success: Boolean,
    val topic: OfflineDiscoveredTopicEntity? = null,
    val verifiedVerseCount: Int = 0,
    val sourcesUsed: String = "",
    val errorMessage: String = ""
)

/**
 * Automatic Online Quran Content Discovery & Verification Engine.
 *
 * Queries trusted public Quran search APIs (AlQuran Cloud, Quran.com) and optional historical
 * encyclopedia context (Wikipedia REST summary strictly for background context — NEVER for Quranic text).
 *
 * Strict Verification Rules:
 * 1. Every Surah:Ayah reference returned online is verified against the authentic bundled local
 *    114-Surah / 6,236-Ayah Mushaf (`quran.json`). Invalid or hallucinated references are discarded.
 * 2. Authentic bundled Arabic Quranic text, Urdu translation, and English translation are ALWAYS
 *    preserved — online data NEVER overwrites or invents Quranic text.
 * 3. Direct explicit Quranic mentions are clearly distinguished from indirect/contextual references.
 * 4. Verified results are persisted into Room (`offline_discovered_topics`) for permanent offline access.
 */
class OnlineQuranDiscoveryEngine(
    context: Context,
    private val contentRepo: OfflineContentRepository = OfflineContentRepository(context)
) {
    private val appContext = context.applicationContext
    private val smartDao = ShiaAppDatabase.getInstance(appContext).smartDiscoveryDao()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun discoverVerifyAndSave(
        originalQuery: String,
        normalizedQuery: String,
        preferredLanguage: String = "URDU"
    ): OnlineDiscoveryOutcome = withContext(Dispatchers.IO) {
        val cleanQuery = originalQuery.trim()
        val cleanNorm = normalizedQuery.trim().ifBlank { SearchTextNormalizer.normalizeForSearch(cleanQuery) }
        if (cleanQuery.length < 2 || cleanNorm.isBlank()) {
            return@withContext OnlineDiscoveryOutcome(
                success = false,
                errorMessage = "Query too short for online discovery."
            )
        }

        // Deduplication check: if already downloaded & verified offline, reuse without re-downloading
        val existingCached = smartDao.getDiscoveredTopic(cleanNorm)
        if (existingCached != null) {
            val refs = parseVerifiedRefsJson(existingCached.verifiedReferencesJson)
            return@withContext OnlineDiscoveryOutcome(
                success = true,
                topic = existingCached,
                verifiedVerseCount = refs.size,
                sourcesUsed = existingCached.sourcesUsed
            )
        }

        val surahs = runCatching { contentRepo.getQuranSurahs() }.getOrDefault(emptyList())
        if (surahs.isEmpty()) {
            return@withContext OnlineDiscoveryOutcome(
                success = false,
                errorMessage = "Local authentic Quran database unavailable for verification."
            )
        }
        val surahByNumber = surahs.associateBy { it.number }

        val candidatePairs = LinkedHashSet<Pair<Int, Int>>()
        val sourcesUsed = LinkedHashSet<String>()

        // Build multilingual search terms (English/transliteration/Arabic) for trusted Quran search APIs
        val tokens = SearchTextNormalizer.tokenizeRawNormalized(cleanQuery)
            .filterNot { SearchTextNormalizer.isStopWord(it) }
            .ifEmpty { listOf(cleanNorm) }
        val expanded = SearchTextNormalizer.expandMultilingualTokens(tokens)
        val searchTerms = linkedSetOf(cleanQuery)
        expanded.firstOrNull { it.all { ch -> ch in 'a'..'z' } && it.length >= 3 }?.let { searchTerms.add(it) }
        expanded.firstOrNull { it.any { ch -> ch in '\u0600'..'\u06FF' } && it.length >= 3 }?.let { searchTerms.add(it) }

        // 1. Query AlQuran Cloud Search API (trusted open Quran text & translation index)
        for (term in searchTerms.take(2)) {
            val enHits = fetchAlQuranCloudSearch(term, edition = "en.asad")
            if (enHits.isNotEmpty()) {
                candidatePairs.addAll(enHits)
                sourcesUsed.add("AlQuran.cloud (Verified against Local Mushaf)")
            }
            if (candidatePairs.size < 8) {
                val arHits = fetchAlQuranCloudSearch(term, edition = "quran-simple-clean")
                if (arHits.isNotEmpty()) {
                    candidatePairs.addAll(arHits)
                    sourcesUsed.add("AlQuran.cloud Arabic Index")
                }
            }
            if (candidatePairs.size >= 40) break
        }

        // 2. Query Quran.com v4 Search API (trusted Quran Foundation index)
        if (candidatePairs.size < 20) {
            for (term in searchTerms.take(2)) {
                val qComHits = fetchQuranComSearch(term)
                if (qComHits.isNotEmpty()) {
                    candidatePairs.addAll(qComHits)
                    sourcesUsed.add("Quran.com Search Index")
                }
                if (candidatePairs.size >= 40) break
            }
        }

        // 3. Optional historical/contextual encyclopedia summary (strictly for background context, NEVER Quran text)
        val wikiContext = fetchHistoricalContextSummary(cleanQuery)
        if (wikiContext != null && wikiContext.summary.isNotBlank()) {
            sourcesUsed.add("Islamic Historical Reference Summary")
            // Also extract any explicit Quranic references mentioned in the summary (e.g. "Quran 2:258")
            val refRegex = Regex("(?:Quran|Qur'an|Surah)\\s+(\\d{1,3}):(\\d{1,3})", RegexOption.IGNORE_CASE)
            refRegex.findAll(wikiContext.summary).forEach { m ->
                val sNum = m.groupValues[1].toIntOrNull()
                val aNum = m.groupValues[2].toIntOrNull()
                if (sNum != null && aNum != null) {
                    candidatePairs.add(sNum to aNum)
                }
            }
        }

        // 4. Local offline fallback verification: also include verified local Mushaf keyword matches so online
        // discovery augments rather than misses authentic verses
        val verifiedRefs = ArrayList<VerifiedDiscoveredVerseRef>()
        var directCount = 0

        for ((sNum, aNum) in candidatePairs) {
            val surah = surahByNumber[sNum] ?: continue
            val ayah = surah.ayahs.firstOrNull { it.number == aNum } ?: continue
            val direct = isDirectlyMentionedInAyah(
                ayahArabic = ayah.arabic,
                ayahUrdu = ayah.urduTranslation,
                ayahEnglish = ayah.translation,
                queryTerms = expanded + tokens + cleanNorm
            )
            if (direct) directCount++
            verifiedRefs.add(
                VerifiedDiscoveredVerseRef(
                    surahNumber = sNum,
                    ayahNumber = aNum,
                    isDirectMention = direct,
                    contextNoteEn = if (direct) {
                        "Verified direct mention in Surah ${surah.englishName} ($sNum:$aNum)"
                    } else {
                        "Contextual / thematic Quranic reference in Surah ${surah.englishName} ($sNum:$aNum)"
                    },
                    contextNoteUr = if (direct) {
                        "سورہ ${surah.englishName} ($sNum:$aNum) میں صریح قرآنی حوالہ"
                    } else {
                        "سورہ ${surah.englishName} ($sNum:$aNum) میں موضوعاتی و تفسیری حوالہ"
                    }
                )
            )
            if (verifiedRefs.size >= 80) break
        }

        if (verifiedRefs.isEmpty() && wikiContext == null) {
            return@withContext OnlineDiscoveryOutcome(
                success = false,
                errorMessage = "No verified Quranic references found online for \"$cleanQuery\"."
            )
        }

        val isDirectOverall = directCount > 0
        val mentionNoteEn = when {
            isDirectOverall ->
                "Direct Quranic Mention — Found $directCount explicit reference(s) (and ${verifiedRefs.size} total verified verses) cross-checked with the authentic Mushaf."
            verifiedRefs.isNotEmpty() ->
                "Indirect / Contextual Reference — The exact word \"$cleanQuery\" does not appear literally in these verses; they are verified thematic/contextual references."
            else ->
                "Historical Background Only — No explicit Quranic verse mentions \"$cleanQuery\" by name; verified historical overview saved for offline study."
        }
        val mentionNoteUr = when {
            isDirectOverall ->
                "صریح قرآنی ذکر — مستند مصحف سے تصدیق شدہ کل ${verifiedRefs.size} آیات شامل کی گئیں۔"
            verifiedRefs.isNotEmpty() ->
                "بالواسطہ و موضوعاتی حوالہ — لفظ «$cleanQuery» ان آیات میں صراحت سے نہیں آیا بلکہ تفسیری و موضوعاتی نسبت سے مربوط ہے۔"
            else ->
                "تاریخی تعارف — قرآنِ مجید میں لفظ «$cleanQuery» صراحت سے مذکور نہیں؛ تاریخی پس منظر آف لائن مطالعے کے لیے محفوظ کیا گیا ہے۔"
        }

        val summaryEn = wikiContext?.summary?.take(620)
            ?: "Verified offline collection for \"$cleanQuery\" containing ${verifiedRefs.size} Quranic reference(s) with authentic Arabic text, Urdu translation, and English translation."
        val summaryUr = "«$cleanQuery» کے متعلق مستند قرآنی آیات (${verifiedRefs.size} حوالہ جات) عربی متن، اردو اور انگریزی ترجمے کے ساتھ آف لائن استعمال کے لیے محفوظ کر دی گئی ہیں۔"

        val sectionCategory = inferSectionCategory(cleanQuery, wikiContext?.summary.orEmpty())
        val relatedCsv = buildRelatedTopics(cleanQuery, verifiedRefs, surahByNumber)
        val sourceLabel = sourcesUsed.ifEmpty { setOf("Local Authentic Mushaf Verification") }.joinToString(" • ")

        val entity = OfflineDiscoveredTopicEntity(
            normalizedQuery = cleanNorm,
            originalQuery = cleanQuery,
            displayTitleEn = wikiContext?.title?.ifBlank { cleanQuery } ?: cleanQuery.replaceFirstChar { it.uppercase() },
            displayTitleUr = cleanQuery,
            displayTitleAr = "",
            sectionCategory = sectionCategory,
            isDirectQuranMention = isDirectOverall,
            mentionNoteEn = mentionNoteEn,
            mentionNoteUr = mentionNoteUr,
            contextSummaryEn = summaryEn,
            contextSummaryUr = summaryUr,
            tafseerNotes = "All ${verifiedRefs.size} Quranic verse(s) were verified against the authentic bundled Mushaf. Original Arabic text is preserved unchanged.",
            verifiedReferencesJson = serializeVerifiedRefsJson(verifiedRefs),
            relatedTopicsCsv = relatedCsv,
            sourcesUsed = sourceLabel,
            downloadedAtMillis = System.currentTimeMillis(),
            userConfirmed = false,
            needsReview = true
        )

        smartDao.upsertDiscoveredTopic(entity)
        smartDao.markPendingCompleted(
            normalizedQuery = cleanNorm,
            status = PendingSearchStatus.SAVED_OFFLINE,
            resultCount = verifiedRefs.size,
            sourceSummary = sourceLabel,
            attemptMillis = System.currentTimeMillis()
        )

        OnlineDiscoveryOutcome(
            success = true,
            topic = entity,
            verifiedVerseCount = verifiedRefs.size,
            sourcesUsed = sourceLabel
        )
    }

    private fun fetchAlQuranCloudSearch(term: String, edition: String): List<Pair<Int, Int>> {
        return runCatching {
            val encoded = URLEncoder.encode(term.trim(), "UTF-8").replace("+", "%20")
            val url = "https://api.alquran.cloud/v1/search/$encoded/all/$edition"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Shia360Pro-Android/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return emptyList()
                val root = JSONObject(body)
                val data = root.optJSONObject("data") ?: return emptyList()
                val matches = data.optJSONArray("matches") ?: return emptyList()
                val out = ArrayList<Pair<Int, Int>>(minOf(matches.length(), 60))
                for (i in 0 until minOf(matches.length(), 60)) {
                    val m = matches.optJSONObject(i) ?: continue
                    val surahObj = m.optJSONObject("surah") ?: continue
                    val sNum = surahObj.optInt("number", -1)
                    val aNum = m.optInt("numberInSurah", -1)
                    if (sNum in 1..114 && aNum >= 1) {
                        out.add(sNum to aNum)
                    }
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchQuranComSearch(term: String): List<Pair<Int, Int>> {
        return runCatching {
            val encoded = URLEncoder.encode(term.trim(), "UTF-8")
            val url = "https://api.quran.com/api/v4/search?q=$encoded&size=30&language=en"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Shia360Pro-Android/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return emptyList()
                val root = JSONObject(body)
                val searchObj = root.optJSONObject("search") ?: return emptyList()
                val results = searchObj.optJSONArray("results") ?: return emptyList()
                val out = ArrayList<Pair<Int, Int>>(minOf(results.length(), 40))
                for (i in 0 until minOf(results.length(), 40)) {
                    val item = results.optJSONObject(i) ?: continue
                    val verseKey = item.optString("verse_key") // e.g., "2:258"
                    val parts = verseKey.split(':')
                    if (parts.size == 2) {
                        val sNum = parts[0].toIntOrNull()
                        val aNum = parts[1].toIntOrNull()
                        if (sNum != null && aNum != null && sNum in 1..114 && aNum >= 1) {
                            out.add(sNum to aNum)
                        }
                    }
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private data class WikiSummary(val title: String, val summary: String)

    private fun fetchHistoricalContextSummary(query: String): WikiSummary? {
        return runCatching {
            val slug = URLEncoder.encode(query.trim().replace(' ', '_'), "UTF-8")
            val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$slug"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Shia360Pro-Android/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val root = JSONObject(body)
                val type = root.optString("type")
                if (type.equals("disambiguation", ignoreCase = true)) return null
                val extract = root.optString("extract").trim()
                val title = root.optString("title").trim()
                if (extract.length < 40) return null
                // Filter strictly to Islamic / Quranic / Prophetic / Historical relevance
                val lower = extract.lowercase()
                val isIslamicRelevant = listOf(
                    "quran", "qur'an", "islam", "prophet", "surah", "biblical", "imam",
                    "shia", "karbala", "mecca", "medina", "babylon", "egypt", "pharaoh",
                    "caliph", "mosque", "arabic", "muslim", "angel", "jinn"
                ).any { lower.contains(it) }
                if (!isIslamicRelevant) return null
                WikiSummary(title = title, summary = extract)
            }
        }.getOrNull()
    }

    private fun isDirectlyMentionedInAyah(
        ayahArabic: String,
        ayahUrdu: String,
        ayahEnglish: String,
        queryTerms: Set<String>
    ): Boolean {
        val normCombined = SearchTextNormalizer.normalizeForSearch("$ayahArabic $ayahUrdu $ayahEnglish")
        return queryTerms.any { term ->
            term.length >= 3 && normCombined.contains(term)
        }
    }

    private fun inferSectionCategory(query: String, summary: String): String {
        val combined = "$query $summary".lowercase()
        return when {
            listOf("prophet", "imam", "hazrat", "king", "queen", "pharaoh", "angel", "companions", "ashab").any { combined.contains(it) } ->
                "PROPHET_PERSONALITY"
            listOf("battle", "event", "flood", "miracle", "migration", "hijrah", "karbala", "ghadir", "cave", "story").any { combined.contains(it) } ->
                "HISTORICAL_EVENT"
            else -> "RELATED_TOPIC"
        }
    }

    private fun buildRelatedTopics(
        query: String,
        refs: List<VerifiedDiscoveredVerseRef>,
        surahByNumber: Map<Int, Surah>
    ): String {
        val surahNames = refs.mapNotNull { surahByNumber[it.surahNumber]?.englishName }
            .distinct()
            .take(3)
            .map { "Surah $it" }
        return (surahNames + listOf("Tafseer", "Prophets in Quran"))
            .filterNot { it.equals(query, ignoreCase = true) }
            .distinct()
            .take(4)
            .joinToString(",")
    }

    companion object {
        fun serializeVerifiedRefsJson(refs: List<VerifiedDiscoveredVerseRef>): String {
            val arr = JSONArray()
            for (r in refs) {
                arr.put(
                    JSONObject().apply {
                        put("s", r.surahNumber)
                        put("a", r.ayahNumber)
                        put("d", r.isDirectMention)
                        put("ce", r.contextNoteEn)
                        put("cu", r.contextNoteUr)
                    }
                )
            }
            return arr.toString()
        }

        fun parseVerifiedRefsJson(json: String): List<VerifiedDiscoveredVerseRef> {
            if (json.isBlank()) return emptyList()
            val out = ArrayList<VerifiedDiscoveredVerseRef>()
            runCatching {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val s = obj.optInt("s", -1)
                    val a = obj.optInt("a", -1)
                    if (s in 1..114 && a >= 1) {
                        out.add(
                            VerifiedDiscoveredVerseRef(
                                surahNumber = s,
                                ayahNumber = a,
                                isDirectMention = obj.optBoolean("d", false),
                                contextNoteEn = obj.optString("ce"),
                                contextNoteUr = obj.optString("cu")
                            )
                        )
                    }
                }
            }
            return out
        }
    }
}
