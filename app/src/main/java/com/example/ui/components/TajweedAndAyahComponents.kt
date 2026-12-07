package com.example.ui.components

import android.content.Context
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.os.Build
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.ReplacementSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.TextViewCompat
import com.example.R
import com.example.audio.ArabicWordToken
import com.example.audio.OfflineMisharyReciter
import com.example.audio.QuranGlobalAyahMapper
import com.example.audio.RecitationWindowState
import com.example.audio.VerseAudioState
import com.example.audio.VersePlayStatus
import com.example.ui.theme.ArabicTypography
import com.example.ui.theme.ScheherazadeNewFontFamily
import kotlin.math.roundToInt

/**
 * Cached Scheherazade New native Typeface for zero-allocation native Mushaf rendering.
 */
private object MushafTypefaceCache {
    @Volatile
    private var scheherazade: Typeface? = null

    fun getScheherazade(context: Context): Typeface {
        scheherazade?.let { return it }
        return synchronized(this) {
            scheherazade ?: (runCatching {
                ResourcesCompat.getFont(context.applicationContext, R.font.scheherazade_new)
            }.getOrNull() ?: Typeface.SERIF).also { scheherazade = it }
        }
    }
}

/**
 * Minimal, lightweight triangular Play / Pause / Loading icon designed to sit cleanly on the
 * left edge of Arabic Ayahs and Dua/Ziyarat paragraphs in both Light and Dark themes.
 */
@Composable
fun CompactVersePlayButton(
    audioKey: String,
    audioState: VerseAudioState,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "verse_play_button"
) {
    val isThisActive = audioState.activeKey == audioKey
    val status = if (isThisActive) audioState.status else VersePlayStatus.IDLE
    val isLoading = status == VersePlayStatus.LOADING
    val isPlaying = status == VersePlayStatus.PLAYING
    val isPaused = status == VersePlayStatus.PAUSED
    val isError = status == VersePlayStatus.ERROR

    val idleColor = if (isDark) Color(0xFF34D399) else Color(0xFF0F9D58)
    val activeColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF0B6B43)
    val errorColor = if (isDark) Color(0xFFFF6E6E) else Color(0xFFC62828)
    val iconColor = when {
        isError -> errorColor
        isPlaying || isPaused || isLoading -> activeColor
        else -> idleColor
    }

    val stateDesc = when (status) {
        VersePlayStatus.PLAYING -> "Pause recitation"
        VersePlayStatus.PAUSED -> "Resume recitation"
        VersePlayStatus.LOADING -> "Loading recitation"
        VersePlayStatus.ERROR -> "Retry recitation"
        VersePlayStatus.IDLE -> "Play recitation"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = stateDesc }
            .testTag(testTagName)
    ) {
        if (isLoading) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    strokeWidth = 1.8.dp,
                    color = activeColor,
                    modifier = Modifier.size(16.dp)
                )
                if (audioState.isDownloading) {
                    Canvas(modifier = Modifier.size(5.dp)) {
                        drawCircle(color = activeColor)
                    }
                }
            }
        } else {
            Canvas(modifier = Modifier.size(15.dp)) {
                if (isPlaying) {
                    // Crisp minimal two-bar Pause symbol
                    val barW = size.width * 0.22f
                    val barH = size.height * 0.72f
                    val topY = (size.height - barH) / 2f
                    val gap = size.width * 0.20f
                    val leftX = (size.width - (barW * 2f + gap)) / 2f
                    drawRoundRect(
                        color = iconColor,
                        topLeft = Offset(leftX, topY),
                        size = androidx.compose.ui.geometry.Size(barW, barH),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = iconColor,
                        topLeft = Offset(leftX + barW + gap, topY),
                        size = androidx.compose.ui.geometry.Size(barW, barH),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                } else {
                    // Crisp minimal triangular Play glyph (▶)
                    val leftX = size.width * 0.20f
                    val rightX = size.width * 0.88f
                    val topY = size.height * 0.14f
                    val bottomY = size.height * 0.86f
                    val midY = size.height * 0.50f
                    val triPath = Path().apply {
                        moveTo(leftX, topY)
                        lineTo(rightX, midY)
                        lineTo(leftX, bottomY)
                        close()
                    }
                    drawPath(path = triPath, color = iconColor)
                }
            }
        }
    }
}

/**
 * Descriptor for a single horizontally-stretched oval Ayah/Dua marker embedded inside
 * [MushafJustifiedArabicText] at [offset] (which holds `\uFFFC`).
 */
data class MushafOvalMarker(
    val offset: Int,
    val label: String,
    val isCompactOrb: Boolean = false,
    val isSmallRoundCircle: Boolean = false,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0
)

/**
 * Character offset span for a single Quran Ayah or Arabic segment inside [MushafTextModel.plainText].
 */
data class MushafSegmentSpan(
    val startOffset: Int,
    val endOffset: Int,
    val surahNumber: Int,
    val ayahNumber: Int
)

/**
 * Prebuilt plain text + oval marker offsets + Arabic word tokens for zero-overlap native Mushaf rendering
 * and exact 5-word offline word-tap recitation.
 */
