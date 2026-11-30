package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.example.data.model.PageTransitionStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Computes the Z-index of the outgoing (current) page during a transition.
 */
fun resolveOutgoingZIndex(
    style: PageTransitionStyle,
    turnOffset: Float
): Float {
    val p = abs(turnOffset).coerceIn(0f, 1f)
    return when (style) {
        PageTransitionStyle.NONE -> if (p < 0.5f) 2f else 0f
        PageTransitionStyle.ROLLING_ROTATE -> 2f
    }
}

/**
 * Computes the Z-index of the incoming (target) page during a transition.
 */
fun resolveIncomingZIndex(
    style: PageTransitionStyle,
    turnOffset: Float
): Float {
    val p = abs(turnOffset).coerceIn(0f, 1f)
    return when (style) {
        PageTransitionStyle.NONE -> if (p >= 0.5f) 2f else 0f
        PageTransitionStyle.ROLLING_ROTATE -> 1f
    }
}

/**
 * Kept as a zero-offset helper for binary/source compatibility.
 */
fun resolveParallaxTextOffsetFraction(
    style: PageTransitionStyle,
    turnOffset: Float,
    isOutgoing: Boolean
): Float = 0f

/**
 * Hardware-accelerated Outgoing (Active Top Page) transition modifier supporting
 * the single [PageTransitionStyle.ROLLING_ROTATE] page-rolling animation system and [PageTransitionStyle.NONE].
 */
fun Modifier.parchmentOutgoingPageTransition(
    style: PageTransitionStyle,
    turnOffset: Float
): Modifier = this
    .graphicsLayer {
        val p = abs(turnOffset).coerceIn(0f, 1f)
        val forward = turnOffset >= 0f
        val arch = sin(p * PI).toFloat()

        cameraDistance = 24f * density
        translationX = 0f
        translationY = 0f
        rotationX = 0f
        rotationY = 0f
        rotationZ = 0f
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
        transformOrigin = TransformOrigin.Center

        if (p <= 0.001f) return@graphicsLayer
        if (p >= 0.999f) {
            alpha = 0f
            return@graphicsLayer
        }

        when (style) {
            PageTransitionStyle.NONE -> {
                alpha = if (p < 0.5f) 1f else 0f
            }

            PageTransitionStyle.ROLLING_ROTATE -> {
                // Realistic physical paper page-turning: lifts from corner, curls and rotates naturally around the spine
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (forward) 0.06f else 0.94f,
                    pivotFractionY = 0.55f
                )
                cameraDistance = 22f * density
                translationY = -arch * 8.dp.toPx()
                rotationY = if (forward) (-12f * arch) else (12f * arch)
                rotationZ = if (forward) (-2.2f * arch) else (2.2f * arch)
            }
        }
    }
    .drawWithContent {
        val p = abs(turnOffset).coerceIn(0f, 1f)
        if (p <= 0.001f) {
            drawContent()
            return@drawWithContent
        }
        if (p >= 0.999f) {
            return@drawWithContent
        }

        val forward = turnOffset >= 0f
        val w = size.width
        val h = size.height
        val arch = sin(p * PI).toFloat()

        when (style) {
            PageTransitionStyle.ROLLING_ROTATE -> {
                drawRealisticCornerPageCurl(
                    p = p,
                    peelFromRight = forward,
                    w = w,
                    h = h,
                    arch = arch
                )
            }

            PageTransitionStyle.NONE -> {
                drawContent()
            }
        }
    }

/**
 * Hardware-accelerated Incoming (Underlying / Entering Target Page) transition modifier.
 */
