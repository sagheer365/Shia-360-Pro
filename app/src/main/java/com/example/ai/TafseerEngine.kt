package com.example.ai

import com.example.data.local.AiContentQueueEntity

/**
 * Dedicated Quranic Tafseer & Explanation Engine.
 *
 * Strictly separates authentic Quranic Arabic text and translation from AI-generated Urdu Tafseer,
 * prohibits fabricating Hadith or scholarly quotes, cites general reference context honestly,
 * and marks all AI-generated Tafseer for human/scholar review.
 */
class TafseerEngine(
    private val providerManager: AIProviderManager
) {

    suspend fun generateUrduTafseer(
        item: AiContentQueueEntity,
        existingUrduTranslation: String,
        settings: AiContentSettings
    ): AiStructuredResponse {
        val prompt = buildString {
            appendLine("You are an Islamic Quranic commentary assistant preparing a clear, respectful Urdu Tafseer note for Shia readers.")
            appendLine("Surah & Ayah: ${item.titleEn} (Surah ${item.surahNumber}, Ayah ${item.ayahNumber})")
            appendLine()
            appendLine("STRICT SCHOLARLY & SAFETY RULES:")
            appendLine("1. Base your Urdu explanation strictly on the authentic Quranic Arabic text and established classical Shia Tafseer themes (such as Tafseer Al-Mizan, Tafseer-e-Namoona, and Tafseer Majma al-Bayan).")
            appendLine("2. Keep the Urdu Tafseer explanation completely separate from literal word-for-word translation.")
            appendLine("3. Write in clear, dignified, accessible Urdu suitable for everyday readers.")
            appendLine("4. Include Surah name and Ayah number at the start of the explanation.")
            appendLine("5. NEVER fabricate any Hadith, isnad, volume/page number, or direct scholar quotation.")
            appendLine("6. In 'sourceReferences', list only the general classical Shia Tafseer works relevant to this Ayah's well-known theme (e.g., 'Tafseer Al-Mizan, Tafseer-e-Namoona (AI-summarized — pending human review)').")
            appendLine("7. Always set uncertaintyFlag=true with uncertaintyReason='AI-generated Quranic Tafseer requires human/scholar review'.")
            appendLine("8. Return ONLY valid JSON matching the configured schema.")
            appendLine()
            appendLine("AUTHENTIC QURANIC ARABIC:")
            appendLine(item.originalArabic.trim())
            if (existingUrduTranslation.isNotBlank()) {
                appendLine()
                appendLine("EXISTING URDU TRANSLATION:")
                appendLine(existingUrduTranslation.trim())
            }
            if (item.existingEnglish.isNotBlank()) {
                appendLine()
                appendLine("EXISTING ENGLISH TRANSLATION:")
                appendLine(item.existingEnglish.trim())
            }
        }

        val resp = providerManager.generateStructuredUrdu(
            prompt = prompt,
            settings = settings,
            taskType = "TAFSEER",
            category = item.category,
            originalArabic = item.originalArabic
        )
        return resp.copy(
            sourceReferences = resp.sourceReferences.ifBlank {
                "Classical Shia Tafseer Context (AI-Generated — Requires Human Review)"
            },
            uncertaintyFlag = true,
            uncertaintyReason = resp.uncertaintyReason.ifBlank {
                "AI-generated Quranic Tafseer requires human review before scholar verification."
            }
        )
    }
}
