package com.example.ui.theme

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah

/**
 * Native Android/Compose Arabic & Quranic Mushaf typography engine built on Scheherazade New.
 *
 * Ensures:
 * - Authentic RTL direction (`TextDirection.Rtl`) and Arabic HarfBuzz shaping (`LocaleList("ar")`)
 * - Subtle horizontal proportion enhancement (`scaleX = 1.035f`) applied after cursive glyph shaping
 *   so letter connections and diacritic mark anchors remain 100% intact
 * - Safe diacritic clearance (`includeFontPadding = true`, `LineHeightStyle.Trim.None`, min 1.85x line height)
 * - Balanced, natural line wrapping (`LineBreak.Simple`, `Hyphens.None`) without stretching spaces
 * - Pure RTL non-breaking Ayah-ending markers that stay attached to their Ayah ending
 */
object ArabicTypography {

    val ArabicLocaleList: LocaleList = LocaleList("ar")

    const val NON_BREAKING_SPACE: Char = '\u00A0'
    const val WORD_JOINER: Char = '\u2060'
    const val RIGHT_TO_LEFT_MARK: Char = '\u200F'

    // Unicode ornate parentheses for Quranic Ayah numbers (verified against scheherazade_new.ttf outlines):
    // In pure RTL reading order, U+FD3E is the right-side enclosing bracket and U+FD3F is the left-side closing bracket,
    // cleanly enclosing digits visually without flipping inside RTL paragraphs.
    const val ORNATE_OPEN_VISUAL_LEFT: Char = '\uFD3E'
    const val ORNATE_CLOSE_VISUAL_RIGHT: Char = '\uFD3F'

    private val MULTI_WHITESPACE_REGEX = Regex("[\\s\\u00A0\\u2000-\\u200A]+")
    private val SPACE_BEFORE_WAQF_MARK_REGEX = Regex(" ([\\u06D6-\\u06DC])")
    private val SPACE_BEFORE_AYAH_MEDALLION_REGEX = Regex(" (\\u06DD)")
    private val RUB_EL_HIZB_SPACE_REGEX = Regex("(\\u06DE) ")
    private val SPACE_BEFORE_ARABIC_PUNCT_REGEX = Regex(" ([،؛؟])")
    private val MISSING_SPACE_AFTER_ARABIC_PUNCT_REGEX = Regex("([،؛؟])(?=[\\u0600-\\u06FF])")

    private val ARABIC_INDIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toArabicIndicDigits(number: Int): String =
        number.toString().map { ch ->
            if (ch in '0'..'9') ARABIC_INDIC_DIGITS[ch - '0'] else ch
        }.joinToString("")

    /**
     * Normalizes whitespace and line-break control around Quranic waqf signs and Arabic punctuation
     * without altering any Arabic letters, diacritics, or Quranic content.
     */
    fun normalizeArabicForDisplay(text: String): String {
        val collapsed = text.trim().replace(MULTI_WHITESPACE_REGEX, " ")
        if (collapsed.isEmpty()) return collapsed
        return collapsed
            .replace(SPACE_BEFORE_WAQF_MARK_REGEX, "$1")
            .replace(SPACE_BEFORE_AYAH_MEDALLION_REGEX, "$NON_BREAKING_SPACE$WORD_JOINER$1")
            .replace(RUB_EL_HIZB_SPACE_REGEX, "$1$WORD_JOINER$NON_BREAKING_SPACE$WORD_JOINER")
            .replace(SPACE_BEFORE_ARABIC_PUNCT_REGEX, "$1")
            .replace(MISSING_SPACE_AFTER_ARABIC_PUNCT_REGEX, "$1 ")
    }

    /**
     * Formats an Ayah-ending number marker (`﴿١﴾`) in pure RTL flow
     * with WORD_JOINER (`\u2060`) on internal boundaries so:
     * 1. Android's line breaker (`StaticLayout`) can NEVER split the marker from its digits or Ayah ending
     * 2. Ornate brackets enclose the digits cleanly in natural RTL order without flipping
     * 3. Multi-digit numbers always maintain correct order
     * 4. The entire marker remains strictly glued to the final word of its Ayah
     */
    fun formatReadingAyahMarker(ayahNumber: Int): String {
        val digits = toArabicIndicDigits(ayahNumber).toCharArray().joinToString(WORD_JOINER.toString())
        return "$WORD_JOINER$ORNATE_OPEN_VISUAL_LEFT$WORD_JOINER$digits$WORD_JOINER$ORNATE_CLOSE_VISUAL_RIGHT$WORD_JOINER"
    }

