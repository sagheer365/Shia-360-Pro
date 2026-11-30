package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PrayerNotificationSettings
import com.example.data.model.QuranTafsirSelection
import com.example.data.model.UserPreferences
import com.example.data.repository.MohsinAliNajafiTafsirProvider
import com.example.data.repository.OfflineContentRepository
import com.example.data.repository.TafsirAlMizanProvider
import com.example.data.repository.TafsirNoorAlThaqalaynProvider
import com.example.data.repository.UserPreferencesRepository
import com.example.notifications.ShiaPrayerTimeCalculator
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.containsUrduScript
import com.example.ui.theme.sacredScriptFontFamily
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Shia", appName)
    }

    @Test
    fun `offline quran json parses all 114 surahs with arabic transliteration english and urdu`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = OfflineContentRepository(context)
        val surahs = repo.getQuranSurahs()

        assertEquals("Expected all 114 surahs", 114, surahs.size)
        val totalAyahs = surahs.sumOf { it.ayahs.size }
        assertEquals("Expected all 6236 ayahs", 6236, totalAyahs)
        surahs.forEach { surah ->
            assertEquals("Ayah count mismatch for ${surah.englishName}", surah.ayahCount, surah.ayahs.size)
            surah.ayahs.forEach { ayah ->
                assertTrue("Blank Arabic in ${surah.englishName}:${ayah.number}", ayah.arabic.isNotBlank())
                assertTrue("Blank transliteration in ${surah.englishName}:${ayah.number}", ayah.transliteration.isNotBlank())
                assertTrue("Blank English in ${surah.englishName}:${ayah.number}", ayah.translation.isNotBlank())
                assertTrue("Blank Urdu in ${surah.englishName}:${ayah.number}", ayah.urduTranslation.isNotBlank())
            }
        }

        // Verify offline Allama Mohsin Ali Najafi Tafsir works for specific and general ayahs
        val fatiha = surahs.first()
        val tafsir1 = MohsinAliNajafiTafsirProvider.getUrduTafsir(fatiha, fatiha.ayahs.first())
        assertTrue(tafsir1.contains("تفسیر الکوثر"))
        assertTrue(tafsir1.contains("علامہ محسن علی نجفی"))

        val baqarah = surahs[1]
        val tafsir2 = MohsinAliNajafiTafsirProvider.getUrduTafsir(baqarah, baqarah.ayahs[254]) // 2:255
        assertTrue(tafsir2.contains("آیت الکرسی"))

        val lastSurah = surahs.last()
        val tafsirLast = MohsinAliNajafiTafsirProvider.getUrduTafsir(lastSurah, lastSurah.ayahs.last())
        assertTrue(tafsirLast.contains("تفسیر الکوثر"))

        // Verify offline Tafsir al-Mizan (مصنف: علامہ سید محمد حسین) and Tafsir Noor al-Thaqalayn (مؤلف: عبد علی بن جمعہ عروسی حویزی)
        val mizanFatiha = MohsinAliNajafiTafsirProvider.getTafsir(fatiha, fatiha.ayahs.first(), QuranTafsirSelection.AL_MIZAN)
        assertTrue(mizanFatiha.contains("تفسیر المیزان"))
        assertTrue(mizanFatiha.contains("مصنف: علامہ سید محمد حسین"))

        val mizanLast = MohsinAliNajafiTafsirProvider.getTafsir(lastSurah, lastSurah.ayahs.last(), QuranTafsirSelection.AL_MIZAN)
        assertTrue(mizanLast.contains("تفسیر المیزان"))
        assertTrue(mizanLast.contains("مصنف: علامہ سید محمد حسین"))

        val noorFatiha = MohsinAliNajafiTafsirProvider.getTafsir(fatiha, fatiha.ayahs.first(), QuranTafsirSelection.NOOR_AL_THAQALAYN)
        assertTrue(noorFatiha.contains("نور الثقلین"))
        assertTrue(noorFatiha.contains("مؤلف: عبد علی بن جمعہ عروسی حویزی"))

        val noorLast = MohsinAliNajafiTafsirProvider.getTafsir(lastSurah, lastSurah.ayahs.last(), QuranTafsirSelection.NOOR_AL_THAQALAYN)
        assertTrue(noorLast.contains("نور الثقلین"))
        assertTrue(noorLast.contains("مؤلف: عبد علی بن جمعہ عروسی حویزی"))

        // Verify Settings Tafsir Selection persistence
        val prefsRepo = UserPreferencesRepository(context)
        prefsRepo.setSelectedQuranTafsir(QuranTafsirSelection.NOOR_AL_THAQALAYN)
        assertEquals(QuranTafsirSelection.NOOR_AL_THAQALAYN, prefsRepo.userPreferencesFlow.firstOrNull()?.selectedQuranTafsir)
        prefsRepo.setSelectedQuranTafsir(QuranTafsirSelection.AL_MIZAN)
        assertEquals(QuranTafsirSelection.AL_MIZAN, prefsRepo.userPreferencesFlow.firstOrNull()?.selectedQuranTafsir)
    }

    @Test
    fun `offline dua and ziarat json parses all 60 complete entries with arabic transliteration and english translation`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = OfflineContentRepository(context)
        val entries = repo.getDuaZiaratEntries()

        assertTrue("Expected at least 25 Duas", entries.count { it.type == "DUA" } >= 25)
        assertTrue("Expected at least 30 Ziyaraat", entries.count { it.type == "ZIARAT" } >= 30)
        entries.forEach { entry ->
            assertTrue("Trailing question found in ${entry.title}", !entry.title.contains("kya hai", ignoreCase = true) && !entry.title.contains("کیا ہے"))
            assertTrue("Empty verses in ${entry.id}", entry.verses.isNotEmpty())
            entry.verses.forEach { verse ->
                assertTrue("Blank Arabic in ${entry.id}", verse.arabic.isNotBlank())
                assertTrue("Blank transliteration in ${entry.id}", verse.transliteration.isNotBlank())
                assertTrue("Blank translation in ${entry.id}", verse.translation.isNotBlank())
            }
        }
    }

    @Test
    fun `offline amal namaz json and prayer calculator work including gps location`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = OfflineContentRepository(context)
        val catalog = repo.getAmalNamazCatalog()

        assertTrue(catalog.namazGuides.isNotEmpty())
        assertTrue(catalog.amalList.isNotEmpty())
        assertEquals(14, catalog.masumeen.size)
        assertTrue(catalog.occasions.isNotEmpty())

        val gpsSettings = PrayerNotificationSettings(
            useGpsLocation = true,
            gpsLatitude = 28.4212,
            gpsLongitude = 70.2989,
            gpsCityName = "Rahim Yar Khan",
            gpsCountryName = "Pakistan",
            gpsTimeZoneId = "Asia/Karachi"
        )
        val summary = ShiaPrayerTimeCalculator.calculateForToday(gpsSettings)
        assertEquals("Rahim Yar Khan", summary.city.name)
        assertEquals("Pakistan", summary.city.country)
        assertEquals(5, summary.prayers.size)
        assertTrue(summary.sunriseFormatted.isNotBlank())
        assertTrue(summary.midnightFormatted.isNotBlank())
        assertTrue(summary.gregorianDateFormatted.isNotBlank())
        assertTrue(summary.hijriDateUrdu.contains("ھ"))
        assertTrue(summary.sunriseTimeOnly.isNotBlank())
        assertTrue(summary.sunsetTimeOnly.isNotBlank())
        assertTrue(summary.sunArcProgress in 0.0f..1.0f)
    }

    @Test
    fun `only scheherazade new and jameel noori nastaliq fonts are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val arabicFontId = context.resources.getIdentifier("scheherazade_new", "font", context.packageName)
        val urduFontId = context.resources.getIdentifier("jameel_noori_nastaliq", "font", context.packageName)
        assertTrue("scheherazade_new font resource missing", arabicFontId != 0)
        assertTrue("jameel_noori_nastaliq font resource missing", urduFontId != 0)

        assertEquals(0, context.resources.getIdentifier("amiri", "font", context.packageName))
        assertEquals(0, context.resources.getIdentifier("playfair_display", "font", context.packageName))
        assertEquals(0, context.resources.getIdentifier("plus_jakarta_sans", "font", context.packageName))

        assertTrue(!containsUrduScript("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"))
        assertTrue(containsUrduScript("دعائے توسل"))
        assertEquals(ScheherazadeNewFontFamily, sacredScriptFontFamily("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"))
        assertEquals(JameelNooriNastaliqFontFamily, sacredScriptFontFamily("زیارت عاشورا"))
    }

    @Test
    fun `default font sizes are 24 arabic and 16 urdu within 8 to 54 range`() = runTest {
        val defaults = UserPreferences()
        assertEquals(24f, defaults.arabicFontSizeSp, 0.01f)
        assertEquals(16f, defaults.urduFontSizeSp, 0.01f)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = UserPreferencesRepository(context)
        repo.setArabicFontSize(4f)
        repo.setUrduFontSize(90f)
        val firstUpdate = repo.userPreferencesFlow.firstOrNull()
        assertEquals(8f, firstUpdate!!.arabicFontSizeSp, 0.01f)
        assertEquals(54f, firstUpdate.urduFontSizeSp, 0.01f)
    }

    @Test
    fun `all 14 masumeen biographies and 37 namaz guides parse offline`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = OfflineContentRepository(context)

        val biographies = repo.getMasumeenBiographies()
        assertEquals("Expected all 14 Masumeen biographies", 14, biographies.size)
        biographies.forEachIndexed { idx, bio ->
            assertEquals(idx + 1, bio.order)
            assertTrue(bio.name_ar.isNotBlank())
            assertTrue(bio.name_ur.isNotBlank())
            assertTrue(bio.name_en.isNotBlank())
            assertTrue(bio.father.name_en.isNotBlank())
            assertTrue(bio.mother.name_en.isNotBlank())
            assertTrue(bio.titles.isNotEmpty())
            assertTrue(bio.historical_events.isNotEmpty())
            assertTrue(bio.famous_hadith.isNotEmpty())
            assertTrue(bio.sources.isNotEmpty())
        }

        val catalog = repo.getAmalNamazCatalog()
        assertTrue("Expected at least 35 Namaz guides", catalog.namazGuides.size >= 35)
        catalog.namazGuides.forEach { guide ->
            assertTrue("Missing steps in ${guide.id}", guide.steps.isNotEmpty())
            guide.steps.forEach { step ->
                assertTrue("Blank Arabic in ${guide.id}", step.arabic.isNotBlank())
            }
        }

        val report = repo.getCompletenessReport()
        assertTrue(report != null && report.totalDuas >= 30 && report.totalZiyarat >= 30)
    }

    @Test
    fun `notifications and namaz alarms schedule and deliver properly including urdu demo test notification`() = runTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val notificationManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val shadowNotifManager = org.robolectric.Shadows.shadowOf(notificationManager)
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val shadowAlarmManager = org.robolectric.Shadows.shadowOf(alarmManager)

        // 1. Verify channels are created with IMPORTANCE_HIGH
        com.example.notifications.PrayerNotificationHelper.createNotificationChannel(app)
        val prayerChannel = notificationManager.getNotificationChannel(com.example.notifications.PrayerNotificationHelper.CHANNEL_ID)
        val eventsChannel = notificationManager.getNotificationChannel(com.example.notifications.PrayerNotificationHelper.EVENTS_CHANNEL_ID)
        org.junit.Assert.assertNotNull(prayerChannel)
        org.junit.Assert.assertNotNull(eventsChannel)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, prayerChannel.importance)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, eventsChannel.importance)

        // 2. Without POST_NOTIFICATIONS on Android 13+, sendDemoTestNotification returns false
        shadowApp.denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val deniedResult = com.example.notifications.PrayerNotificationHelper.sendDemoTestNotification(app)
        org.junit.Assert.assertFalse(deniedResult)

        // 3. Grant POST_NOTIFICATIONS and verify Demo Notification Test delivers Urdu notification
        shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val grantedResult = com.example.notifications.PrayerNotificationHelper.sendDemoTestNotification(app)
        assertTrue("Expected demo test notification to be delivered", grantedResult)
        val demoNotif = shadowNotifManager.getNotification(com.example.notifications.PrayerNotificationHelper.NOTIFICATION_ID_DEMO_TEST)
        org.junit.Assert.assertNotNull("Expected notification 999 in NotificationManager", demoNotif)
        val demoTitle = demoNotif.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val demoText = demoNotif.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        assertTrue(demoTitle.contains("ڈیمو نوٹیفکیشن ٹیسٹ"))
        assertTrue(demoText.contains("الحمد للہ"))

        // 4. Verify Namaz alarm notification and Islamic event notification post to NotificationManager
        val prayerPosted = com.example.notifications.PrayerNotificationHelper.showPrayerNotification(
            context = app,
            prayerName = "Fajr",
            prayerArabic = "فجر",
            reminderMin = 0,
            notificationId = 101
        )
        assertTrue(prayerPosted)
        org.junit.Assert.assertNotNull(shadowNotifManager.getNotification(101))

        val molaAliEvent = com.example.data.repository.ShiaIslamicEventsRepository.getEventById("imam_ali_wiladat")!!
        val title1DayBefore = molaAliEvent.buildNotificationTitle("URDU", daysBefore = 1)
        val body1DayBefore = molaAliEvent.buildNotificationBody("URDU", daysBefore = 1)
        val titleOnDay = molaAliEvent.buildNotificationTitle("URDU", daysBefore = 0)
        val bodyOnDay = molaAliEvent.buildNotificationBody("URDU", daysBefore = 0)

        assertTrue(title1DayBefore.contains("کل") && title1DayBefore.contains("مولا علی") && title1DayBefore.contains("ولادت") && title1DayBefore.contains("مبارک"))
        assertTrue(title1DayBefore.contains("Happy Birthday Mola Ali"))
        assertTrue(body1DayBefore.contains("کل") && body1DayBefore.contains("Happy Birthday Mola Ali"))

        assertTrue(titleOnDay.contains("آج") && titleOnDay.contains("مولا علی") && titleOnDay.contains("ولادت") && titleOnDay.contains("مبارک"))
        assertTrue(titleOnDay.contains("Happy Birthday Mola Ali"))
        assertTrue(bodyOnDay.contains("آج") && bodyOnDay.contains("Happy Birthday Mola Ali"))

        val doublePosted = com.example.notifications.PrayerNotificationHelper.showDoubleEventReminderNotifications(
            context = app,
            event = molaAliEvent,
            language = "URDU",
            baseNotificationId = 501
        )
        assertTrue(doublePosted)
        org.junit.Assert.assertNotNull(shadowNotifManager.getNotification(501))
        org.junit.Assert.assertNotNull(shadowNotifManager.getNotification(502))

        // 5. Verify AlarmManager schedules enabled Namaz alarms (via AlarmClock), Daily Reminders, and Double Event Checks
        val settings = PrayerNotificationSettings(
            masterEnabled = true,
            fajrEnabled = true,
            dhuhrEnabled = true,
            maghribEnabled = true,
            dailyQuranReminderEnabled = true,
            dailyDuaReminderEnabled = true,
            islamicEventsNotificationEnabled = true
        )
        com.example.notifications.PrayerNotificationHelper.scheduleAllPrayerAlerts(app, settings)
        assertTrue("Expected scheduled alarms in AlarmManager", shadowAlarmManager.scheduledAlarms.size >= 7)

        // 6. Verify instant zero-delay Maghrib notification delivery at exact Maghrib minute
        val summaryToday = ShiaPrayerTimeCalculator.calculateForToday(settings)
        val maghribPrayer = summaryToday.prayers.first { it.key == com.example.data.model.PrayerKey.MAGHRIB }
        val maghribCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(summaryToday.city.timeZoneId)).apply {
            set(java.util.Calendar.HOUR_OF_DAY, maghribPrayer.hour)
            set(java.util.Calendar.MINUTE, maghribPrayer.minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        com.example.notifications.PrayerNotificationHelper.checkAndDeliverDuePrayerForCurrentMinute(
            context = app,
            settings = settings,
            summary = summaryToday,
            nowMillis = maghribCal.timeInMillis
        )
        org.junit.Assert.assertNotNull(
            "Expected Maghrib notification to be posted immediately at exact Maghrib minute",
            shadowNotifManager.getNotification(com.example.data.model.PrayerKey.MAGHRIB.notificationId)
        )
    }

    @Test
    fun `performance benchmark measures startup readiness json loading and memory footprint`() = runTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val runtime = Runtime.getRuntime()
        val freshRepo = OfflineContentRepository(app)
        freshRepo.clearMemoryCacheForTesting()
        System.gc()
        val heapBeforeBytes = runtime.totalMemory() - runtime.freeMemory()

        // 1. Measure Cold JSON Library Load (all 4 catalogs via KSP adapters)
        val jsonStartNs = System.nanoTime()
        val surahs = freshRepo.getQuranSurahs()
        val duas = freshRepo.getDuaZiaratEntries()
        val amal = freshRepo.getAmalNamazCatalog()
        val bios = freshRepo.getMasumeenBiographies()
        val jsonLoadMs = (System.nanoTime() - jsonStartNs) / 1_000_000.0

        // 1b. Measure Warm In-Memory Singleton Load
        val warmStartNs = System.nanoTime()
        val secondRepo = OfflineContentRepository(app)
        secondRepo.getQuranSurahs()
        secondRepo.getDuaZiaratEntries()
        secondRepo.getAmalNamazCatalog()
        secondRepo.getMasumeenBiographies()
        val warmLoadMs = (System.nanoTime() - warmStartNs) / 1_000_000.0

        // 2. Measure Search Index Check on subsequent launch (Day 2+ cold launch when Room FTS is already built)
        val searchRepo = com.example.search.UniversalSearchRepository(app, contentRepo = freshRepo)
        searchRepo.ensureIndexBuilt() // ensure built once
        freshRepo.clearMemoryCacheForTesting() // simulate cold process start on Day 2+
        val recheckStartNs = System.nanoTime()
        val searchRepoNextLaunch = com.example.search.UniversalSearchRepository(app, contentRepo = OfflineContentRepository(app))
        val indexedCount = searchRepoNextLaunch.ensureIndexBuilt()
        val searchRecheckMs = (System.nanoTime() - recheckStartNs) / 1_000_000.0

        // 3. Measure Prayer + Ephemeris Calculation for Today
        val calcStartNs = System.nanoTime()
        val summary = ShiaPrayerTimeCalculator.calculateForToday(PrayerNotificationSettings())
        val calcMs = (System.nanoTime() - calcStartNs) / 1_000_000.0

        System.gc()
        val heapAfterBytes = runtime.totalMemory() - runtime.freeMemory()
        val heapDeltaMb = (heapAfterBytes - heapBeforeBytes).coerceAtLeast(0L) / (1024.0 * 1024.0)
        val totalUsedMb = heapAfterBytes / (1024.0 * 1024.0)

        println(
            "PERF_METRICS: jsonLoadMs=${String.format(java.util.Locale.US, "%.2f", jsonLoadMs)} " +
                "warmLoadMs=${String.format(java.util.Locale.US, "%.3f", warmLoadMs)} " +
                "searchRecheckMs=${String.format(java.util.Locale.US, "%.2f", searchRecheckMs)} " +
                "prayerCalcMs=${String.format(java.util.Locale.US, "%.2f", calcMs)} " +
                "heapUsedMb=${String.format(java.util.Locale.US, "%.2f", totalUsedMb)} " +
                "heapDeltaMb=${String.format(java.util.Locale.US, "%.2f", heapDeltaMb)} " +
                "indexedDocs=$indexedCount"
        )

        assertEquals(114, surahs.size)
        assertTrue(duas.isNotEmpty())
        assertTrue(amal.namazGuides.isNotEmpty())
        assertEquals(14, bios.size)
        assertTrue(summary.prayers.isNotEmpty())
    }

    @Test
    fun `post optimization regression audit verifies all catalogs search prayer times and data integrity`() = runTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = OfflineContentRepository(app)
        repo.clearMemoryCacheForTesting()

        // 1. Progressive Content Loading, Concurrent Access & Cancellation Safety
        org.junit.Assert.assertNull(repo.peekCachedQuran())
        org.junit.Assert.assertFalse(repo.isAllContentCachedInMemory())

        val cancelledJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            repo.getQuranSurahs()
        }
        cancelledJob.cancel()

        val deferredQuran1 = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repo.getQuranSurahs() }
        val deferredQuran2 = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repo.getQuranSurahs() }
        val deferredDuas1 = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repo.getDuaZiaratEntries() }
        val deferredDuas2 = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repo.getDuaZiaratEntries() }
        val deferredAmal1 = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repo.getAmalNamazCatalog() }
        val deferredBios1 = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repo.getMasumeenBiographies() }

        val surahs1 = deferredQuran1.await()
        val surahs2 = deferredQuran2.await()
        val duaZiarat1 = deferredDuas1.await()
        val duaZiarat2 = deferredDuas2.await()
        val amalNamaz = deferredAmal1.await()
        val biographies = deferredBios1.await()

        org.junit.Assert.assertSame("Expected identical cached Quran reference across concurrent callers", surahs1, surahs2)
        org.junit.Assert.assertSame("Expected identical cached Dua/Ziyarat reference across concurrent callers", duaZiarat1, duaZiarat2)
        assertTrue("Expected all catalogs cached in memory", repo.isAllContentCachedInMemory())

        // Verify O(1) lookup maps
        assertEquals("Al-Faatiha", repo.getSurahByNumber(1)?.englishName)
        assertEquals(36, repo.getSurahByNumber(36)?.number)
        assertEquals(114, repo.getSurahByNumber(114)?.number)
        org.junit.Assert.assertNotNull(repo.getDuaZiaratById("hadith_e_kisa"))
        org.junit.Assert.assertNotNull(repo.getDuaZiaratById("dua_kumayl"))
        org.junit.Assert.assertNotNull(repo.getDuaZiaratById("ziarat_ashura"))
        org.junit.Assert.assertNotNull(repo.getDuaZiaratById("ziarat_waritha"))
        org.junit.Assert.assertNotNull(repo.getNamazById("namaz_fajr"))
        org.junit.Assert.assertNotNull(repo.getNamazById("namaz_mayyit"))
        org.junit.Assert.assertNotNull(repo.getNamazById("namaz-istighasa-bibi-fatima"))
        org.junit.Assert.assertNotNull(repo.getAmalById("amal_ashura"))
        for (order in 1..14) {
            org.junit.Assert.assertNotNull("Missing Masum biography for order $order", repo.getMasumBiographyByOrder(order))
        }

        // 2. JSON Data Integrity & Hadith-e-Kisa + 19 Integrated Files Verification
        assertEquals(114, surahs1.size)
        assertEquals(114, surahs1.map { it.number }.distinct().size)
        assertEquals(6236, surahs1.sumOf { it.ayahs.size })

        assertEquals(76, duaZiarat1.size)
        assertEquals("Expected zero duplicate Dua/Ziyarat IDs", 76, duaZiarat1.map { it.id }.distinct().size)
        assertEquals(40, repo.getDuasOnly().size)
        assertEquals(36, repo.getZiaratOnly().size)

        val hadithKisa = repo.getDuaZiaratById("hadith_e_kisa")!!
        assertEquals("حدیثِ کساء", hadithKisa.urduTitle)
        assertEquals(114, hadithKisa.verses.size)
        hadithKisa.verses.forEachIndexed { idx, v ->
            assertTrue("Hadith-e-Kisa verse $idx Arabic blank", v.arabic.isNotBlank())
            assertTrue("Hadith-e-Kisa verse $idx Urdu blank", v.urduTranslation.isNotBlank())
            org.junit.Assert.assertFalse(
                "Hadith-e-Kisa verse $idx still has Coming Soon placeholder",
                v.urduTranslation.contains("Coming Soon", ignoreCase = true)
            )
        }
        assertTrue(hadithKisa.verses.first().urduTranslation.contains("فاطمہ زہرا"))
        assertTrue(hadithKisa.verses.last().urduTranslation.contains("رب کعبہ کی قسم"))

        // Verify Namaz & Amaal integrity
        assertEquals(39, amalNamaz.namazGuides.size)
        assertEquals(39, amalNamaz.namazGuides.map { it.id }.distinct().size)
        assertEquals(8, amalNamaz.amalList.size)
        assertEquals(8, amalNamaz.amalList.map { it.id }.distinct().size)
        assertEquals(14, amalNamaz.masumeen.size)
        assertEquals(14, biographies.size)

        // Verify Islamic Calendar Events integrity
        val calendarEvents = com.example.data.repository.ShiaIslamicEventsRepository.allEvents
        assertTrue(calendarEvents.size >= 40)
        assertEquals(calendarEvents.size, calendarEvents.map { it.id }.distinct().size)

        // 3. Universal Search Engine Regression Verification
        val searchRepo = com.example.search.UniversalSearchRepository(app, contentRepo = repo)
        val builtDocs = searchRepo.ensureIndexBuilt()
        assertTrue("Expected > 6400 indexed search documents, got $builtDocs", builtDocs > 6400)
        val fastCount = searchRepo.getExistingIndexCountFast()
        assertEquals(builtDocs, fastCount)

        val refSearch = searchRepo.search("2:255")
        assertTrue(refSearch.results.isNotEmpty())
        assertEquals(com.example.search.MatchType.QURAN_REFERENCE, refSearch.results.first().matchType)

        val queriesToVerify = listOf(
            "آیت الکرسی" to com.example.search.SearchCategory.QURAN_AYAT,
            "دعائے کمیل" to com.example.search.SearchCategory.DUAS,
            "حدیث کساء" to com.example.search.SearchCategory.DUAS,
            "زیارت عاشورا" to com.example.search.SearchCategory.ZIARAT,
            "نماز شب" to com.example.search.SearchCategory.NAMAZ,
            "اعمال عاشورا" to com.example.search.SearchCategory.AMAAL,
            "امام علی" to com.example.search.SearchCategory.MASUMEEN
        )
        for ((q, expectedCat) in queriesToVerify) {
            val res = searchRepo.search(q)
            assertTrue("Expected non-empty results for query '$q'", res.results.isNotEmpty())
            assertEquals("Duplicate docKeys in search results for '$q'", res.results.size, res.results.map { it.docKey }.distinct().size)
            assertTrue(
                "Expected category $expectedCat in results for '$q'",
                res.results.any { it.category == expectedCat }
            )
        }

        // 4. Prayer Times & Solar Arc Memoization Regression Verification
        val baseSettings = PrayerNotificationSettings(
            selectedCityId = "karbala",
            jafariMethod = com.example.data.model.JafariCalculationMethod.LEVA_QUM,
            asrShadowFactor = 1,
            use24HourFormat = false,
            hijriDateAdjustmentDays = 0
        )
        val fixedNow = 1747299600000L // Midday UTC
        val summaryQum = ShiaPrayerTimeCalculator.calculateForToday(baseSettings, nowMillis = fixedNow)
        val summaryQumCached = ShiaPrayerTimeCalculator.calculateForToday(baseSettings, nowMillis = fixedNow)
        assertEquals(summaryQum, summaryQumCached)

        // Changing Jafari method must immediately produce distinct Fajr/Maghrib angles & times
        val summaryTehran = ShiaPrayerTimeCalculator.calculateForToday(
            baseSettings.copy(jafariMethod = com.example.data.model.JafariCalculationMethod.TEHRAN_GEOPHYSICS),
            nowMillis = fixedNow
        )
        val fajrQum = summaryQum.prayers.first { it.key == com.example.data.model.PrayerKey.FAJR }
        val fajrTehran = summaryTehran.prayers.first { it.key == com.example.data.model.PrayerKey.FAJR }
        org.junit.Assert.assertNotEquals(
            "Changing JafariMethod must not return stale cached Fajr time",
            fajrQum.hour * 60 + fajrQum.minute,
            fajrTehran.hour * 60 + fajrTehran.minute
        )

        // Changing Asr shadow factor must immediately update Asr time
        val summaryAsr2 = ShiaPrayerTimeCalculator.calculateForToday(
            baseSettings.copy(asrShadowFactor = 2),
            nowMillis = fixedNow
        )
        val asr1 = summaryQum.prayers.first { it.key == com.example.data.model.PrayerKey.ASR }
        val asr2 = summaryAsr2.prayers.first { it.key == com.example.data.model.PrayerKey.ASR }
        assertTrue(
            "Asr shadow factor 2 must be later than factor 1",
            (asr2.hour * 60 + asr2.minute) > (asr1.hour * 60 + asr1.minute)
        )

        // Changing 24-hour format must immediately update formatted time strings
        val summary24h = ShiaPrayerTimeCalculator.calculateForToday(
            baseSettings.copy(use24HourFormat = true),
            nowMillis = fixedNow
        )
        org.junit.Assert.assertNotEquals(summaryQum.sunsetFormatted, summary24h.sunsetFormatted)

        // Changing Hijri adjustment days must immediately update Hijri date string
        val summaryHijriPlus1 = ShiaPrayerTimeCalculator.calculateForToday(
            baseSettings.copy(hijriDateAdjustmentDays = 1),
            nowMillis = fixedNow
        )
        org.junit.Assert.assertNotEquals(summaryQum.hijriDateUrdu, summaryHijriPlus1.hijriDateUrdu)

        // 5. Settings, Bookmarks, Last-Read & Backup/Restore Verification
        val prefsRepo = UserPreferencesRepository(app)
        prefsRepo.setThemeMode(com.example.data.model.ThemeMode.DARK)
        prefsRepo.saveLastReadQuran(36, 12)
        prefsRepo.saveLastReadDua("hadith_e_kisa", "حدیثِ کساء")
        prefsRepo.toggleQuranBookmark(2, 255)
        val exportedJson = prefsRepo.exportBackupJson()
        assertTrue(exportedJson.contains("hadith_e_kisa"))
        assertTrue(prefsRepo.importBackupJson(exportedJson))
        val restoredPrefs = prefsRepo.userPreferencesFlow.firstOrNull()!!
        assertEquals(com.example.data.model.ThemeMode.DARK, restoredPrefs.themeMode)
        assertEquals(36, restoredPrefs.lastReadSurahNumber)
        assertEquals(12, restoredPrefs.lastReadAyahNumber)
        assertEquals("hadith_e_kisa", restoredPrefs.lastReadDuaId)
        assertTrue(restoredPrefs.quranBookmarks.contains("2:255"))
    }
}