fun Modifier.parchmentIncomingPageTransition(
    style: PageTransitionStyle,
    turnOffset: Float
): Modifier = this
    .graphicsLayer {
        val p = abs(turnOffset).coerceIn(0f, 1f)

        cameraDistance = 24f * density
        translationX = 0f
        translationY = 0f
        rotationX = 0f
        rotationY = 0f
        rotationZ = 0f
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
        transformOrigin = TransformOrigin.Center

        if (p <= 0.001f) {
            alpha = 0f
            return@graphicsLayer
        }

        when (style) {
            PageTransitionStyle.NONE -> {
                alpha = if (p >= 0.5f) 1f else 0f
            }

            PageTransitionStyle.ROLLING_ROTATE -> {
                // Remains stationary underneath as the top page curls and lifts away
                translationX = 0f
                translationY = 0f
                scaleX = 1f
                scaleY = 1f
                alpha = 1f
            }
        }
    }
    .drawWithContent {
        val p = abs(turnOffset).coerceIn(0f, 1f)
        if (p <= 0.001f) return@drawWithContent

        val forward = turnOffset >= 0f
        val w = size.width
        val h = size.height
        val arch = sin(p * PI).toFloat()

        when (style) {
            PageTransitionStyle.ROLLING_ROTATE -> {
                drawContent()
                drawUnderlyingPageCurlShadow(
                    p = p,
                    peelFromRight = forward,
                    w = w,
                    h = h,
                    arch = arch
                )
            }

            PageTransitionStyle.NONE -> {
                drawContent()
            }
        }
    }

/**
 * Draws a realistic physical book page-turning curl where the page lifts from the corner,
 * curls along a diagonal/curved fold line, and renders a 3D rolled parchment flap with
 * natural depth and crease shading.
 */
private fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.drawRealisticCornerPageCurl(
    p: Float,
    peelFromRight: Boolean,
    w: Float,
    h: Float,
    arch: Float
) {
    val sheetLeft = w * 0.045f
    val sheetRight = w * 0.955f
    val sheetSpan = (sheetRight - sheetLeft).coerceAtLeast(1f)
    val topBound = h * 0.055f
    val bottomBound = h * 0.945f

    val slantPx = w * 0.11f * arch * (if (peelFromRight) 1f else -1f)
    val baseFoldX = if (peelFromRight) {
        sheetRight - sheetSpan * p
    } else {
        sheetLeft + sheetSpan * p
    }
    val foldTopX = (baseFoldX + slantPx * 0.55f).coerceIn(sheetLeft, sheetRight)
    val foldBottomX = (baseFoldX - slantPx * 0.65f).coerceIn(sheetLeft, sheetRight)
    val midFoldX = (foldTopX + foldBottomX) * 0.5f

    val unpeeledClipPath = Path().apply {
        if (peelFromRight) {
            moveTo(0f, 0f)
            lineTo(foldTopX + (foldTopX - foldBottomX) * 0.08f, 0f)
            lineTo(foldBottomX - (foldTopX - foldBottomX) * 0.08f, h)
            lineTo(0f, h)
            close()
        } else {
            moveTo(foldTopX + (foldTopX - foldBottomX) * 0.08f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(foldBottomX - (foldTopX - foldBottomX) * 0.08f, h)
            close()
        }
    }

    clipPath(unpeeledClipPath) {
        this@drawRealisticCornerPageCurl.drawContent()

        val troughWidth = (w * 0.09f * (0.4f + 0.6f * arch)).coerceAtLeast(14f)
        val troughAlpha = (0.28f * arch + 0.08f * (1f - p)).coerceIn(0f, 0.36f)
        if (peelFromRight) {
            val troughLeft = (midFoldX - troughWidth).coerceAtLeast(sheetLeft)
            if (midFoldX > troughLeft) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.65f to Color(0xFF5A310C).copy(alpha = troughAlpha * 0.45f),
                        1.0f to Color(0xFF3B1D05).copy(alpha = troughAlpha),
                        startX = troughLeft,
                        endX = midFoldX + abs(slantPx)
                    ),
                    topLeft = Offset(troughLeft, topBound),
                    size = Size((midFoldX - troughLeft) + abs(slantPx), bottomBound - topBound)
                )
            }
        } else {
            val troughRight = (midFoldX + troughWidth).coerceAtMost(sheetRight)
            if (troughRight > midFoldX) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color(0xFF3B1D05).copy(alpha = troughAlpha),
                        0.35f to Color(0xFF5A310C).copy(alpha = troughAlpha * 0.45f),
                        1.0f to Color.Transparent,
                        startX = midFoldX - abs(slantPx),
                        endX = troughRight
                    ),
                    topLeft = Offset((midFoldX - abs(slantPx)).coerceAtLeast(sheetLeft), topBound),
                    size = Size((troughRight - midFoldX) + abs(slantPx), bottomBound - topBound)
                )
            }
        }
    }

    val rollWidth = (w * (0.15f * arch + 0.05f * (1f - p))).coerceIn(14f, w * 0.21f)
    val rollLeft = if (peelFromRight) {
        (midFoldX - rollWidth * 0.68f).coerceAtLeast(sheetLeft)
    } else {
        (midFoldX - rollWidth * 0.32f).coerceAtLeast(sheetLeft)
    }
    val rollRight = (rollLeft + rollWidth).coerceAtMost(sheetRight)
    val actualRollW = (rollRight - rollLeft).coerceAtLeast(5f)

    val flareY = h * 0.014f * arch
    val cylinderTop = (topBound - flareY).coerceAtLeast(h * 0.035f)
    val cylinderBottom = (bottomBound + flareY).coerceAtMost(h * 0.965f)
    val cornerRad = (actualRollW * 0.40f).coerceIn(6f, 24f)
    val curlTiltDegrees = if (peelFromRight) (-5.5f * arch) else (5.5f * arch)

    withTransform({
        rotate(
            degrees = curlTiltDegrees,
            pivot = Offset(midFoldX, (cylinderTop + cylinderBottom) * 0.5f)
        )
    }) {
        val cylinderPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = rollLeft,
                    top = cylinderTop,
                    right = rollRight,
                    bottom = cylinderBottom,
                    cornerRadius = CornerRadius(cornerRad, cornerRad)
                )
            )
        }

        val cylinderBrush = if (peelFromRight) {
            Brush.horizontalGradient(
                0.00f to Color(0xFF6B3A10).copy(alpha = 0.95f),
                0.16f to Color(0xFFC98A35).copy(alpha = 0.98f),
                0.44f to Color(0xFFF3D999).copy(alpha = 0.99f),
                0.68f to Color(0xFFE2B059).copy(alpha = 0.98f),
                0.88f to Color(0xFFB37024).copy(alpha = 0.97f),
                1.00f to Color(0xFF703C10).copy(alpha = 0.95f),
                startX = rollLeft,
                endX = rollRight
            )
        } else {
            Brush.horizontalGradient(
                0.00f to Color(0xFF703C10).copy(alpha = 0.95f),
                0.12f to Color(0xFFB37024).copy(alpha = 0.97f),
                0.32f to Color(0xFFE2B059).copy(alpha = 0.98f),
                0.56f to Color(0xFFF3D999).copy(alpha = 0.99f),
                0.84f to Color(0xFFC98A35).copy(alpha = 0.98f),
                1.00f to Color(0xFF6B3A10).copy(alpha = 0.95f),
                startX = rollLeft,
                endX = rollRight
            )
        }

        clipPath(cylinderPath) {
            drawRect(
                brush = cylinderBrush,
                topLeft = Offset(rollLeft, cylinderTop),
                size = Size(actualRollW, cylinderBottom - cylinderTop)
            )

            val capVignetteH = (cylinderBottom - cylinderTop) * 0.12f
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF5E310B).copy(alpha = 0.55f),
                    1.0f to Color.Transparent,
                    startY = cylinderTop,
                    endY = cylinderTop + capVignetteH
                ),
                topLeft = Offset(rollLeft, cylinderTop),
                size = Size(actualRollW, capVignetteH)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    1.0f to Color(0xFF5E310B).copy(alpha = 0.55f),
                    startY = cylinderBottom - capVignetteH,
                    endY = cylinderBottom
                ),
                topLeft = Offset(rollLeft, cylinderBottom - capVignetteH),
                size = Size(actualRollW, capVignetteH)
            )
        }

        drawPath(
            path = cylinderPath,
            color = Color(0xFF5A2E0A).copy(alpha = 0.72f),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}

