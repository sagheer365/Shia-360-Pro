package com.example.audio

import android.content.Context
import org.json.JSONObject

sealed interface DuaAudioPlan {
    /** Exact Quranic Surahs/Ayahs played by Sheikh Mishary Rashid Alafasy. */
    data class QuranAyahPlaylist(
        val ayahs: List<Pair<Int, Int>>,
        val reciterName: String = "Mishary Rashid Alafasy"
    ) : DuaAudioPlan

    /** Exact verified timestamp slice [startMs, endMs] inside an authentic Dua/Ziyarat MP3. */
    data class ClippedMp3(
        val url: String,
        val startMs: Long,
        val endMs: Long,
        val reciterName: String
    ) : DuaAudioPlan

    /** Whole verified MP3 matching a single-section Dua/Ziyarat 1:1. */
    data class WholeMp3(
        val url: String,
        val reciterName: String
    ) : DuaAudioPlan

    /**
     * Verified text-exact offline male Qari Tajweed recitation for multi-paragraph Duas
     * where per-paragraph human audio timestamps are unavailable (never guesses split offsets).
     */
    data class ExactParagraphTajweed(
        val arabicText: String
    ) : DuaAudioPlan

    /** Sequential offline male Qari Tajweed recitation for full multi-paragraph Duas lacking external MP3. */
    data class ExactMultiParagraphTajweed(
        val paragraphs: List<String>
    ) : DuaAudioPlan
}

data class DuaCatalogEntry(
    val type: String,
    val reciter: String,
    val url: String = "",
    val quranAyahs: List<Pair<Int, Int>> = emptyList(),
    val startsMs: LongArray = LongArray(0),
    val endsMs: LongArray = LongArray(0)
)

/**
 * Loads `assets/dua_audio_catalog.json` containing verified Dua/Ziyarat audio URLs,
 * exact verse-level timestamp tables, and Quranic Dua Ayah ranges.
 */
object DuaAudioCatalog {

