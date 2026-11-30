package com.example.notifications

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.roundToInt

/**
 * Renders authentic calligraphic Jameel Noori Nastaliq Urdu text directly onto crisp,
 * theme-aware transparent bitmaps for Android's DecoratedCustomViewStyle notifications.
 *
 * Android SystemUI's RemoteViews cannot load custom TTF fonts on TextView directly, so rendering
 * with StaticLayout + R.font.jameel_noori_nastaliq guarantees pixel-sharp Jameel Noori Nastaliq
 * in both collapsed and expanded notifications across Light and Dark system notification shades.
 */
object NastaliqNotificationRenderer {

    @Volatile
    private var cachedNastaliqTypeface: Typeface? = null

    private fun getNastaliqTypeface(context: Context): Typeface? {
        cachedNastaliqTypeface?.let { return it }
        return synchronized(this) {
            cachedNastaliqTypeface ?: runCatching {
                ResourcesCompat.getFont(context.applicationContext, R.font.jameel_noori_nastaliq)
            }.getOrNull()?.also { cachedNastaliqTypeface = it }
        }
    }

    fun containsUrduOrArabic(text: String): Boolean {
        return text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' }
    }

    /**
     * Applies collapsed + expanded Jameel Noori Nastaliq RemoteViews using
     * [NotificationCompat.DecoratedCustomViewStyle] so the native Android header
     * (app icon + "Shia 360 Pro" + time) stays untouched while the notification text
     * renders in authentic Jameel Noori Nastaliq.
     *
     * Returns true if Nastaliq custom views were attached, false if caller should keep standard style.
     */
    fun applyNastaliqStyle(
        context: Context,
        builder: NotificationCompat.Builder,
        title: String? = null,
        body: String
    ): Boolean {
        val typeface = getNastaliqTypeface(context) ?: return false
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() && cleanTitle.isNullOrEmpty()) return false

        val isNightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val collapsedBitmap = runCatching {
            renderNastaliqBitmap(
                context = context,
                typeface = typeface,
                title = cleanTitle,
                body = cleanBody,
                isExpanded = false,
                isNightMode = isNightMode
            )
        }.getOrNull() ?: return false

        val expandedBitmap = runCatching {
            renderNastaliqBitmap(
                context = context,
                typeface = typeface,
                title = cleanTitle,
                body = cleanBody,
                isExpanded = true,
                isNightMode = isNightMode
            )
        }.getOrNull() ?: collapsedBitmap

        val collapsedViews = RemoteViews(context.packageName, R.layout.notification_nastaliq_collapsed).apply {
            setImageViewBitmap(R.id.nastaliq_notification_image, collapsedBitmap)
        }
        val expandedViews = RemoteViews(context.packageName, R.layout.notification_nastaliq_expanded).apply {
            setImageViewBitmap(R.id.nastaliq_notification_image, expandedBitmap)
        }

        builder
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
        return true
    }

    private fun renderNastaliqBitmap(
        context: Context,
        typeface: Typeface,
        title: String?,
        body: String,
        isExpanded: Boolean,
        isNightMode: Boolean
    ): Bitmap? {
        val dm = context.resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val screenWidthDp = dm.widthPixels / density
        // Content area width inside Android's DecoratedCustomViewStyle notification card
        val contentWidthDp = (screenWidthDp - 64f).coerceIn(240f, 360f)
        val targetWidthPx = (contentWidthDp * density).roundToInt().coerceIn(420, 960)

        val horizontalPadPx = (2f * density).roundToInt()
        val layoutWidthPx = (targetWidthPx - horizontalPadPx * 2).coerceAtLeast(240)

        val titleColor = if (isNightMode) 0xFFFFFFFF.toInt() else 0xFF111111.toInt()
        val bodyColor = if (isNightMode) 0xFFEDEDED.toInt() else 0xFF1E1E1E.toInt()

        val titleLayout = if (!title.isNullOrBlank()) {
            val titleSp = if (isExpanded) 19.5f else 17.5f
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                this.typeface = typeface
                isFakeBoldText = true
                isLinearText = true
                color = titleColor
                textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, titleSp, dm)
            }
            buildRtlStaticLayout(
                text = title,
                paint = titlePaint,
                widthPx = layoutWidthPx,
                maxLines = if (isExpanded) 2 else 1,
                lineSpacingMult = 1.12f
            )
        } else {
            null
        }

        val bodyLayout = if (body.isNotBlank()) {
            val bodySp = when {
                isExpanded -> 19.5f
                titleLayout != null -> 16.5f
                else -> 18.0f
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                this.typeface = typeface
                isLinearText = true
                color = bodyColor
                textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, bodySp, dm)
            }
            val maxLines = when {
                isExpanded -> 6
                titleLayout != null -> 1
                else -> 2
            }
            buildRtlStaticLayout(
                text = body,
                paint = bodyPaint,
                widthPx = layoutWidthPx,
                maxLines = maxLines,
                lineSpacingMult = if (isExpanded) 1.18f else 1.10f
            )
        } else {
            null
        }

        val topPadPx = ((if (isExpanded) 4f else 2f) * density).roundToInt()
        val bottomPadPx = ((if (isExpanded) 6f else 3f) * density).roundToInt()
        val gapPx = if (titleLayout != null && bodyLayout != null) {
            ((if (isExpanded) 4f else 1f) * density).roundToInt()
        } else {
            0
        }

        val rawHeightPx = topPadPx +
            (titleLayout?.height ?: 0) +
            gapPx +
            (bodyLayout?.height ?: 0) +
            bottomPadPx

        // Cap height cleanly to stay well below Android RemoteViews Binder transaction limits
        val maxHeightPx = if (isExpanded) {
            (230f * density).roundToInt().coerceAtMost(640)
        } else {
            (54f * density).roundToInt().coerceAtMost(190)
        }
        val finalHeightPx = rawHeightPx.coerceIn(1, maxHeightPx)

        val bitmap = Bitmap.createBitmap(targetWidthPx, finalHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        var yOffset = topPadPx.toFloat()
        if (titleLayout != null) {
            canvas.save()
            canvas.translate(horizontalPadPx.toFloat(), yOffset)
            titleLayout.draw(canvas)
            canvas.restore()
            yOffset += titleLayout.height + gapPx
        }
        if (bodyLayout != null) {
            canvas.save()
            canvas.translate(horizontalPadPx.toFloat(), yOffset)
            bodyLayout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    private fun buildRtlStaticLayout(
        text: String,
        paint: TextPaint,
        widthPx: Int,
        maxLines: Int,
        lineSpacingMult: Float
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, lineSpacingMult)
            .setIncludePad(true)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }
}
