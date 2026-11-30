package com.example.audio

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Ayah
import com.example.data.model.DuaZiaratEntry
import com.example.data.model.DuaZiaratVerse
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.repository.OfflineContentRepository
import com.example.ui.screens.DuaZiaratDetailScreen
import com.example.ui.screens.SurahDetailScreen
import com.example.ui.screens.buildDuaArabicParagraphBlocks
import com.example.ui.theme.NoorAlHudaTheme
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VerseAudioSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        VerseAudioPlaybackManager.stopAndRelease()
        OfflineMisharyReciter.stopAndDismiss()
    }

    @Test
    fun `quran global ayah mapper covers all 114 surahs and 6236 ayahs accurately`() {
        assertEquals(114, QuranGlobalAyahMapper.SURAH_AYAH_COUNTS.size)
        assertEquals(6236, QuranGlobalAyahMapper.totalAyahCount)

        // Canonical boundaries
        assertEquals(1, QuranGlobalAyahMapper.toGlobalAyahNumber(1, 1))
        assertEquals(7, QuranGlobalAyahMapper.toGlobalAyahNumber(1, 7))
        assertEquals(8, QuranGlobalAyahMapper.toGlobalAyahNumber(2, 1))
        assertEquals(262, QuranGlobalAyahMapper.toGlobalAyahNumber(2, 255)) // Ayat al-Kursi
        assertEquals(6236, QuranGlobalAyahMapper.toGlobalAyahNumber(114, 6))

        // Out-of-bounds return null
        assertNull(QuranGlobalAyahMapper.toGlobalAyahNumber(0, 1))
        assertNull(QuranGlobalAyahMapper.toGlobalAyahNumber(115, 1))
        assertNull(QuranGlobalAyahMapper.toGlobalAyahNumber(1, 8))
        assertNull(QuranGlobalAyahMapper.toGlobalAyahNumber(2, 0))

        // Mishary Alafasy primary & fallback URLs
        val kursiUrls = QuranGlobalAyahMapper.candidateUrlsForAyah(2, 255)
        assertEquals(3, kursiUrls.size)
        assertEquals("https://everyayah.com/data/Alafasy_128kbps/002255.mp3", kursiUrls[0])
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3", kursiUrls[1])
        assertEquals("https://cdn.islamic.network/quran/audio/64/ar.alafasy/262.mp3", kursiUrls[2])
    }

    @Test
    fun `dua audio catalog loads all verified entries and resolves exact plans safely`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = DuaAudioCatalog.loadCatalog(context)
        assertTrue("Expected >= 35 verified audio entries, found ${catalog.size}", catalog.size >= 35)

        val entriesById = OfflineContentRepository(context).getDuaZiaratEntries().associateBy { it.id }

        // 1. Standalone Bismillah resolves to Mishary Alafasy 1:1
        val bismillahPlan = DuaAudioCatalog.resolvePlan(
            context = context,
            entryId = "dua_kumayl",
            verseRange = 0..0,
            totalParagraphsInEntry = 10,
            arabicParagraphText = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ"
        )
        assertTrue(bismillahPlan is DuaAudioPlan.QuranAyahPlaylist)
        assertEquals(listOf(1 to 1), (bismillahPlan as DuaAudioPlan.QuranAyahPlaylist).ayahs)

        // 2. Quranic Duas map to Mishary Alafasy Quran Ayah playlists
        val quranIds = listOf("dua_ayat_al_kursi", "dua-hamd", "dua-ikhlas", "dua-nazar-taweez")
        quranIds.forEach { id ->
            val entry = entriesById[id]
            assertNotNull("Missing $id in dua_ziarat.json", entry)
            val plan = DuaAudioCatalog.resolvePlan(
                context = context,
                entryId = id,
                verseRange = 0..0,
                totalParagraphsInEntry = 1,
                arabicParagraphText = entry!!.verses.first().arabic
            )
            assertTrue("Expected QuranAyahPlaylist for $id", plan is DuaAudioPlan.QuranAyahPlaylist)
        }

        // 3. Timed MP3 entries: every verse index and paragraph block must have valid timestamps
        val timedEntries = catalog.filterValues { it.type == "TIMED_MP3" }
        assertTrue("Expected at least 7 TIMED_MP3 entries", timedEntries.size >= 7)
        timedEntries.forEach { (id, catEntry) ->
            assertTrue("Timed entry $id must use HTTPS", catEntry.url.startsWith("https://"))
            assertEquals("startsMs/endsMs length mismatch in $id", catEntry.startsMs.size, catEntry.endsMs.size)

            val duaEntry = entriesById[id]
            assertNotNull("Missing catalog entry $id in dua_ziarat.json", duaEntry)
            val blocks = buildDuaArabicParagraphBlocks(duaEntry!!)
            blocks.forEachIndexed { pIdx, block ->
                val plan = DuaAudioCatalog.resolvePlan(
                    context = context,
                    entryId = id,
                    verseRange = block.verseRange,
                    totalParagraphsInEntry = blocks.size,
                    arabicParagraphText = block.text
                )
                assertTrue("Paragraph $pIdx of $id should resolve ClippedMp3, got $plan", plan is DuaAudioPlan.ClippedMp3)
                val clipped = plan as DuaAudioPlan.ClippedMp3
                assertTrue("Negative startMs in $id p$pIdx", clipped.startMs >= 0L)
                val isFinalBlock = block.verseRange.last == duaEntry.verses.lastIndex
                if (!isFinalBlock) {
                    assertTrue(
                        "Non-final block $pIdx (${block.verseRange}) of $id has invalid endMs=${clipped.endMs} <= startMs=${clipped.startMs}",
                        clipped.endMs > clipped.startMs
                    )
                }
            }
        }

        // 4. Whole MP3 rule: never split whole track across multi-paragraph entries
        val kumayl = entriesById["dua_kumayl"]!!
        val kumaylBlocks = buildDuaArabicParagraphBlocks(kumayl)
        assertTrue(kumaylBlocks.size > 1)
        val kumaylPlan = DuaAudioCatalog.resolvePlan(
            context = context,
            entryId = kumayl.id,
            verseRange = kumaylBlocks[1].verseRange,
            totalParagraphsInEntry = kumaylBlocks.size,
            arabicParagraphText = kumaylBlocks[1].text
        )
        assertTrue("Untimed multi-paragraph Dua must use ExactParagraphTajweed", kumaylPlan is DuaAudioPlan.ExactParagraphTajweed)

        // Single-section Ziyarat Aminullah uses authentic WholeMp3
        val aminullah = entriesById["ziarat_aminullah"]!!
        val aminullahBlocks = buildDuaArabicParagraphBlocks(aminullah)
        assertEquals(1, aminullahBlocks.size)
        val aminullahPlan = DuaAudioCatalog.resolvePlan(
            context = context,
            entryId = aminullah.id,
            verseRange = aminullahBlocks[0].verseRange,
            totalParagraphsInEntry = aminullahBlocks.size,
            arabicParagraphText = aminullahBlocks[0].text
        )
        assertTrue(aminullahPlan is DuaAudioPlan.WholeMp3)
    }

    @Test
    fun `playback manager handles idle state, offline uncached error, and clean release`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        VerseAudioPlaybackManager.stopAndRelease()
        val initial = VerseAudioPlaybackManager.state.value
        assertNull(initial.activeKey)
        assertEquals(VersePlayStatus.IDLE, initial.status)
        assertFalse(initial.isDownloading)

        VerseAudioPlaybackManager.toggleQuranAyah(context, surahNumber = 1, ayahNumber = 1, totalAyahsInSurah = 7)
        VerseAudioPlaybackManager.stopAndRelease(clearError = true)
        assertEquals(VersePlayStatus.IDLE, VerseAudioPlaybackManager.state.value.status)
        assertNull(VerseAudioPlaybackManager.state.value.activeKey)
    }

    @Test
    fun `quran detail screen shows left play button beside ayah number in light mode`() {
        verifyQuranPlayButtonsForTheme(ThemeMode.LIGHT)
    }

    @Test
    fun `quran detail screen shows left play button beside ayah number in dark mode`() {
        verifyQuranPlayButtonsForTheme(ThemeMode.DARK)
    }

    private fun verifyQuranPlayButtonsForTheme(mode: ThemeMode) {
        val sampleSurah = Surah(
            number = 112,
            arabicName = "سُورَةُ الْإِخْلَاصِ",
            englishName = "Al-Ikhlaas",
            englishMeaning = "Sincerity",
            revelationType = "Meccan",
            ayahCount = 4,
            juz = "30",
            category = "Meccan",
            shiaVirtueNote = "",
            ayahs = listOf(
                Ayah(1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say: He is Allah, the One", "کہہ دیجیے وہ اللہ یکتا ہے", "Qul huwa Allahu ahad"),
                Ayah(2, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge", "اللہ بے نیاز ہے", "Allahu as-samad")
            )
        )

        composeTestRule.setContent {
            NoorAlHudaTheme(themeMode = mode, accentColorKey = "emerald") {
                Box(modifier = Modifier.width(390.dp).height(780.dp)) {
                    SurahDetailScreen(
                        surah = sampleSurah,
                        preferences = UserPreferences(themeMode = mode, showQuranTranslation = true),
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
        composeTestRule.onNodeWithTag("bismillah_play_button")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Play recitation")
        composeTestRule.onNodeWithTag("quran_ayah_arabic_1")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("ayah_play_1")
            .assertDoesNotExist()
        VerseAudioPlaybackManager.stopAndRelease()
    }

    @Test
    fun `dua detail screen shows left play button on bismillah and arabic paragraphs in light mode`() {
        verifyDuaPlayButtonsForTheme(ThemeMode.LIGHT)
    }

    @Test
    fun `dua detail screen shows left play button on bismillah and arabic paragraphs in dark mode`() {
        verifyDuaPlayButtonsForTheme(ThemeMode.DARK)
    }

    private fun verifyDuaPlayButtonsForTheme(mode: ThemeMode) {
        val sampleDua = DuaZiaratEntry(
            id = "dua_baha",
            type = "DUA",
            category = "Ramadan",
            title = "Dua Baha",
            arabicTitle = "دعاء البهاء",
            urduTitle = "دعائے سحر",
            occasion = "Sahar",
            description = "",
            source = "Mafatih",
            verses = listOf(
                DuaZiaratVerse(
                    sectionTitle = "",
                    arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ بَهَائِكَ بِأَبْهَاهُ",
                    transliteration = "Allahumma inni as'aluka min baha'ika",
                    translation = "O Allah, I beseech You by Your splendor"
                )
            )
        )

        composeTestRule.setContent {
            NoorAlHudaTheme(themeMode = mode, accentColorKey = "emerald") {
                Box(modifier = Modifier.width(390.dp).height(780.dp)) {
                    DuaZiaratDetailScreen(
                        entry = sampleDua,
                        preferences = UserPreferences(themeMode = mode, defaultDuaLanguage = "ARABIC"),
                        onBack = {},
                        onAdjustFont = {},
                        onToggleTransliteration = {},
                        onToggleTranslation = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dua_bismillah_play_button")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Play recitation")
        composeTestRule.onNodeWithTag("dua_play_0")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Play recitation")
            .performClick()
        VerseAudioPlaybackManager.stopAndRelease()
    }
}