/**
 * Draws the cast shadow from the curling top page onto the stationary revealed page underneath.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawUnderlyingPageCurlShadow(
    p: Float,
    peelFromRight: Boolean,
    w: Float,
    h: Float,
    arch: Float
) {
    val sheetLeft = w * 0.045f
    val sheetRight = w * 0.955f
    val sheetSpan = (sheetRight - sheetLeft).coerceAtLeast(1f)
    val foldX = if (peelFromRight) {
        sheetRight - sheetSpan * p
    } else {
        sheetLeft + sheetSpan * p
    }

    val topBound = h * 0.055f
    val bottomBound = h * 0.945f
    val shadowSpan = (w * (0.17f + 0.10f * arch)).coerceAtLeast(24f)
    val shadowAlpha = (0.40f * arch + 0.14f * (1f - p)).coerceIn(0f, 0.46f)

    if (peelFromRight) {
        val shadowRight = (foldX + shadowSpan).coerceAtMost(sheetRight)
        if (shadowRight > foldX) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to Color(0xFF2B1504).copy(alpha = shadowAlpha),
                    0.45f to Color(0xFF3D1F08).copy(alpha = shadowAlpha * 0.48f),
                    1.0f to Color.Transparent,
                    startX = foldX,
                    endX = shadowRight
                ),
                topLeft = Offset(foldX, topBound),
                size = Size(shadowRight - foldX, bottomBound - topBound)
            )
        }
    } else {
        val shadowLeft = (foldX - shadowSpan).coerceAtLeast(sheetLeft)
        if (foldX > shadowLeft) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.55f to Color(0xFF3D1F08).copy(alpha = shadowAlpha * 0.48f),
                    1.0f to Color(0xFF2B1504).copy(alpha = shadowAlpha),
                    startX = shadowLeft,
                    endX = foldX
                ),
                topLeft = Offset(shadowLeft, topBound),
                size = Size(foldX - shadowLeft, bottomBound - topBound)
            )
        }
    }
}

/**
 * Hardware-accelerated Page Transition modifier for [PagerState]-based screens.
 */
fun Modifier.bookPageTurnEffect(
    pagerState: PagerState,
    pageIndex: Int,
    parchmentStyle: Boolean = false,
    transitionStyle: PageTransitionStyle = PageTransitionStyle.NONE
): Modifier = this
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            val rawOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
            val dynamicZ = if (rawOffset >= 0f) {
                resolveOutgoingZIndex(transitionStyle, rawOffset.coerceIn(0f, 1f))
            } else {
                resolveIncomingZIndex(transitionStyle, (1f + rawOffset).coerceIn(0f, 1f))
            }
            placeable.place(0, 0, zIndex = dynamicZ)
        }
    }
    .let { base ->
        val rawOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
        if (rawOffset >= 0f) {
            base.parchmentOutgoingPageTransition(
                style = transitionStyle,
                turnOffset = rawOffset.coerceIn(0f, 1f)
            )
        } else {
            base.parchmentIncomingPageTransition(
                style = transitionStyle,
                turnOffset = (1f + rawOffset).coerceIn(0f, 1f)
            )
        }
    }

/**
 * Single-card fallback preview modifier.
 */
fun Modifier.previewPageTransitionEffect(
    offset: Float = 0f,
    style: PageTransitionStyle,
    offsetFraction: Float = offset
): Modifier = this.parchmentOutgoingPageTransition(
    style = style,
    turnOffset = offsetFraction
)

/**
 * Builds [NavHost] EnterTransition for the user's chosen [PageTransitionStyle] and duration.
 */
