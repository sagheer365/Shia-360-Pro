package com.example.ai

import com.example.data.local.AiContentCategory
import com.example.data.local.AiVerificationStatus

data class ValidationOutcome(
    val isValid: Boolean,
    val verificationStatus: String,
    val sanitizedUrdu: String,
    val failureReason: String = "",
    val reviewNotes: String = ""
)

/**
 * Religious AI Content Quality Control & Validation Engine.
 *
 * Ensures:
 * - Output contains real Urdu script (not empty, not English-only, not "Coming Soon").
 * - Length is proportional to the original Arabic so Duas/Ziyarats are never summarized or truncated.
 * - Authentic Arabic text is never overwritten.
 * - AI-generated Quran Tafseer is ALWAYS clearly labeled and NEVER marked scholar-verified.
 * - Uncertain translations are flagged for human review.
 */
object ContentValidator {

    private val placeholderPatterns = listOf(
        "coming soon",
        "not available",
        "placeholder",
        "translation unavailable",
        "lorem ipsum"
    )

    fun validate(
        category: String,
        originalArabic: String,
        response: AiStructuredResponse
    ): ValidationOutcome {
        val cleaned = response.urduText
            .replace("```json", "")
            .replace("```", "")
            .trim()

        if (cleaned.length < 8) {
            return ValidationOutcome(
                isValid = false,
                verificationStatus = AiVerificationStatus.AI_GENERATED,
                sanitizedUrdu = "",
                failureReason = "Generated Urdu text is too short or empty."
            )
        }

        val lower = cleaned.lowercase()
        if (placeholderPatterns.any { lower.contains(it) }) {
            return ValidationOutcome(
                isValid = false,
                verificationStatus = AiVerificationStatus.AI_GENERATED,
                sanitizedUrdu = "",
                failureReason = "Output contained placeholder text instead of an authentic Urdu translation."
            )
        }

        // Verify presence of Urdu / Arabic-script letters
        val urduCharCount = cleaned.count { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }
        val nonSpaceCount = cleaned.count { !it.isWhitespace() }.coerceAtLeast(1)
        val urduRatio = urduCharCount.toFloat() / nonSpaceCount.toFloat()
        if (urduRatio < 0.45f) {
            return ValidationOutcome(
                isValid = false,
                verificationStatus = AiVerificationStatus.AI_GENERATED,
                sanitizedUrdu = "",
                failureReason = "Output did not meet Urdu script ratio threshold (${(urduRatio * 100).toInt()}%)."
            )
        }

        // Completeness check: never allow a Dua or Ziyarat to be summarized/shortened excessively
        val arabicLen = originalArabic.trim().length
        if (arabicLen >= 40 && cleaned.length < (arabicLen * 0.30f).toInt()) {
            return ValidationOutcome(
                isValid = false,
                verificationStatus = AiVerificationStatus.AI_GENERATED,
                sanitizedUrdu = "",
                failureReason = "Translation appears truncated or summarized relative to the original Arabic text."
            )
        }

        // Strict verification status policy:
        // - AI-generated Quran Tafseer MUST require human review and NEVER be auto-marked scholar-verified.
        // - Translations with model uncertainty flag are marked AI_GENERATED (needs human review).
        // - High-confidence clean translations passing all automated checks become AUTOMATICALLY_VALIDATED.
        val isTafseer = category == AiContentCategory.QURAN_TAFSEER || category == AiContentCategory.QURAN_EXPLANATION
        val status = when {
            isTafseer -> AiVerificationStatus.AI_GENERATED
            response.uncertaintyFlag -> AiVerificationStatus.AI_GENERATED
            else -> AiVerificationStatus.AUTOMATICALLY_VALIDATED
        }

        val notes = buildString {
            if (isTafseer) {
                append("AI-generated Quranic explanation — requires human/scholar review before verification.")
            }
            if (response.uncertaintyFlag && response.uncertaintyReason.isNotBlank()) {
                if (isNotEmpty()) append(" ")
                append("Flagged for review: ${response.uncertaintyReason}")
            }
        }

        val finalUrdu = if (isTafseer && !cleaned.contains("AI")) {
            "【AI تیار کردہ وضاحت — برائے انسانی و علمی نظرِ ثانی】\n$cleaned"
        } else {
            cleaned
        }

        return ValidationOutcome(
            isValid = true,
            verificationStatus = status,
            sanitizedUrdu = finalUrdu,
            reviewNotes = notes
        )
    }
}
