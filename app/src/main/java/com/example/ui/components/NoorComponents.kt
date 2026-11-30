package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.sacredScriptFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoorDetailTopBar(
    title: String,
    arabicSubtitle: String? = null,
    onBack: () -> Unit,
    scrollProgress: Float? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (scrollProgress != null) {
            GreenScrollProgressBar(progress = scrollProgress)
        }
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!arabicSubtitle.isNullOrBlank()) {
                        Text(
                            text = arabicSubtitle,
                            fontFamily = sacredScriptFontFamily(arabicSubtitle),
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
    }
}

@Composable
fun CategoryChipRow(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.forEach { category ->
            val selected = category == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(category) },
                label = {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.testTag("category_chip_${category.lowercase().replace(" ", "_")}")
            )
        }
    }
}

@Composable
fun ReadingControlsBar(
    arabicFontSizeSp: Float,
    showTransliteration: Boolean,
    showTranslation: Boolean,
    onAdjustFont: (Float) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showUrdu: Boolean? = null,
    onToggleUrdu: ((Boolean) -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onAdjustFont(-2f) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease Arabic font size", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "${arabicFontSizeSp.toInt()}px",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { onAdjustFont(2f) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase Arabic font size", modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showUrdu != null && onToggleUrdu != null) {
                    FilterChip(
                        selected = showUrdu,
                        onClick = { onToggleUrdu(!showUrdu) },
                        label = { Text("Urdu", style = MaterialTheme.typography.labelMedium) }
                    )
                }
                FilterChip(
                    selected = showTransliteration,
                    onClick = { onToggleTransliteration(!showTransliteration) },
                    label = { Text("Translit", style = MaterialTheme.typography.labelMedium) }
                )
                FilterChip(
                    selected = showTranslation,
                    onClick = { onToggleTranslation(!showTranslation) },
                    label = { Text("English", style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
    }
}

@Composable
fun BilingualSacredCard(
    badgeLabel: String,
    sectionTitle: String? = null,
    arabicText: String,
    transliteration: String,
    translation: String,
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float = 16f,
    showTransliteration: Boolean,
    showTranslation: Boolean,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                Color(0xFFFFD54F).copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) Color(0xFFD4AF37) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                if (!sectionTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = arabicText,
                    fontFamily = sacredScriptFontFamily(arabicText),
                    fontSize = arabicFontSizeSp.sp,
                    lineHeight = (arabicFontSizeSp * 1.72f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showTransliteration && transliteration.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = transliteration,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = FontStyle.Italic,
                        fontSize = translationFontSizeSp.sp,
                        lineHeight = (translationFontSizeSp * 1.45f).sp
                    ),
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (showTranslation && translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = translation,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = if (com.example.ui.theme.containsUrduScript(translation)) {
                            com.example.ui.theme.JameelNooriNastaliqFontFamily
                        } else {
                            MaterialTheme.typography.bodyLarge.fontFamily
                        },
                        fontSize = translationFontSizeSp.sp,
                        lineHeight = (translationFontSizeSp * 1.5f).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun IslamicGeometricDivider(
    color: Color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        drawLine(
            color = color,
            start = Offset(0f, midY),
            end = Offset(midX - 18f, midY),
            strokeWidth = 2f
        )
        drawLine(
            color = color,
            start = Offset(midX + 18f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 2f
        )
        drawCircle(
            color = color,
            radius = 5f,
            center = Offset(midX, midY)
        )
    }
}

// Original 4-color Google rainbow palettes for smooth card borders (closing stop = stop 0)
internal val SmoothMultiColorBorderDarkArgb = intArrayOf(
    Color(0xFF4285F4).toArgb(), // Google Blue
    Color(0xFFEA4335).toArgb(), // Google Red
    Color(0xFFFBBC05).toArgb(), // Google Yellow / Gold
    Color(0xFF34A853).toArgb(), // Google Green
    Color(0xFF4285F4).toArgb()  // Seamless wrap
)

internal val SmoothMultiColorBorderLightArgb = intArrayOf(
    Color(0xFF1A73E8).toArgb(), // Google Blue
    Color(0xFFD93025).toArgb(), // Google Red
    Color(0xFFF59E0B).toArgb(), // Google Amber Gold
    Color(0xFF0F9D58).toArgb(), // Google Green
    Color(0xFF1A73E8).toArgb()  // Seamless wrap
)

private val SearchFabFillPaletteDark = intArrayOf(
    Color(0xFF1A73E8).toArgb(), // Google Blue
    Color(0xFFD93025).toArgb(), // Google Red
    Color(0xFFD97706).toArgb(), // Google Amber Gold
    Color(0xFF0F9D58).toArgb()  // Google Green
)

private val SearchFabFillPaletteLight = intArrayOf(
    Color(0xFF1A73E8).toArgb(), // Google Blue
    Color(0xFFC5221F).toArgb(), // Google Red
    Color(0xFFD97706).toArgb(), // Google Amber Gold
    Color(0xFF137333).toArgb()  // Google Green
)

internal fun sampleSmoothSearchColorArgb(isDark: Boolean, phase: Float): Int {
    val palette = if (isDark) SearchFabFillPaletteDark else SearchFabFillPaletteLight
    val n = palette.size
    val scaled = ((phase % 1f) + 1f) % 1f * n
    val idx0 = scaled.toInt() % n
    val idx1 = (idx0 + 1) % n
    val t = scaled - scaled.toInt()
    val c0 = palette[idx0]
    val c1 = palette[idx1]
    val r = (((c0 shr 16) and 0xFF) * (1f - t) + ((c1 shr 16) and 0xFF) * t).toInt()
    val g = (((c0 shr 8) and 0xFF) * (1f - t) + ((c1 shr 8) and 0xFF) * t).toInt()
    val b = ((c0 and 0xFF) * (1f - t) + (c1 and 0xFF) * t).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

internal fun shouldPauseAmbientBorderAnimation(context: Context): Boolean {
    if (android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return true

    val powerSave = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }.getOrDefault(false)
    if (powerSave) return true

    val animatorScale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
    return animatorScale <= 0f
}

/**
 * Lifecycle-aware continuous phase clock for smooth flowing multi-color borders & buttons.
 * Pauses completely in background, respects Battery Saver & Reduce Motion, and triggers
 * zero Compose recompositions per frame.
 */
@Composable
fun rememberSmoothBorderPhase(
    enabled: Boolean = true,
    cycleDurationSeconds: Float = 6.5f
): State<Float> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val phaseState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lifecycleOwner, enabled, cycleDurationSeconds) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (shouldPauseAmbientBorderAnimation(context)) return@repeatOnLifecycle
            val minEmitIntervalNanos = 16_000_000L
            var lastFrameNanos = 0L
            var lastEmitNanos = 0L
            var accumulatedPhase = phaseState.floatValue
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastFrameNanos != 0L) {
                        val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                            .coerceIn(0f, 0.05f)
                        accumulatedPhase = (accumulatedPhase + dtSec / cycleDurationSeconds) % 1000f
                        if (frameNanos - lastEmitNanos >= minEmitIntervalNanos) {
                            phaseState.floatValue = accumulatedPhase
                            lastEmitNanos = frameNanos
                        }
                    } else {
                        lastEmitNanos = frameNanos
                    }
                    lastFrameNanos = frameNanos
                }
            }
        }
    }
    return phaseState
}