data class MushafTextModel(
    val plainText: String,
    val markers: List<MushafOvalMarker>,
    val tokens: List<ArabicWordToken>,
    val segmentSpans: List<MushafSegmentSpan> = emptyList()
)

/**
 * Builds a [MushafTextModel] for a list of (arabicText, badgeLabel) segments separated by
 * non-breaking space + word joiner + `\uFFFC` so every stretched oval Ayah/Dua badge stays
 * atomically attached to the ending word and NEVER overlaps justified Arabic text.
 */
fun buildMushafTextModel(
    segments: List<Pair<String, String>>,
    isCompactOrb: Boolean = false,
    isSmallRoundCircle: Boolean = false
): MushafTextModel {
    val sb = StringBuilder()
    val markers = mutableListOf<MushafOvalMarker>()
    val segmentSpans = ArrayList<MushafSegmentSpan>(segments.size)

    segments.forEachIndexed { idx, (rawArabic, badgeLabel) ->
        val clean = ArabicTypography.normalizeArabicForDisplay(rawArabic)
        if (clean.isNotEmpty()) {
            val segStart = sb.length
            sb.append(clean)
            sb.append(ArabicTypography.NON_BREAKING_SPACE)
            sb.append(ArabicTypography.WORD_JOINER)
            val markerOffset = sb.length
            sb.append('\uFFFC')
            val colonIdx = badgeLabel.indexOf(':')
            val parsedSurah = if (colonIdx > 0) badgeLabel.substring(0, colonIdx).toIntOrNull() ?: 0 else 0
            val parsedAyah = if (colonIdx > 0) badgeLabel.substring(colonIdx + 1).toIntOrNull() ?: 0 else 0
            val displayLabel = if (isSmallRoundCircle && parsedAyah > 0) {
                parsedAyah.toString()
            } else {
                badgeLabel
            }
            markers.add(
                MushafOvalMarker(
                    offset = markerOffset,
                    label = displayLabel,
                    isCompactOrb = isCompactOrb,
                    isSmallRoundCircle = isSmallRoundCircle,
                    surahNumber = parsedSurah,
                    ayahNumber = parsedAyah
                )
            )
            segmentSpans.add(
                MushafSegmentSpan(
                    startOffset = segStart,
                    endOffset = markerOffset,
                    surahNumber = parsedSurah,
                    ayahNumber = parsedAyah
                )
            )
            if (idx < segments.lastIndex) {
                sb.append(' ')
            }
        }
    }
    val plain = sb.toString()
    val rawTokens = OfflineMisharyReciter.tokenizeArabicWords(plain)
    val enrichedTokens = if (segmentSpans.any { it.surahNumber > 0 && it.ayahNumber > 0 }) {
        val groupedIndices = Array(segmentSpans.size) { mutableListOf<Int>() }
        var segPtr = 0
        rawTokens.forEachIndexed { tokIdx, tok ->
            while (segPtr < segmentSpans.lastIndex && tok.startOffset >= segmentSpans[segPtr].endOffset) {
                segPtr++
            }
            val span = segmentSpans.getOrNull(segPtr)
            if (span != null && tok.startOffset >= span.startOffset && tok.endOffset <= span.endOffset) {
                groupedIndices[segPtr].add(tokIdx)
            }
        }
        val ayahMetaByTokenIdx = HashMap<Int, Triple<Int, Int, Pair<Int, Int>>>(rawTokens.size)
        segmentSpans.forEachIndexed { sIdx, span ->
            if (span.surahNumber > 0 && span.ayahNumber > 0) {
                val list = groupedIndices[sIdx]
                val totalInAyah = list.size
                list.forEachIndexed { wordInAyahIdx, tokIdx ->
                    ayahMetaByTokenIdx[tokIdx] = Triple(
                        span.surahNumber,
                        span.ayahNumber,
                        wordInAyahIdx to totalInAyah
                    )
                }
            }
        }
        rawTokens.mapIndexed { tokIdx, tok ->
            val meta = ayahMetaByTokenIdx[tokIdx]
            if (meta != null) {
                tok.copy(
                    surahNumber = meta.first,
                    ayahNumber = meta.second,
                    ayahWordIndex = meta.third.first,
                    ayahWordCount = meta.third.second
                )
            } else {
                tok
            }
        }
    } else {
        rawTokens
    }

    return MushafTextModel(
        plainText = plain,
        markers = markers,
        tokens = enrichedTokens,
        segmentSpans = segmentSpans
    )
}

/**
 * Native Android [ReplacementSpan] that draws a sleek, horizontally stretched rounded oval
 * ("gol ho lekin left right stretched ho") directly inside Android's `TextLine.draw()` pass
 * at the EXACT justified `x` coordinate — making overlapping with justified Arabic text
 * mathematically impossible in both Quran Reading Mode and Translation Mode.
 * When [showPlayTriangle] is enabled (continuous Reading Mode), draws a crisp triangular ▶/⏸
 * icon immediately on the LEFT side of the oval Ayat badge so individual Ayahs can be played directly.
 */
