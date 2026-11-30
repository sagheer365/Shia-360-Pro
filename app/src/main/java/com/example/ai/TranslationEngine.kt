package com.example.ai

import com.example.data.local.AiContentCategory
import com.example.data.local.AiContentQueueEntity

/**
 * Dedicated Shia Religious Urdu Translation Engine.
 *
 * Uses a carefully engineered religious translation prompt that preserves paragraph structure,
 * never shortens or summarizes Duas or Ziyarats, maintains authentic names of Allah, Prophets (AS),
 * and the 14 Masoomeen (AS), and supports chunked processing for very long texts while preserving order.
 */
class TranslationEngine(
    private val providerManager: AIProviderManager
) {

    suspend fun translateItem(
        item: AiContentQueueEntity,
        settings: AiContentSettings
    ): AiStructuredResponse {
        val paragraphs = splitIntoPreservedChunks(item.originalArabic, maxCharsPerChunk = 1400)
        if (paragraphs.size <= 1) {
            return providerManager.generateStructuredUrdu(
                prompt = buildReligiousTranslationPrompt(
                    category = item.category,
                    titleEn = item.titleEn,
                    titleUr = item.titleUr,
                    arabicText = item.originalArabic,
                    englishHint = item.existingEnglish
                ),
                settings = settings,
                taskType = "TRANSLATION",
                category = item.category,
                originalArabic = item.originalArabic
            )
        }

        // Long content: translate sequentially in paragraph chunks preserving exact order
        val combinedUrdu = ArrayList<String>(paragraphs.size)
        val reasons = ArrayList<String>()
        var anyUncertain = false
        var lastProviderId = "AUTONOMOUS_ROUTER"
        var lastModelName = "autonomous"
        var refs = ""

        paragraphs.forEachIndexed { idx, chunk ->
            val resp = providerManager.generateStructuredUrdu(
                prompt = buildReligiousTranslationPrompt(
                    category = item.category,
                    titleEn = "${item.titleEn} (Part ${idx + 1}/${paragraphs.size})",
                    titleUr = item.titleUr,
                    arabicText = chunk,
                    englishHint = if (idx == 0) item.existingEnglish else ""
                ),
                settings = settings,
                taskType = "TRANSLATION",
                category = item.category,
                originalArabic = chunk
            )
            combinedUrdu.add(resp.urduText.trim())
            if (resp.uncertaintyFlag) {
                anyUncertain = true
                if (resp.uncertaintyReason.isNotBlank()) reasons.add(resp.uncertaintyReason)
            }
            if (resp.sourceReferences.isNotBlank()) refs = resp.sourceReferences
            lastProviderId = resp.providerId
            lastModelName = resp.modelName
        }

        return AiStructuredResponse(
            urduText = combinedUrdu.joinToString("\n\n"),
            sourceReferences = refs,
            uncertaintyFlag = anyUncertain,
            uncertaintyReason = reasons.joinToString("; "),
            providerId = lastProviderId,
            modelName = lastModelName
        )
    }

    private fun buildReligiousTranslationPrompt(
        category: String,
        titleEn: String,
        titleUr: String,
        arabicText: String,
        englishHint: String
    ): String {
        val domainLabel = when (category) {
            AiContentCategory.DUA -> "Authentic Shia Dua (Supplication)"
            AiContentCategory.ZIARAT -> "Authentic Shia Ziyarat (Salutation to Ahlul Bayt AS)"
            AiContentCategory.QURAN_TRANSLATION -> "Holy Quran Ayah"
            AiContentCategory.ISLAMIC_EVENT -> "Shia Islamic Historical Occasion"
            AiContentCategory.MASUM_BIO -> "Biography of the 14 Masoomeen (AS)"
            else -> "Islamic Religious Text"
        }

        return buildString {
            appendLine("You are an expert Shia Islamic scholar and classical Arabic-to-Urdu translator.")
            appendLine("Task: Produce a complete, faithful, fluent, reverent Urdu translation of the following $domainLabel.")
            appendLine("Item Title: $titleEn ${if (titleUr.isNotBlank()) "($titleUr)" else ""}")
            appendLine()
            appendLine("STRICT QUALITY RULES:")
            appendLine("1. Translate the COMPLETE Arabic text into eloquent, natural literary Urdu (اردو).")
            appendLine("2. Preserve the exact original meaning and spiritual tone.")
            appendLine("3. NEVER shorten, condense, summarize, or omit any phrase or line of a Dua, Ziyarat, or Ayah.")
            appendLine("4. Preserve paragraph breaks and sequence.")
            appendLine("5. Keep respectful Islamic titles and exact names of Allah, Prophets (ع), and the 14 Masoomeen (ع).")
            appendLine("6. Use authentic Shia Urdu religious terminology (e.g., بارگاہِ الٰہی، اہلِ بیتؑ، ولایت، شفاعت، معصومینؑ).")
            appendLine("7. NEVER fabricate any Hadith, narration, or scholarly quotation.")
            appendLine("8. If any archaic phrase is ambiguous, set uncertaintyFlag=true and explain briefly in uncertaintyReason.")
            appendLine("9. Return ONLY valid JSON matching the configured schema.")
            appendLine()
            appendLine("ORIGINAL ARABIC TEXT:")
            appendLine(arabicText.trim())
            if (englishHint.isNotBlank() && !englishHint.equals("Coming Soon", ignoreCase = true)) {
                appendLine()
                appendLine("REFERENCE ENGLISH CONTEXT (for cross-checking meaning only; output must be pure Urdu):")
                appendLine(englishHint.trim().take(1000))
            }
        }
    }

    private fun splitIntoPreservedChunks(text: String, maxCharsPerChunk: Int): List<String> {
        val clean = text.trim()
        if (clean.length <= maxCharsPerChunk) return listOf(clean)

        val paragraphs = clean.split(Regex("\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (paragraphs.size <= 1) {
            return clean.chunked(maxCharsPerChunk)
        }
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (p in paragraphs) {
            if (current.length + p.length + 2 > maxCharsPerChunk && current.isNotEmpty()) {
                chunks.add(current.toString().trim())
                current.clear()
            }
            if (current.isNotEmpty()) current.append("\n")
            current.append(p)
        }
        if (current.isNotEmpty()) chunks.add(current.toString().trim())
        return chunks
    }
}
