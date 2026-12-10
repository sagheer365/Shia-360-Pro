package com.example.data

import android.content.Context
import org.json.JSONArray

data class AmalTozihItem(
    val id: String,
    val title: String,
    val question: String,
    val answer: String,
    val pdfPageNumber: Int,
    val category: String
)

data class AmalTozihTitleGroup(
    val title: String,
    val category: String,
    val firstPdfPageNumber: Int,
    val items: List<AmalTozihItem>
)

object AmalTozihRepository {
    private const val ASSET_INDEX_PATH = "data/amal_tozih_index.json"
    const val PDF_ASSET_NAME = "urdu-tozih_copy.pdf"
    const val TOTAL_PDF_PAGES = 542

    @Volatile
    private var cachedItems: List<AmalTozihItem>? = null

    @Volatile
    private var cachedTitleGroups: List<AmalTozihTitleGroup>? = null

    fun loadAllItems(context: Context): List<AmalTozihItem> {
        cachedItems?.let { return it }
        synchronized(this) {
            cachedItems?.let { return it }
            val parsed = runCatching {
                val jsonText = context.assets.open(ASSET_INDEX_PATH)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val jsonArray = JSONArray(jsonText)
                val list = ArrayList<AmalTozihItem>(jsonArray.length())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        AmalTozihItem(
                            id = obj.optString("id", "masalah_${i + 1}"),
                            title = obj.optString("title", "").trim(),
                            question = obj.optString("question", "").trim(),
                            answer = obj.optString("answer", "").trim(),
                            pdfPageNumber = obj.optInt("pdfPageNumber", 16).coerceIn(1, TOTAL_PDF_PAGES),
                            category = obj.optString("category", "احکام").trim()
                        )
                    )
                }
                list
            }.getOrElse { emptyList() }
            cachedItems = parsed
            return parsed
        }
    }

    fun loadTitleGroups(context: Context): List<AmalTozihTitleGroup> {
        cachedTitleGroups?.let { return it }
        synchronized(this) {
            cachedTitleGroups?.let { return it }
            val allItems = loadAllItems(context)
            val orderedMap = LinkedHashMap<String, MutableList<AmalTozihItem>>()
            for (item in allItems) {
                orderedMap.getOrPut(item.title) { mutableListOf() }.add(item)
            }
            val groups = orderedMap.map { (title, list) ->
                AmalTozihTitleGroup(
                    title = title,
                    category = list.firstOrNull()?.category.orEmpty(),
                    firstPdfPageNumber = list.firstOrNull()?.pdfPageNumber ?: 16,
                    items = list
                )
            }
            cachedTitleGroups = groups
            return groups
        }
    }

    fun findById(context: Context, id: String): AmalTozihItem? {
        return loadAllItems(context).firstOrNull { it.id == id }
    }

    /**
     * Offline Urdu + transliteration search strictly within the extracted 15-page Amal dataset.
     * Supports Urdu matching, partial word matching, title matching, question matching, and answer matching.
     */
    fun searchExtractedItems(context: Context, rawQuery: String): List<AmalTozihItem> {
        val trimmed = rawQuery.trim()
        val all = loadAllItems(context)
        if (trimmed.isBlank()) return all

        val normalizedQuery = normalizeUrduText(trimmed)
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }

        return all.mapNotNull { item ->
            val normTitle = normalizeUrduText(item.title)
            val normQuestion = normalizeUrduText(item.question)
            val normAnswer = normalizeUrduText(item.answer)
            val normCategory = normalizeUrduText(item.category)
            val pageStr = item.pdfPageNumber.toString()

            var score = 0

            if (normTitle.contains(normalizedQuery)) score += 300
            if (normQuestion.contains(normalizedQuery)) score += 250
            if (normAnswer.contains(normalizedQuery)) score += 150
            if (normCategory.contains(normalizedQuery)) score += 100
            if (pageStr == normalizedQuery) score += 200

            var matchedTokens = 0
            for (tok in tokens) {
                var hit = false
                if (normTitle.contains(tok)) {
                    score += 90
                    hit = true
                }
                if (normQuestion.contains(tok)) {
                    score += 75
                    hit = true
                }
                if (normAnswer.contains(tok)) {
                    score += 45
                    hit = true
                }
                if (normCategory.contains(tok) || pageStr == tok) {
                    score += 40
                    hit = true
                }
                if (hit) matchedTokens++
            }

            if (score > 0 && (matchedTokens == tokens.size || normTitle.contains(normalizedQuery) || normQuestion.contains(normalizedQuery) || normAnswer.contains(normalizedQuery))) {
                item to score
            } else {
                null
            }
        }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    fun normalizeUrduText(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            when (ch) {
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F',
                '\u0650', '\u0651', '\u0652', '\u0653', '\u0654',
                '\u0655', '\u0670', '\u0640' -> Unit // Strip Arabic/Urdu diacritics & tatweel
                'آ', 'أ', 'إ', 'ٱ' -> sb.append('ا')
                'ي', 'ئ', 'ے' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ه', 'ة', 'ۀ' -> sb.append('ہ')
                'ؤ' -> sb.append('و')
                '۰', '٠' -> sb.append('0')
                '۱', '١' -> sb.append('1')
                '۲', '٢' -> sb.append('2')
                '۳', '٣' -> sb.append('3')
                '۴', '٤' -> sb.append('4')
                '۵', '٥' -> sb.append('5')
                '۶', '٦' -> sb.append('6')
                '۷', '٧' -> sb.append('7')
                '۸', '٨' -> sb.append('8')
                '۹', '٩' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
