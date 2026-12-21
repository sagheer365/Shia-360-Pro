package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * ChatGPT / Grok-style bottom pull-up circular progress indicator ("gol daira") for advancing
 * seamlessly to the next Surah, Dua, or Ziyarat when the user reaches the end and slides upward.
 */
@Composable
fun PullUpNextContainer(
    listState: LazyListState,
    hasNext: Boolean,
    nextTypeLabel: String,
    nextTitle: String,
    accentColor: Color,
    onNavigateNext: () -> Unit,
    modifier: Modifier = Modifier,
    solidFill: Boolean = false,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val latestHasNext by rememberUpdatedState(hasNext)
    val latestOnNavigateNext by rememberUpdatedState(onNavigateNext)

    val triggerThresholdRawPx = remember(density) { with(density) { 175.dp.toPx() } }
    val maxRawPullPx = remember(triggerThresholdRawPx) { triggerThresholdRawPx * 1.25f }
    val circleEmergencePx = remember(density) { with(density) { 96.dp.toPx() } }

    var rawPullPx by remember { mutableFloatStateOf(0f) }
    val retractAnim = remember { Animatable(0f) }
    var isRetracting by remember { mutableStateOf(false) }
    var didHitThresholdHaptic by remember { mutableStateOf(false) }
    var isTriggered by remember { mutableStateOf(false) }

    val effectiveRawPull = if (isRetracting) retractAnim.value else rawPullPx
    val progress = if (triggerThresholdRawPx > 0f) {
        (effectiveRawPull / triggerThresholdRawPx).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isReady = progress >= 1f

    // Reset state if next item changes (after navigating to next Surah / Dua / Ziyarat)
    LaunchedEffect(nextTitle, hasNext) {
        rawPullPx = 0f
        isRetracting = false
        didHitThresholdHaptic = false
        isTriggered = false
        retractAnim.snapTo(0f)
    }

    // Crisp haptic lock-in feedback as soon as the circle fills 100%
    LaunchedEffect(isReady) {
        if (isReady && !didHitThresholdHaptic && !isTriggered) {
            didHitThresholdHaptic = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else if (!isReady && effectiveRawPull < triggerThresholdRawPx * 0.85f) {
            didHitThresholdHaptic = false
        }
    }

    fun handleRelease() {
        if (!latestHasNext || isTriggered) return
        val currentPull = if (isRetracting) retractAnim.value else rawPullPx
        if (currentPull <= 1f) {
            rawPullPx = 0f
            return
        }
        val currentProgress = (currentPull / triggerThresholdRawPx).coerceIn(0f, 1f)
        if (currentProgress >= 1f) {
            isTriggered = true
            scope.launch {
                delay(85L)
                latestOnNavigateNext()
            }
        } else {
            scope.launch {
                isRetracting = true
                retractAnim.snapTo(currentPull)
                retractAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                rawPullPx = 0f
                isRetracting = false
            }
        }
    }

    val nestedScrollConnection = remember(listState, triggerThresholdRawPx, maxRawPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!latestHasNext || isTriggered) return Offset.Zero
                if (source != NestedScrollSource.UserInput) return Offset.Zero

                if (isRetracting) {
                    isRetracting = false
                    rawPullPx = retractAnim.value
                }

                // If the circle is currently open and user drags back down, shrink the circle first
                if (rawPullPx > 0f && available.y > 0f) {
                    val consumedBack = minOf(available.y, rawPullPx)
                    rawPullPx = (rawPullPx - consumedBack).coerceAtLeast(0f)
                    return Offset(0f, consumedBack)
                }

                // If already pulling at the bottom and dragging further up, absorb smoothly
                val atBottom = listState.layoutInfo.totalItemsCount > 0 && !listState.canScrollForward
                if (rawPullPx > 0f && available.y < 0f && atBottom) {
                    rawPullPx = (rawPullPx - available.y).coerceIn(0f, maxRawPullPx)
                    return Offset(0f, available.y)
                }

                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!latestHasNext || isTriggered) return Offset.Zero
                if (source != NestedScrollSource.UserInput) return Offset.Zero

                val atBottom = listState.layoutInfo.totalItemsCount > 0 && !listState.canScrollForward
                if (atBottom && available.y < 0f) {
                    if (isRetracting) {
                        isRetracting = false
                        rawPullPx = retractAnim.value
                    }
                    rawPullPx = (rawPullPx - available.y).coerceIn(0f, maxRawPullPx)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!latestHasNext) return Velocity.Zero
                val hadPull = rawPullPx > 0f || isTriggered
                handleRelease()
                return if (hadPull) available else Velocity.Zero
            }
        }
    }

    val visualLiftPx = (effectiveRawPull * 0.16f).coerceIn(0f, with(density) { 42.dp.toPx() })
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
            .pointerInput(hasNext) {
                if (!hasNext) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val anyPressed = event.changes.any { it.pressed }
                        if (!anyPressed && rawPullPx > 0f && !isRetracting && !isTriggered) {
                            handleRelease()
                        }
                    }
                }
            }
    ) {
        // Scrollable content slightly lifts upward during the pull-up overscroll
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = -visualLiftPx
                }
        ) {
            content()
        }

        // Emerging ChatGPT / Grok-style Circular Next Indicator ("Gol Daira")
        if (hasNext && (effectiveRawPull > 2f || isTriggered)) {
            val emergeFraction = (effectiveRawPull / (triggerThresholdRawPx * 0.24f)).coerceIn(0f, 1f)
            val readyScale by animateFloatAsState(
                targetValue = if (isReady) 1.09f else 0.72f + 0.28f * emergeFraction,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "pull_circle_scale"
            )
            val circleElevationY = with(density) {
                (1f - emergeFraction) * circleEmergencePx - (progress * 10.dp.toPx())
            }

            // Subtle bottom radial/vertical scrim so the rising circle stands out clearly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = (0.35f + 0.65f * progress) * emergeFraction }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp, start = 20.dp, end = 20.dp)
                    .graphicsLayer {
                        translationY = circleElevationY
                        alpha = emergeFraction
                    }
                    .testTag("pull_up_next_indicator"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Floating label pill above the circle
                AnimatedVisibility(
                    visible = emergeFraction > 0.25f,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(100))
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isReady) {
                            accentColor
                        } else if (isDark) {
                            Color(0xFF1E2622).copy(alpha = 0.94f)
                        } else {
                            Color(0xFFFFFCF5).copy(alpha = 0.96f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isReady) accentColor else accentColor.copy(alpha = 0.35f)
                        ),
                        shadowElevation = if (isReady) 6.dp else 2.dp
                    ) {
                        Text(
                            text = when {
                                solidFill -> nextTitle
                                isReady -> "چھوڑیں: $nextTitle"
                                else -> "$nextTypeLabel: $nextTitle"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = if (isReady) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isReady) {
                                if (accentColor.luminance() > 0.52f) Color(0xFF1A1200) else Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // The Gol Daira:
                // - solidFill (Surah): pure white center with a crisp green outer circle & progress ring
                // - default (Dua/Ziyarat): themed translucent inner fill + accent arc
                val readyIconColor = if (accentColor.luminance() > 0.52f) Color(0xFF1A1200) else Color.White
                val ringBaseBg = if (solidFill) Color.White else if (isDark) Color(0xFF171E1B) else Color(0xFFFFFDF8)
                val ringTrackColor = if (solidFill) accentColor.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.20f)
                val ringProgressColor = accentColor
                val circleBorder = if (solidFill) {
                    BorderStroke(
                        width = if (isReady) 2.dp else 1.2.dp,
                        color = accentColor.copy(alpha = if (isReady) 1f else 0.35f)
                    )
                } else {
                    null
                }

                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle outer green pulse ring when filled 100% for crisp visual lock-in
                    if (solidFill && isReady) {
                        Canvas(
                            modifier = Modifier
                                .size(76.dp)
                                .graphicsLayer {
                                    scaleX = readyScale
                                    scaleY = readyScale
                                }
                        ) {
                            drawCircle(
                                color = accentColor.copy(alpha = 0.16f),
                                radius = size.minDimension / 2f,
                                center = center
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = ringBaseBg,
                        border = circleBorder,
                        shadowElevation = if (isReady) 12.dp else 6.dp,
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                scaleX = readyScale
                                scaleY = readyScale
                            }
                            .testTag("pull_up_next_circle")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = if (solidFill) 5.0.dp.toPx() else 4.2.dp.toPx()
                                val inset = strokePx / 2f + 2.dp.toPx()
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                val arcTopLeft = Offset(inset, inset)
                                val radius = (size.minDimension / 2f) - inset

                                // Progressive inner circular fill (Dua/Ziyarat default only; Surah stays crisp white inside)
                                if (!solidFill && progress > 0f) {
                                    drawCircle(
                                        color = accentColor.copy(
                                            alpha = if (isReady) 1f else (0.08f + 0.28f * progress)
                                        ),
                                        radius = radius * (if (isReady) 1f else (0.35f + 0.65f * progress)),
                                        center = center
                                    )
                                }

                                // Subtle circular ring track
                                drawArc(
                                    color = ringTrackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx)
                                )

                                // Dynamic circular sweep fill proportional to pull distance (0° -> 360°)
                                if (progress > 0f) {
                                    drawArc(
                                        color = ringProgressColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * progress,
                                        useCenter = false,
                                        topLeft = arcTopLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }

                            Icon(
                                imageVector = if (isReady) {
                                    Icons.AutoMirrored.Rounded.ArrowForward
                                } else {
                                    Icons.Rounded.ArrowUpward
                                },
                                contentDescription = if (isReady) {
                                    "Open $nextTitle"
                                } else {
                                    "Pull up for $nextTitle"
                                },
                                tint = when {
                                    solidFill -> accentColor
                                    isReady -> readyIconColor
                                    else -> accentColor
                                },
                                modifier = Modifier
                                    .size(if (isReady) 27.dp else 23.dp)
                                    .graphicsLayer {
                                        if (!isReady) {
                                            translationY = (1f - progress) * 3f
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

