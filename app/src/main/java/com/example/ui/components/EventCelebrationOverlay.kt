package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.example.data.repository.ShiaEventType
import com.example.data.repository.ShiaIslamicEventsRepository
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class HomepageEventEffect {
    NONE,
    BIRTHDAY_CONFETTI,
    DEATH_DAY_TEARS
}

/**
 * Remembers which event effect already played in this app launch session so navigating
 * back to Home within the same session doesn't repeatedly replay the full-screen animation.
 */
private object HomepageEventAnimationSession {
    var lastPlayedSessionKey: String? = null
}

fun resolveHomepageEventEffect(hijriMonth: Int, hijriDay: Int): HomepageEventEffect {
    val events = ShiaIslamicEventsRepository.getEventsForHijriDate(hijriMonth, hijriDay)
    if (events.isEmpty()) return HomepageEventEffect.NONE
    return when {
        events.any { it.eventType == ShiaEventType.SHAHADAT } -> HomepageEventEffect.DEATH_DAY_TEARS
        events.any { it.eventType == ShiaEventType.WILADAT || it.eventType == ShiaEventType.EID } ->
            HomepageEventEffect.BIRTHDAY_CONFETTI
        else -> HomepageEventEffect.NONE
    }
}

private enum class ConfettiShape {
    RECTANGLE,
    RIBBON,
    CIRCLE,
    STAR,
    DIAMOND
}

private data class ConfettiParticle(
    val angleRad: Float,
    val initialSpeed: Float,
    val gravity: Float,
    val drag: Float,
    val swayAmplitude: Float,
    val swayFreq: Float,
    val swayPhase: Float,
    val spinSpeed: Float,
    val initialSpin: Float,
    val widthDp: Float,
    val heightDp: Float,
    val color: Color,
    val shape: ConfettiShape,
    val startDelay: Float,
    val flutterFreq: Float
)

private data class FallingEmojiParticle(
    val emoji: String,
    val xFraction: Float,
    val sizeSp: Float,
    val startDelay: Float,
    val fallDuration: Float,
    val swayAmplitudeDp: Float,
    val swayFreq: Float,
    val swayPhase: Float,
    val maxRotationDeg: Float,
    val rotationPhase: Float
)

private val ConfettiPalette = listOf(
    Color(0xFFFF3B7A), // Vibrant Rose
    Color(0xFFFFC107), // Festive Gold
    Color(0xFF00C896), // Emerald Mint
    Color(0xFF2979FF), // Royal Sapphire
    Color(0xFFFF6D00), // Coral Orange
    Color(0xFFAB47BC), // Vivid Violet
    Color(0xFF00BCD4), // Bright Turquoise
    Color(0xFFE91E63), // Magenta
    Color(0xFF76FF03), // Lime Spark
    Color(0xFFFFD54F)  // Warm Shimmer
)

private val DeathDayCryEmojis = listOf("😭", "😢", "😥", "😭", "😢", "🥺")

/**
 * Full-screen non-blocking homepage overlay:
 * - On Wiladat / Birthday (or Eid) days: festive gift box pops open at bottom-center and bursts
 *   colorful confetti, ribbons, stars, and sparkles across the entire homepage.
 * - On Shahadat / Wafat (death day) events: crying emojis fall gracefully from the top of the
 *   homepage downward across the full screen.
 *
 * Uses a single finite Animatable + Canvas draw pass so it stops cleanly with zero idle GPU cost.
 */
