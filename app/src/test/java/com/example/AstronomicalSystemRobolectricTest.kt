package com.example

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.astronomy.AstronomicalCalculator
import com.example.data.local.AstronomicalForecastDao
import com.example.data.local.DailyAstronomicalEntity
import com.example.data.local.ShiaAppDatabase
import com.example.data.model.PrayerNotificationSettings
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.repository.AstronomicalRepository
import com.example.data.repository.UserPreferencesRepository
import com.example.notifications.ShiaPrayerTimeCalculator
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NoorAlHudaTheme
import com.example.ui.viewmodel.AppUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AstronomicalSystemRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val rykCity = ShiaPrayerTimeCalculator.getCity("rahim_yar_khan")
    private val karbalaCity = ShiaPrayerTimeCalculator.getCity("karbala")
    private val londonCity = ShiaPrayerTimeCalculator.getCity("london")

    @Test
    fun `am pm and 24 hour time formatting derives dynamically from local time`() {
        assertEquals("2:00 AM", AstronomicalCalculator.formatHourMinute(2, 0, use24Hour = false))
        assertEquals("2:00 PM", AstronomicalCalculator.formatHourMinute(14, 0, use24Hour = false))
        assertEquals("12:00 AM", AstronomicalCalculator.formatHourMinute(0, 0, use24Hour = false))
        assertEquals("12:00 PM", AstronomicalCalculator.formatHourMinute(12, 0, use24Hour = false))

        assertEquals("02:00", AstronomicalCalculator.formatHourMinute(2, 0, use24Hour = true))
        assertEquals("14:00", AstronomicalCalculator.formatHourMinute(14, 0, use24Hour = true))

        val (mrTime, mrPeriod) = AstronomicalCalculator.splitHourMinuteParts(6, 37, use24Hour = false)
        assertEquals("6:37", mrTime)
        assertEquals("AM", mrPeriod)

        val (ssTime, ssPeriod) = AstronomicalCalculator.splitHourMinuteParts(17, 27, use24Hour = false)
        assertEquals("5:27", ssTime)
        assertEquals("PM", ssPeriod)

        val (t24, p24) = AstronomicalCalculator.splitHourMinuteParts(17, 27, use24Hour = true)
        assertEquals("17:27", t24)
        assertEquals("", p24)
    }

    @Test
    fun `rahim yar khan all 6 day and night solar moon arc scenarios match astronomical accuracy`() {
        val zone = ZoneId.of("Asia/Karachi")
        // Nov 13 in Rahim Yar Khan: Sunrise ~ 6:3x AM, Sunset ~ 5:2x PM
        val nov13 = LocalDate.of(2026, 11, 13)
        val nov14 = nov13.plusDays(1)
        val nov12 = nov13.minusDays(1)
        val settings = PrayerNotificationSettings(selectedCityId = rykCity.id, use24HourFormat = false)

        val yesterdayAstro = AstronomicalCalculator.calculateDay(rykCity, nov12)
        val todayAstro = AstronomicalCalculator.calculateDay(rykCity, nov13)
        val tomorrowAstro = AstronomicalCalculator.calculateDay(rykCity, nov14)

        val expectedPrevSunsetStr = AstronomicalCalculator.formatClockTime(yesterdayAstro.sunsetEpochMillis, rykCity.timeZoneId, false)
        val expectedTodaySunriseStr = AstronomicalCalculator.formatClockTime(todayAstro.sunriseEpochMillis, rykCity.timeZoneId, false)
        val expectedTodaySunsetStr = AstronomicalCalculator.formatClockTime(todayAstro.sunsetEpochMillis, rykCity.timeZoneId, false)
        val expectedTomorrowSunriseStr = AstronomicalCalculator.formatClockTime(tomorrowAstro.sunriseEpochMillis, rykCity.timeZoneId, false)

        // SCENARIO 1: 2:00 AM -> Night Mode, Moon visible, Left = Previous Sunset (PM), Right = Today's Sunrise (AM)
        val ms2am = nov13.atTime(2, 0).atZone(zone).toInstant().toEpochMilli()
        val s1 = ShiaPrayerTimeCalculator.calculateForToday(settings, ms2am)
        assertFalse("2:00 AM must be Night Mode", s1.isDaytime)
        assertTrue(s1.isBeforeSunrise)
        assertEquals("Sunset", s1.arcLeftRole)
        assertEquals("Sunrise", s1.arcRightRole)
        assertEquals("PM", s1.arcLeftAmPm)
        assertEquals("AM", s1.arcRightAmPm)
        assertEquals(expectedPrevSunsetStr, s1.arcLeftFormatted)
        assertEquals(expectedTodaySunriseStr, s1.arcRightFormatted)
        assertTrue("Expected moon progress past midnight (> 0.5f), got ${s1.sunArcProgress}", s1.sunArcProgress in 0.55f..0.75f)

        // SCENARIO 2: 7:00 AM -> Day Mode, Sun visible, Left = Today's Sunrise (AM), Right = Today's Sunset (PM)
        val ms7am = nov13.atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        val s2 = ShiaPrayerTimeCalculator.calculateForToday(settings, ms7am)
        assertTrue("7:00 AM must be Day Mode", s2.isDaytime)
        assertEquals("Sunrise", s2.arcLeftRole)
        assertEquals("Sunset", s2.arcRightRole)
        assertEquals("AM", s2.arcLeftAmPm)
        assertEquals("PM", s2.arcRightAmPm)
        assertEquals(expectedTodaySunriseStr, s2.arcLeftFormatted)
        assertEquals(expectedTodaySunsetStr, s2.arcRightFormatted)
        assertTrue("Expected morning sun on left side, got ${s2.sunArcProgress}", s2.sunArcProgress in 0.01f..0.20f)

        // SCENARIO 3: 12:00 PM -> Day Mode, Sun near top center
        val ms12pm = nov13.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val s3 = ShiaPrayerTimeCalculator.calculateForToday(settings, ms12pm)
        assertTrue("12:00 PM must be Day Mode", s3.isDaytime)
        assertTrue("Expected noon sun near top center (~0.5), got ${s3.sunArcProgress}", s3.sunArcProgress in 0.42f..0.58f)

        // SCENARIO 4: 5:00 PM -> Day Mode (before ~5:27 PM sunset), Sun near right side
        val ms5pm = nov13.atTime(17, 0).atZone(zone).toInstant().toEpochMilli()
        val s4 = ShiaPrayerTimeCalculator.calculateForToday(settings, ms5pm)
        assertTrue("5:00 PM must still be Day Mode before sunset", s4.isDaytime)
        assertTrue("Expected 5 PM sun near right endpoint (>0.85), got ${s4.sunArcProgress}", s4.sunArcProgress in 0.85f..0.99f)

        // SCENARIO 5: 10:00 PM -> Night Mode, Moon visible, Left = Today's Sunset (PM), Right = Tomorrow's Sunrise (AM)
        val ms10pm = nov13.atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
        val s5 = ShiaPrayerTimeCalculator.calculateForToday(settings, ms10pm)
        assertFalse("10:00 PM must be Night Mode", s5.isDaytime)
        assertTrue(s5.isAfterSunset)
        assertEquals("Sunset", s5.arcLeftRole)
        assertEquals("Sunrise", s5.arcRightRole)
        assertEquals("PM", s5.arcLeftAmPm)
        assertEquals("AM", s5.arcRightAmPm)
        assertEquals(expectedTodaySunsetStr, s5.arcLeftFormatted)
        assertEquals(expectedTomorrowSunriseStr, s5.arcRightFormatted)
        assertTrue("Expected 10 PM moon moving along arc (0.20..0.50), got ${s5.sunArcProgress}", s5.sunArcProgress in 0.20f..0.50f)

        // SCENARIO 6: Crossing midnight (11:59 PM -> 12:00 AM -> 12:01 AM)
        val ms1159pm = nov13.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
        val ms1200am = nov14.atTime(0, 0).atZone(zone).toInstant().toEpochMilli()
        val ms1201am = nov14.atTime(0, 1).atZone(zone).toInstant().toEpochMilli()

        val sBeforeMidnight = ShiaPrayerTimeCalculator.calculateForToday(settings, ms1159pm)
        val sExactMidnight = ShiaPrayerTimeCalculator.calculateForToday(settings, ms1200am)
        val sAfterMidnight = ShiaPrayerTimeCalculator.calculateForToday(settings, ms1201am)

        assertFalse(sBeforeMidnight.isDaytime)
        assertFalse("12:00 AM must remain Night Mode", sExactMidnight.isDaytime)
        assertFalse("12:01 AM must remain Night Mode", sAfterMidnight.isDaytime)
        assertEquals(expectedTodaySunsetStr, sBeforeMidnight.arcLeftFormatted)
        assertEquals(expectedTodaySunsetStr, sExactMidnight.arcLeftFormatted)
        assertEquals(expectedTodaySunsetStr, sAfterMidnight.arcLeftFormatted)
        assertEquals(expectedTomorrowSunriseStr, sBeforeMidnight.arcRightFormatted)
        assertEquals(expectedTomorrowSunriseStr, sExactMidnight.arcRightFormatted)
        assertEquals(expectedTomorrowSunriseStr, sAfterMidnight.arcRightFormatted)
        assertEquals("Nov 13, 2026", sBeforeMidnight.gregorianDateFormatted)
        assertEquals("Nov 14, 2026", sExactMidnight.gregorianDateFormatted)
        assertTrue(sExactMidnight.sunArcProgress >= sBeforeMidnight.sunArcProgress)
        assertTrue(sAfterMidnight.sunArcProgress >= sExactMidnight.sunArcProgress)
        assertTrue(sAfterMidnight.sunArcProgress in 0.40f..0.60f)
    }

    @Test
    fun `7-day room cache stores 7 distinct dates serves offline fallback prunes expired and responds to location timezone change`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ShiaAppDatabase.getInstance(context)
        val dao: AstronomicalForecastDao = db.astronomicalForecastDao()
        val prefsRepo = UserPreferencesRepository(context)
        val repo = AstronomicalRepository(context, prefsRepo = prefsRepo, dao = dao)

        val zone = AstronomicalCalculator.zoneIdOrDefault(rykCity.timeZoneId)
        val today = LocalDate.now(zone)
        val nowMs = System.currentTimeMillis()
        val locKey = AstronomicalCalculator.buildLocationKey(rykCity)

        withContext(Dispatchers.IO) {
            dao.deleteForLocation(locKey)
            val entities = (0 until 7).map { offset ->
                val d = today.plusDays(offset.toLong())
                val calc = AstronomicalCalculator.calculateDay(rykCity, d, referenceMillis = nowMs).copy(
                    dataSource = "US Naval Observatory (Test)",
                    isExternallyRetrieved = true,
                    retrievedAtMillis = nowMs,
                    expiresAtMillis = nowMs + 7 * 86_400_000L
                )
                DailyAstronomicalEntity.fromDomain(calc)
            }
            val expiredOld = DailyAstronomicalEntity.fromDomain(
                AstronomicalCalculator.calculateDay(rykCity, today.minusDays(5), referenceMillis = nowMs - 5 * 86_400_000L).copy(
                    expiresAtMillis = nowMs - 10_000L
                )
            )
            dao.upsertForecasts(entities + expiredOld)
            dao.deleteExpired(minDateIso = today.toString(), nowMillis = nowMs)
        }

        val cachedForecast = withContext(Dispatchers.IO) {
            repo.observeSevenDayForecast(rykCity, hijriAdjustmentDays = 0).first()
        }
        assertEquals(7, cachedForecast.size)
        assertEquals(7, cachedForecast.map { it.dateIso }.distinct().size)
        assertTrue(cachedForecast.all { it.isExternallyRetrieved && it.isFromOfflineCache })

        val status = withContext(Dispatchers.IO) { repo.getCacheStatus(rykCity) }
        assertTrue(status.isOfflineReadyForSevenDays)
        assertEquals(7, status.cachedDaysCount)

        val rykSummary = ShiaPrayerTimeCalculator.calculateForToday(
            PrayerNotificationSettings(selectedCityId = rykCity.id),
            nowMillis = nowMs,
            cachedToday = cachedForecast.first()
        )
        val londonSummary = ShiaPrayerTimeCalculator.calculateForToday(
            PrayerNotificationSettings(selectedCityId = londonCity.id),
            nowMillis = nowMs,
            cachedToday = null
        )
        assertNotEquals(rykSummary.sunriseFormatted, londonSummary.sunriseFormatted)
        assertEquals("London", londonSummary.city.name)
        assertEquals("Europe/London", londonSummary.city.timeZoneId)
    }

    @Test
    fun `home screen keeps original solar arc night moon switching search fab above location and zero moon card clutter`() {
        val zone = ZoneId.of("Asia/Karachi")
        val nightMs = LocalDate.of(2026, 11, 13).atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
        val prefs = UserPreferences(
            themeMode = ThemeMode.LIGHT,
            prayerSettings = PrayerNotificationSettings(
                selectedCityId = "rahim_yar_khan",
                use24HourFormat = false
            )
        )
        val nightSummary = ShiaPrayerTimeCalculator.calculateForToday(prefs.prayerSettings, nowMillis = nightMs)
        var searchClicked = false

        composeTestRule.setContent {
            NoorAlHudaTheme(themeMode = prefs.themeMode) {
                HomeScreen(
                    uiState = AppUiState(
                        preferences = prefs,
                        prayerSummary = nightSummary
                    ),
                    onOpenQuran = {},
                    onOpenDuas = {},
                    onOpenZiarat = {},
                    onOpenNamaz = {},
                    onOpenAmal = {},
                    onOpenTasbih = {},
                    onOpenPrayerSettings = {},
                    onOpenSearch = { searchClicked = true },
                    onToggleDarkMode = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Search FAB + Location Badge + Original Solar/Moon Arc + Settings + Parchment must exist
        composeTestRule.onNodeWithTag("home_search_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_location_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_parchment_pager").assertIsDisplayed()

        // Arc must reflect Night Mode Moon Arc with Left=PM (Sunset) and Right=AM (Next Sunrise)
        composeTestRule.onNodeWithTag("home_arc_canvas", useUnmergedTree = true)
            .assertContentDescriptionContains("Night Mode Moon Arc", substring = true)
        composeTestRule.onNodeWithTag("home_arc_left_period", useUnmergedTree = true)
            .assertTextEquals("PM")
        composeTestRule.onNodeWithTag("home_arc_right_period", useUnmergedTree = true)
            .assertTextEquals("AM")

        // Unrequested Moon Crescent card / Waxing Crescent % / 7-Day indicator must NOT exist on homepage
        composeTestRule.onNodeWithTag("home_moon_tracking_strip").assertDoesNotExist()
        composeTestRule.onNodeWithText("7-Day", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Waxing Crescent", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Moonrise", substring = true).assertDoesNotExist()

        composeTestRule.onNodeWithTag("home_search_fab").performClick()
        assertTrue(searchClicked)
    }

    @Test
    fun `settings screen shows time format toggle and has no dead homepage moon strip switches`() {
        val prefs = UserPreferences(
            prayerSettings = PrayerNotificationSettings(use24HourFormat = true)
        )
        val summary = ShiaPrayerTimeCalculator.calculateForToday(prefs.prayerSettings)

        composeTestRule.setContent {
            NoorAlHudaTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    uiState = AppUiState(preferences = prefs, prayerSummary = summary),
                    onSetThemeMode = {},
                    onSetArabicFontSize = {},
                    onSetShowTransliteration = {},
                    onSetShowTranslation = {},
                    onSelectCity = {},
                    onSetMasterAlerts = {},
                    onSetReminderMinutes = {},
                    onSetSoundEnabled = {},
                    onSetVibrateEnabled = {},
                    onSetPrayerEnabled = { _, _ -> },
                    onAdjustPrayerOffset = { _, _ -> },
                    onSendTestAlert = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("show_moon_tracking_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("time_format_24h_chip"))
        composeTestRule.onNodeWithTag("time_format_24h_chip").assertExists()
    }
}