private class AyahOvalReplacementSpan(
    private val label: String,
    private val arabicTextSizePx: Float,
    private val density: Float,
    private val ringColorArgb: Int,
    private val textColorArgb: Int,
    private val isCompactOrb: Boolean,
    private val isSmallRoundCircle: Boolean = false,
    private val showPlayTriangle: Boolean = false,
    private val playStatus: VersePlayStatus = VersePlayStatus.IDLE,
    private val idlePlayColorArgb: Int = ringColorArgb,
    private val activePlayColorArgb: Int = ringColorArgb,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0
) : ReplacementSpan() {

    val lastDrawnBounds = RectF()

    private val sideMarginPx: Float = (if (isSmallRoundCircle) 2.8f else 3.0f) * density
    private val pillHeightPx: Float = when {
        isSmallRoundCircle -> (arabicTextSizePx * 0.46f).coerceIn(12.5f * density, 19.0f * density)
        isCompactOrb -> (arabicTextSizePx * 0.54f).coerceIn(14.0f * density, 22.0f * density)
        else -> (arabicTextSizePx * 0.56f).coerceIn(14.5f * density, 22.5f * density)
    }

    private val playIconSizePx: Float = if (showPlayTriangle) (10.5f * density) else 0f
    private val playGapPx: Float = if (showPlayTriangle) (3.8f * density) else 0f
    private val playReservePx: Float = if (showPlayTriangle) (playIconSizePx + playGapPx) else 0f

    private val pillWidthPx: Float = if (isSmallRoundCircle) {
        pillHeightPx // True compact round circle in Quran Reading Mode
    } else {
        val aspect = when {
            isCompactOrb && label.length <= 2 -> 1.38f
            isCompactOrb -> 1.50f
            label.length <= 3 -> 1.48f
            label.length == 4 -> 1.60f
            label.length == 5 -> 1.72f
            else -> 1.85f
        }
        pillHeightPx * aspect
    }

    private val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
        val fillAlpha = when {
            playStatus == VersePlayStatus.PLAYING -> 0.14f
            ringColorArgb == 0xFF000000.toInt() -> 0.04f
            else -> 0.08f
        }
        color = applyAlpha(ringColorArgb, fillAlpha)
    }

    private val outerStrokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 0.85f * density
        color = if (ringColorArgb == 0xFF000000.toInt()) {
            0xFF000000.toInt()
        } else {
            applyAlpha(ringColorArgb, 0.92f)
        }
    }

    private val playPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
        color = when (playStatus) {
            VersePlayStatus.PLAYING, VersePlayStatus.PAUSED, VersePlayStatus.LOADING -> activePlayColorArgb
            VersePlayStatus.ERROR -> 0xFFD32F2F.toInt()
            VersePlayStatus.IDLE -> idlePlayColorArgb
        }
    }

    private val loadingStrokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 1.6f * density
        color = activePlayColorArgb
    }

    private val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
        textScaleX = 1.0f // Always crisp unstretched numerals inside circle/oval
        color = textColorArgb
        val scale = if (isSmallRoundCircle) {
            when {
                label.length <= 1 -> 0.50f
                label.length == 2 -> 0.44f
                else -> 0.36f
            }
        } else {
            when {
                label.length <= 2 -> 0.48f
                label.length == 3 -> 0.45f
                label.length == 4 -> 0.42f
                label.length == 5 -> 0.38f
                else -> 0.35f
            }
        }
        val minSize = (if (isSmallRoundCircle) 6.5f else 6.8f) * density
        val maxSize = (if (isSmallRoundCircle) 11.2f else 11.8f) * density
        textSize = (pillHeightPx * scale).coerceIn(minSize, maxSize)
    }

    private val rect = RectF()
    private val trianglePath = android.graphics.Path()

    override fun getSize(
        paint: AndroidPaint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: AndroidPaint.FontMetricsInt?
    ): Int {
        // Preserve native Arabic font metrics so diacritics never clip
        return (playReservePx + pillWidthPx + sideMarginPx * 2f).roundToInt()
    }

    override fun draw(
        canvas: AndroidCanvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: AndroidPaint
    ) {
        val totalSpanWidth = playReservePx + pillWidthPx + sideMarginPx * 2f
        lastDrawnBounds.set(x, top.toFloat(), x + totalSpanWidth, bottom.toFloat())
        val centerY = y - arabicTextSizePx * 0.25f

        // 1. Minimal triangular Play/Pause/Loading indicator directly on the LEFT side of the Ayat oval
        if (showPlayTriangle) {
            val iconLeft = x + sideMarginPx
            val iconRight = iconLeft + playIconSizePx
            val halfH = playIconSizePx * 0.46f
            when (playStatus) {
                VersePlayStatus.PLAYING -> {
                    val barW = playIconSizePx * 0.26f
                    val gap = playIconSizePx * 0.20f
                    val barLeft1 = iconLeft + (playIconSizePx - (barW * 2f + gap)) / 2f
                    val barLeft2 = barLeft1 + barW + gap
                    canvas.drawRect(barLeft1, centerY - halfH, barLeft1 + barW, centerY + halfH, playPaint)
                    canvas.drawRect(barLeft2, centerY - halfH, barLeft2 + barW, centerY + halfH, playPaint)
                }
                VersePlayStatus.LOADING -> {
                    val cx = iconLeft + playIconSizePx / 2f
                    canvas.drawCircle(cx, centerY, playIconSizePx * 0.38f, loadingStrokePaint)
                    canvas.drawCircle(cx, centerY, playIconSizePx * 0.14f, playPaint)
                }
                else -> {
                    trianglePath.reset()
                    trianglePath.moveTo(iconLeft + playIconSizePx * 0.12f, centerY - halfH)
                    trianglePath.lineTo(iconRight - playIconSizePx * 0.04f, centerY)
                    trianglePath.lineTo(iconLeft + playIconSizePx * 0.12f, centerY + halfH)
                    trianglePath.close()
                    canvas.drawPath(trianglePath, playPaint)
                }
            }
        }

        // 2. Stretched oval Ayat badge
        val left = x + sideMarginPx + playReservePx
        val right = left + pillWidthPx
        val pillTop = centerY - pillHeightPx / 2f
        val pillBottom = centerY + pillHeightPx / 2f
        val outerRadius = pillHeightPx / 2f

        rect.set(left, pillTop, right, pillBottom)
        canvas.drawRoundRect(rect, outerRadius, outerRadius, fillPaint)
        canvas.drawRoundRect(rect, outerRadius, outerRadius, outerStrokePaint)

        val labelFm = labelPaint.fontMetrics
        val textBaseline = centerY - (labelFm.ascent + labelFm.descent) / 2f
        canvas.drawText(label, rect.centerX(), textBaseline, labelPaint)
    }

    private fun applyAlpha(argb: Int, alphaFraction: Float): Int {
        val a = (255f * alphaFraction).roundToInt().coerceIn(0, 255)
        return (argb and 0x00FFFFFF) or (a shl 24)
    }
}