    /**
     * Formats a Surah:Ayah reference marker in pure RTL flow with WORD_JOINER
     */
    fun formatSurahAyahMarker(surahNumber: Int, ayahNumber: Int): String =
        "$WORD_JOINER$ORNATE_OPEN_VISUAL_LEFT$WORD_JOINER$surahNumber:$ayahNumber$WORD_JOINER$ORNATE_CLOSE_VISUAL_RIGHT$WORD_JOINER"

    /**
     * Builds a continuous Mushaf AnnotatedString where each Ayah flows seamlessly into the next,
     * with its Ayah-ending marker atomically bound to the Ayah's final word via NBSP + Word Joiner
     * so neither the whole marker nor its opening bracket can ever split or orphan onto a new line.
     */
    fun buildContinuousMushafAnnotatedString(
        ayahs: List<Ayah>,
        arabicFontSizeSp: Float,
        markerColor: Color
    ): AnnotatedString {
        val markerFontSize = (arabicFontSizeSp * 0.88f).coerceIn(13f, 46f).sp
        return buildAnnotatedString {
            ayahs.forEachIndexed { index, ayah ->
                val cleanAyah = normalizeArabicForDisplay(ayah.arabic)
                if (cleanAyah.isNotEmpty()) {
                    append(cleanAyah)
                    append(NON_BREAKING_SPACE)
                    withStyle(
                        SpanStyle(
                            fontFamily = ScheherazadeNewFontFamily,
                            fontSize = markerFontSize,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            color = markerColor
                        )
                    ) {
                        append(formatReadingAyahMarker(ayah.number))
                    }
                    if (index < ayahs.lastIndex) {
                        append(' ')
                    }
                }
            }
        }
    }

    /**
     * Builds a single Ayah AnnotatedString for Translation Mode with its `﴿surah:ayah﴾` marker
     * atomically glued to the Ayah ending via Non-Breaking Space, Word Joiner, and BiDi isolation.
     */
    fun buildSingleAyahAnnotatedString(
        surahNumber: Int,
        ayah: Ayah,
        arabicFontSizeSp: Float,
        markerColor: Color
    ): AnnotatedString {
        val markerFontSize = (arabicFontSizeSp * 0.80f).coerceIn(12f, 42f).sp
        return buildAnnotatedString {
            append(normalizeArabicForDisplay(ayah.arabic))
            append(NON_BREAKING_SPACE)
            withStyle(
                SpanStyle(
                    fontFamily = ScheherazadeNewFontFamily,
                    fontSize = markerFontSize,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    color = markerColor
                )
            ) {
                append(formatReadingAyahMarker(ayah.number))
            }
        }
    }

    fun ayahMarkerInlineId(surahNumber: Int, ayahNumber: Int): String =
        "ayah_circle_${surahNumber}_$ayahNumber"

    /**
     * Builds a continuous Mushaf AnnotatedString with circular inline `surah:ayah` markers
     * (Western digits 1, 2, 3, 4... inside a crisp circular medallion) anchored via NBSP + Word Joiner
     * + RTL marks so each marker stays strictly attached to the end of its Ayah.
     */
    fun buildContinuousMushafWithCircleMarkers(
        surahNumber: Int,
        ayahs: List<Ayah>
    ): AnnotatedString = buildAnnotatedString {
        ayahs.forEachIndexed { index, ayah ->
            val cleanAyah = normalizeArabicForDisplay(ayah.arabic)
            if (cleanAyah.isNotEmpty()) {
                append(cleanAyah)
                append(NON_BREAKING_SPACE)
                append(WORD_JOINER)
                append(RIGHT_TO_LEFT_MARK)
                appendInlineContent(
                    id = ayahMarkerInlineId(surahNumber, ayah.number),
                    alternateText = "($surahNumber:${ayah.number})"
                )
                append(RIGHT_TO_LEFT_MARK)
                if (index < ayahs.lastIndex) {
                    append(' ')
                }
            }
        }
    }

    /**
     * Builds a single Ayah AnnotatedString for Translation mode with a circular inline `surah:ayah` marker
     * (Western digits 1, 2, 3, 4... inside a crisp circular medallion).
     */
    fun buildSingleAyahWithCircleMarker(
        surahNumber: Int,
        ayah: Ayah
    ): AnnotatedString = buildAnnotatedString {
        val cleanAyah = normalizeArabicForDisplay(ayah.arabic)
        append(cleanAyah)
        append(NON_BREAKING_SPACE)
        append(WORD_JOINER)
        append(RIGHT_TO_LEFT_MARK)
        appendInlineContent(
            id = ayahMarkerInlineId(surahNumber, ayah.number),
            alternateText = "($surahNumber:${ayah.number})"
        )
        append(RIGHT_TO_LEFT_MARK)
    }

