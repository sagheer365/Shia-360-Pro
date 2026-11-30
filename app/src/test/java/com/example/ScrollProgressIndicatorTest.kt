package com.example

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.unit.IntSize
import com.example.ui.components.calculateScrollProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollProgressIndicatorTest {

    private class MockLazyListItemInfo(
        override val index: Int,
        override val key: Any = index,
        override val offset: Int,
        override val size: Int
    ) : LazyListItemInfo {
        override val contentType: Any? = null
    }

    private class MockLazyListLayoutInfo(
        override val visibleItemsInfo: List<LazyListItemInfo>,
        override val viewportStartOffset: Int = 0,
        override val viewportEndOffset: Int = 800,
        override val totalItemsCount: Int = 50,
        override val viewportSize: IntSize = IntSize(400, 800),
        override val afterContentPadding: Int = 0,
        override val beforeContentPadding: Int = 0
    ) : LazyListLayoutInfo {
        override val mainAxisItemSpacing: Int = 0
        override val orientation: androidx.compose.foundation.gestures.Orientation = androidx.compose.foundation.gestures.Orientation.Vertical
        override val reverseLayout: Boolean = false
    }

    @Test
    fun testProgressAtTopIsZero() {
        val mockItems = listOf(
            MockLazyListItemInfo(index = 0, offset = 0, size = 200),
            MockLazyListItemInfo(index = 1, offset = 200, size = 200)
        )
        val mockLayout = MockLazyListLayoutInfo(
            visibleItemsInfo = mockItems,
            totalItemsCount = 50,
            viewportEndOffset = 800
        )
        val progress = calculateScrollProgress(
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            layoutInfo = mockLayout
        )
        assertEquals(0f, progress, 0.001f)
    }

    @Test
    fun testProgressAtBottomIsOneHundredPercent() {
        // Last item (49) is visible and at/within viewport bottom
        val mockItems = listOf(
            MockLazyListItemInfo(index = 47, offset = 0, size = 250),
            MockLazyListItemInfo(index = 48, offset = 250, size = 250),
            MockLazyListItemInfo(index = 49, offset = 500, size = 250) // bottom = 750 <= 800
        )
        val mockLayout = MockLazyListLayoutInfo(
            visibleItemsInfo = mockItems,
            totalItemsCount = 50,
            viewportEndOffset = 800
        )

        val progress = calculateScrollProgress(
            firstVisibleItemIndex = 47,
            firstVisibleItemScrollOffset = 0,
            layoutInfo = mockLayout
        )
        assertEquals(1.0f, progress, 0.001f)
    }

    @Test
    fun testProgressMidwayIsApproximatelyHalf() {
        // 50 items total, each 200px. Viewport 800px.
        // Midway at item 22.
        val mockItems = listOf(
            MockLazyListItemInfo(index = 22, offset = 0, size = 200),
            MockLazyListItemInfo(index = 23, offset = 200, size = 200),
            MockLazyListItemInfo(index = 24, offset = 400, size = 200),
            MockLazyListItemInfo(index = 25, offset = 600, size = 200)
        )
        val mockLayout = MockLazyListLayoutInfo(
            visibleItemsInfo = mockItems,
            totalItemsCount = 50,
            viewportEndOffset = 800
        )

        val progress = calculateScrollProgress(
            firstVisibleItemIndex = 22,
            firstVisibleItemScrollOffset = 0,
            layoutInfo = mockLayout
        )
        assertTrue("Progress midway should be between 40% and 60%", progress in 0.40f..0.60f)
    }

    @Test
    fun testShortContentWithNoScrollRangeIsZero() {
        // Only 2 items total, completely visible in 800px viewport
        val mockItems = listOf(
            MockLazyListItemInfo(index = 0, offset = 0, size = 150),
            MockLazyListItemInfo(index = 1, offset = 150, size = 150)
        )
        val mockLayout = MockLazyListLayoutInfo(
            visibleItemsInfo = mockItems,
            totalItemsCount = 2,
            viewportEndOffset = 800
        )

        val progress = calculateScrollProgress(
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            layoutInfo = mockLayout
        )
        assertEquals(0f, progress, 0.001f)
    }

    @Test
    fun testEmptyListReturnsZero() {
        val mockLayout = MockLazyListLayoutInfo(
            visibleItemsInfo = emptyList(),
            totalItemsCount = 0,
            viewportEndOffset = 800
        )

        val progress = calculateScrollProgress(
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 0,
            layoutInfo = mockLayout
        )
        assertEquals(0f, progress, 0.001f)
    }
}