@Composable
fun HomepageEventAnimationOverlay(
    hijriMonth: Int,
    hijriDay: Int,
    modifier: Modifier = Modifier
) {
    val effect = remember(hijriMonth, hijriDay) {
        resolveHomepageEventEffect(hijriMonth, hijriDay)
    }
    if (effect == HomepageEventEffect.NONE) return

    val sessionKey = remember(hijriMonth, hijriDay, effect) {
        "${hijriMonth}_${hijriDay}_${effect.name}"
    }

    var shouldPlay by remember(sessionKey) {
        mutableStateOf(HomepageEventAnimationSession.lastPlayedSessionKey != sessionKey)
    }
    if (!shouldPlay) return

    val progress = remember(sessionKey) { Animatable(0f) }

    val durationMs = when (effect) {
        HomepageEventEffect.BIRTHDAY_CONFETTI -> 5_600
        HomepageEventEffect.DEATH_DAY_TEARS -> 5_800
        HomepageEventEffect.NONE -> 0
    }

    LaunchedEffect(sessionKey) {
        HomepageEventAnimationSession.lastPlayedSessionKey = sessionKey
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        shouldPlay = false
    }

    when (effect) {
        HomepageEventEffect.BIRTHDAY_CONFETTI -> {
            BirthdayConfettiPopperCanvas(
                progressProvider = { progress.value },
                modifier = modifier
                    .fillMaxSize()
                    .testTag("homepage_birthday_confetti_overlay")
            )
        }
        HomepageEventEffect.DEATH_DAY_TEARS -> {
            DeathDayCryingEmojiRainCanvas(
                progressProvider = { progress.value },
                modifier = modifier
                    .fillMaxSize()
                    .testTag("homepage_death_day_emoji_overlay")
            )
        }
        HomepageEventEffect.NONE -> Unit
    }
}

/**
 * On-demand demo preview overlay so the user can test the Wiladat confetti burst
 * and Shahadat falling crying emoji animations directly from Settings.
 */
@Composable
fun EventAnimationDemoOverlay(
    effect: HomepageEventEffect,
    playToken: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (effect == HomepageEventEffect.NONE || playToken <= 0) return

    val progress = remember(effect, playToken) { Animatable(0f) }
    val durationMs = when (effect) {
        HomepageEventEffect.BIRTHDAY_CONFETTI -> 5_600
        HomepageEventEffect.DEATH_DAY_TEARS -> 5_800
        HomepageEventEffect.NONE -> 0
    }

    LaunchedEffect(effect, playToken) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        onFinished()
    }

    when (effect) {
        HomepageEventEffect.BIRTHDAY_CONFETTI -> {
            BirthdayConfettiPopperCanvas(
                progressProvider = { progress.value },
                modifier = modifier
                    .fillMaxSize()
                    .testTag("demo_birthday_confetti_overlay")
            )
        }
        HomepageEventEffect.DEATH_DAY_TEARS -> {
            DeathDayCryingEmojiRainCanvas(
                progressProvider = { progress.value },
                modifier = modifier
                    .fillMaxSize()
                    .testTag("demo_death_day_emoji_overlay")
            )
        }
        HomepageEventEffect.NONE -> Unit
    }
}

