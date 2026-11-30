package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.example.data.model.Ayah
import com.example.data.model.Surah
import com.example.data.model.UserPreferences
import com.example.ui.screens.SurahDetailScreen
import com.example.ui.theme.NoorAlHudaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranProgressHeaderRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `green progress bar sits at very top above toolbar and remains visible while scrolling down and up`() {
        val sampleAyahs = (1..30).map { num ->
            Ayah(
                number = num,
                arabic = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ",
                translation = "Say: He is Allah, the One and Only; Allah, the Eternal, Absolute ($num).",
                urduTranslation = "کہہ دیجیے کہ وہ اللہ یکتا ہے، اللہ بے نیاز ہے ($num)۔",
                transliteration = "Qul huwallahu ahad ($num)"
            )
        }
        val testSurah = Surah(
            number = 2,
            arabicName = "سورة البقرة",
            englishName = "Al-Baqarah",
            englishMeaning = "The Cow",
            revelationType = "Madani",
            ayahCount = sampleAyahs.size,
            juz = "1",
            category = "Madani",
            shiaVirtueNote = "",
            ayahs = sampleAyahs
        )

        composeTestRule.setContent {
            NoorAlHudaTheme {
                Box(
                    modifier = Modifier
                        .width(390.dp)
                        .height(780.dp)
                ) {
                    SurahDetailScreen(
                        surah = testSurah,
                        preferences = UserPreferences(),
                        onBack = {},
                        onAdjustFont = {},
                        onToggleUrdu = {},
                        onToggleTransliteration = {},
                        onToggleTranslation = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Only a single green progress bar exists — no duplicates
        composeTestRule.onAllNodesWithTag("green_scroll_progress_bar").assertCountEquals(1)

        val progressBounds = composeTestRule.onNodeWithTag("green_scroll_progress_bar")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val toolbarBounds = composeTestRule.onNodeWithTag("quran_reading_toolbar")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val listBounds = composeTestRule.onNodeWithTag("quran_reading_list")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot

        // Exact vertical order: Top -> Green Progress Bar -> Toolbar -> Reading Content
        assertTrue(
            "Progress bar should be at the very top of content area (top=${progressBounds.top})",
            progressBounds.top <= 1f
        )
        assertTrue(
            "Progress bar must be directly ABOVE toolbar (progressBottom=${progressBounds.bottom}, toolbarTop=${toolbarBounds.top})",
            progressBounds.bottom <= toolbarBounds.top + 0.5f
        )
        assertTrue(
            "Toolbar must be ABOVE Quran reading list (toolbarBottom=${toolbarBounds.bottom}, listTop=${listBounds.top})",
            toolbarBounds.bottom <= listBounds.top + 0.5f
        )

        // All toolbar controls are displayed
        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quran_mode_translation").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quran_mode_reading").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quran_settings_menu_button").assertIsDisplayed()

        // 2. Scroll DOWN (swipeUp): toolbar hides while green progress bar stays visible at the very top
        composeTestRule.onNodeWithTag("quran_reading_list").performTouchInput {
            swipeUp()
        }
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        val progressAfterScrollDown = composeTestRule.onNodeWithTag("green_scroll_progress_bar")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Progress bar must stay at the very top after scrolling down (top=${progressAfterScrollDown.top})",
            progressAfterScrollDown.top <= 1f
        )
        composeTestRule.onAllNodesWithTag("quran_reading_toolbar").assertCountEquals(0)

        // 3. Scroll UP (swipeDown): toolbar immediately reveals below the green progress bar
        composeTestRule.onNodeWithTag("quran_reading_list").performTouchInput {
            swipeDown()
        }
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        val progressAfterScrollUp = composeTestRule.onNodeWithTag("green_scroll_progress_bar")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val toolbarAfterScrollUp = composeTestRule.onNodeWithTag("quran_reading_toolbar")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Progress bar must remain above revealed toolbar (progressBottom=${progressAfterScrollUp.bottom}, toolbarTop=${toolbarAfterScrollUp.top})",
            progressAfterScrollUp.bottom <= toolbarAfterScrollUp.top + 0.5f
        )
        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quran_mode_translation").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quran_mode_reading").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quran_settings_menu_button").assertIsDisplayed()
    }
}