    private val lock = Any()
    private val BISMILLAH_TOKENS = listOf("بسم", "الله", "الرحمن", "الرحيم")
    private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200C-\\u200F\\u2060\\p{Punct}]")

    @Volatile
    private var cachedEntries: Map<String, DuaCatalogEntry>? = null

    fun duaParagraphKey(entryId: String, paragraphIdx: Int): String = "dua:$entryId:p$paragraphIdx"

    fun duaFullKey(entryId: String): String = "dua:$entryId:full"

    fun loadCatalog(context: Context): Map<String, DuaCatalogEntry> {
        cachedEntries?.let { return it }
        synchronized(lock) {
            cachedEntries?.let { return it }
            val parsed = runCatching {
                context.assets.open("dua_audio_catalog.json").bufferedReader().use { reader ->
                    parseCatalogJson(reader.readText())
                }
            }.getOrDefault(emptyMap())
            cachedEntries = parsed
            return parsed
        }
    }

    internal fun parseCatalogJson(jsonText: String): Map<String, DuaCatalogEntry> {
        if (jsonText.isBlank()) return emptyMap()
        val root = JSONObject(jsonText)
        val entriesObj = root.optJSONObject("entries") ?: return emptyMap()
        val out = LinkedHashMap<String, DuaCatalogEntry>(entriesObj.length())
        val keys = entriesObj.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val obj = entriesObj.optJSONObject(id) ?: continue
            val type = obj.optString("type", "")
            val reciter = obj.optString("reciter", "Arabic Reciter")
            val url = obj.optString("url", "")

            val ayahsArr = obj.optJSONArray("ayahs")
            val quranAyahs = if (ayahsArr != null) {
                buildList {
                    for (i in 0 until ayahsArr.length()) {
                        val pair = ayahsArr.optJSONArray(i) ?: continue
                        if (pair.length() >= 2) {
                            add(pair.optInt(0) to pair.optInt(1))
                        }
                    }
                }
            } else emptyList()

            val startsArr = obj.optJSONArray("startsMs")
            val startsMs = if (startsArr != null) {
                LongArray(startsArr.length()) { idx -> startsArr.optLong(idx, 0L) }
            } else LongArray(0)

            val endsArr = obj.optJSONArray("endsMs")
            val endsMs = if (endsArr != null) {
                LongArray(endsArr.length()) { idx -> endsArr.optLong(idx, -1L) }
            } else LongArray(0)

            out[id] = DuaCatalogEntry(
                type = type,
                reciter = reciter,
                url = url,
                quranAyahs = quranAyahs,
                startsMs = startsMs,
                endsMs = endsMs
            )
        }
        return out
    }

    /**
     * Resolves the exact, verified audio plan for a specific Dua/Ziyarat paragraph block.
     * Never splits an untimed Dua MP3 proportionally across multiple paragraphs.
     */
    fun resolvePlan(
        context: Context,
        entryId: String,
        verseRange: IntRange,
        totalParagraphsInEntry: Int,
        arabicParagraphText: String
    ): DuaAudioPlan {
        // 1. If the displayed paragraph is literally Bismillah alone, use Mishary Alafasy 1:1
        if (isStandaloneBismillah(arabicParagraphText)) {
            return DuaAudioPlan.QuranAyahPlaylist(
                ayahs = listOf(1 to 1),
                reciterName = "Mishary Rashid Alafasy"
            )
        }

        val catalogEntry = loadCatalog(context)[entryId]
        if (catalogEntry != null) {
            when (catalogEntry.type) {
                "QURAN_RANGE" -> {
                    if (catalogEntry.quranAyahs.isNotEmpty()) {
                        val ayahsForBlock = when (entryId) {
                            "dua_ayat_al_kursi" -> when (verseRange.first) {
                                0 -> listOf(2 to 255)
                                else -> listOf(2 to 256, 2 to 257)
                            }
                            else -> catalogEntry.quranAyahs
                        }
                        return DuaAudioPlan.QuranAyahPlaylist(
                            ayahs = ayahsForBlock,
                            reciterName = catalogEntry.reciter.ifBlank { "Mishary Rashid Alafasy" }
                        )
                    }
                }

                "TIMED_MP3" -> {
                    if (catalogEntry.url.isNotBlank() &&
                        verseRange.first in catalogEntry.startsMs.indices &&
                        verseRange.last in catalogEntry.startsMs.indices
                    ) {
                        val startMs = catalogEntry.startsMs[verseRange.first].coerceAtLeast(0L)
                        val rawEndMs = catalogEntry.endsMs.getOrElse(verseRange.last) { -1L }
                        // Add tiny acoustic tail buffer only when end time exists so ending consonant isn't clipped
                        val endMs = if (rawEndMs > startMs) rawEndMs + 120L else -1L
                        return DuaAudioPlan.ClippedMp3(
                            url = catalogEntry.url,
                            startMs = startMs,
                            endMs = endMs,
                            reciterName = catalogEntry.reciter
                        )
                    }
                }

                "WHOLE_MP3" -> {
                    // Only play whole track when it genuinely covers the single displayed Arabic section
                    if (catalogEntry.url.isNotBlank() && totalParagraphsInEntry <= 1) {
                        return DuaAudioPlan.WholeMp3(
                            url = catalogEntry.url,
                            reciterName = catalogEntry.reciter
                        )
                    }
                }
            }
        }

        return DuaAudioPlan.ExactParagraphTajweed(arabicParagraphText)
    }

    /**
     * Resolves the audio plan for the single whole-Dua/Ziyarat Play button next to Bismillah.
     */
    fun resolveFullPlan(
        context: Context,
        entryId: String,
        arabicParagraphs: List<String>
    ): DuaAudioPlan {
        val catalogEntry = loadCatalog(context)[entryId]
        if (catalogEntry != null) {
            when (catalogEntry.type) {
                "QURAN_RANGE" -> {
                    if (catalogEntry.quranAyahs.isNotEmpty()) {
                        return DuaAudioPlan.QuranAyahPlaylist(
                            ayahs = catalogEntry.quranAyahs,
                            reciterName = catalogEntry.reciter.ifBlank { "Mishary Rashid Alafasy" }
                        )
                    }
                }
                "TIMED_MP3", "WHOLE_MP3" -> {
                    if (catalogEntry.url.isNotBlank()) {
                        return DuaAudioPlan.WholeMp3(
                            url = catalogEntry.url,
                            reciterName = catalogEntry.reciter
                        )
                    }
                }
            }
        }
        val nonBlank = arabicParagraphs.map { it.trim() }.filter { it.isNotEmpty() }
        return if (nonBlank.size <= 1) {
            DuaAudioPlan.ExactParagraphTajweed(nonBlank.firstOrNull().orEmpty())
        } else {
            DuaAudioPlan.ExactMultiParagraphTajweed(nonBlank)
        }
    }

    private fun isStandaloneBismillah(text: String): Boolean {
        val tokens = text.trim()
            .split(Regex("\\s+"))
            .map { tok ->
                tok.replace(DIACRITICS_REGEX, "")
                    .replace('ٱ', 'ا')
                    .replace('أ', 'ا')
                    .replace('إ', 'ا')
                    .replace('آ', 'ا')
                    .trim()
            }
            .filter { it.isNotEmpty() }
        return tokens == BISMILLAH_TOKENS
    }
}