/**
 * Checks if a tap inside [MushafJustifiedArabicText] hit an inline Ayat badge / ▶ triangle marker
 * so Reading Mode taps on any `▶ ﴿s:a﴾` marker toggle playback for ONLY that specific Ayat.
 */
private fun findTappedMarker(
    textView: TextView,
    markers: List<MushafOvalMarker>,
    tapX: Float,
    tapY: Float,
    isJustified: Boolean
): MushafOvalMarker? {
    val layout = textView.layout ?: return null
    if (markers.isEmpty() || layout.lineCount <= 0) return null

    val density = textView.resources.displayMetrics.density
    val localX = (tapX - textView.totalPaddingLeft + textView.scrollX)
        .coerceIn(0f, layout.width.toFloat())
    val localY = (tapY - textView.totalPaddingTop + textView.scrollY)
    val localYClamped = localY
        .toInt()
        .coerceIn(0, (layout.height - 1).coerceAtLeast(0))

    // 1. Prefer exact post-justification drawn bounds recorded by AyahOvalReplacementSpan.draw()
    val spanned = textView.text as? Spanned
    if (spanned != null) {
        val spans = spanned.getSpans(0, spanned.length, AyahOvalReplacementSpan::class.java)
        val slopX = 16f * density
        val slopY = 10f * density
        for (span in spans) {
            if (span.surahNumber > 0 && span.ayahNumber > 0 && !span.lastDrawnBounds.isEmpty) {
                val b = span.lastDrawnBounds
                if (localX in (b.left - slopX)..(b.right + slopX) &&
                    localY in (b.top - slopY)..(b.bottom + slopY)
                ) {
                    val spanOffset = spanned.getSpanStart(span)
                    return markers.firstOrNull {
                        it.offset == spanOffset ||
                            (it.surahNumber == span.surahNumber && it.ayahNumber == span.ayahNumber)
                    }
                }
            }
        }
    }

    // 2. Fallback to Layout horizontal geometry if span has not been drawn yet
    val line = layout.getLineForVertical(localYClamped)
    val lineStart = layout.getLineStart(line)
    val lineEnd = layout.getLineEnd(line)
    val lineMarkers = markers.filter {
        it.surahNumber > 0 && it.ayahNumber > 0 && it.offset in lineStart until lineEnd
    }
    if (lineMarkers.isEmpty()) return null

    val layoutWidth = layout.width.toFloat().coerceAtLeast(1f)
    val lineWidth = layout.getLineWidth(line).coerceAtLeast(1f)
    val lineEndsWithNewline = lineEnd > lineStart &&
        lineEnd <= textView.text.length &&
        textView.text[lineEnd - 1] == '\n'
    val applyJustificationCompensation = isJustified &&
        line < layout.lineCount - 1 &&
        !lineEndsWithNewline &&
        lineWidth < layoutWidth * 0.995f

    val lookupX = if (applyJustificationCompensation) {
        val distFromRight = (layoutWidth - localX).coerceAtLeast(0f)
        (layoutWidth - distFromRight * (lineWidth / layoutWidth)).coerceIn(0f, layoutWidth)
    } else {
        localX
    }

    val hitSlopPx = 16f * density
    for (marker in lineMarkers) {
        val h1 = layout.getPrimaryHorizontal(marker.offset)
        val h2 = layout.getPrimaryHorizontal((marker.offset + 1).coerceAtMost(lineEnd))
        val minH = minOf(h1, h2) - hitSlopPx
        val maxH = maxOf(h1, h2) + hitSlopPx
        if (lookupX in minH..maxH) {
            return marker
        }
    }
    return null
}