@Composable
private fun BirthdayConfettiPopperCanvas(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val particles = remember {
        val rng = Random(2026_17_03)
        val shapes = ConfettiShape.entries
        List(116) { index ->
            // Spread downward fan across left, center, and right from the top gift box
            val isSideBurst = index >= 84
            val spreadDeg = if (isSideBurst) {
                if (index % 2 == 0) rng.nextFloat() * 34f - 72f else rng.nextFloat() * 34f + 38f
            } else {
                rng.nextFloat() * 124f - 62f
            }
            val angleRad = ((90f + spreadDeg) * PI / 180.0).toFloat()
            ConfettiParticle(
                angleRad = angleRad,
                initialSpeed = 0.28f + rng.nextFloat() * 0.44f,
                gravity = 0.50f + rng.nextFloat() * 0.34f,
                drag = 1.35f + rng.nextFloat() * 1.05f,
                swayAmplitude = 10f + rng.nextFloat() * 24f,
                swayFreq = 2.0f + rng.nextFloat() * 3.8f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                spinSpeed = (rng.nextFloat() * 540f + 180f) * if (rng.nextBoolean()) 1f else -1f,
                initialSpin = rng.nextFloat() * 360f,
                widthDp = 6f + rng.nextFloat() * 8f,
                heightDp = 9f + rng.nextFloat() * 14f,
                color = ConfettiPalette[index % ConfettiPalette.size],
                shape = shapes[rng.nextInt(shapes.size)],
                startDelay = 0.08f + rng.nextFloat() * 0.14f,
                flutterFreq = 4f + rng.nextFloat() * 5f
            )
        }
    }

    val starPath = remember { Path() }

    Canvas(modifier = modifier) {
        val t = progressProvider().coerceIn(0f, 1f)
        if (t <= 0f) return@Canvas

        val globalFade = when {
            t > 0.84f -> ((1f - t) / 0.16f).coerceIn(0f, 1f)
            else -> 1f
        }

        val boxCenterX = size.width * 0.5f
        val baseBoxY = (size.height * 0.14f).coerceAtLeast(72f * density)
        val originY = baseBoxY + 24f * density

        // Soft celebratory golden flash at the moment the top box bursts open
        if (t in 0.07f..0.34f) {
            val burstT = ((t - 0.07f) / 0.27f).coerceIn(0f, 1f)
            val flashAlpha = (1f - burstT) * (1f - burstT) * 0.38f * globalFade
            val flashRadius = size.minDimension * (0.08f + burstT * 0.52f)
            drawCircle(
                color = Color(0xFFFFD54F).copy(alpha = flashAlpha),
                radius = flashRadius,
                center = Offset(boxCenterX, originY)
            )
            drawCircle(
                color = Color(0xFFFF4081).copy(alpha = flashAlpha * 0.45f),
                radius = flashRadius * 0.65f,
                center = Offset(boxCenterX, originY)
            )
        }

        // Draw confetti particles bursting from the top box and fluttering down across the whole screen
        val travelScale = max(size.height * 0.95f, size.width * 0.75f)
        particles.forEach { p ->
            val localT = ((t - p.startDelay) / (1f - p.startDelay)).coerceIn(0f, 1f)
            if (localT <= 0f) return@forEach

            // Smooth physics with air resistance so confetti pops outward then floats gently downward
            val simTime = localT * 1.65f
            val expFactor = (1f - kotlin.math.exp(-p.drag * simTime)) / p.drag
            val vx = cos(p.angleRad) * p.initialSpeed * travelScale * expFactor
            val vy = sin(p.angleRad) * p.initialSpeed * travelScale * expFactor
            val gravityDrop = 0.5f * p.gravity * travelScale * simTime * simTime
            val sway = sin(localT * p.swayFreq * 2f * PI.toFloat() + p.swayPhase) * p.swayAmplitude * density * localT

            val x = boxCenterX + vx + sway
            val y = originY + vy + gravityDrop

            if (x < -40f * density || x > size.width + 40f * density || y < -60f * density || y > size.height + 60f * density) {
                return@forEach
            }

            val particleAlpha = (if (localT < 0.08f) localT / 0.08f else 1f) * globalFade
            val rotation = p.initialSpin + localT * p.spinSpeed
            val flutterScaleX = (0.32f + 0.68f * kotlin.math.abs(cos(localT * p.flutterFreq * PI.toFloat())))
            val w = p.widthDp * density
            val h = p.heightDp * density
            val color = p.color.copy(alpha = particleAlpha)

            withTransform({
                translate(left = x, top = y)
                rotate(degrees = rotation, pivot = Offset.Zero)
                scale(scaleX = flutterScaleX, scaleY = 1f, pivot = Offset.Zero)
            }) {
                when (p.shape) {
                    ConfettiShape.RECTANGLE -> {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(-w * 0.5f, -h * 0.35f),
                            size = Size(w, h * 0.7f),
                            cornerRadius = CornerRadius(1.5f * density, 1.5f * density)
                        )
                    }
                    ConfettiShape.RIBBON -> {
                        drawLine(
                            color = color,
                            start = Offset(-w * 0.25f, -h * 0.6f),
                            end = Offset(w * 0.25f, h * 0.6f),
                            strokeWidth = (2.6f * density),
                            cap = StrokeCap.Round
                        )
                    }
                    ConfettiShape.CIRCLE -> {
                        drawCircle(
                            color = color,
                            radius = min(w, h) * 0.42f,
                            center = Offset.Zero
                        )
                    }
                    ConfettiShape.DIAMOND -> {
                        starPath.reset()
                        starPath.moveTo(0f, -h * 0.55f)
                        starPath.lineTo(w * 0.45f, 0f)
                        starPath.lineTo(0f, h * 0.55f)
                        starPath.lineTo(-w * 0.45f, 0f)
                        starPath.close()
                        drawPath(path = starPath, color = color)
                    }
                    ConfettiShape.STAR -> {
                        drawSparkleStar(starPath, min(w, h) * 0.58f, color)
                    }
                }
            }
        }

        // Draw the festive popping gift box at bottom-center (appears -> bounces -> lid pops -> fades)
        if (t < 0.42f) {
            val boxAlpha = when {
                t < 0.05f -> (t / 0.05f).coerceIn(0f, 1f)
                t > 0.26f -> ((0.42f - t) / 0.16f).coerceIn(0f, 1f)
                else -> 1f
            } * globalFade

            val popBounce = when {
                t < 0.08f -> {
                    val u = t / 0.08f
                    0.5f + 0.62f * sin(u * PI.toFloat() * 0.5f)
                }
                t < 0.16f -> {
                    val u = (t - 0.08f) / 0.08f
                    1.12f - 0.12f * u
                }
                else -> 1.0f
            }

            val lidOpenProgress = ((t - 0.07f) / 0.13f).coerceIn(0f, 1f)
            val boxW = 66f * density * popBounce
            val boxH = 52f * density * popBounce
            val lidW = boxW * 1.12f
            val lidH = 16f * density * popBounce
            val bodyLeft = boxCenterX - boxW * 0.5f
            val bodyTop = baseBoxY - boxH * 0.5f
            val bodyBottom = bodyTop + boxH

            // Gift box body
            drawRoundRect(
                color = Color(0xFFD81B60).copy(alpha = boxAlpha),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(8f * density, 8f * density)
            )
            // Vertical golden ribbon stripe on box body
            drawRect(
                color = Color(0xFFFFD54F).copy(alpha = boxAlpha),
                topLeft = Offset(boxCenterX - boxW * 0.11f, bodyTop),
                size = Size(boxW * 0.22f, boxH)
            )
            // Crisp outline
            drawRoundRect(
                color = Color(0xFFFFF8E1).copy(alpha = boxAlpha * 0.85f),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(8f * density, 8f * density),
                style = Stroke(width = 1.6f * density)
            )

            // Popping lid opening downward from the top box so confetti/petals rain down
            val lidOffsetY = lidOpenProgress * 46f * density
            val lidOffsetX = lidOpenProgress * 26f * density
            val lidRotate = lidOpenProgress * 38f
            rotate(
                degrees = lidRotate,
                pivot = Offset(boxCenterX + lidOffsetX, bodyBottom + lidOffsetY)
            ) {
                drawRoundRect(
                    color = Color(0xFFEC407A).copy(alpha = boxAlpha),
                    topLeft = Offset(boxCenterX - lidW * 0.5f + lidOffsetX, bodyBottom - lidH * 0.4f + lidOffsetY),
                    size = Size(lidW, lidH),
                    cornerRadius = CornerRadius(5f * density, 5f * density)
                )
                drawRect(
                    color = Color(0xFFFFD54F).copy(alpha = boxAlpha),
                    topLeft = Offset(boxCenterX - boxW * 0.11f + lidOffsetX, bodyBottom - lidH * 0.4f + lidOffsetY),
                    size = Size(boxW * 0.22f, lidH)
                )
                // Little bow loops hanging on the popping lid
                val bowY = bodyBottom + lidH * 0.65f + lidOffsetY
                drawCircle(
                    color = Color(0xFFFFE082).copy(alpha = boxAlpha),
                    radius = 5.5f * density * popBounce,
                    center = Offset(boxCenterX - 7f * density + lidOffsetX, bowY)
                )
                drawCircle(
                    color = Color(0xFFFFE082).copy(alpha = boxAlpha),
                    radius = 5.5f * density * popBounce,
                    center = Offset(boxCenterX + 7f * density + lidOffsetX, bowY)
                )
            }
        }
    }
}

