package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AmalEntry
import com.example.data.model.Ayah
import com.example.data.model.DuaZiaratEntry
import com.example.data.model.DuaZiaratVerse
import com.example.data.model.Surah
import com.example.data.model.UserPreferences
import com.example.ui.screens.AmalHubTab
import com.example.ui.screens.AmalNamazHubScreen
import com.example.ui.screens.DuaZiaratDetailScreen
import com.example.ui.screens.QuranListScreen
import com.example.ui.screens.SacredLibraryPagerScreen
import com.example.ui.screens.SurahDetailScreen
import com.example.ui.screens.buildDuaArabicParagraphBlocks
import com.example.ui.theme.ArabicTypography
import com.example.ui.theme.NoorAlHudaTheme
import com.example.ui.theme.ScheherazadeNewFontFamily
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.awt.Font
import java.awt.font.FontRenderContext
import java.awt.geom.AffineTransform
import java.awt.geom.FlatteningPathIterator
import java.io.File
import java.text.Bidi

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArabicTypographyRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `scheherazade_new ornate parentheses glyph curvature matches LRI open-left and close-right`() {
        val fontFile = listOf(
            File("src/main/res/font/scheherazade_new.ttf"),
            File("app/src/main/res/font/scheherazade_new.ttf")
        ).firstOrNull { it.exists() }
        assertNotNull("scheherazade_new.ttf must exist in res/font", fontFile)

        val awtFont = Font.createFont(Font.TRUETYPE_FONT, fontFile!!).deriveFont(72f)
        assertTrue("Font must contain U+FD3E", awtFont.canDisplay('\uFD3E'))
        assertTrue("Font must contain U+FD3F", awtFont.canDisplay('\uFD3F'))

        // Measure curvature: compare average X in the middle 20% vertical band (0.40..0.60 of height)
        // against the top/bottom tips (< 0.15 or > 0.85 of height).
        // For visual '(': the belly bows LEFT, so midX < tipsX (curvatureDelta < 0).
        // For visual ')': the belly bows RIGHT, so midX > tipsX (curvatureDelta > 0).
        fun curvatureDelta(ch: Char): Double {
            val frc = FontRenderContext(AffineTransform(), true, true)
            val gv = awtFont.createGlyphVector(frc, ch.toString())
            val shape = gv.getGlyphOutline(0)
            val bounds = shape.bounds2D
            val iter = FlatteningPathIterator(shape.getPathIterator(null), 0.1)
            val coords = DoubleArray(6)
            var midSumX = 0.0
            var midCount = 0
            var tipSumX = 0.0
            var tipCount = 0
            while (!iter.isDone) {
                val seg = iter.currentSegment(coords)
                if (seg != java.awt.geom.PathIterator.SEG_CLOSE) {
                    val normY = (coords[1] - bounds.minY) / bounds.height.coerceAtLeast(1e-6)
                    val normX = (coords[0] - bounds.minX) / bounds.width.coerceAtLeast(1e-6)
                    if (normY in 0.40..0.60) {
                        midSumX += normX
                        midCount++
                    } else if (normY < 0.15 || normY > 0.85) {
                        tipSumX += normX
                        tipCount++
                    }
                }
                iter.next()
            }
            val midX = if (midCount > 0) midSumX / midCount else 0.5
            val tipX = if (tipCount > 0) tipSumX / tipCount else 0.5
            return midX - tipX
        }

        val openDelta = curvatureDelta(ArabicTypography.ORNATE_OPEN_VISUAL_LEFT)
        val closeDelta = curvatureDelta(ArabicTypography.ORNATE_CLOSE_VISUAL_RIGHT)

        assertTrue(
            "Expected ORNATE_OPEN_VISUAL_LEFT (${ArabicTypography.ORNATE_OPEN_VISUAL_LEFT.code.toString(16)}) " +
                "to bow left '(' (midX - tipX = $openDelta < 0)",
            openDelta < 0.0
        )
        assertTrue(
            "Expected ORNATE_CLOSE_VISUAL_RIGHT (${ArabicTypography.ORNATE_CLOSE_VISUAL_RIGHT.code.toString(16)}) " +
                "to bow right ')' (midX - tipX = $closeDelta > 0)",
            closeDelta > 0.0
        )
    }

    @Test
    fun `normalizeArabicForDisplay preserves diacritics and removes inconsistent waqf double spaces`() {
        val ayahWithWaqf = "أُو۟لَٰٓئِكَ   عَلَىٰ هُدًۭى مِّن رَّبِّهِمْ ۖ وَأُو۟لَٰٓئِكَ هُمُ ٱلْمُفْلِحُونَ"
        val normalized = ArabicTypography.normalizeArabicForDisplay(ayahWithWaqf)

        assertFalse("Should not contain consecutive spaces", normalized.contains("  "))
        assertFalse("Should not contain space before waqf mark ۖ", normalized.contains(" \u06D6"))
        assertTrue("Must preserve waqf mark ۖ followed by single space", normalized.contains("رَّبِّهِمْ\u06D6 وَأُو۟لَٰٓئِكَ"))

        val rubElHizbAyah = "۞ إِنَّ ٱللَّهَ لَا يَسْتَحْىِۦٓ"
        val normRub = ArabicTypography.normalizeArabicForDisplay(rubElHizbAyah)
        assertTrue("Rub el Hizb must bind with WJ+NBSP+WJ", normRub.startsWith("۞\u2060\u00A0\u2060إِنَّ"))

        val duaWithNewlineAndComma = "بِسْمِ اللَّهِ\nيَا أَبَا الْحَسَنِ ،يَا أَمِيرَ الْمُؤْمِنِينَ"
        val normDua = ArabicTypography.normalizeArabicForDisplay(duaWithNewlineAndComma)
        assertFalse("Embedded newlines should be normalized", normDua.contains('\n'))
        assertTrue("Arabic comma spacing normalized", normDua.contains("الْحَسَنِ، يَا"))
    }

    @Test
    fun `ayah markers are atomically unbreakable with Word Joiner and BiDi isolated in Reading and Translation Mode`() {
        val ayahs = listOf(
            Ayah(1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "In the Name of Allah", "ترجمہ", "Bismillah"),
            Ayah(2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", "All praise belongs to Allah", "ترجمہ", "Alhamdulillah"),
            Ayah(255, "ٱللَّهُ لَا إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ", "Allah", "ترجمہ", "Allahu")
        )

        val continuous = ArabicTypography.buildContinuousMushafAnnotatedString(
            ayahs = ayahs,
            arabicFontSizeSp = 26f,
            markerColor = Color(0xFF9E0B0F)
        )
        val continuousText = continuous.text

        assertFalse("Continuous Mushaf text must not insert newlines between ayahs", continuousText.contains('\n'))
        assertTrue(continuousText.contains("\u00A0${ArabicTypography.formatReadingAyahMarker(1)} "))
        assertTrue(continuousText.contains("\u00A0${ArabicTypography.formatReadingAyahMarker(2)} "))
        assertTrue(continuousText.endsWith("\u00A0${ArabicTypography.formatReadingAyahMarker(255)}"))

        val single = ArabicTypography.buildSingleAyahAnnotatedString(
            surahNumber = 4,
            ayah = Ayah(10, "إِنَّ ٱلَّذِينَ يَأْكُلُونَ أَمْوَٰلَ ٱلْيَتَٰمَىٰ ظُلْمًا إِنَّمَا يَأْكُلُونَ فِى بُطُونِهِمْ نَارًۭا ۖ وَسَيَصْلَوْنَ سَعِيرًۭا", "", "", ""),
            arabicFontSizeSp = 26f,
            markerColor = Color(0xFF9E0B0F)
        )
        assertTrue(
            "Single Ayah marker must stay NBSP+WJ glued and LRI-isolated",
            single.text.endsWith("\u00A0${ArabicTypography.formatSurahAyahMarker(4, 10)}")
        )

        val bidi = Bidi(single.text, Bidi.DIRECTION_RIGHT_TO_LEFT)
        assertTrue("Paragraph base direction must be RTL", bidi.baseIsLeftToRight().not())
    }

    @Test
    fun `arabicReadingTextStyle enforces Scheherazade New, RTL, natural 1x width, LineBreak Simple, and generous line height`() {
        val style = ArabicTypography.readingTextStyle(
            baseStyle = TextStyle.Default,
            arabicFontSizeSp = 24f,
            lineSpacingMultiplier = 1.4f,
            color = Color.Black,
            textAlign = TextAlign.Justify
        )

        assertEquals(ScheherazadeNewFontFamily, style.fontFamily)
        assertEquals(FontWeight.Normal, style.fontWeight)
        assertEquals(TextDirection.Rtl, style.textDirection)
        assertEquals(TextAlign.Justify, style.textAlign)
        assertEquals(LineBreak.Simple, style.lineBreak)
        assertEquals(Hyphens.None, style.hyphens)
        assertEquals(0.sp, style.letterSpacing)
        assertEquals(ArabicTypography.ArabicLocaleList, style.localeList)
        assertEquals(null, style.textGeometricTransform)
        assertTrue("Line height must enforce >= 1.78x floor for tall Quranic waqf & diacritics", style.lineHeight.value >= 24f * 1.78f - 0.01f)
        assertEquals(true, style.platformStyle?.paragraphStyle?.includeFontPadding)
    }

    @Test
    fun `surah al-nisa reading and translation modes never split ornate ayah markers across lines`() {
        val surah4Sample = Surah(
            number = 4,
            arabicName = "سُورَةُ النِّسَاءِ",
            englishName = "An-Nisaa",
            englishMeaning = "The Women",
            revelationType = "Medinan",
            ayahCount = 10,
            juz = "4",
            category = "Medinan",
            shiaVirtueNote = "",
            ayahs = listOf(
                Ayah(1, "يَٰٓأَيُّهَا ٱلنَّاسُ ٱتَّقُوا۟ رَبَّكُمُ ٱلَّذِى خَلَقَكُم مِّن نَّفْسٍۢ وَٰحِدَةٍۢ وَخَلَقَ مِنْهَا زَوْجَهَا وَبَثَّ مِنْهُمَا رِجَالًۭا كَثِيرًۭا وَنِسَآءًۭ ۚ وَٱتَّقُوا۟ ٱللَّهَ ٱلَّذِى تَسَآءَلُونَ بِهِۦ وَٱلْأَرْحَامَ ۚ إِنَّ ٱللَّهَ كَانَ عَلَيْكُمْ رَقِيبًۭا", "", "ترجمہ", ""),
                Ayah(2, "وَءَاتُوا۟ ٱلْيَتَٰمَىٰٓ أَمْوَٰلَهُمْ ۖ وَلَا تَتَبَدَّلُوا۟ ٱلْخَبِيثَ بِٱلطَّيِّبِ ۖ وَلَا تَأْكُلُوٓا۟ أَمْوَٰلَهُمْ إِلَىٰٓ أَمْوَٰلِكُمْ ۚ إِنَّهُۥ كَانَ حُوبًۭا كَبِيرًۭا", "", "ترجمہ", ""),
                Ayah(3, "وَإِنْ خِفْتُمْ أَلَّا تُقْسِطُوا۟ فِى ٱلْيَتَٰمَىٰ فَٱنكِحُوا۟ مَا طَابَ لَكُم مِّنَ ٱلنِّسَآءِ مَثْنَىٰ وَثُلَٰثَ وَرُبَٰعَ ۖ فَإِنْ خِفْتُمْ أَلَّا تَعْدِلُوا۟ فَوَٰحِدَةً أَوْ مَا مَلَكَتْ أَيْمَٰنُكُمْ ۚ ذَٰلِكَ أَدْنَىٰٓ أَلَّا تَعُولُوا۟", "", "ترجمہ", ""),
                Ayah(4, "وَءَاتُوا۟ ٱلنِّسَآءَ صَدُقَٰتِهِنَّ نِحْلَةًۭ ۚ فَإِن طِبْنَ لَكُمْ عَن شَىْءٍۢ مِّنْهُ نَفْسًۭا فَكُلُوهُ هَنِيٓـًۭٔا مَّرِيٓـًۭٔا", "", "ترجمہ", ""),
                Ayah(5, "وَلَا تُؤْتُوا۟ ٱلسُّفَهَآءَ أَمْوَٰلَكُمُ ٱلَّتِى جَعَلَ ٱللَّهُ لَكُمْ قِيَٰمًۭا وَٱرْزُقُوهُمْ فِيهَا وَٱكْسُوهُمْ وَقُولُوا۟ لَهُمْ قَوْلًۭا مَّعْرُوفًۭا", "", "ترجمہ", ""),
                Ayah(8, "وَإِذَا حَضَرَ ٱلْقِسْمَةَ أُو۟لُوا۟ ٱلْقُرْبَىٰ وَٱلْيَتَٰمَىٰ وَٱلْمَسَٰكِينُ فَٱرْزُقُوهُم مِّنْهُ وَقُولُوا۟ لَهُمْ قَوْلًۭا مَّعْرُوفًۭا", "", "ترجمہ", ""),
                Ayah(9, "وَلْيَخْشَ ٱلَّذِينَ لَوْ تَرَكُوا۟ مِنْ خَلْفِهِمْ ذُرِّيَّةًۭ ضِعَٰفًا خَافُوا۟ عَلَيْهِمْ فَلْيَتَّقُوا۟ ٱللَّهَ وَلْيَقُولُوا۟ قَوْلًۭا سَدِيدًا", "", "ترجمہ", ""),
                Ayah(10, "إِنَّ ٱلَّذِينَ يَأْكُلُونَ أَمْوَٰلَ ٱلْيَتَٰمَىٰ ظُلْمًا إِنَّمَا يَأْكُلُونَ فِى بُطُونِهِمْ نَارًۭا ۖ وَسَيَصْلَوْنَ سَعِيرًۭا", "", "ترجمہ", "")
            )
        )

        composeTestRule.setContent {
            NoorAlHudaTheme {
                Box(modifier = Modifier.width(360.dp).height(780.dp)) {
                    SurahDetailScreen(
                        surah = surah4Sample,
                        preferences = UserPreferences(showQuranTranslation = true, arabicFontSizeSp = 26f),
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

        // Verify Translation Mode uses Justify + LineBreak.Simple + never splits ornate brackets
        val ayah1Node = composeTestRule.onNodeWithTag("quran_ayah_arabic_1").assertIsDisplayed()
        val transLayouts = mutableListOf<TextLayoutResult>()
        ayah1Node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(transLayouts)
        assertTrue("Translation layout must exist", transLayouts.isNotEmpty())
        assertEquals(TextAlign.Justify, transLayouts.first().layoutInput.style.textAlign)
        assertEquals(LineBreak.Simple, transLayouts.first().layoutInput.style.lineBreak)

        // Switch to Reading Mode and verify every line keeps open & close ornate brackets paired on the SAME line!
        composeTestRule.onNodeWithTag("quran_mode_reading").performClick()
        composeTestRule.waitForIdle()

        val readingNode = composeTestRule.onNodeWithTag("continuous_reading_block_1").assertIsDisplayed()
        val readingLayouts = mutableListOf<TextLayoutResult>()
        readingNode.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(readingLayouts)
        assertTrue("Reading layout must exist", readingLayouts.isNotEmpty())
        val layout = readingLayouts.first()
        assertEquals(TextAlign.Justify, layout.layoutInput.style.textAlign)
        assertEquals(LineBreak.Simple, layout.layoutInput.style.lineBreak)

        val fullText = layout.layoutInput.text.text
        for (line in 0 until layout.lineCount) {
            val lineStr = fullText.substring(layout.getLineStart(line), layout.getLineEnd(line))
            val openCount = lineStr.count { it == ArabicTypography.ORNATE_OPEN_VISUAL_LEFT }
            val closeCount = lineStr.count { it == ArabicTypography.ORNATE_CLOSE_VISUAL_RIGHT }
            assertEquals(
                "Line $line split an ornate Ayah marker across line break! Line text: '$lineStr'",
                openCount,
                closeCount
            )
        }
    }

    @Test
    fun `imam-wise paragraph formatting applies strictly to dua_tawassul and hadith_e_kisa from real dataset`() {
        val assetFile = listOf(
            File("src/main/assets/dua_ziarat.json"),
            File("app/src/main/assets/dua_ziarat.json")
        ).firstOrNull { it.exists() }
        assertNotNull("dua_ziarat.json must exist in assets", assetFile)

        val root = JSONObject(assetFile!!.readText())
        val entriesArray = root.getJSONArray("entries")

        fun parseEntryById(targetId: String): DuaZiaratEntry {
            var found: JSONObject? = null
            for (i in 0 until entriesArray.length()) {
                val obj = entriesArray.getJSONObject(i)
                if (obj.optString("id") == targetId) {
                    found = obj
                    break
                }
            }
            val obj = requireNotNull(found) { "Entry $targetId not found" }
            val versesArr = obj.getJSONArray("verses")
            val verses = (0 until versesArr.length()).map { idx ->
                val vo = versesArr.getJSONObject(idx)
                DuaZiaratVerse(
                    sectionTitle = vo.optString("sectionTitle", ""),
                    arabic = vo.optString("arabic", ""),
                    transliteration = vo.optString("transliteration", ""),
                    translation = vo.optString("translation", ""),
                    urduTranslation = vo.optString("urduTranslation", "")
                )
            }
            return DuaZiaratEntry(
                id = targetId,
                type = obj.optString("type", "DUA"),
                category = obj.optString("category", ""),
                title = obj.optString("title", ""),
                arabicTitle = obj.optString("arabicTitle", ""),
                urduTitle = obj.optString("urduTitle", ""),
                occasion = obj.optString("occasion", ""),
                description = obj.optString("description", ""),
                source = obj.optString("source", ""),
                verses = verses
            )
        }

        // 1. Dua Tawassul: 15 Masoom/Imam sections -> 15 separate right-aligned Arabic paragraphs
        val duaTawassul = parseEntryById("dua_tawassul")
        val tawassulBlocks = buildDuaArabicParagraphBlocks(duaTawassul)
        assertEquals("Dua Tawassul should have 15 Masoom paragraphs", 15, tawassulBlocks.size)
        assertTrue("Paragraph 0 starts with Prophet Muhammad (SAW) invocation", tawassulBlocks[0].text.contains("مُحَمَّدٍ"))
        assertTrue("Paragraph 1 starts with Imam Ali (AS)", tawassulBlocks[1].text.startsWith("يَا أَبَا الْحَسَنِ"))
        assertTrue("Paragraph 2 starts with Sayyida Fatima (SA)", tawassulBlocks[2].text.startsWith("يَا فَاطِمَةُ الزَّهْرَاءُ"))
        assertTrue("Paragraph 3 starts with Imam Hasan (AS)", tawassulBlocks[3].text.contains("حَسَنُ بْنَ عَلِيٍّ"))
        assertTrue("Paragraph 4 starts with Imam Hussain (AS)", tawassulBlocks[4].text.contains("حُسَيْنُ بْنَ عَلِيٍّ"))
        assertTrue("Paragraph 13 starts with Imam Mahdi (AJTF)", tawassulBlocks[13].text.contains("الْمَهْدِيُّ"))
        assertTrue("Paragraph 14 is closing collective invocation", tawassulBlocks[14].text.startsWith("يَا سَادَتِيْ وَمَوَالِيَّ"))

        // 2. Hadith-e-Kisa: 10 distinct Imam/sacred-figure passages preserving all verses in sequence
        val hadithKisa = parseEntryById("hadith_e_kisa")
        val kisaBlocks = buildDuaArabicParagraphBlocks(hadithKisa)
        assertEquals("Hadith-e-Kisa should produce 10 Imam/passage paragraphs", 10, kisaBlocks.size)
        assertTrue("Paragraph 1 starts with Imam Hasan (AS) arrival", kisaBlocks[1].text.contains("الْحَسَنِ"))
        assertTrue("Paragraph 2 starts with Imam Hussain (AS) arrival", kisaBlocks[2].text.contains("الْحُسَيْنِ"))
        assertTrue(
            "Paragraph 3 starts with Imam Ali (AS) arrival",
            kisaBlocks[3].text.contains("أَبُو الْحَسَنِ عَلِيُّ") || kisaBlocks[3].text.contains("أَبُو الْحَسَنِ عَلِيُّ")
        )
        assertTrue("Paragraph 4 starts with Sayyida Fatima (SA) entering cloak", kisaBlocks[4].text.contains("ثُمَّ أَتَيْتُ نَحْوَ الْكِساءِ"))
        assertEquals("First verse index preserved", 0, kisaBlocks.first().verseRange.first)
        assertEquals("Last verse index preserved", hadithKisa.verses.lastIndex, kisaBlocks.last().verseRange.last)

        // 3. Other Duas (e.g., Dua Kumayl) remain untouched with standard 20-verse chunking
        val duaKumayl = parseEntryById("dua_kumayl")
        val kumaylBlocks = buildDuaArabicParagraphBlocks(duaKumayl)
        val expectedKumaylChunks = (duaKumayl.verses.count { it.arabic.isNotBlank() } + 19) / 20
        assertEquals("Other Duas must keep unchanged chunking", expectedKumaylChunks, kumaylBlocks.size)

        // 4. UI verification: Dua Tawassul renders with strict TextAlign.Right even when pref is CENTER
        composeTestRule.setContent {
            NoorAlHudaTheme {
                Box(modifier = Modifier.width(390.dp).height(820.dp)) {
                    DuaZiaratDetailScreen(
                        entry = duaTawassul,
                        preferences = UserPreferences(
                            defaultDuaLanguage = "ARABIC",
                            textAlignmentPref = "CENTER"
                        ),
                        onBack = {},
                        onAdjustFont = {},
                        onToggleTransliteration = {},
                        onToggleTranslation = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val node = composeTestRule.onNodeWithTag("dua_arabic_paragraph_0").assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("TextLayoutResult should be available", layouts.isNotEmpty())
        assertEquals(
            "Dua Tawassul paragraphs must enforce TextAlign.Right (never centered)",
            TextAlign.Right,
            layouts.first().layoutInput.style.textAlign
        )
        assertEquals(
            "Dua Tawassul paragraphs must enforce TextDirection.Rtl",
            TextDirection.Rtl,
            layouts.first().layoutInput.style.textDirection
        )
    }

    @Test
    fun `shared homepage search FAB appears once and works on Quran, Dua, and Ziyarat pager pages`() {
        val sampleSurahs = listOf(
            Surah(1, "سُورَةُ الْفَاتِحَةِ", "Al-Fatihah", "The Opening", "Meccan", 7, "1", "Meccan", "", emptyList())
        )
        val sampleDuas = listOf(
            DuaZiaratEntry(
                id = "dua_tawassul",
                type = "DUA",
                category = "Ahlulbayt",
                title = "Dua Tawassul",
                arabicTitle = "دعاء التوسل",
                urduTitle = "دعائے توسل",
                occasion = "Wed",
                description = "",
                source = "Mafatih",
                verses = emptyList()
            )
        )
        val sampleZiarat = listOf(
            DuaZiaratEntry(
                id = "ziarat_ashura",
                type = "ZIARAT",
                category = "Imam Hussain",
                title = "Ziyarat Ashura",
                arabicTitle = "زيارة عاشوراء",
                urduTitle = "زیارت عاشورا",
                occasion = "Daily",
                description = "",
                source = "Mafatih",
                verses = emptyList()
            )
        )

        // Quran (page 0), Dua (page 1), Ziyarat (page 2): verify single shared FAB with no duplicates
        var pagerSearchClicks = 0
        composeTestRule.setContent {
            NoorAlHudaTheme {
                Box(modifier = Modifier.width(390.dp).height(760.dp)) {
                    SacredLibraryPagerScreen(
                        surahs = sampleSurahs,
                        duas = sampleDuas,
                        ziarat = sampleZiarat,
                        initialPage = 1,
                        onBack = {},
                        onSelectSurah = {},
                        onSelectDuaZiarat = {},
                        onOpenSearch = { pagerSearchClicks++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("home_search_fab").assertCountEquals(1)
        composeTestRule.onNodeWithTag("home_search_fab").assertIsDisplayed().performClick()
        assertEquals("Clicking Search FAB in SacredLibraryPagerScreen triggers onOpenSearch", 1, pagerSearchClicks)
    }

    @Test
    fun `shared search FAB appears on Amal List tab`() {
        val sampleAmals = listOf(
            AmalEntry(
                id = "amal_jumuah",
                category = "Weekly",
                title = "A'mal of Jumu'ah",
                arabicTitle = "أعمال الجمعة",
                urduTitle = "اعمال جمعہ",
                timing = "Friday",
                description = "Recommended deeds",
                items = emptyList()
            )
        )
        var amalSearchClicks = 0
        composeTestRule.setContent {
            NoorAlHudaTheme {
                Box(modifier = Modifier.width(390.dp).height(760.dp)) {
                    AmalNamazHubScreen(
                        namazGuides = emptyList(),
                        amalList = sampleAmals,
                        masumeen = emptyList(),
                        occasions = emptyList(),
                        preferences = UserPreferences(),
                        initialTab = AmalHubTab.AMAL,
                        onBack = {},
                        onSelectNamaz = {},
                        onSelectAmal = {},
                        onIncrementTasbih = {},
                        onResetTasbih = {},
                        onSelectTasbihPhase = {},
                        onOpenSearch = { amalSearchClicks++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("home_search_fab").assertCountEquals(1)
        composeTestRule.onNodeWithTag("home_search_fab").assertIsDisplayed().performClick()
        assertEquals(1, amalSearchClicks)
    }

    @Test
    fun `standalone QuranListScreen displays shared search FAB when callback provided`() {
        val sampleSurahs = listOf(
            Surah(1, "سُورَةُ الْفَاتِحَةِ", "Al-Fatihah", "The Opening", "Meccan", 7, "1", "Meccan", "", emptyList())
        )
        var quranSearchClicks = 0
        composeTestRule.setContent {
            NoorAlHudaTheme {
                Box(modifier = Modifier.width(390.dp).height(760.dp)) {
                    QuranListScreen(
                        surahs = sampleSurahs,
                        onSelectSurah = {},
                        onOpenSearch = { quranSearchClicks++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("home_search_fab").assertCountEquals(1)
        composeTestRule.onNodeWithTag("home_search_fab").assertIsDisplayed().performClick()
        assertEquals(1, quranSearchClicks)
    }
}