/**
 * Finds the exact tapped Arabic word token inside a native RTL (justified or centered) TextView,
 * explicitly compensating for `JUSTIFICATION_MODE_INTER_WORD` stretch so tapping ANY word
 * selects THAT EXACT word (triggering 2 right + selected + 2 left offline recitation).
 */
private fun findExactTappedTokenIndex(
    textView: TextView,
    tokens: List<ArabicWordToken>,
    tapX: Float,
    tapY: Float,
    isJustified: Boolean
): Int? {
    val layout = textView.layout ?: return null
    if (tokens.isEmpty() || layout.lineCount <= 0) return null

    val localX = (tapX - textView.totalPaddingLeft + textView.scrollX)
        .coerceIn(0f, layout.width.toFloat())
    val localY = (tapY - textView.totalPaddingTop + textView.scrollY)
        .toInt()
        .coerceIn(0, (layout.height - 1).coerceAtLeast(0))

    val line = layout.getLineForVertical(localY)
    val lineStart = layout.getLineStart(line)
    val lineEnd = layout.getLineEnd(line)
    val lineTokens = tokens.filter { it.startOffset < lineEnd && it.endOffset > lineStart }
    if (lineTokens.isEmpty()) return null

    val lookupX = localX

    // Check Android Layout's native character offset first when within line bounds
    val nativeCharOffset = runCatching { layout.getOffsetForHorizontal(line, lookupX) }.getOrNull()
    if (nativeCharOffset != null) {
        val directHit = lineTokens.firstOrNull { nativeCharOffset in it.startOffset..it.endOffset }
        if (directHit != null) return directHit.index
    }

    var bestTokenIdx: Int? = null
    var bestDist = Float.MAX_VALUE
    for (token in lineTokens) {
        val s = token.startOffset.coerceIn(lineStart, lineEnd)
        val e = token.endOffset.coerceIn(lineStart, lineEnd)
        val h1 = layout.getPrimaryHorizontal(s)
        val h2 = layout.getPrimaryHorizontal(e)
        val minH = minOf(h1, h2)
        val maxH = maxOf(h1, h2)
        val dist = when {
            lookupX < minH -> minH - lookupX
            lookupX > maxH -> lookupX - maxH
            else -> 0f
        }
        if (dist < bestDist) {
            bestDist = dist
            bestTokenIdx = token.index
        }
    }

    return if (bestDist <= 28f * textView.resources.displayMetrics.density) {
        bestTokenIdx
    } else {
        null
    }
}

/**
 * Resolves the exact (surahNumber, ayahNumber) pair for a long-press gesture inside [MushafJustifiedArabicText],
 * supporting both single-Ayah blocks (Translation Mode) and multi-Ayah continuous chunks (Reading Mode).
 */
private fun findLongPressedAyah(
    textView: TextView,
    model: MushafTextModel,
    tapX: Float,
    tapY: Float,
    isJustified: Boolean
): Pair<Int, Int>? {
    if (model.segmentSpans.size == 1) {
        val only = model.segmentSpans[0]
        if (only.surahNumber > 0 && only.ayahNumber > 0) {
            return only.surahNumber to only.ayahNumber
        }
    }

    val hitMarker = findTappedMarker(
        textView = textView,
        markers = model.markers,
        tapX = tapX,
        tapY = tapY,
        isJustified = isJustified
    )
    if (hitMarker != null && hitMarker.surahNumber > 0 && hitMarker.ayahNumber > 0) {
        return hitMarker.surahNumber to hitMarker.ayahNumber
    }

    val hitTokenIdx = findExactTappedTokenIndex(
        textView = textView,
        tokens = model.tokens,
        tapX = tapX,
        tapY = tapY,
        isJustified = isJustified
    )
    if (hitTokenIdx != null) {
        val tok = model.tokens.getOrNull(hitTokenIdx)
        if (tok != null && tok.surahNumber > 0 && tok.ayahNumber > 0) {
            return tok.surahNumber to tok.ayahNumber
        }
    }

    val layout = textView.layout ?: return null
    if (layout.lineCount <= 0 || model.segmentSpans.isEmpty()) return null
    val localX = (tapX - textView.totalPaddingLeft + textView.scrollX)
        .coerceIn(0f, layout.width.toFloat())
    val localY = (tapY - textView.totalPaddingTop + textView.scrollY)
        .toInt()
        .coerceIn(0, (layout.height - 1).coerceAtLeast(0))
    val line = layout.getLineForVertical(localY)
    val charOffset = runCatching { layout.getOffsetForHorizontal(line, localX) }
        .getOrDefault(layout.getLineStart(line))

    val matchingSpan = model.segmentSpans.firstOrNull {
        it.surahNumber > 0 && it.ayahNumber > 0 && charOffset in it.startOffset..it.endOffset
    } ?: model.segmentSpans.minByOrNull { span ->
        when {
            charOffset < span.startOffset -> span.startOffset - charOffset
            charOffset > span.endOffset -> charOffset - span.endOffset
            else -> 0
        }
    }
    return if (matchingSpan != null && matchingSpan.surahNumber > 0 && matchingSpan.ayahNumber > 0) {
        matchingSpan.surahNumber to matchingSpan.ayahNumber
    } else {
        null
    }
}