/**
 * High-performance smooth flowing multi-color gradient border using a hardware-accelerated
 * GPU [SweepGradient] + reusable [Matrix] with expanded solid + light colors.
 */
fun Modifier.animatedSmoothRainbowBorder(
    phaseProvider: () -> Float,
    phaseOffset: Float = 0f,
    speedMultiplier: Float = 1f,
    cornerRadiusDp: Dp = 18.dp,
    isPill: Boolean = false,
    strokeWidthDp: Dp = 1.5.dp,
    emphasisProvider: () -> Float = { 0f },
    isDark: Boolean
): Modifier = this.drawWithCache {
    val colorsArgb = if (isDark) SmoothMultiColorBorderDarkArgb else SmoothMultiColorBorderLightArgb
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val sweepShader = SweepGradient(cx, cy, colorsArgb, null)
    val shaderMatrix = Matrix()

    val minDimPx = minOf(size.width, size.height)
    val sizeScale = if (isPill) {
        (size.height / 44.dp.toPx()).coerceIn(0.92f, 1.25f)
    } else {
        (minDimPx / 106.dp.toPx()).coerceIn(0.88f, 1.28f)
    }
    val baseStrokePx = strokeWidthDp.toPx() * sizeScale
    val baseCornerPx = cornerRadiusDp.toPx()

    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        shader = sweepShader
        strokeWidth = baseStrokePx
    }

    val haloPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        shader = sweepShader
    }

    val borderRect = RectF()
    val haloRect = RectF()

    onDrawWithContent {
        drawContent()
        val t = ((phaseProvider() * speedMultiplier + phaseOffset) % 1f + 1f) % 1f
        val emphasis = emphasisProvider().coerceIn(0f, 1f)

        shaderMatrix.setRotate(t * 360f, cx, cy)
        sweepShader.setLocalMatrix(shaderMatrix)

        val currentStrokePx = baseStrokePx * (1f + 0.45f * emphasis)
        val halfStroke = currentStrokePx * 0.5f
        val radiusPx = if (isPill) {
            (size.height - currentStrokePx).coerceAtLeast(0f) * 0.5f
        } else {
            (baseCornerPx - halfStroke).coerceAtLeast(0f)
        }

        borderRect.set(
            halfStroke,
            halfStroke,
            (size.width - halfStroke).coerceAtLeast(halfStroke),
            (size.height - halfStroke).coerceAtLeast(halfStroke)
        )
        strokePaint.strokeWidth = currentStrokePx

        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            if (emphasis > 0.02f) {
                val haloStroke = currentStrokePx * 2.4f
                val haloHalf = haloStroke * 0.5f
                haloRect.set(
                    haloHalf,
                    haloHalf,
                    (size.width - haloHalf).coerceAtLeast(haloHalf),
                    (size.height - haloHalf).coerceAtLeast(haloHalf)
                )
                haloPaint.strokeWidth = haloStroke
                haloPaint.alpha = ((if (isDark) 78f else 56f) * emphasis).toInt().coerceIn(0, 255)
                val haloRadius = if (isPill) {
                    (size.height - haloStroke).coerceAtLeast(0f) * 0.5f
                } else {
                    (baseCornerPx - haloHalf).coerceAtLeast(0f)
                }
                nativeCanvas.drawRoundRect(haloRect, haloRadius, haloRadius, haloPaint)
            }
            nativeCanvas.drawRoundRect(borderRect, radiusPx, radiusPx, strokePaint)
        }
    }
}

/**
 * Shared Universal Search Floating Action Button reused identically across Homepage,
 * Quran Surah List, Dua List, Ziyarat List, and Amal List screens.
 * Smoothly cycles its button fill across the expanded 14 solid + light color palette
 * with no surrounding animated border ring and zero per-frame recompositions.
 */
@Composable
fun UniversalSearchFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    testTag: String = "home_search_fab"
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val phaseState = rememberSmoothBorderPhase(enabled = true, cycleDurationSeconds = 7.0f)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "search_fab_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = Color.White,
        shadowElevation = 5.dp,
        modifier = modifier
            .size(size)
            .scale(scale)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val radius = minOf(cx, cy)
                    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.FILL
                    }

                    onDrawBehind {
                        fillPaint.color = sampleSmoothSearchColorArgb(isDark, phaseState.value % 1f)
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawCircle(cx, cy, radius, fillPaint)
                        }
                    }
                }
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Universal Search",
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
