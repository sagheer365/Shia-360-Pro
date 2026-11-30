package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CityCoordinate
import com.example.data.model.HomepageLayoutStyle
import com.example.data.model.PageTransitionStyle
import com.example.data.model.PrayerNotificationSettings
import com.example.data.model.UserPreferences
import com.example.data.repository.UserPreferencesRepository
import com.example.notifications.ShiaPrayerTimeCalculator
import com.example.ui.components.computePageTransitionVisualSpec
import com.example.ui.screens.HomeScreen
import com.example.ui.viewmodel.AppUiState
import com.example.ui.viewmodel.ContentState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomepageTransitionRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `only rolling page animation and none are retained and rolling is not forced by default`() {
        assertEquals(2, PageTransitionStyle.entries.size)
        assertEquals(
            listOf(PageTransitionStyle.NONE, PageTransitionStyle.ROLLING_ROTATE),
            PageTransitionStyle.entries
        )
        assertEquals(PageTransitionStyle.NONE, UserPreferences().pageTransitionStyle)

        val noneSpec = computePageTransitionVisualSpec(PageTransitionStyle.NONE, 0.40f)
        assertFalse(noneSpec.hasCornerCurlOverlay)
        assertEquals(1f, noneSpec.outgoingAlpha, 0.001f)
        assertEquals(0f, noneSpec.incomingAlpha, 0.001f)

        val rollingSpec = computePageTransitionVisualSpec(PageTransitionStyle.ROLLING_ROTATE, 0.40f)
        assertTrue(rollingSpec.hasCornerCurlOverlay)
        assertTrue(rollingSpec.outgoingRotationY < 0f)
        assertTrue(rollingSpec.outgoingRotationZ < 0f)
        assertEquals(0f, rollingSpec.incomingTranslationXFraction, 0.001f)
        assertEquals(0f, rollingSpec.incomingTranslationYFraction, 0.001f)
    }

    @Test
    fun `both homepage layouts and rolling animation settings persist and switch immediately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = UserPreferencesRepository(context)

        // 1. Verify persistence of both HomepageLayoutStyle options and PageTransitionStyle across restarts
        for (layout in HomepageLayoutStyle.entries) {
            for (style in PageTransitionStyle.entries) {
                prefsRepo.setHomepageLayoutStyle(layout)
                prefsRepo.setPageTransitionStyle(style)

                val reloadedRepo = UserPreferencesRepository(context)
                val saved = reloadedRepo.userPreferencesFlow.first()
                assertEquals(layout, saved.homepageLayoutStyle)
                assertEquals(style, saved.pageTransitionStyle)
            }
        }

        val baseSummary = ShiaPrayerTimeCalculator.calculateForToday(PrayerNotificationSettings())
        var openedDestination by mutableStateOf("")
        var currentPrefs by mutableStateOf(
            UserPreferences(
                homepageLayoutStyle = HomepageLayoutStyle.CLASSIC_ISLAMIC,
                pageTransitionStyle = PageTransitionStyle.NONE,
                pageTransitionDurationMs = 200
            )
        )

        composeTestRule.setContent {
            HomeScreen(
                uiState = AppUiState(
                    contentState = ContentState.Ready(),
                    preferences = currentPrefs,
                    prayerSummary = baseSummary
                ),
                onOpenQuran = { openedDestination = "quran" },
                onOpenDuas = { openedDestination = "duas" },
                onOpenZiarat = { openedDestination = "ziarat" },
                onOpenNamaz = { openedDestination = "namaz" },
                onOpenAmal = { openedDestination = "amal" },
                onOpenTasbih = { openedDestination = "tasbih" },
                onOpenMasumeen = { openedDestination = "masumeen" },
                onOpenIslamicCalendar = { openedDestination = "calendar" },
                onOpenPrayerSettings = { openedDestination = "settings" },
                onShouldCheckInitialLocation = { false },
                onToggleDarkMode = {}
            )
        }
        composeTestRule.waitForIdle()

        // 2. Verify Classic Islamic Layout renders 3-column grid with all 9 menu cards and navigates properly
        composeTestRule.onNodeWithTag("home_root_classic_islamic").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_classic_islamic_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_prayer_card").assertIsDisplayed()

        val classicCardsToExpectedTarget = listOf(
            "tile_quran" to "quran",
            "tile_dua" to "duas",
            "tile_ziarat" to "ziarat",
            "tile_amal" to "amal",
            "tile_namaz" to "namaz",
            "tile_islamic_calendar" to "calendar",
            "tile_masumeen" to "masumeen",
            "tile_events" to "calendar",
            "tile_settings" to "settings"
        )
        for ((tag, expectedTarget) in classicCardsToExpectedTarget) {
            openedDestination = ""
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()
            assertEquals("Expected card $tag to navigate to $expectedTarget", expectedTarget, openedDestination)
        }

        // 3. Switch immediately to Sliding Paper Layout without restarting and verify rolling animation works
        currentPrefs = currentPrefs.copy(
            homepageLayoutStyle = HomepageLayoutStyle.SLIDING_PAPER,
            pageTransitionStyle = PageTransitionStyle.ROLLING_ROTATE,
            pageTransitionDurationMs = 200
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_root_sliding_paper").assertIsDisplayed()
        val pagerNode = composeTestRule.onNodeWithTag("home_parchment_pager")
        val descBefore = pagerNode.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(descBefore.contains("style=ROLLING_ROTATE,speed=200ms,page=quran"))

        pagerNode.performTouchInput { swipeLeft() }
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        val descAfterForward = pagerNode.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(descAfterForward.contains("style=ROLLING_ROTATE,speed=200ms,page=dua"))

        pagerNode.performTouchInput { swipeRight() }
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        val descAfterBackward = pagerNode.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(descAfterBackward.contains("style=ROLLING_ROTATE,speed=200ms,page=quran"))
    }

    @Test
    fun `bottom row keeps settings search and location non-overlapping with pin on right for short and long cities`() {
        val testLocations = listOf(
            CityCoordinate("multan", "Multan", "Pakistan", 30.1575, 71.5249, "Asia/Karachi"),
            CityCoordinate("ukiah", "Ukiah", "United States", 39.1502, -123.2078, "America/Los_Angeles"),
            CityCoordinate("ny", "New York", "United States", 40.7128, -74.0060, "America/New_York"),
            CityCoordinate("ryk", "Rahim Yar Khan", "Pakistan", 28.4212, 70.2989, "Asia/Karachi")
        )
        val screenWidthsDp = listOf(320, 360, 412)

        var activeCity by mutableStateOf(testLocations.first())
        var activeWidthDp by mutableStateOf(360)

        composeTestRule.setContent {
            val summary = ShiaPrayerTimeCalculator.calculateForToday(
                PrayerNotificationSettings(
                    useGpsLocation = true,
                    gpsLatitude = activeCity.latitude,
                    gpsLongitude = activeCity.longitude,
                    gpsCityName = activeCity.name,
                    gpsCountryName = activeCity.country,
                    gpsTimeZoneId = activeCity.timeZoneId
                )
            )
            Box(
                modifier = Modifier
                    .width(activeWidthDp.dp)
                    .height(780.dp)
            ) {
                HomeScreen(
                    uiState = AppUiState(
                        contentState = ContentState.Ready(),
                        preferences = UserPreferences(
                            homepageLayoutStyle = HomepageLayoutStyle.CLASSIC_ISLAMIC,
                            pageTransitionStyle = PageTransitionStyle.NONE
                        ),
                        prayerSummary = summary
                    ),
                    onOpenQuran = {},
                    onOpenDuas = {},
                    onOpenZiarat = {},
                    onOpenNamaz = {},
                    onOpenAmal = {},
                    onOpenTasbih = {},
                    onOpenMasumeen = {},
                    onOpenIslamicCalendar = {},
                    onOpenPrayerSettings = {},
                    onShouldCheckInitialLocation = { false },
                    onToggleDarkMode = {}
                )
            }
        }

        for (widthDp in screenWidthsDp) {
            activeWidthDp = widthDp
            for (city in testLocations) {
                activeCity = city
                composeTestRule.waitForIdle()

                val rootBounds = composeTestRule.onNodeWithTag("home_root_classic_islamic")
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot
                val settingsBounds = composeTestRule.onNodeWithTag("home_settings_button")
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot
                val searchBounds = composeTestRule.onNodeWithTag("home_search_fab")
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot
                val locationBadgeBounds = composeTestRule.onNodeWithTag("home_location_badge")
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot
                val locationTextBounds = composeTestRule.onNodeWithTag("home_location_text", useUnmergedTree = true)
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot
                val locationIconBounds = composeTestRule.onNodeWithTag("home_location_icon", useUnmergedTree = true)
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot

                val contextDesc = "width=${widthDp}dp city='${city.name}, ${city.country}'"

                // 1. Settings anchored on left, strictly left of Search with zero overlap
                assertTrue(
                    "Settings should be left of Search ($contextDesc): settingsRight=${settingsBounds.right}, searchLeft=${searchBounds.left}",
                    settingsBounds.right < searchBounds.left
                )

                // 2. Search button sits near Settings (left of horizontal center on >=360dp) and never overlaps Location
                if (widthDp >= 360) {
                    val searchCenterX = (searchBounds.left + searchBounds.right) / 2f
                    val rootCenterX = (rootBounds.left + rootBounds.right) / 2f
                    assertTrue(
                        "Search FAB should sit slightly left of center near Settings ($contextDesc): searchCenterX=$searchCenterX, rootCenterX=$rootCenterX",
                        searchCenterX < rootCenterX
                    )
                }
                assertTrue(
                    "Search FAB must never overlap Location badge ($contextDesc): searchRight=${searchBounds.right}, locLeft=${locationBadgeBounds.left}",
                    searchBounds.right < locationBadgeBounds.left
                )

                // 3. Location badge stays within root bounds on the right
                assertTrue(
                    "Location badge must stay within root right bound ($contextDesc): locRight=${locationBadgeBounds.right}, rootRight=${rootBounds.right}",
                    locationBadgeBounds.right <= rootBounds.right + 1f
                )

                // 4. Location pin icon is strictly to the RIGHT of the location text and vertically aligned
                assertTrue(
                    "Location pin icon must be on the RIGHT of location text ($contextDesc): textRight=${locationTextBounds.right}, iconLeft=${locationIconBounds.left}",
                    locationIconBounds.left >= locationTextBounds.right - 0.5f
                )
                val textCenterY = (locationTextBounds.top + locationTextBounds.bottom) / 2f
                val iconCenterY = (locationIconBounds.top + locationIconBounds.bottom) / 2f
                assertTrue(
                    "Location icon and text must be vertically aligned ($contextDesc): textCenterY=$textCenterY, iconCenterY=$iconCenterY",
                    kotlin.math.abs(textCenterY - iconCenterY) <= 12f
                )
            }
        }
    }
}