fun buildNavEnterTransition(
    style: PageTransitionStyle,
    durationMs: Int,
    isPop: Boolean = false,
    forward: Boolean = !isPop
): EnterTransition {
    val dur = durationMs.coerceIn(100, 1000)
    return when (style) {
        PageTransitionStyle.NONE -> EnterTransition.None
        PageTransitionStyle.ROLLING_ROTATE -> slideInHorizontally(
            animationSpec = tween(dur, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> if (isPop) -fullWidth / 3 else fullWidth }
        ) + fadeIn(tween(dur))
    }
}

/**
 * Builds [NavHost] ExitTransition for the user's chosen [PageTransitionStyle] and duration.
 */
fun buildNavExitTransition(
    style: PageTransitionStyle,
    durationMs: Int,
    isPop: Boolean = false,
    forward: Boolean = !isPop
): ExitTransition {
    val dur = durationMs.coerceIn(100, 1000)
    return when (style) {
        PageTransitionStyle.NONE -> ExitTransition.None
        PageTransitionStyle.ROLLING_ROTATE -> slideOutHorizontally(
            animationSpec = tween(dur, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> if (isPop) fullWidth else -fullWidth / 3 }
        ) + fadeOut(tween(dur))
    }
}

/**
 * Deterministic snapshot of the Outgoing and Incoming page layer transforms at a given [turnOffset]
 * for a given [PageTransitionStyle].
 */
data class PageTransitionVisualSpec(
    val style: PageTransitionStyle,
    val turnOffset: Float,
    val outgoingTranslationXFraction: Float,
    val outgoingTranslationYFraction: Float,
    val outgoingRotationY: Float,
    val outgoingRotationZ: Float,
    val outgoingScaleX: Float,
    val outgoingScaleY: Float,
    val outgoingAlpha: Float,
    val outgoingZIndex: Float,
    val incomingTranslationXFraction: Float,
    val incomingTranslationYFraction: Float,
    val incomingRotationY: Float,
    val incomingScaleX: Float,
    val incomingScaleY: Float,
    val incomingAlpha: Float,
    val incomingZIndex: Float,
    val hasCornerCurlOverlay: Boolean,
    val hasParallaxForegroundOffset: Boolean
)

fun computePageTransitionVisualSpec(
    style: PageTransitionStyle,
    turnOffset: Float
): PageTransitionVisualSpec {
    val p = abs(turnOffset).coerceIn(0f, 1f)
    val forward = turnOffset >= 0f
    val arch = sin(p * PI).toFloat()

    var outTy = 0f
    var outRotY = 0f
    var outRotZ = 0f
    var outAlpha = 1f
    var inAlpha = 1f

    when (style) {
        PageTransitionStyle.NONE -> {
            outAlpha = if (p < 0.5f) 1f else 0f
            inAlpha = if (p >= 0.5f) 1f else 0f
        }
        PageTransitionStyle.ROLLING_ROTATE -> {
            outTy = -0.025f * arch
            outRotY = if (forward) (-12f * arch) else (12f * arch)
            outRotZ = if (forward) (-2.2f * arch) else (2.2f * arch)
        }
    }

    return PageTransitionVisualSpec(
        style = style,
        turnOffset = turnOffset,
        outgoingTranslationXFraction = 0f,
        outgoingTranslationYFraction = outTy,
        outgoingRotationY = outRotY,
        outgoingRotationZ = outRotZ,
        outgoingScaleX = 1f,
        outgoingScaleY = 1f,
        outgoingAlpha = outAlpha,
        outgoingZIndex = resolveOutgoingZIndex(style, turnOffset),
        incomingTranslationXFraction = 0f,
        incomingTranslationYFraction = 0f,
        incomingRotationY = 0f,
        incomingScaleX = 1f,
        incomingScaleY = 1f,
        incomingAlpha = inAlpha,
        incomingZIndex = resolveIncomingZIndex(style, turnOffset),
        hasCornerCurlOverlay = style == PageTransitionStyle.ROLLING_ROTATE && p > 0.001f && p < 0.999f,
        hasParallaxForegroundOffset = false
    )
}