/**
 * High-precision native Android Mushaf Arabic Text renderer with:
 * - Zero-overlap horizontally stretched oval Ayah/Dua badges rendered inside `TextLine.draw()`
 * - Optional inline `▶`/`⏸` controls beside every Ayah badge in continuous Quran Reading Mode
 * - True edge-to-edge inter-word justification (`JUSTIFICATION_MODE_INTER_WORD`) + Knuth-Plass line breaking
 * - Exact Scheherazade New calligraphic shaping (`textScaleX = 1.035f`) and generous vertical line height
 * - Live 5-word golden highlight (`2 right -> selected -> 2 left`) + subtle whole-Ayah active highlight
 */
@Composable
fun MushafJustifiedArabicText(
    model: MushafTextModel,
    sourceKey: String = "",
    recitationState: RecitationWindowState = RecitationWindowState(),
    arabicFontSizeSp: Float,
    lineSpacingMultiplier: Float,
    textColor: Color,
    ringColor: Color,
    badgeTextColor: Color,
    isCentered: Boolean,
    isDark: Boolean = false,
    onTapToken: ((Int) -> Unit)? = null,
    showInlinePlayTriangles: Boolean = false,
    verseAudioState: VerseAudioState = VerseAudioState(),
    onTapAyahPlay: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null,
    onLongPressAyah: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val scaledDensity = LocalDensity.current.fontScale * density
    val textColorArgb = textColor.toArgb()
    val ringColorArgb = ringColor.toArgb()
    val badgeTextColorArgb = badgeTextColor.toArgb()
    val idlePlayColorArgb = (if (isDark) Color(0xFF34D399) else Color(0xFF0F9D58)).toArgb()
    val activePlayColorArgb = (if (isDark) Color(0xFF4ADE80) else Color(0xFF0B6B43)).toArgb()
    val safeLineMult = maxOf(lineSpacingMultiplier, 2.36f).coerceAtMost(2.8f)

    val activeHighlightKey = if (sourceKey.isNotEmpty() &&
        recitationState.sourceKey == sourceKey &&
        recitationState.words.isNotEmpty()
    ) {
        "${recitationState.activePosInWindow}_${recitationState.selectedPosInWindow}_${recitationState.words.first().startOffset}_${recitationState.words.size}"
    } else {
        ""
    }

    val activeAudioSpanKey = if (showInlinePlayTriangles &&
        verseAudioState.activeKey != null &&
        model.markers.any {
            it.surahNumber > 0 && it.ayahNumber > 0 &&
                QuranGlobalAyahMapper.ayahKey(it.surahNumber, it.ayahNumber) == verseAudioState.activeKey
        }
    ) {
        "${verseAudioState.activeKey}_${verseAudioState.status}"
    } else {
        ""
    }

    val spannable = remember(
        model,
        arabicFontSizeSp,
        ringColorArgb,
        badgeTextColorArgb,
        activeHighlightKey,
        activeAudioSpanKey,
        showInlinePlayTriangles,
        isDark
    ) {
        val textSizePx = arabicFontSizeSp * scaledDensity
        SpannableStringBuilder(model.plainText).apply {
            model.markers.forEach { marker ->
                if (marker.offset in 0 until length) {
                    val markerKey = if (marker.surahNumber > 0 && marker.ayahNumber > 0) {
                        QuranGlobalAyahMapper.ayahKey(marker.surahNumber, marker.ayahNumber)
                    } else {
                        ""
                    }
                    val markerStatus = if (markerKey.isNotEmpty() && verseAudioState.activeKey == markerKey) {
                        verseAudioState.status
                    } else {
                        VersePlayStatus.IDLE
                    }
                    setSpan(
                        AyahOvalReplacementSpan(
                            label = marker.label,
                            arabicTextSizePx = textSizePx,
                            density = density,
                            ringColorArgb = ringColorArgb,
                            textColorArgb = badgeTextColorArgb,
                            isCompactOrb = marker.isCompactOrb,
                            isSmallRoundCircle = marker.isSmallRoundCircle,
                            showPlayTriangle = showInlinePlayTriangles && marker.surahNumber > 0 && marker.ayahNumber > 0,
                            playStatus = markerStatus,
                            idlePlayColorArgb = idlePlayColorArgb,
                            activePlayColorArgb = activePlayColorArgb,
                            surahNumber = marker.surahNumber,
                            ayahNumber = marker.ayahNumber
                        ),
                        marker.offset,
                        marker.offset + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }

            // Subtle Ayat highlight when an individual Ayat is playing/paused in continuous Reading Mode
            if (activeAudioSpanKey.isNotEmpty() && model.segmentSpans.size > 1) {
                val activeAyahHighlightArgb = Color(0x28D4AF37).toArgb()
                model.segmentSpans.forEach { seg ->
                    if (seg.surahNumber > 0 && seg.ayahNumber > 0 &&
                        QuranGlobalAyahMapper.ayahKey(seg.surahNumber, seg.ayahNumber) == verseAudioState.activeKey &&
                        (verseAudioState.status == VersePlayStatus.PLAYING ||
                            verseAudioState.status == VersePlayStatus.PAUSED ||
                            verseAudioState.status == VersePlayStatus.LOADING)
                    ) {
                        val s = seg.startOffset.coerceIn(0, length)
                        val e = seg.endOffset.coerceIn(s, length)
                        if (e > s) {
                            setSpan(
                                BackgroundColorSpan(activeAyahHighlightArgb),
                                s,
                                e,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                    }
                }
            }

            if (activeHighlightKey.isNotEmpty()) {
                val activeBgArgb = Color(0x6BD4AF37).toArgb()
                val selectedBgArgb = Color(0x3CD4AF37).toArgb()
                val neighborBgArgb = Color(0x22D4AF37).toArgb()
                val activeFgArgb = (if (isDark) Color(0xFFFFF4CC) else Color(0xFF5A3900)).toArgb()

                recitationState.words.forEachIndexed { idx, token ->
                    val s = token.startOffset.coerceIn(0, length)
                    val e = token.endOffset.coerceIn(s, length)
                    if (e > s) {
                        val isActive = idx == recitationState.activePosInWindow
                        val isSelected = idx == recitationState.selectedPosInWindow
                        val bgColor = when {
                            isActive -> activeBgArgb
                            isSelected -> selectedBgArgb
                            else -> neighborBgArgb
                        }
                        setSpan(
                            BackgroundColorSpan(bgColor),
                            s,
                            e,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        if (isActive) {
                            setSpan(
                                ForegroundColorSpan(activeFgArgb),
                                s,
                                e,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                        if (isSelected) {
                            setSpan(
                                UnderlineSpan(),
                                s,
                                e,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                    }
                }
            }
        }
    }

    var textViewRef by remember { mutableStateOf<TextView?>(null) }

    AndroidView(
        factory = { ctx ->
            TextView(ctx).apply {
                typeface = MushafTypefaceCache.getScheherazade(ctx)
                textScaleX = 1.035f
                includeFontPadding = true
                textDirection = View.TEXT_DIRECTION_RTL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                isClickable = false
                isFocusable = false
                isLongClickable = false
                setTextIsSelectable(false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    breakStrategy = Layout.BREAK_STRATEGY_HIGH_QUALITY
                    hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
                }
                textViewRef = this
            }
        },
        update = { tv ->
            textViewRef = tv
            tv.setTextColor(textColorArgb)
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabicFontSizeSp)
            val targetLineHeightPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                arabicFontSizeSp * safeLineMult,
                tv.resources.displayMetrics
            ).roundToInt().coerceAtLeast(1)
            TextViewCompat.setLineHeight(tv, targetLineHeightPx)

            tv.gravity = if (isCentered) Gravity.CENTER_HORIZONTAL else Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tv.justificationMode = if (isCentered) {
                    LineBreaker.JUSTIFICATION_MODE_NONE
                } else {
                    LineBreaker.JUSTIFICATION_MODE_INTER_WORD
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                tv.justificationMode = if (isCentered) {
                    Layout.JUSTIFICATION_MODE_NONE
                } else {
                    Layout.JUSTIFICATION_MODE_INTER_WORD
                }
            }
            tv.setText(spannable, TextView.BufferType.SPANNABLE)
        },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onTapToken != null || onTapAyahPlay != null || onLongPressAyah != null) {
                    Modifier.pointerInput(model, sourceKey, isCentered, showInlinePlayTriangles, onLongPressAyah != null) {
                        detectTapGestures(
                            onLongPress = if (onLongPressAyah != null) {
                                { tapOffset ->
                                    val tv = textViewRef ?: return@detectTapGestures
                                    val hitAyah = findLongPressedAyah(
                                        textView = tv,
                                        model = model,
                                        tapX = tapOffset.x,
                                        tapY = tapOffset.y,
                                        isJustified = !isCentered
                                    )
                                    if (hitAyah != null) {
                                        onLongPressAyah(hitAyah.first, hitAyah.second)
                                    }
                                }
                            } else {
                                null
                            },
                            onTap = { tapOffset ->
                                val tv = textViewRef ?: return@detectTapGestures
                                if (showInlinePlayTriangles && onTapAyahPlay != null) {
                                    val hitMarker = findTappedMarker(
                                        textView = tv,
                                        markers = model.markers,
                                        tapX = tapOffset.x,
                                        tapY = tapOffset.y,
                                        isJustified = !isCentered
                                    )
                                    if (hitMarker != null) {
                                        onTapAyahPlay(hitMarker.surahNumber, hitMarker.ayahNumber)
                                        return@detectTapGestures
                                    }
                                }
                                if (onTapToken != null) {
                                    val hitIdx = findExactTappedTokenIndex(
                                        textView = tv,
                                        tokens = model.tokens,
                                        tapX = tapOffset.x,
                                        tapY = tapOffset.y,
                                        isJustified = !isCentered
                                    )
                                    if (hitIdx != null) {
                                        onTapToken(hitIdx)
                                    }
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    )
}

/**
 * Legacy helper retained for compatibility where Compose InlineTextContent is used outside Mushaf.
 */
fun createAyahCircleInlineContent(
    surahNumber: Int,
    ayahNumber: Int,
    arabicFontSizeSp: Float,
    ringColor: Color,
    textColor: Color
): InlineTextContent {
    val label = "$surahNumber:$ayahNumber"
    val heightSp = (arabicFontSizeSp * 1.15f).coerceIn(24f, 44f)
    val widthSp = heightSp * if (label.length <= 3) 1.54f else 1.78f

    return InlineTextContent(
        placeholder = Placeholder(
            width = (widthSp + 6f).sp,
            height = heightSp.sp,
            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
        )
    ) {
        AyahCircleBadge(
            label = label,
            diameterSp = heightSp,
            ringColor = ringColor,
            textColor = textColor
        )
    }
}

@Composable
fun AyahCircleBadge(
    label: String,
    diameterSp: Float,
    ringColor: Color,
    textColor: Color
) {
    val fontSizeSp = when {
        label.length <= 3 -> diameterSp * 0.44f
        label.length == 4 -> diameterSp * 0.39f
        label.length == 5 -> diameterSp * 0.34f
        else -> diameterSp * 0.30f
    }.coerceIn(8f, 17f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val insetX = 2.dp.toPx()
                val insetY = 1.5.dp.toPx()
                val w = (size.width - insetX * 2f).coerceAtLeast(4f)
                val h = (size.height - insetY * 2f).coerceAtLeast(4f)
                val outerRadius = CornerRadius(h / 2f, h / 2f)
                drawRoundRect(
                    color = ringColor.copy(alpha = 0.12f),
                    topLeft = Offset(insetX, insetY),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    cornerRadius = outerRadius
                )
                drawRoundRect(
                    color = ringColor.copy(alpha = 0.92f),
                    topLeft = Offset(insetX, insetY),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    cornerRadius = outerRadius,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val innerInset = 2.1.dp.toPx()
                val innerW = w - innerInset * 2f
                val innerH = h - innerInset * 2f
                if (innerW > 2f && innerH > 2f) {
                    val innerRadius = CornerRadius(innerH / 2f, innerH / 2f)
                    drawRoundRect(
                        color = ringColor.copy(alpha = 0.38f),
                        topLeft = Offset(insetX + innerInset, insetY + innerInset),
                        size = androidx.compose.ui.geometry.Size(innerW, innerH),
                        cornerRadius = innerRadius,
                        style = Stroke(width = 0.65.dp.toPx())
                    )
                }
            }
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSizeSp.sp,
                    lineHeight = fontSizeSp.sp,
                    letterSpacing = (-0.2).sp,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

fun createNumberOrbInlineContent(
    number: Int,
    fontSizeSp: Float,
    ringColor: Color,
    textColor: Color
): InlineTextContent {
    val label = number.toString()
    val heightSp = (fontSizeSp * 1.05f).coerceIn(22f, 40f)
    val widthSp = heightSp * 1.46f

    return InlineTextContent(
        placeholder = Placeholder(
            width = (widthSp + 5f).sp,
            height = heightSp.sp,
            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
        )
    ) {
        AyahCircleBadge(
            label = label,
            diameterSp = heightSp,
            ringColor = ringColor,
            textColor = textColor
        )
    }
}

/**
 * Golden Mushaf calligraphic banner flourish translated directly from `.mushaf-flourish`
 * SVG geometry (`viewBox="0 0 92 26"`).
 */
@Composable
fun MushafFlourish(
    color: Color = Color(0xFFC4A35A),
    modifier: Modifier = Modifier
        .width(140.dp)
        .height(18.dp)
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 92f
        val sy = size.height / 26f
        val stroke1 = (1.1f * sx).coerceAtLeast(1.dp.toPx())
        val stroke2 = (1.2f * sx).coerceAtLeast(1.1.dp.toPx())

        drawLine(
            color = color,
            start = Offset(2f * sx, 13f * sy),
            end = Offset(24f * sx, 13f * sy),
            strokeWidth = stroke1,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(68f * sx, 13f * sy),
            end = Offset(90f * sx, 13f * sy),
            strokeWidth = stroke1,
            cap = StrokeCap.Round
        )

        val wavePath = Path().apply {
            moveTo(26f * sx, 13f * sy)
            cubicTo(
                34f * sx, 4f * sy,
                42f * sx, 4f * sy,
                46f * sx, 13f * sy
            )
            cubicTo(
                50f * sx, 22f * sy,
                58f * sx, 22f * sy,
                66f * sx, 13f * sy
            )
        }
        drawPath(
            path = wavePath,
            color = color,
            style = Stroke(width = stroke2, cap = StrokeCap.Round)
        )

        drawCircle(color = color, radius = 2.3f * sx, center = Offset(46f * sx, 13f * sy))
        drawCircle(color = color, radius = 1.35f * sx, center = Offset(32f * sx, 13f * sy))
        drawCircle(color = color, radius = 1.35f * sx, center = Offset(60f * sx, 13f * sy))
    }
}