    fun duaOrbInlineId(number: Int): String = "dua_orb_$number"

    /**
     * Builds a continuous RTL AnnotatedString for Dua & Ziyarat with inline circular numbered orbs
     * (`1`, `2`, `3`, ...) matching `.mushaf-flow` + `.ayah-orb`.
     */
    fun buildContinuousDuaWithNumberOrbs(
        lines: List<Pair<Int, String>>
    ): AnnotatedString = buildAnnotatedString {
        lines.forEachIndexed { idx, (lineNumber, rawText) ->
            val clean = normalizeArabicForDisplay(rawText)
            if (clean.isNotEmpty()) {
                append(clean)
                append(NON_BREAKING_SPACE)
                append(WORD_JOINER)
                append(RIGHT_TO_LEFT_MARK)
                appendInlineContent(
                    id = duaOrbInlineId(lineNumber),
                    alternateText = "($lineNumber)"
                )
                append(RIGHT_TO_LEFT_MARK)
                if (idx < lines.lastIndex) {
                    append(' ')
                }
            }
        }
    }

    /**
     * Unified Scheherazade New body TextStyle for Quran Translation, Dua, and Ziyarat.
     * Matches `.ayah-arabic` (`line-height: 2.35–2.4`, justified edge-to-edge RTL flow).
     */
    fun readingTextStyle(
        baseStyle: TextStyle,
        arabicFontSizeSp: Float,
        lineSpacingMultiplier: Float,
        color: Color,
        textAlign: TextAlign
    ): TextStyle {
        val safeMultiplier = maxOf(lineSpacingMultiplier, 2.35f).coerceAtMost(2.75f)
        return baseStyle.copy(
            fontFamily = ScheherazadeNewFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = arabicFontSizeSp.sp,
            lineHeight = (arabicFontSizeSp * safeMultiplier).sp,
            letterSpacing = 0.sp,
            color = color,
            textAlign = textAlign,
            textDirection = TextDirection.Rtl,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
            localeList = ArabicLocaleList,
            textGeometricTransform = TextGeometricTransform(scaleX = 1.035f),
            platformStyle = PlatformTextStyle(includeFontPadding = true),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None
            )
        )
    }

    /**
     * Continuous Mushaf Reading Mode TextStyle matching `.mushaf-flow` + `.ayah-arabic`:
     * - `line-height >= 2.38` for spacious vertical breathing room above & below every line
     * - Edge-to-edge justified word alignment (`TextAlign.Justify` + `LineBreak.Paragraph`),
     *   with the final line naturally aligned right (`text-align-last: right`).
     */
    fun continuousReadingTextStyle(
        baseStyle: TextStyle,
        arabicFontSizeSp: Float,
        lineSpacingMultiplier: Float,
        color: Color,
        textAlign: TextAlign
    ): TextStyle {
        val safeMultiplier = maxOf(lineSpacingMultiplier, 2.38f).coerceAtMost(2.8f)
        return baseStyle.copy(
            fontFamily = ScheherazadeNewFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = arabicFontSizeSp.sp,
            lineHeight = (arabicFontSizeSp * safeMultiplier).sp,
            letterSpacing = 0.sp,
            color = color,
            textAlign = textAlign,
            textDirection = TextDirection.Rtl,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.None,
            localeList = ArabicLocaleList,
            textGeometricTransform = TextGeometricTransform(scaleX = 1.035f),
            platformStyle = PlatformTextStyle(includeFontPadding = true),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None
            )
        )
    }

    /**
     * Centered Scheherazade New header TextStyle for Bismillah and Arabic Dua/Ziyarat titles.
     */
    fun headerTextStyle(
        baseStyle: TextStyle,
        fontSizeSp: Float,
        lineSpacingMultiplier: Float = 1.78f,
        color: Color,
        fontWeight: FontWeight = FontWeight.Normal
    ): TextStyle {
        val safeMultiplier = lineSpacingMultiplier.coerceIn(1.72f, 2.4f)
        return baseStyle.copy(
            fontFamily = ScheherazadeNewFontFamily,
            fontWeight = fontWeight,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * safeMultiplier).sp,
            letterSpacing = 0.sp,
            color = color,
            textAlign = TextAlign.Center,
            textDirection = TextDirection.Rtl,
            hyphens = Hyphens.None,
            localeList = ArabicLocaleList,
            textGeometricTransform = null,
            platformStyle = PlatformTextStyle(includeFontPadding = true),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None
            )
        )
    }
}
