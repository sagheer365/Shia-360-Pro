package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AdaptiveWidthClass {
    COMPACT,  // < 600.dp (phones in portrait, closed foldables)
    MEDIUM,   // 600.dp .. 839.dp (small tablets, unfolded foldables, landscape phones)
    EXPANDED  // >= 840.dp (large tablets, desktop / ChromeOS windows)
}

enum class AdaptiveHeightClass {
    COMPACT,  // < 480.dp (landscape phones, split-screen multi-window)
    MEDIUM,   // 480.dp .. 899.dp (standard phones in portrait, tablets in landscape)
    EXPANDED  // >= 900.dp (tablets in portrait, extra-tall screens)
}

@Immutable
data class AdaptiveWindowMetrics(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val widthClass: AdaptiveWidthClass,
    val heightClass: AdaptiveHeightClass,
    val isLandscape: Boolean,
    val isNarrowPhone: Boolean,
    val isTallPhone: Boolean,
    val isTablet: Boolean,
    val isTwoPaneEligible: Boolean,
    val horizontalPadding: Dp,
    val listMaxWidth: Dp,
    val readerMaxWidth: Dp,
    val formMaxWidth: Dp,
    val gridColumns: Int,
    val fontScaleMultiplier: Float
) {
    val isCompactHeight: Boolean get() = heightClass == AdaptiveHeightClass.COMPACT
    val isWideScreen: Boolean get() = widthClass != AdaptiveWidthClass.COMPACT
}

fun calculateAdaptiveWindowMetrics(maxWidth: Dp, maxHeight: Dp): AdaptiveWindowMetrics {
    val widthClass = when {
        maxWidth >= 840.dp -> AdaptiveWidthClass.EXPANDED
        maxWidth >= 600.dp -> AdaptiveWidthClass.MEDIUM
        else -> AdaptiveWidthClass.COMPACT
    }
    val heightClass = when {
        maxHeight >= 900.dp -> AdaptiveHeightClass.EXPANDED
        maxHeight >= 480.dp -> AdaptiveHeightClass.MEDIUM
        else -> AdaptiveHeightClass.COMPACT
    }

    val safeWidth = maxWidth.value.coerceAtLeast(1f)
    val safeHeight = maxHeight.value.coerceAtLeast(1f)
    val aspectRatio = safeHeight / safeWidth

    val isLandscape = maxWidth > maxHeight * 1.05f
    val isNarrowPhone = maxWidth < 360.dp
    val isTallPhone = widthClass == AdaptiveWidthClass.COMPACT && aspectRatio >= 1.98f
    val minDimension = minOf(maxWidth, maxHeight)
    val isTablet = minDimension >= 600.dp || widthClass == AdaptiveWidthClass.EXPANDED
    val isTwoPaneEligible = (maxWidth >= 600.dp && isLandscape) ||
        widthClass == AdaptiveWidthClass.EXPANDED ||
        (maxWidth >= 560.dp && heightClass == AdaptiveHeightClass.COMPACT)

    val horizontalPadding = when {
        isNarrowPhone -> 10.dp
        widthClass == AdaptiveWidthClass.COMPACT -> 16.dp
        widthClass == AdaptiveWidthClass.MEDIUM -> 24.dp
        else -> 32.dp
    }

    val listMaxWidth = when (widthClass) {
        AdaptiveWidthClass.COMPACT -> Dp.Unspecified
        AdaptiveWidthClass.MEDIUM -> 820.dp
        AdaptiveWidthClass.EXPANDED -> 1080.dp
    }

    val readerMaxWidth = when (widthClass) {
        AdaptiveWidthClass.COMPACT -> Dp.Unspecified
        AdaptiveWidthClass.MEDIUM -> 700.dp
        AdaptiveWidthClass.EXPANDED -> 800.dp
    }

    val formMaxWidth = when (widthClass) {
        AdaptiveWidthClass.COMPACT -> Dp.Unspecified
        AdaptiveWidthClass.MEDIUM -> 680.dp
        AdaptiveWidthClass.EXPANDED -> 820.dp
    }

    val gridColumns = when {
        maxWidth >= 1040.dp -> 3
        maxWidth >= 600.dp -> 2
        else -> 1
    }

    val fontScaleMultiplier = when {
        isNarrowPhone -> 0.92f
        widthClass == AdaptiveWidthClass.MEDIUM -> 1.05f
        widthClass == AdaptiveWidthClass.EXPANDED -> 1.12f
        else -> 1.0f
    }

    return AdaptiveWindowMetrics(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        widthClass = widthClass,
        heightClass = heightClass,
        isLandscape = isLandscape,
        isNarrowPhone = isNarrowPhone,
        isTallPhone = isTallPhone,
        isTablet = isTablet,
        isTwoPaneEligible = isTwoPaneEligible,
        horizontalPadding = horizontalPadding,
        listMaxWidth = listMaxWidth,
        readerMaxWidth = readerMaxWidth,
        formMaxWidth = formMaxWidth,
        gridColumns = gridColumns,
        fontScaleMultiplier = fontScaleMultiplier
    )
}

/**
 * Computes responsive horizontal padding for scrollable lists/readers so that:
 * - Touch-scrolling works across the entire viewport width (even on tablets)
 * - Content stays comfortably centered within [maxContentWidth] on wide screens
 */
fun adaptiveCenteredHorizontalPadding(
    availableWidth: Dp,
    basePadding: Dp,
    maxContentWidth: Dp
): Dp {
    if (maxContentWidth == Dp.Unspecified || availableWidth <= maxContentWidth) {
        return basePadding
    }
    return ((availableWidth - maxContentWidth) / 2f).coerceAtLeast(basePadding)
}

/**
 * Wraps screen content in a container-aware [BoxWithConstraints] that measures available space
 * dynamically (supporting foldables, split-screen, all phone ratios, and tablets) and provides
 * [AdaptiveWindowMetrics] to children.
 */
@Composable
fun AdaptiveScreenBox(
    modifier: Modifier = Modifier.fillMaxSize(),
    content: @Composable BoxScope.(AdaptiveWindowMetrics) -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val metrics = calculateAdaptiveWindowMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        content(metrics)
    }
}

/**
 * Centers a column or card inside [maxContentWidth] on tablets/wide displays while spanning
 * full width on compact mobile screens.
 */
fun Modifier.adaptiveMaxWidth(maxContentWidth: Dp = 820.dp): Modifier {
    return if (maxContentWidth == Dp.Unspecified) {
        this.fillMaxWidth()
    } else {
        this.widthIn(max = maxContentWidth).fillMaxWidth()
    }
}

@Composable
fun AdaptiveCenteredColumnBox(
    maxContentWidth: Dp = 820.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier.adaptiveMaxWidth(maxContentWidth),
            content = content
        )
    }
}