private fun DrawScope.drawSparkleStar(path: Path, radius: Float, color: Color) {
    val inner = radius * 0.34f
    path.reset()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else inner
        val angle = (i * 45.0 - 90.0) * PI / 180.0
        val px = (cos(angle) * r).toFloat()
        val py = (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color)
}

@Composable
private fun DeathDayCryingEmojiRainCanvas(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val fontScale = LocalDensity.current.fontScale

    val particles = remember {
        val rng = Random(1448_01_10)
        List(34) { idx ->
            FallingEmojiParticle(
                emoji = DeathDayCryEmojis[idx % DeathDayCryEmojis.size],
                xFraction = 0.05f + ((idx.toFloat() / 34f) * 0.90f + (rng.nextFloat() - 0.5f) * 0.08f).coerceIn(0f, 0.94f),
                sizeSp = 24f + rng.nextFloat() * 18f,
                startDelay = rng.nextFloat() * 0.42f,
                fallDuration = 0.44f + rng.nextFloat() * 0.22f,
                swayAmplitudeDp = 8f + rng.nextFloat() * 16f,
                swayFreq = 1.4f + rng.nextFloat() * 1.4f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                maxRotationDeg = 10f + rng.nextFloat() * 14f,
                rotationPhase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val emojiPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT
        }
    }

    Canvas(modifier = modifier) {
        val t = progressProvider().coerceIn(0f, 1f)
        if (t <= 0f) return@Canvas

        val globalFade = when {
            t > 0.85f -> ((1f - t) / 0.15f).coerceIn(0f, 1f)
            else -> 1f
        }

        val nativeCanvas = drawContext.canvas.nativeCanvas
        val startY = -60f * density
        val endY = size.height + 70f * density

        particles.forEach { p ->
            val localT = ((t - p.startDelay) / p.fallDuration).coerceIn(0f, 1f)
            if (localT <= 0f || localT >= 1f) return@forEach

            // Soft ease-in-out vertical fall speed with subtle acceleration
            val easedY = localT * localT * 0.3f + localT * 0.7f
            val y = startY + (endY - startY) * easedY
            val sway = sin(localT * p.swayFreq * 2f * PI.toFloat() + p.swayPhase) * p.swayAmplitudeDp * density
            val x = (p.xFraction * size.width + sway).coerceIn(18f * density, size.width - 18f * density)

            val alpha = when {
                localT < 0.12f -> (localT / 0.12f)
                localT > 0.84f -> ((1f - localT) / 0.16f)
                else -> 1f
            }.coerceIn(0f, 1f) * globalFade * 0.94f

            val rotationDeg = sin(localT * 2.5f * PI.toFloat() + p.rotationPhase) * p.maxRotationDeg
            val textSizePx = p.sizeSp * density * fontScale.coerceIn(0.9f, 1.15f)

            emojiPaint.textSize = textSizePx
            emojiPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)

            nativeCanvas.save()
            nativeCanvas.rotate(rotationDeg, x, y)
            nativeCanvas.drawText(p.emoji, x, y + textSizePx * 0.35f, emojiPaint)
            nativeCanvas.restore()
        }
    }
}
