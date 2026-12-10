package com.example.data.repository

import android.content.Context
import org.json.JSONObject

data class DuaUrduParagraph(
    val number: Int,
    val text: String,
    val sectionNoteBefore: String? = null
)

data class DuaStructuredUrduTranslation(
    val id: String,
    val title: String,
    val titleEn: String,
    val subtitle: String = "",
    val attribution: String = "",
    val reciterCompanion: String = "",
    val recommendedTime: String = "",
    val source: String = "",
    val recommendedReadingNote: String = "",
    val bismillah: String = "",
    val bismillahTranslation: String = "",
    val sectionNoteBeforeSajdah: String = "",
    val paragraphs: List<DuaUrduParagraph> = emptyList(),
    val closingNote: String = "",
    val sourceNote: String = "",
    val translationNote: String = "",
    val fullText: String = ""
)

object DuaUrduTranslationRepository {

    @Volatile
    private var cachedMap: Map<String, DuaStructuredUrduTranslation>? = null

    fun getAllTranslations(context: Context): Map<String, DuaStructuredUrduTranslation> {
        cachedMap?.let { return it }
        synchronized(this) {
            cachedMap?.let { return it }
            val appContext = context.applicationContext
            val map = mutableMapOf<String, DuaStructuredUrduTranslation>()

            parseAsset(appContext, "data/duas_urdu/dua_abu_hamza_thumali_urdu.json")?.let { parsed ->
                map["dua_abu_hamza_thumali"] = parsed
                map["dua-abu-hamza"] = parsed
            }
            parseAsset(appContext, "data/duas_urdu/dua_sabah_urdu.json")?.let { parsed ->
                map["dua_sabah"] = parsed
                map["dua-sabah"] = parsed
            }
            parseAsset(appContext, "data/duas_urdu/dua_mashlool_urdu.json")?.let { parsed ->
                map["dua_mashlool"] = parsed
                map["dua-mashlool"] = parsed
            }

            cachedMap = map
            return map
        }
    }

    fun getStructuredUrduForEntry(context: Context, entryId: String): DuaStructuredUrduTranslation? {
        return getAllTranslations(context)[entryId]
    }

    /**
     * Returns true if the given Dua entry ALREADY had an Urdu translation in the app prior to adding
     * the new JSON files, so the existing translation stays as "Urdu Translation 1" and the newly
     * uploaded translation is offered alongside it as "Urdu Translation 2".
     *
     * - `dua_abu_hamza_thumali` (and `dua-abu-hamza`): already had an Urdu translation -> has Urdu Translation 2
     * - `dua_mashlool` (and `dua-mashlool`): already had an Urdu translation -> has Urdu Translation 2
     * - `dua-sabah` (Selected Passages): already had a 14-passage Urdu translation -> has Urdu Translation 2
     * - `dua_sabah`: previously had "Coming Soon" (no Urdu translation), so the new 101-paragraph
     *   Urdu translation is its primary Urdu translation.
     */
    fun hasSecondUrduTranslation(entryId: String): Boolean {
        return entryId in setOf(
            "dua_abu_hamza_thumali",
            "dua-abu-hamza",
            "dua_mashlool",
            "dua-mashlool",
            "dua-sabah"
        )
    }

    private fun parseAsset(context: Context, assetPath: String): DuaStructuredUrduTranslation? {
        return runCatching {
            val jsonText = context.assets.open(assetPath).bufferedReader().use { it.readText() }
            val root = JSONObject(jsonText)
            val sectionNoteBeforeSajdah = root.optString("section_note_before_sajdah", "")
            val paragraphsArr = root.optJSONArray("paragraphs")
            val paragraphs = buildList {
                if (paragraphsArr != null) {
                    for (i in 0 until paragraphsArr.length()) {
                        val item = paragraphsArr.optJSONObject(i) ?: continue
                        val num = if (item.has("order")) item.optInt("order", i + 1) else item.optInt("number", i + 1)
                        val text = item.optString("text", "").trim()
                        if (text.isNotEmpty()) {
                            val noteBefore = if (num == 93 && sectionNoteBeforeSajdah.isNotBlank()) {
                                sectionNoteBeforeSajdah
                            } else {
                                null
                            }
                            add(
                                DuaUrduParagraph(
                                    number = num,
                                    text = text,
                                    sectionNoteBefore = noteBefore
                                )
                            )
                        }
                    }
                }
            }
            DuaStructuredUrduTranslation(
                id = root.optString("id"),
                title = root.optString("title"),
                titleEn = root.optString("title_en"),
                subtitle = root.optString("subtitle"),
                attribution = root.optString("attribution"),
                reciterCompanion = root.optString("reciter_companion"),
                recommendedTime = root.optString("recommended_time"),
                source = root.optString("source"),
                recommendedReadingNote = root.optString("recommended_reading_note"),
                bismillah = root.optString("bismillah"),
                bismillahTranslation = root.optString("bismillah_translation"),
                sectionNoteBeforeSajdah = sectionNoteBeforeSajdah,
                paragraphs = paragraphs,
                closingNote = root.optString("closing_note"),
                sourceNote = root.optString("source_note"),
                translationNote = root.optString("translation_note"),
                fullText = root.optString("full_text")
            )
        }.getOrNull()
    }
}
