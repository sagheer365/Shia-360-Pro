package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Authentic Shia Islamic emerald green colors for the scroll reading progress bar.
 * Matches both light parchment and dark themes.
 */
val ShiaScrollProgressGreenLight = Color(0xFF1B7A43)
val ShiaScrollProgressGreenDark = Color(0xFF4CAF50)

@Composable
fun rememberShiaScrollProgressColor(): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) ShiaScrollProgressGreenDark else ShiaScrollProgressGreenLight
}

/**
 * Clean, elegant, minimal scroll progress bar drawn strictly from LEFT TO RIGHT
 * regardless of ambient LTR/RTL layout direction.
 */
@Composable
fun GreenScrollProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
    color: Color = rememberShiaScrollProgressColor(),
    trackColor: Color = color.copy(alpha = 0.12f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag("green_scroll_progress_bar")
    ) {
        val totalWidth = size.width
        val barHeight = size.height
        val clampedProgress = progress.coerceIn(0f, 1f)

        // Subtle background hairline track
        if (trackColor != Color.Transparent) {
            drawRect(
                color = trackColor,
                topLeft = Offset(0f, 0f),
                size = Size(totalWidth, barHeight)
            )
        }

        // Active green progress indicator filling strictly from left (x = 0) to right
        if (clampedProgress > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(0f, 0f),
                size = Size(totalWidth * clampedProgress, barHeight)
            )
        }
    }
}

/**
 * Calculates continuous scroll progress for a [LazyListState].
 * - At the top: 0% (0.0f)
 * - Middle: ~50%
 * - Reaching the bottom: 100% (1.0f)
 * - Safely handles short content with no scroll range.
 */
fun calculateLazyListScrollProgress(state: LazyListState): Float {
    return calculateScrollProgress(
        firstVisibleItemIndex = state.firstVisibleItemIndex,
        firstVisibleItemScrollOffset = state.firstVisibleItemScrollOffset,
        layoutInfo = state.layoutInfo
    )
}

/**
 * Core mathematical engine to calculate scroll progress from layout parameters.
 */
fun calculateScrollProgress(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    layoutInfo: LazyListLayoutInfo
): Float {
    val totalItems = layoutInfo.totalItemsCount
    if (totalItems <= 0) return 0f

    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return 0f

    // At the absolute top of the list
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) {
        return 0f
    }

    val lastVisible = visibleItems.lastOrNull() ?: return 0f
    val isLastItemVisible = lastVisible.index == totalItems - 1
    val viewportEnd = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding

    // Reached bottom of the content
    if (isLastItemVisible && (lastVisible.offset + lastVisible.size <= viewportEnd + 2)) {
        return 1.0f
    }

    // Short content that fits completely in the viewport with no scrollable range
    val firstVisible = visibleItems.firstOrNull() ?: return 0f
    if (firstVisible.index == 0 && isLastItemVisible && (lastVisible.offset + lastVisible.size <= viewportEnd)) {
        return 0f
    }

    // Average height of visible items to estimate total height accurately
    var totalVisibleSpan = 0
    for (item in visibleItems) {
        totalVisibleSpan += item.size
    }
    val avgItemSize = if (visibleItems.isNotEmpty()) {
        totalVisibleSpan.toFloat() / visibleItems.size
    } else {
        1f
    }

    val estimatedTotalHeight = totalItems * avgItemSize
    val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
    val maxScrollOffset = (estimatedTotalHeight - viewportHeight).coerceAtLeast(1f)
    val currentScrollOffset = (firstVisibleItemIndex * avgItemSize + firstVisibleItemScrollOffset)

    val progress = (currentScrollOffset / maxScrollOffset).coerceIn(0f, 1f)

    return if (isLastItemVisible) {
        val lastItemOvershoot = (lastVisible.offset + lastVisible.size - viewportEnd).toFloat().coerceAtLeast(0f)
        val lastItemTotalVisible = (lastVisible.size).toFloat().coerceAtLeast(1f)
        val bottomFraction = 1f - (lastItemOvershoot / lastItemTotalVisible).coerceIn(0f, 1f)
        maxOf(progress, 0.85f + 0.15f * bottomFraction).coerceIn(0f, 1f)
    } else {
        progress
    }
}

/**
 * Creates a reactive, memoized scroll progress float [0f..1f] for [LazyListState].
 * Updates smoothly on scroll without excessive recomposition.
 */
@Composable
fun LazyListState.rememberScrollProgress(): Float {
    return remember(this) {
        derivedStateOf {
            calculateLazyListScrollProgress(this)
        }
    }.value
}

/**
 * Creates a reactive, memoized scroll progress float [0f..1f] for [ScrollState].
 */
@Composable
fun ScrollState.rememberScrollProgress(): Float {
    return remember(this) {
        derivedStateOf {
            if (maxValue > 0) {
                (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    }.value
}

/**
 * Convenience drop-in progress bar for [LazyListState] pages.
 */
@Composable
fun LazyColumnScrollProgressBar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp
) {
    val progress = state.rememberScrollProgress()
    GreenScrollProgressBar(
        progress = progress,
        modifier = modifier,
        height = height
    )
}

/**
 * Convenience drop-in progress bar for [ScrollState] pages.
 */
@Composable
fun ScrollStateProgressBar(
    state: ScrollState,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp
) {
    val progress = state.rememberScrollProgress()
    GreenScrollProgressBar(
        progress = progress,
        modifier = modifier,
        height = height
    )
}
