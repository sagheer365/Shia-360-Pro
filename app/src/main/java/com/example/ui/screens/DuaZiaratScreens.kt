package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.LazyColumnScrollProgressBar
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.DuaAudioCatalog
import com.example.audio.OfflineMisharyReciter
import com.example.audio.QuranGlobalAyahMapper
import com.example.audio.TtsVoiceGender
import com.example.audio.VerseAudioPlaybackManager
import com.example.audio.VersePlayStatus
import com.example.ui.components.CompactVersePlayButton
import com.example.ui.components.MushafJustifiedArabicText
import com.example.ui.components.buildMushafTextModel
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.LazyListScope
import com.example.data.model.DuaZiaratEntry
import com.example.data.model.PageTransitionStyle
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.repository.DuaStructuredUrduTranslation
import com.example.data.repository.DuaUrduTranslationRepository
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.PullUpNextContainer
import com.example.ui.components.UniversalSearchFab
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
import com.example.ui.components.bookPageTurnEffect
import com.example.ui.theme.ArabicTypography
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.containsUrduScript

private val DUA_PRIORITY_ORDER = listOf(
    "dua_kumayl",
    "dua_tawassul",
    "dua_abu_hamza_thumali",
    "dua_arafah",
    "dua_sabah",
    "dua_nudba",
    "dua_iftitah",
    "dua_faraj",
    "dua_ahad",
    "hadith_e_kisa",
    "dua_simaat",
    "dua_mashlool",
    "dua_mujeer",
    "dua_jawshan_kabeer",
    "dua_asharat",
    "dua_yastashir",
    "dua_baha",
    "dua_nazar_bad_quran_qalam",
    "dua_nazar_bad_imam_sadiq",
    "dua_nazar_bad_hasan_hussain",
    "dua_nazar_bad_ruqyah_jibrail",
    "dua_nazar_bad_mashallah",
    "dua_nazar_bad_barakat",
    "dua_nazar_bad_har_bard",
    "dua-nazar-taweez",
    "dua-surah-nas",
    "dua_protection",
    "dua_kalimat_tammah_protection",
    "dua_bismillah_la_yadurru",
    "dua_hifazat_shash_jihat",
    "dua_hifazat_nafs_shaytan"
)

private val ZIARAT_PRIORITY_ORDER = listOf(
    "ziarat_ashura",
    "ziarat_waritha",
    "ziarat_arbaeen",
    "ziarat_aminullah",
    "ziarat_ale_yasin",
    "ziarat_jamia_kabeera",
    "ziarat_nahiya",
    "ziarat_hazrat_abbas"
)

fun sortDuasByPriority(duas: List<DuaZiaratEntry>): List<DuaZiaratEntry> =
    duas.sortedWith(
        compareBy { entry ->
            val idx = DUA_PRIORITY_ORDER.indexOf(entry.id)
            if (idx == -1) Int.MAX_VALUE else idx
        }
    )

fun sortZiaratByPriority(ziarat: List<DuaZiaratEntry>): List<DuaZiaratEntry> =
    ziarat.sortedWith(
        compareBy { entry ->
            val idx = ZIARAT_PRIORITY_ORDER.indexOf(entry.id)
            if (idx == -1) Int.MAX_VALUE else idx
        }
    )

fun duaZiaratNextDisplayTitle(entry: DuaZiaratEntry): String {
    val ur = urduDisplayTitleFor(entry)
    val en = englishDisplayTitleFor(entry)
    return if (ur.isNotBlank() && en.isNotBlank()) "$ur • $en" else ur.ifBlank { en }
}

private fun urduDisplayTitleFor(entry: DuaZiaratEntry): String = when (entry.id) {
    // Duas matching the attached screenshot in Jameel Noori Nastaliq
    "dua_kumayl" -> "دُعائے کمیل"
    "dua_tawassul" -> "دُعائے توسل"
    "dua_abu_hamza_thumali" -> "دُعائے ابو حمزہ ثمالی"
    "dua_arafah" -> "دُعائے عرفہ"
    "dua_sabah" -> "دُعائے صباح"
    "dua_nudba" -> "دُعائے ندبہ"
    "dua_iftitah" -> "دُعائے افتتاح"
    "dua_faraj" -> "دُعائے فرج"
    "dua_ahad" -> "دُعائے عہد"
    "hadith_e_kisa" -> "حدیثِ کساء"
    "dua_simaat" -> "دُعائے سمات"
    "dua_asharat" -> "دُعائے عشرات"
    "dua_mashlool" -> "دُعائے مشلول"
    "dua_jawshan_kabeer" -> "دُعائے جوشن کبیر"
    "dua_mujeer" -> "دُعائے مجیر"
    "dua_yastashir" -> "دُعائے یستشیر"
    "dua_baha" -> "دُعائے بہاء (سحر)"
    "dua_noor" -> "دُعائے نور"
    "dua_tawfeeq_taat" -> "دُعائے توفیقِ طاعت"
    "dua_ayat_al_kursi" -> "آیت الکرسی"
    "dua_hazin" -> "دُعائے حزین"
    "dua_nad_e_ali" -> "دُعائے نادِ علیؑ"
    "dua_safar" -> "دُعائے سفر"
    "dua_mafzai" -> "دُعائے مفزعی"
    "dua_sanamay_quraish" -> "دُعائے صنمی قریش"
    "dua_istighasa_mahdi" -> "استغاثہ امامِ زمانہؑ"

    // Ziyaraat in Jameel Noori Nastaliq
    "ziarat_ashura" -> "زیارتِ عاشورا"
    "ziarat_waritha" -> "زیارتِ وارثہ"
    "ziarat_arbaeen" -> "زیارتِ اربعین"
    "ziarat_aminullah" -> "زیارتِ امین اللہ"
    "ziarat_ale_yasin" -> "زیارتِ آلِ یاسین"
    "ziarat_jamia_kabeera" -> "زیارتِ جامعہ کبیرہ"
    "ziarat_nahiya" -> "زیارتِ ناحیہ مقدسہ"
    "ziarat_hazrat_abbas" -> "زیارتِ حضرت عباسؑ"
    "ziarat_imam_asr_fajr" -> "زیارتِ امامِ عصرؑ"
    "ziarat_fatima_zahra" -> "زیارتِ سیدہ فاطمہ زہراؑ"
    "ziarat_prophet_madinah" -> "زیارتِ رسولِ خداﷺ"
    "ziarat_lady_khadija" -> "زیارتِ سیدہ خدیجہؑ"
    "ziarat_imam_ali_21_ramadan" -> "زیارتِ امیرالمومنینؑ (21 رمضان)"
    "ziarat_umm_ul_baneen" -> "زیارتِ ام البنینؑ"
    "ziarat_imam_hussain_arafah" -> "زیارتِ امام حسینؑ (روزِ عرفہ)"
    "ziarat_imam_hussain_rajab_shaban" -> "زیارتِ امام حسینؑ (رجب و شعبان)"
    "ziarat_imam_hussain_15_shaban" -> "زیارتِ امام حسینؑ (15 شعبان)"
    "ziarat_imam_musa_kadhim" -> "زیارتِ امام موسیٰ کاظمؑ"
    "ziarat_imam_reza" -> "زیارتِ امام علی رضاؑ"
    "ziarat_imam_jawad" -> "زیارتِ امام محمد تقی الجوادؑ"
    "ziarat_imam_sadiq" -> "زیارتِ امام جعفر صادقؑ"
    "ziarat_muslim_ibn_aqeel_hani" -> "زیارتِ مسلم بن عقیلؑ و ہانیؓ"
    "ziarat_masuma_qom" -> "زیارتِ فاطمہ معصومہ قمؑ"
    "ziarat_ibrahim_al_mujab" -> "زیارتِ ابراہیم المجابؒ"
    "ziarat_ahl_al_quboor" -> "زیارتِ اہلِ قبور"
    "ziarat_saturday_prophet" -> "زیارتِ روزِ ہفتہ (رسولِ خداﷺ)"
    "ziarat_sunday_ali" -> "زیارتِ روزِ اتوار (امام علیؑ)"
    "ziarat_sunday_fatima" -> "زیارتِ روزِ اتوار (سیدہ فاطمہؑ)"
    "ziarat_monday_hasan" -> "زیارتِ روزِ پیر (امام حسنؑ)"
    "ziarat_monday_hussain" -> "زیارتِ روزِ پیر (امام حسینؑ)"
    "ziarat_tuesday" -> "زیارتِ روزِ منگل (ائمہ بقیعؑ)"
    "ziarat_wednesday" -> "زیارتِ روزِ بدھ (ائمہ کاظمین و مشہدؑ)"
    "ziarat_thursday" -> "زیارتِ روزِ جمعرات (امام حسن عسکریؑ)"
    "ziarat_friday" -> "زیارتِ روزِ جمعہ (امام زمانہؑ)"
    else -> entry.urduTitle.ifBlank { entry.arabicTitle }
}

private fun detailHeaderTitleFor(entry: DuaZiaratEntry): String = when (entry.id) {
    "dua_tawassul" -> "دُعَاءِ تَوسّل"
    "dua_kumayl" -> "دُعَاءِ كُمَيْل"
    "dua_abu_hamza_thumali" -> "دُعَاءِ أَبِي حَمْزَةَ الثُّمَالِي"
    "dua_arafah" -> "دُعَاءِ عَرَفَة"
    "dua_sabah" -> "دُعَاءِ الصَّبَاح"
    "dua_nudba" -> "دُعَاءِ النُّدْبَة"
    "dua_iftitah" -> "دُعَاءِ الِافْتِتَاح"
    else -> if (entry.arabicTitle.isNotBlank()) entry.arabicTitle else urduDisplayTitleFor(entry)
}

private fun englishDisplayTitleFor(entry: DuaZiaratEntry): String = when (entry.id) {
    "dua_kumayl" -> "Dua Kumayl"
    "dua_tawassul" -> "Dua Tawasul"
    "dua_abu_hamza_thumali" -> "Dua Abu Hamza Thamali"
    "dua_arafah" -> "Dua Arafah"
    "dua_sabah" -> "Dua Sabah"
    "dua_nudba" -> "Dua Nudbah"
    "dua_iftitah" -> "Dua Iftitah"
    else -> entry.title
}

/**
 * Clean HorizontalPager screen allowing users to view
 * 'Quran' (page 0), 'Dua' (page 1), and 'Ziarat' (page 2) and swipe horizontally with the selected page transition style.
 */
@Composable
fun SacredLibraryPagerScreen(
    surahs: List<Surah>,
    duas: List<DuaZiaratEntry>,
    ziarat: List<DuaZiaratEntry>,
    initialPage: Int = 0,
    preferences: com.example.data.model.UserPreferences = com.example.data.model.UserPreferences(),
    transitionStyle: PageTransitionStyle = PageTransitionStyle.NONE,
    onBack: (() -> Unit)? = null,
    onSelectSurah: (Int) -> Unit,
    onSelectDuaZiarat: (String) -> Unit,
    onOpenSearch: (() -> Unit)? = null,
    onSelectSurahAyah: ((Int, Int) -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, 2),
        pageCount = { 3 }
    )

    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapPositionalThreshold = 0.14f,
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    LaunchedEffect(initialPage) {
        val target = initialPage.coerceIn(0, 2)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val orderedDuas = remember(duas) {
        duas.sortedWith(
            compareBy { entry ->
                val idx = DUA_PRIORITY_ORDER.indexOf(entry.id)
                if (idx == -1) Int.MAX_VALUE else idx
            }
        )
    }

    val orderedZiarat = remember(ziarat) {
        ziarat.sortedWith(
            compareBy { entry ->
                val idx = ZIARAT_PRIORITY_ORDER.indexOf(entry.id)
                if (idx == -1) Int.MAX_VALUE else idx
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = 0,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("sacred_library_pager")
        ) { pageIndex ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .bookPageTurnEffect(
                        pagerState = pagerState,
                        pageIndex = pageIndex,
                        parchmentStyle = false,
                        transitionStyle = transitionStyle
                    )
            ) {
                when (pageIndex) {
                    0 -> {
                        if (surahs.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            QuranListScreen(
                                surahs = surahs,
                                onSelectSurah = onSelectSurah,
                                preferences = preferences,
                                onBack = onBack,
                                onOpenSearch = null,
                                onSelectSurahAyah = onSelectSurahAyah
                            )
                        }
                    }
                    1 -> {
                        if (orderedDuas.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            DuaZiaratCategoryListContent(
                                urduHeaderTitle = "دُعائیں",
                                entries = orderedDuas,
                                onBack = onBack,
                                onSelectEntry = onSelectDuaZiarat,
                                onOpenSearch = null
                            )
                        }
                    }
                    else -> {
                        if (orderedZiarat.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            DuaZiaratCategoryListContent(
                                urduHeaderTitle = "زیارات",
                                entries = orderedZiarat,
                                onBack = onBack,
                                onSelectEntry = onSelectDuaZiarat,
                                onOpenSearch = null
                            )
                        }
                    }
                }
            }
        }

        if (onOpenSearch != null) {
            UniversalSearchFab(
                onClick = onOpenSearch,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
fun DuaZiaratListScreen(
    duas: List<DuaZiaratEntry>,
    ziarat: List<DuaZiaratEntry>,
    initialTab: String = "DUA",
    onBack: (() -> Unit)? = null,
    onSelectEntry: (String) -> Unit,
    onOpenSearch: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val activeList = if (initialTab == "ZIARAT") {
        ziarat.sortedWith(compareBy { entry ->
            val idx = ZIARAT_PRIORITY_ORDER.indexOf(entry.id)
            if (idx == -1) Int.MAX_VALUE else idx
        })
    } else {
        duas.sortedWith(compareBy { entry ->
            val idx = DUA_PRIORITY_ORDER.indexOf(entry.id)
            if (idx == -1) Int.MAX_VALUE else idx
        })
    }
    val headerTitle = if (initialTab == "ZIARAT") "زیارات" else "دُعائیں"

    DuaZiaratCategoryListContent(
        urduHeaderTitle = headerTitle,
        entries = activeList,
        onBack = onBack,
        onSelectEntry = onSelectEntry,
        onOpenSearch = onOpenSearch
    )
}

@Composable
private fun DuaZiaratCategoryListContent(
    urduHeaderTitle: String,
    entries: List<DuaZiaratEntry>,
    onBack: (() -> Unit)? = null,
    onSelectEntry: (String) -> Unit,
    onOpenSearch: (() -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val dividerColor = if (isDark) Color(0xFF4CAF50) else Color(0xFF1B7A43)
    val arrowColor = if (isDark) Color(0xFFB0B8B4) else Color(0xFF333333)

    AdaptiveScreenBox(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { metrics ->
        val listSidePad = adaptiveCenteredHorizontalPadding(
            availableWidth = metrics.maxWidth,
            basePadding = if (metrics.isNarrowPhone) 6.dp else 12.dp,
            maxContentWidth = metrics.listMaxWidth
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header matching the attached screenshot: Left Back Arrow | Center "دُعائیں" or "زیارات" | Red Bottom Line
            Box(
                modifier = Modifier
                    .adaptiveMaxWidth(metrics.listMaxWidth)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("dua_ziarat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = urduHeaderTitle,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = if (metrics.isNarrowPhone) 38.sp else 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Full-width red underline below header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color(0xFFD32F2F))
            )

            if (metrics.gridColumns >= 2) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(metrics.gridColumns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = listSidePad,
                        end = listSidePad,
                        top = 10.dp,
                        bottom = 84.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gridItems(entries, key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, dividerColor.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DuaZiaratListRow(
                                entry = entry,
                                crimsonColor = crimsonColor,
                                arrowColor = arrowColor,
                                onClick = { onSelectEntry(entry.id) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 84.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        DuaZiaratListRow(
                            entry = entry,
                            crimsonColor = crimsonColor,
                            arrowColor = arrowColor,
                            onClick = { onSelectEntry(entry.id) }
                        )
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 0.8.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        if (onOpenSearch != null) {
            UniversalSearchFab(
                onClick = onOpenSearch,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun DuaZiaratListRow(
    entry: DuaZiaratEntry,
    crimsonColor: Color,
    arrowColor: Color,
    onClick: () -> Unit
) {
    val urduTitle = remember(entry.id, entry.urduTitle, entry.arabicTitle) { urduDisplayTitleFor(entry) }
    val englishTitle = remember(entry.id, entry.title) { englishDisplayTitleFor(entry) }
    val urduRef = remember(entry.id, entry.urduSource, entry.source) {
        entry.urduSource.ifBlank { entry.source }.trim()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp)
            .testTag("entry_card_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(26.dp))

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = urduTitle,
                fontFamily = JameelNooriNastaliqFontFamily,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = crimsonColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = englishTitle,
                fontFamily = FontFamily.Serif,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (urduRef.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "حوالہ: $urduRef",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = arrowColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

private enum class DuaReaderLanguageTab {
    ARABIC,
    URDU,
    URDU_2,
    ENGLISH
}

private val BISMILLAH_PREFIX_REGEX = Regex(
    "^\\s*(بِسْمِ\\s+اللّٰهِ\\s+الرَّحْمٰنِ\\s+الرَّحِيمِ|بِسْمِ\\s+اللَّهِ\\s+الرَّحْمَٰنِ\\s+الرَّحِيمِ|بسم\\s+الله\\s+الرحمن\\s+الرحيم)\\s*"
)

internal data class DuaArabicParagraphBlock(
    val text: String,
    val verseRange: IntRange
)

private val ARABIC_MATCH_DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
private val ARABIC_MATCH_ALEF_REGEX = Regex("[أإآٱ]")
private val ARABIC_MATCH_SPACES_REGEX = Regex("\\s+")

private fun normalizeArabicForParagraphMatch(text: String): String =
    text
        .replace(ARABIC_MATCH_DIACRITICS_REGEX, "")
        .replace(ARABIC_MATCH_ALEF_REGEX, "ا")
        .replace(ARABIC_MATCH_SPACES_REGEX, " ")
        .trim()

private val HADITH_E_KISA_PASSAGE_STARTS = listOf(
    "فما كانت الا ساعة واذا بولدي الحسن",
    "فما كانت الا ساعة واذا بولدي الحسين",
    "فا قبل عند ذلك ابو الحسن علي",
    "فاقبل عند ذلك ابو الحسن علي",
    "ثم اتيت نحو الكساء",
    "فلما اكتملنا جميعا تحت الكساء",
    "فقال الله عز وجل",
    "فهبط الامين جبرائيل",
    "فقال علي لابي",
    "فقال ابي رسول الله"
)

/**
 * Builds Arabic paragraph blocks for [DuaZiaratDetailScreen].
 *
 * Strictly scoped behavior:
 * - `dua_tawassul`: each Masoom/Imam section (Sections 1..14 + closing invocation) is rendered
 *   as its own continuous right-aligned RTL paragraph.
 * - `hadith_e_kisa`: verses are grouped into continuous Imam/Masoom & sacred passage paragraphs
 *   starting each new Imam/figure's passage on a new right-aligned RTL paragraph, preserving all
 *   original Arabic text, diacritics, punctuation, and sequence.
 * - All other Duas and Ziyaraat: unchanged continuous chunked rendering.
 */
internal fun buildDuaArabicParagraphBlocks(entry: DuaZiaratEntry): List<DuaArabicParagraphBlock> {
    if (entry.verses.isEmpty()) return emptyList()

    return when (entry.id) {
        "dua_tawassul" -> {
            entry.verses.mapIndexedNotNull { idx, verse ->
                val cleaned = ArabicTypography.normalizeArabicForDisplay(verse.arabic)
                if (cleaned.isNotEmpty()) {
                    DuaArabicParagraphBlock(text = cleaned, verseRange = idx..idx)
                } else {
                    null
                }
            }
        }

        "hadith_e_kisa" -> {
            val blocks = mutableListOf<DuaArabicParagraphBlock>()
            val currentTexts = mutableListOf<String>()
            var currentStart = -1
            var currentEnd = -1

            fun flushCurrent() {
                if (currentTexts.isNotEmpty() && currentStart >= 0) {
                    blocks.add(
                        DuaArabicParagraphBlock(
                            text = currentTexts.joinToString(" "),
                            verseRange = currentStart..currentEnd
                        )
                    )
                    currentTexts.clear()
                    currentStart = -1
                    currentEnd = -1
                }
            }

            entry.verses.forEachIndexed { idx, verse ->
                val cleaned = ArabicTypography.normalizeArabicForDisplay(verse.arabic)
                if (cleaned.isNotEmpty()) {
                    val matchKey = normalizeArabicForParagraphMatch(cleaned)
                    val startsNewPassage = currentTexts.isNotEmpty() &&
                        HADITH_E_KISA_PASSAGE_STARTS.any { prefix -> matchKey.startsWith(prefix) }
                    if (startsNewPassage) {
                        flushCurrent()
                    }
                    if (currentStart < 0) currentStart = idx
                    currentEnd = idx
                    currentTexts.add(cleaned)
                }
            }
            flushCurrent()
            blocks
        }

        else -> {
            val indexedCleaned = entry.verses.mapIndexedNotNull { idx, v ->
                val raw = v.arabic.trim()
                val withoutDupBismillah = if (idx == 0) {
                    val stripped = raw.replaceFirst(BISMILLAH_PREFIX_REGEX, "").trim()
                    if (stripped.isEmpty() && entry.verses.size == 1) raw else stripped
                } else {
                    raw
                }
                val normalized = ArabicTypography.normalizeArabicForDisplay(withoutDupBismillah)
                if (normalized.isNotEmpty()) idx to normalized else null
            }
            indexedCleaned.chunked(20).map { chunk ->
                DuaArabicParagraphBlock(
                    text = chunk.joinToString(" ") { it.second },
                    verseRange = chunk.first().first..chunk.last().first
                )
            }
        }
    }
}

/**
 * Detail reader screen for ALL Duas and Ziyaraat matching `file_000000009f78820bb70299ab37664c4f.png`:
 * - Top bar: Left Back arrow (`←`) | `عربي` | `اردو` | `English` tabs with vertical dividers & red active indicator | Right `AA` font button
 * - Full-width red bottom line under header
 * - Centered crimson title (`دُعَاءِ تَوسّل`) + black Serif English subtitle (`Dua Tawasul`) + crimson Bismillah (`بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ`)
 * - Continuous flowing Arabic text in `عربي` tab; `Coming Soon` (empty body) in `اردو` tab if full Urdu translation is not present in dataset; English translation in `English` tab.
 */
@Composable
fun DuaZiaratDetailScreen(
    entry: DuaZiaratEntry,
    preferences: UserPreferences,
    initialVerseIndex: Int = -1,
    initialLanguageTab: String = "",
    onBack: () -> Unit,
    onAdjustFont: (Float) -> Unit,
    onSetArabicFontSize: (Float) -> Unit = {},
    onSetUrduFontSize: (Float) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onToggleUrdu: (Boolean) -> Unit = {},
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onSaveLastReadDua: (String, String) -> Unit = { _, _ -> },
    nextEntryTitle: String? = null,
    onNavigateToNextEntry: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    // Check if the dataset genuinely has complete Urdu translation for this entry
    val context = LocalContext.current
    val structuredUrdu = remember(entry.id) {
        DuaUrduTranslationRepository.getStructuredUrduForEntry(context, entry.id)
    }
    val hasUrduTranslation2 = remember(entry.id, structuredUrdu) {
        DuaUrduTranslationRepository.hasSecondUrduTranslation(entry.id) && structuredUrdu != null
    }
    val hasCompleteUrduTranslation = remember(entry.id, entry.verses, structuredUrdu) {
        if (structuredUrdu != null || entry.id == "dua_abu_hamza_thumali" || entry.id == "hadith_e_kisa") {
            true
        } else {
            entry.verses.isNotEmpty() && entry.verses.all { v ->
                (v.urduTranslation.isNotBlank() && !v.urduTranslation.equals("Coming Soon", ignoreCase = true)) ||
                    (v.translation.isNotBlank() && containsUrduScript(v.translation))
            }
        }
    }

    var selectedTab by remember(preferences.defaultDuaLanguage, initialLanguageTab, hasCompleteUrduTranslation, hasUrduTranslation2) {
        val chosen = initialLanguageTab.ifBlank { preferences.defaultDuaLanguage }.uppercase()
        mutableStateOf(
            when (chosen) {
                "URDU_2", "URDU2" -> when {
                    hasUrduTranslation2 -> DuaReaderLanguageTab.URDU_2
                    hasCompleteUrduTranslation -> DuaReaderLanguageTab.URDU
                    else -> DuaReaderLanguageTab.ARABIC
                }
                "URDU" -> if (hasCompleteUrduTranslation || initialLanguageTab.isBlank()) DuaReaderLanguageTab.URDU else DuaReaderLanguageTab.ARABIC
                "ENGLISH" -> DuaReaderLanguageTab.ENGLISH
                else -> DuaReaderLanguageTab.ARABIC
            }
        )
    }
    var highlightedVerseIdx by remember(entry.id, initialVerseIndex) {
        mutableStateOf(if (initialVerseIndex >= 0) initialVerseIndex else null)
    }
    val listState = rememberLazyListState()
    var showFontMenu by remember { mutableStateOf(false) }
    val recitationState by OfflineMisharyReciter.state.collectAsStateWithLifecycle()
    val verseAudioState by VerseAudioPlaybackManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        OfflineMisharyReciter.ensureInitialized(context)
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab != DuaReaderLanguageTab.ARABIC) {
            OfflineMisharyReciter.stopAndDismiss()
        }
    }

    DisposableEffect(entry.id) {
        onDispose {
            OfflineMisharyReciter.stopAndDismiss()
            VerseAudioPlaybackManager.stopAndRelease()
        }
    }

    val isImamWiseParagraphEntry = entry.id == "dua_tawassul" || entry.id == "hadith_e_kisa"

    // Arabic paragraphs:
    // - For Dua Tawassul and Hadith-e-Kisa ONLY: Imam/Masoom-wise separate right-aligned Arabic paragraphs
    // - For all other Duas and Ziyaraat: unchanged continuous chunked Arabic rendering
    val arabicParagraphBlocks = remember(entry.id, entry.verses) {
        buildDuaArabicParagraphBlocks(entry)
    }

    LaunchedEffect(entry.id, initialVerseIndex, selectedTab, arabicParagraphBlocks) {
        if (initialVerseIndex >= 0 && entry.verses.isNotEmpty()) {
            val safeVerse = initialVerseIndex.coerceIn(0, entry.verses.lastIndex)
            val targetLazyIdx = when (selectedTab) {
                DuaReaderLanguageTab.ARABIC -> {
                    val blockIdx = arabicParagraphBlocks.indexOfFirst { safeVerse in it.verseRange }
                        .takeIf { it >= 0 } ?: (safeVerse / 20)
                    1 + blockIdx
                }
                DuaReaderLanguageTab.URDU -> when {
                    entry.id == "hadith_e_kisa" -> {
                        val secIdx = (safeVerse * HADITH_E_KISA_URDU_SECTIONS.size) / entry.verses.size.coerceAtLeast(1)
                        2 + secIdx.coerceIn(0, HADITH_E_KISA_URDU_SECTIONS.lastIndex)
                    }
                    entry.id == "dua_abu_hamza_thumali" -> {
                        val pIdx = (safeVerse * DUA_ABU_HAMZA_THUMALI_URDU_PARAGRAPHS.size) / entry.verses.size.coerceAtLeast(1)
                        1 + pIdx.coerceIn(0, DUA_ABU_HAMZA_THUMALI_URDU_PARAGRAPHS.lastIndex)
                    }
                    entry.id == "dua_sabah" && structuredUrdu != null -> {
                        val count = structuredUrdu.paragraphs.size.coerceAtLeast(1)
                        val pIdx = (safeVerse - 1).coerceIn(0, count - 1)
                        2 + pIdx
                    }
                    hasCompleteUrduTranslation -> 1 + safeVerse
                    else -> 0
                }
                DuaReaderLanguageTab.URDU_2 -> {
                    val count = structuredUrdu?.paragraphs?.size?.coerceAtLeast(1) ?: 1
                    val pIdx = if (initialLanguageTab.equals("URDU_2", ignoreCase = true)) {
                        initialVerseIndex.coerceIn(0, count - 1)
                    } else {
                        ((safeVerse * count) / entry.verses.size.coerceAtLeast(1)).coerceIn(0, count - 1)
                    }
                    2 + pIdx
                }
                DuaReaderLanguageTab.ENGLISH -> 1 + safeVerse
            }
            listState.scrollToItem(targetLazyIdx)
            highlightedVerseIdx = safeVerse
            delay(3_500L)
            highlightedVerseIdx = null
        }
    }

    LaunchedEffect(entry.id, preferences.rememberLastReadDua) {
        if (preferences.rememberLastReadDua) {
            onSaveLastReadDua(entry.id, entry.title)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFFB71212)
    val activeTabRed = Color(0xFFC61A1A)
    val verticalDividerColor = if (isDark) Color(0xFF424A45) else Color(0xFF9E9E9E)
    val arabicAlign = if (preferences.textAlignmentPref == "CENTER") TextAlign.Center else TextAlign.Right
    // Edge-to-edge justified Mushaf flow matching `.mushaf-flow` (`text-align: justify; text-align-last: right`)
    val arabicBodyAlign = when {
        preferences.textAlignmentPref == "CENTER" -> TextAlign.Center
        else -> TextAlign.Justify
    }

    val headerUrduTitle = remember(entry.id, entry.arabicTitle) { detailHeaderTitleFor(entry) }
    val headerEnglishTitle = remember(entry.id, entry.title) { englishDisplayTitleFor(entry) }

    AdaptiveScreenBox(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { metrics ->
    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar directly below Android Status Bar:
        // [ <- ]   عربي  |  اردو  |  English   [ AA ]
        Row(
            modifier = Modifier
                .adaptiveMaxWidth(840.dp)
                .height(IntrinsicSize.Min)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // 3 Language Tabs: عربي | اردو | English
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tab 1: عربي
                    DuaTopLanguageTab(
                        label = "عربي",
                        fontFamily = ScheherazadeNewFontFamily,
                        fontSizeSp = 22f,
                        selected = selectedTab == DuaReaderLanguageTab.ARABIC,
                        activeColor = activeTabRed,
                        onClick = { selectedTab = DuaReaderLanguageTab.ARABIC },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dua_tab_arabic")
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(verticalDividerColor)
                    )

                    // Tab 2: اردو
                    DuaTopLanguageTab(
                        label = "اردو",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSizeSp = 22f,
                        selected = selectedTab == DuaReaderLanguageTab.URDU,
                        activeColor = activeTabRed,
                        onClick = { selectedTab = DuaReaderLanguageTab.URDU },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dua_tab_urdu")
                    )

                    if (hasUrduTranslation2) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(verticalDividerColor)
                        )

                        // Tab 2b: اردو 2 (Urdu Translation 2)
                        DuaTopLanguageTab(
                            label = "اردو 2",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSizeSp = 21f,
                            selected = selectedTab == DuaReaderLanguageTab.URDU_2,
                            activeColor = activeTabRed,
                            onClick = { selectedTab = DuaReaderLanguageTab.URDU_2 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dua_tab_urdu_2")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(verticalDividerColor)
                    )

                    // Tab 3: English
                    DuaTopLanguageTab(
                        label = "English",
                        fontFamily = FontFamily.Serif,
                        fontSizeSp = 18f,
                        selected = selectedTab == DuaReaderLanguageTab.ENGLISH,
                        activeColor = activeTabRed,
                        onClick = { selectedTab = DuaReaderLanguageTab.ENGLISH },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dua_tab_english")
                    )
                }

                // Right Corner: "AA" Font & Display Settings Button
                Box {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showFontMenu = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("dua_font_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 21.sp
                                    )
                                ) {
                                    append("A")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                ) {
                                    append("A")
                                }
                            },
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    DropdownMenu(
                        expanded = showFontMenu,
                        onDismissRequest = { showFontMenu = false },
                        modifier = Modifier
                            .width(300.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        val ttsVoiceGender by OfflineMisharyReciter.voiceGenderState.collectAsStateWithLifecycle()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Display & Font Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "TTS Speech",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isMale = ttsVoiceGender == TtsVoiceGender.MALE
                                    val isFemale = ttsVoiceGender == TtsVoiceGender.FEMALE

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isMale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isMale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                OfflineMisharyReciter.setVoiceGender(context, TtsVoiceGender.MALE)
                                            }
                                            .testTag("dua_menu_tts_male_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "♂",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMale) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Male",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMale) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isFemale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isFemale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                OfflineMisharyReciter.setVoiceGender(context, TtsVoiceGender.FEMALE)
                                            }
                                            .testTag("dua_menu_tts_female_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "♀",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isFemale) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Female",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isFemale) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = preferences.themeMode == ThemeMode.AUTO,
                                    onClick = { onSetThemeMode(ThemeMode.AUTO) },
                                    label = { Text("Auto", maxLines = 1) }
                                )
                                FilterChip(
                                    selected = preferences.themeMode == ThemeMode.LIGHT,
                                    onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                    label = { Text("Light", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.LightMode, null, Modifier.size(15.dp)) }
                                )
                                FilterChip(
                                    selected = preferences.themeMode == ThemeMode.DARK,
                                    onClick = { onSetThemeMode(ThemeMode.DARK) },
                                    label = { Text("Dark", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.DarkMode, null, Modifier.size(15.dp)) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Arabic Size: ${preferences.arabicFontSizeSp.toInt()} px",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onAdjustFont(-2f) }
                                            .testTag("font_decrease_button")
                                    ) {
                                        Text(
                                            text = "A-",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onAdjustFont(2f) }
                                            .testTag("font_increase_button")
                                    ) {
                                        Text(
                                            text = "A+",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = preferences.arabicFontSizeSp.coerceIn(8f, 54f),
                                onValueChange = { onSetArabicFontSize(it) },
                                valueRange = 8f..54f
                            )
                            Text(
                                text = "Translation Size: ${preferences.urduFontSizeSp.toInt()} px",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = preferences.urduFontSizeSp.coerceIn(8f, 54f),
                                onValueChange = { onSetUrduFontSize(it) },
                                valueRange = 8f..54f
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = preferences.showTransliteration,
                                    onClick = { onToggleTransliteration(!preferences.showTransliteration) },
                                    label = { Text("Roman Translation") }
                                )
                                FilterChip(
                                    selected = preferences.showTranslation,
                                    onClick = { onToggleTranslation(!preferences.showTranslation) },
                                    label = { Text("English") }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val fullArabic = entry.verses.joinToString("\n\n") { it.arabic }
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText(entry.title, fullArabic))
                                        Toast.makeText(context, "Arabic text copied", Toast.LENGTH_SHORT).show()
                                        showFontMenu = false
                                    },
                                    label = { Text("Copy Arabic") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val shareBody = buildString {
                                            appendLine("${entry.title} (${entry.arabicTitle})")
                                            appendLine("Source: ${entry.source}")
                                            appendLine()
                                            entry.verses.forEach { v ->
                                                appendLine(v.arabic)
                                                if (v.translation.isNotBlank() && v.translation != "Coming Soon") {
                                                    appendLine(v.translation)
                                                }
                                                appendLine()
                                            }
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, entry.title)
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share ${entry.title}"))
                                        showFontMenu = false
                                    },
                                    label = { Text("Share") },
                                    leadingIcon = { Icon(Icons.Default.Share, null, Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

        // Green reading progress bar directly below the language selector row
        LazyColumnScrollProgressBar(state = listState)

        // Full-width crimson-red horizontal line below the progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0xFFD32F2F))
        )

        // When a Dua has both an existing Urdu translation and "Urdu Translation 2",
        // display a prominent pinned switcher right under the header whenever Urdu or Urdu 2 is active
        if (hasUrduTranslation2 && (selectedTab == DuaReaderLanguageTab.URDU || selectedTab == DuaReaderLanguageTab.URDU_2)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) Color(0xFF151E1A) else Color(0xFFF7F2E8)),
                contentAlignment = Alignment.Center
            ) {
            Row(
                modifier = Modifier
                    .adaptiveMaxWidth(metrics.readerMaxWidth)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("dua_urdu_translation_switcher"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isTr1 = selectedTab == DuaReaderLanguageTab.URDU
                val isTr2 = selectedTab == DuaReaderLanguageTab.URDU_2

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTr1) activeTabRed else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isTr1) activeTabRed else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = DuaReaderLanguageTab.URDU }
                        .testTag("dua_switch_urdu_translation_1")
                ) {
                    Text(
                        text = "Urdu Translation 1 (اردو ترجمہ 1)",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isTr1) Color.White else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTr2) activeTabRed else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isTr2) activeTabRed else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = DuaReaderLanguageTab.URDU_2 }
                        .testTag("dua_switch_urdu_translation_2")
                ) {
                    Text(
                        text = "Urdu Translation 2 (اردو ترجمہ 2)",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isTr2) Color.White else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
            }
        }

        val isZiaratEntry = entry.type.equals("ZIARAT", ignoreCase = true)
        val hasNextDuaOrZiarat = !nextEntryTitle.isNullOrBlank() && onNavigateToNextEntry != null
        val nextTypeLabel = if (isZiaratEntry) "اگلی زیارت" else "اگلی دُعا"
        val readerSidePad = adaptiveCenteredHorizontalPadding(
            availableWidth = metrics.maxWidth,
            basePadding = 5.dp,
            maxContentWidth = metrics.readerMaxWidth
        )

        PullUpNextContainer(
            listState = listState,
            hasNext = hasNextDuaOrZiarat,
            nextTypeLabel = nextTypeLabel,
            nextTitle = nextEntryTitle.orEmpty(),
            accentColor = crimsonColor,
            onNavigateNext = {
                onNavigateToNextEntry?.invoke(selectedTab.name)
            },
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = readerSidePad,
                    end = readerSidePad,
                    top = 10.dp,
                    bottom = if (recitationState.words.isNotEmpty()) 136.dp else 88.dp
                )
            ) {
                // Centered Crimson Title + Black Serif Subtitle + Crimson Bismillah with single Play button
                item(key = "dua_header_block") {
                    val duaFullAudioKey = remember(entry.id) {
                        DuaAudioCatalog.duaFullKey(entry.id)
                    }
                    val isFullAudioError = verseAudioState.activeKey == duaFullAudioKey &&
                        verseAudioState.status == VersePlayStatus.ERROR &&
                        !verseAudioState.errorMessage.isNullOrBlank()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = headerUrduTitle,
                                style = ArabicTypography.headerTextStyle(
                                    baseStyle = LocalTextStyle.current,
                                    fontSizeSp = 36f,
                                    lineSpacingMultiplier = 1.65f,
                                    color = crimsonColor
                                )
                            )
                        }
                        Text(
                            text = headerEnglishTitle,
                            fontFamily = FontFamily.Serif,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        val urduRefText = remember(entry.id, entry.urduSource, entry.source) {
                            entry.urduSource.ifBlank { entry.source }.trim()
                        }
                        val urduOccasionText = remember(entry.id, entry.urduOccasion, entry.occasion) {
                            entry.urduOccasion.ifBlank {
                                if (containsUrduScript(entry.occasion)) entry.occasion else ""
                            }.trim()
                        }
                        val urduDescText = remember(entry.id, entry.urduDescription, entry.description) {
                            entry.urduDescription.ifBlank {
                                if (containsUrduScript(entry.description)) entry.description else ""
                            }.trim()
                        }

                        if (urduRefText.isNotBlank() || urduOccasionText.isNotBlank() || urduDescText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dua_urdu_reference_card"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF1A2420) else Color(0xFFF9F4EC),
                                    tonalElevation = 1.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (urduRefText.isNotBlank()) {
                                            Text(
                                                text = "حوالہ و ماخذ: $urduRefText",
                                                style = LocalTextStyle.current.copy(
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = (preferences.urduFontSizeSp - 1f).coerceAtLeast(16f).sp,
                                                    lineHeight = ((preferences.urduFontSizeSp - 1f).coerceAtLeast(16f) * 1.55f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = crimsonColor,
                                                    textAlign = TextAlign.Right,
                                                    lineBreak = LineBreak.Simple
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (urduOccasionText.isNotBlank()) {
                                            Text(
                                                text = "کب اور کیوں پڑھیں: $urduOccasionText",
                                                style = LocalTextStyle.current.copy(
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = (preferences.urduFontSizeSp - 1.5f).coerceAtLeast(15.5f).sp,
                                                    lineHeight = ((preferences.urduFontSizeSp - 1.5f).coerceAtLeast(15.5f) * 1.55f).sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    textAlign = TextAlign.Right,
                                                    lineBreak = LineBreak.Simple
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (urduDescText.isNotBlank() && urduDescText != urduOccasionText) {
                                            Text(
                                                text = "فضیلت و تفصیل: $urduDescText",
                                                style = LocalTextStyle.current.copy(
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = (preferences.urduFontSizeSp - 2f).coerceAtLeast(15f).sp,
                                                    lineHeight = ((preferences.urduFontSizeSp - 2f).coerceAtLeast(15f) * 1.6f).sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Right,
                                                    lineBreak = LineBreak.Simple
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CompactVersePlayButton(
                                    audioKey = duaFullAudioKey,
                                    audioState = verseAudioState,
                                    isDark = isDark,
                                    onClick = {
                                        VerseAudioPlaybackManager.toggleDuaFullEntry(
                                            context = context,
                                            entryId = entry.id,
                                            arabicParagraphs = arabicParagraphBlocks.map { it.text }
                                        )
                                    },
                                    testTagName = "dua_bismillah_play_button"
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ",
                                        style = ArabicTypography.headerTextStyle(
                                            baseStyle = LocalTextStyle.current,
                                            fontSizeSp = 29f,
                                            lineSpacingMultiplier = 1.65f,
                                            color = crimsonColor
                                        )
                                    )
                                }
                            }
                        }
                        if (isFullAudioError) {
                            Text(
                                text = verseAudioState.errorMessage.orEmpty(),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    DuaReaderLanguageTab.ARABIC -> {
                        val orbRingColor = if (isDark) Color(0xFFE0E0E0) else Color(0xFF000000)
                        val orbTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
                        val isCentered = preferences.textAlignmentPref == "CENTER"
                        items(
                            items = arabicParagraphBlocks.indices.toList(),
                            key = { "arabic_para_$it" }
                        ) { idx ->
                            val block = arabicParagraphBlocks[idx]
                            val isParaHighlighted = highlightedVerseIdx?.let { it in block.verseRange } == true
                            val lineNumber = idx + 1
                            val sourceKey = remember(entry.id, idx) {
                                "dua_${entry.id}_p_$idx"
                            }

                            val mushafModel = remember(block.text, lineNumber) {
                                buildMushafTextModel(
                                    segments = listOf(block.text to lineNumber.toString()),
                                    isCompactOrb = true
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        when {
                                            isParaHighlighted -> Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                            isImamWiseParagraphEntry -> Modifier.padding(
                                                top = if (idx == 0) 4.dp else 10.dp,
                                                bottom = 10.dp
                                            )
                                            else -> Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                                        }
                                    )
                            ) {
                                MushafJustifiedArabicText(
                                    model = mushafModel,
                                    sourceKey = sourceKey,
                                    recitationState = recitationState,
                                    arabicFontSizeSp = preferences.arabicFontSizeSp,
                                    lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                                    textColor = MaterialTheme.colorScheme.onBackground,
                                    ringColor = orbRingColor,
                                    badgeTextColor = orbTextColor,
                                    isCentered = isCentered,
                                    isDark = isDark,
                                    onTapToken = { hitIdx ->
                                        OfflineMisharyReciter.reciteWordByIndex(
                                            context = context,
                                            sourceKey = sourceKey,
                                            tokens = mushafModel.tokens,
                                            hitIdx = hitIdx
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dua_arabic_paragraph_$idx")
                                )
                            }
                        }
                    }

                    DuaReaderLanguageTab.URDU -> {
                        if (entry.id == "dua_sabah" && structuredUrdu != null) {
                            // Dua Sabah did not have an existing Urdu translation ("Coming Soon"),
                            // so render the complete 101-paragraph structured Urdu translation directly.
                            renderStructuredUrduTranslationItems(
                                structured = structuredUrdu,
                                headerLabel = null,
                                keyPrefix = "sabah_primary_ur",
                                urduFontSizeSp = preferences.urduFontSizeSp,
                                lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                                arabicAlign = arabicAlign,
                                crimsonColor = crimsonColor,
                                isDark = isDark,
                                showParagraphNumbers = true
                            )
                        } else if (entry.id == "dua_abu_hamza_thumali") {
                            items(DUA_ABU_HAMZA_THUMALI_URDU_PARAGRAPHS.indices.toList(), key = { "abu_hamza_p_$it" }) { pIdx ->
                                val paragraphText = DUA_ABU_HAMZA_THUMALI_URDU_PARAGRAPHS[pIdx]
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = paragraphText,
                                        style = LocalTextStyle.current.copy(
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = preferences.urduFontSizeSp.sp,
                                            lineHeight = (preferences.urduFontSizeSp * preferences.lineSpacingMultiplier.coerceIn(1.4f, 2.4f)).sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = arabicAlign,
                                            lineBreak = LineBreak.Simple
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                    )
                                }
                            }
                            item(key = "abu_hamza_closing_note") {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "یہ دعا حضرت امام زین العابدین علیہ السلام سے منسوب ہے اور عام طور پر رمضان کی سحریوں میں پڑھی جاتی ہے۔",
                                        style = LocalTextStyle.current.copy(
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = (preferences.urduFontSizeSp * 0.88f).coerceAtLeast(13f).sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 16.dp)
                                    )
                                }
                            }
                        } else if (entry.id == "hadith_e_kisa") {
                            item(key = "hadith_kisa_intro") {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "حضرت فاطمہ زہرا سلام اللہ علیہا سے منقول حدیثِ کساء کا اردو ترجمہ۔",
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = preferences.urduFontSizeSp.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = crimsonColor,
                                                textAlign = arabicAlign
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "مفاتیح الجنان میں مذکور حدیثِ کساء کے متن پر مبنی فراہم کردہ ترجمہ",
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = (preferences.urduFontSizeSp * 0.9f).coerceAtLeast(13f).sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = arabicAlign
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                            items(HADITH_E_KISA_URDU_SECTIONS.indices.toList(), key = { "hadith_kisa_sec_$it" }) { secIdx ->
                                val (heading, paragraphs) = HADITH_E_KISA_URDU_SECTIONS[secIdx]
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = heading,
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = (preferences.urduFontSizeSp + 3f).sp,
                                                fontWeight = FontWeight.Bold,
                                                color = crimsonColor,
                                                textAlign = arabicAlign,
                                                lineBreak = LineBreak.Simple
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        paragraphs.forEach { paragraphText ->
                                            Text(
                                                text = paragraphText,
                                                style = LocalTextStyle.current.copy(
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = preferences.urduFontSizeSp.sp,
                                                    lineHeight = (preferences.urduFontSizeSp * preferences.lineSpacingMultiplier.coerceIn(1.4f, 2.4f)).sp,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    textAlign = arabicAlign,
                                                    lineBreak = LineBreak.Simple
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (hasCompleteUrduTranslation) {
                            items(entry.verses.indices.toList(), key = { "urdu_v_$it" }) { idx ->
                                val verse = entry.verses[idx]
                                val isHighlighted = highlightedVerseIdx == idx
                                val urduText = if (verse.urduTranslation.isNotBlank() && !verse.urduTranslation.equals("Coming Soon", ignoreCase = true)) {
                                    verse.urduTranslation.trim()
                                } else {
                                    verse.translation.trim()
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = urduText,
                                        style = LocalTextStyle.current.copy(
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = preferences.urduFontSizeSp.sp,
                                            lineHeight = (preferences.urduFontSizeSp * preferences.lineSpacingMultiplier.coerceIn(1.4f, 2.4f)).sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = arabicAlign,
                                            lineBreak = LineBreak.Simple
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isHighlighted) {
                                                    Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                } else {
                                                    Modifier.padding(vertical = 6.dp)
                                                }
                                            )
                                    )
                                }
                            }
                        } else {
                            // Strictly obey user instruction: if Urdu translation is not available, show "Coming Soon" and leave blank
                            item(key = "urdu_coming_soon") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 64.dp)
                                        .testTag("dua_urdu_coming_soon"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Coming Soon",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    DuaReaderLanguageTab.URDU_2 -> {
                        if (structuredUrdu != null) {
                            renderStructuredUrduTranslationItems(
                                structured = structuredUrdu,
                                headerLabel = "Urdu Translation 2 — اردو ترجمہ 2",
                                keyPrefix = "${entry.id}_ur2_dedicated",
                                urduFontSizeSp = preferences.urduFontSizeSp,
                                lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                                arabicAlign = arabicAlign,
                                crimsonColor = crimsonColor,
                                isDark = isDark,
                                showParagraphNumbers = true
                            )
                        }
                    }

                    DuaReaderLanguageTab.ENGLISH -> {
                        items(entry.verses.indices.toList(), key = { "eng_v_$it" }) { idx ->
                            val verse = entry.verses[idx]
                            val isHighlighted = highlightedVerseIdx == idx
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isHighlighted) {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                        } else {
                                            Modifier.padding(vertical = 8.dp)
                                        }
                                    )
                            ) {
                                if (preferences.showTransliteration && verse.transliteration.isNotBlank()) {
                                    Text(
                                        text = verse.transliteration,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontStyle = FontStyle.Italic,
                                            fontSize = preferences.englishFontSizeSp.sp,
                                            lineHeight = (preferences.englishFontSizeSp * 1.45f).sp,
                                            lineBreak = LineBreak.Simple
                                        ),
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                if (verse.translation.isNotBlank()) {
                                    Text(
                                        text = verse.translation,
                                        style = LocalTextStyle.current.copy(
                                            fontFamily = FontFamily.Serif,
                                            fontSize = preferences.englishFontSizeSp.sp,
                                            lineHeight = (preferences.englishFontSizeSp * 1.55f).sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            lineBreak = LineBreak.Simple
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun DuaTopLanguageTab(
    label: String,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) activeColor else MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(3.5.dp)
                .background(if (selected) activeColor else Color.Transparent)
        )
    }
}

private fun LazyListScope.renderStructuredUrduTranslationItems(
    structured: DuaStructuredUrduTranslation,
    headerLabel: String?,
    keyPrefix: String,
    urduFontSizeSp: Float,
    lineSpacingMultiplier: Float,
    arabicAlign: TextAlign,
    crimsonColor: Color,
    isDark: Boolean,
    showParagraphNumbers: Boolean
) {
    item(key = "${keyPrefix}_header_card") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!headerLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF281818) else Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, crimsonColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${keyPrefix}_header_badge")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = headerLabel,
                                style = LocalTextStyle.current.copy(
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = (urduFontSizeSp + 2f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor,
                                    textAlign = TextAlign.Center
                                )
                            )
                            val subInfo = listOf(
                                structured.title,
                                structured.subtitle,
                                structured.attribution,
                                structured.reciterCompanion,
                                structured.recommendedTime,
                                structured.source
                            ).filter { it.isNotBlank() }.joinToString(" • ")
                            if (subInfo.isNotBlank()) {
                                Text(
                                    text = subInfo,
                                    style = LocalTextStyle.current.copy(
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = (urduFontSizeSp - 2f).coerceAtLeast(14f).sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        lineBreak = LineBreak.Simple
                                    )
                                )
                            }
                        }
                    }
                }

                if (structured.bismillahTranslation.isNotBlank()) {
                    Text(
                        text = structured.bismillahTranslation,
                        style = LocalTextStyle.current.copy(
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = (urduFontSizeSp + 1f).sp,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }

    items(
        items = structured.paragraphs.indices.toList(),
        key = { "${keyPrefix}_para_$it" }
    ) { idx ->
        val para = structured.paragraphs[idx]
        val lineHeightSp = (urduFontSizeSp * lineSpacingMultiplier.coerceIn(1.45f, 2.4f)).sp
        val displayLine = if (showParagraphNumbers && structured.paragraphs.size > 1) {
            "${para.number}. ${para.text}"
        } else {
            para.text
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                if (!para.sectionNoteBefore.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) Color(0xFF1E2A24) else Color(0xFFF3EFE6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = para.sectionNoteBefore,
                            style = LocalTextStyle.current.copy(
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = (urduFontSizeSp + 1f).sp,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor,
                                textAlign = arabicAlign,
                                lineBreak = LineBreak.Simple
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    text = displayLine,
                    style = LocalTextStyle.current.copy(
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = urduFontSizeSp.sp,
                        lineHeight = lineHeightSp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = arabicAlign,
                        lineBreak = LineBreak.Simple
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (structured.closingNote.isNotBlank() || structured.recommendedReadingNote.isNotBlank() || structured.sourceNote.isNotBlank()) {
        item(key = "${keyPrefix}_closing_footer") {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                thickness = 0.8.dp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (structured.closingNote.isNotBlank()) {
                        Text(
                            text = structured.closingNote,
                            style = LocalTextStyle.current.copy(
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = (urduFontSizeSp * 0.9f).coerceAtLeast(14f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = arabicAlign,
                                lineBreak = LineBreak.Simple
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (structured.recommendedReadingNote.isNotBlank()) {
                        Text(
                            text = structured.recommendedReadingNote,
                            style = LocalTextStyle.current.copy(
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = (urduFontSizeSp * 0.9f).coerceAtLeast(14f).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = arabicAlign,
                                lineBreak = LineBreak.Simple
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (structured.sourceNote.isNotBlank()) {
                        Text(
                            text = structured.sourceNote,
                            style = LocalTextStyle.current.copy(
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = (urduFontSizeSp * 0.84f).coerceAtLeast(13f).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = arabicAlign,
                                lineBreak = LineBreak.Simple
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

val DUA_ABU_HAMZA_THUMALI_URDU_PARAGRAPHS = listOf(
    "اے میرے معبود! مجھے اپنی سزا کے ذریعے ادب نہ سکھا اور اپنی تدبیر میں میرے ساتھ چال نہ کر۔ اے میرے رب! میرے لیے بھلائی کہاں سے آئے، جبکہ وہ تیرے سوا کہیں نہیں ملتی؟ اور مجھے نجات کہاں سے ملے، جبکہ تیرے سوا کوئی اس کی طاقت نہیں رکھتا؟ نہ وہ شخص جس نے نیکی کی، تیری مدد سے بے نیاز ہے، اور نہ وہ جس نے برائی کی اور تجھ پر دلیری کی، وہ تیری قدرت سے باہر نہیں نکل سکتا۔ اے رب، اے رب، اے رب! (اتنا دہراؤ کہ سانس ٹوٹ جائے)",
    "میں نے تیرے ہی ذریعے تجھے پہچانا، اور تو نے ہی مجھے اپنی طرف رہنمائی کی اور مجھے اپنی طرف بلایا۔ اگر تو نہ ہوتا تو میں یہ بھی نہ جانتا کہ تو کون ہے۔",
    "تمام تعریفیں اس اللہ کے لیے ہیں جسے میں پکارتا ہوں تو وہ مجھے جواب دیتا ہے، اگرچہ جب وہ مجھے پکارتا ہے تو میں سستی کرتا ہوں۔ اور تمام تعریفیں اس اللہ کے لیے ہیں جس سے میں مانگتا ہوں تو وہ مجھے دیتا ہے، اگرچہ جب وہ مجھ سے قرض مانگتا ہے تو میں بخل کرتا ہوں۔ اور تمام تعریفیں اس اللہ کے لیے ہیں جسے میں جب چاہوں اپنی ضرورت کے لیے پکارتا ہوں اور بغیر کسی سفارشی کے اس سے تنہائی میں راز کی باتیں کرتا ہوں، تو وہ میری حاجت پوری فرما دیتا ہے۔",
    "تمام تعریفیں اس اللہ کے لیے ہیں جس کے سوا میں کسی کو نہیں پکارتا، اور اگر میں کسی اور کو پکاروں تو وہ میری دعا قبول نہیں کرے گا۔ اور تمام تعریفیں اس اللہ کے لیے ہیں جس کے سوا میں کسی سے امید نہیں رکھتا، اور اگر کسی اور سے امید رکھوں تو وہ میری امید توڑ دے گا۔",
    "اور تمام تعریفیں اس اللہ کے لیے ہیں جس نے مجھے اپنے سپرد کیا تو عزت دی اور لوگوں کے سپرد نہیں کیا کہ وہ میری توہین کریں۔ اور تمام تعریفیں اس اللہ کے لیے ہیں جس نے مجھ سے دوستی کی حالانکہ وہ مجھ سے بے نیاز ہے۔ اور تمام تعریفیں اس اللہ کے لیے ہیں جو مجھ پر اتنا بردبار ہے کہ گویا میرا کوئی گناہ ہی نہیں۔ پس میرا رب میرے نزدیک سب سے زیادہ تعریف کے لائق ہے اور میری حمد کا سب سے زیادہ حق رکھتا ہے۔",
    "اے اللہ! میں تیری طرف حاجتوں کے راستے کھلے ہوئے پاتا ہوں، اور تیرے پاس امیدوں کے چشمے بھرے ہوئے پاتا ہوں، اور تیرے فضل سے مدد مانگنا ہر امیدوار کے لیے عام ہے، اور پکارنے والوں کے لیے تیری دعا کے دروازے کھلے ہیں۔",
    "اور میں جانتا ہوں کہ تو امید رکھنے والوں کے لیے قبولیت کی جگہ ہے اور مصیبت زدوں کے لیے فریاد رسی کا مرکز ہے، اور بیشک تیری سخاوت کی لگن اور تیرے فیصلے پر راضی ہونا بخیلوں کے روکنے کا بہترین بدل ہے، اور بیشک تیری طرف سفر کرنے والے کی مسافت بہت قریب ہے، اور تو اپنی مخلوق سے اوجھل نہیں ہوتا مگر یہ کہ ان کے اعمال خود حجاب بن جائیں۔",
    "اور میں نے اپنی طلب کے ساتھ تیرا قصد کیا ہے، اور اپنی حاجت کے ساتھ تیری طرف توجہ کی ہے، اور تجھ ہی سے فریاد کی ہے، اور تیری دعا کا وسیلہ پکڑا ہے، بغیر اس کے کہ میں سنے جانے کا مستحق ہوں یا معافی کا حقدار ہوں، بلکہ صرف تیرے کرم پر بھروسے اور تیرے سچے وعدے پر اعتماد اور تیری توحید پر ایمان کی پناہ کی وجہ سے۔",
    "اے اللہ! تو نے خود فرمایا ہے اور تیرا قول حق ہے اور تیرا وعدہ سچا ہے: \"اللہ سے اس کا فضل مانگو، بیشک اللہ تم پر بہت رحم کرنے والا ہے\"۔ اے میرے آقا! یہ تیری صفت نہیں کہ تو مانگنے کا حکم دے اور پھر عطا سے روکے، حالانکہ تو اپنی سلطنت والوں پر احسان کرنے والا ہے۔",
    "اے میرے معبود! تو نے بچپن میں اپنی نعمتوں اور احسان سے میری پرورش کی، اور بڑے ہونے پر میرا نام بلند کیا۔ اے میرے مولا! تیری معرفت ہی تیری طرف میری دلیل ہے، اور تیری محبت ہی تیرے پاس میری سفارشی ہے۔",
    "اے میرے آقا! میں تجھے اس زبان سے پکارتا ہوں جسے گناہوں نے گونگا کر دیا ہے۔ اے میرے رب! میں تجھ سے اس دل کے ساتھ راز کی باتیں کرتا ہوں جسے جرم نے ہلاک کر دیا ہے۔ اے میرے مولا! جب میں اپنے گناہ دیکھتا ہوں تو ڈر جاتا ہوں، اور جب تیرا کرم دیکھتا ہوں تو امید پیدا ہو جاتی ہے۔ پس اگر تو معاف کر دے تو تو بہترین رحم کرنے والا ہے، اور اگر سزا دے تو تو ظالم نہیں۔ اے میرے آقا! میری امید بڑی ہے اور میرا عمل برا ہے، پس مجھے اپنی معافی سے میری امید کے برابر عطا فرما، اور میرے برے عمل پر میری گرفت نہ کر۔",
    "اے میرے آقا! میں تیرے فضل کی پناہ لیتا ہوں، تجھ سے بھاگ کر تیری ہی طرف آتا ہوں، اُس معافی کا طلبگار ہوں جس کا تو نے اس شخص سے وعدہ کیا ہے جو تیرے بارے میں اچھا گمان رکھے۔ اے میرے رب! میں کیا ہوں اور میری کیا حیثیت؟ مجھے اپنے فضل سے بخش دے اور اپنی معافی کا مجھ پر صدقہ کر۔ اے رب! مجھے اپنے پردے میں چھپا لے، اور اپنی کریم ذات کے صدقے میری سرزنش سے درگزر فرما۔ بلکہ اس لیے کہ اے میرے رب! تو بہترین پردہ پوش، بہترین فیصلہ کرنے والا اور سب سے زیادہ کرم کرنے والا ہے۔ تو عیوب چھپانے والا، گناہوں کو بخشنے والا اور پوشیدہ چیزوں کا جاننے والا ہے۔ تو اپنے کرم سے گناہ چھپاتا ہے اور اپنی بردباری سے سزا میں دیر کرتا ہے۔ پس تمام تعریفیں تیرے علم کے باوجود تیری بردباری پر ہیں، اور تیری قدرت کے باوجود تیری معافی پر ہیں۔",
    "اے بردبار! اے کریم! اے زندہ! اے قائم رہنے والے! اے گناہ بخشنے والے! اے توبہ قبول کرنے والے! اے بڑے احسان والے! اے قدیم احسان والے! کہاں ہے تیرا خوبصورت پردہ؟ کہاں ہے تیری عظیم معافی؟ کہاں ہے تیری قریب کشائش؟ کہاں ہے تیری فوری فریاد رسی؟ کہاں ہے تیری وسیع رحمت؟ کہاں ہیں تیری بہترین عطائیں؟ کہاں ہیں تیری خوشگوار بخششیں؟ کہاں ہے تیرا بڑا فضل؟ کہاں ہے تیرا کرم اے کریم؟ ان سب کے ذریعے اور حضرت محمد اور ان کی آل کے صدقے مجھے بچا لے اور اپنی رحمت سے مجھے چھٹکارا دے۔",
    "میں تیری سزا سے نجات کے لیے اپنے اعمال پر بھروسہ نہیں کرتا، بلکہ اپنے اوپر تیرے فضل پر بھروسہ کرتا ہوں، کیونکہ تو ہی تقویٰ اور مغفرت کا مالک ہے۔ ہم نہیں جانتے کہ ہم کس بات کا شکر ادا کریں؟ اس خوبصورتی کا جو تو پھیلاتا ہے، یا اس برائی کا جسے تو چھپاتا ہے، یا اس عظیم آزمائش اور انعام کا جو تو نے دیا، یا ان بہت سی چیزوں کا جن سے تو نے نجات اور عافیت عطا فرمائی؟",
    "اے اس کے محبوب جو تجھ سے محبت کرے! اے اس کی آنکھوں کی ٹھنڈک جو تیری پناہ لے اور سب سے کٹ کر تیرا ہو جائے! تو احسان کرنے والا ہے اور ہم برائی کرنے والے ہیں۔ پس اے میرے رب! جو برائی ہمارے پاس ہے اسے اپنی خوبصورتی کے ذریعے معاف فرما۔ پس تیری عزت کی قسم اے میرے آقا! اگر تو مجھے دھتکار بھی دے تو میں تیرے دروازے سے نہیں ہٹوں گا اور تیری خوشامد سے باز نہیں آؤں گا، کیونکہ مجھے تیری سخاوت اور کرم کی معرفت حاصل ہو چکی ہے۔ اے رب! بیشک ہمیں تجھ سے بڑی اور لمبی امیدیں ہیں، ہمیں تجھ سے عظیم توقعات ہیں۔ ہم نے تیری نافرمانی کی جبکہ ہم امید رکھتے ہیں کہ تو ہمیں چھپائے گا، اور ہم نے تجھے پکارا جبکہ امید رکھتے ہیں کہ تو قبول فرمائے گا۔ پس اے ہمارے مولا! ہماری امیدوں کو پورا فرما۔",
    "اے اللہ! ہمیں اپنے ذکر میں مشغول فرما، اپنی ناراضی سے پناہ دے، اپنے عذاب سے بچا، اور اپنی عطاؤں سے ہمیں رزق دے۔ اپنے فضل سے ہم پر انعام فرما، اور ہمیں اپنے گھر کا حج اور اپنے نبی کی قبر کی زیارت نصیب فرما، جن پر تیری رحمتیں اور خوشنودی ہو۔",
    "اے اللہ! مجھے اور میرے والدین کو بخش دے، اور ان پر ویسا ہی رحم فرما جیسا انہوں نے بچپن میں مجھ پر کیا۔ ان کے احسان کا بدلہ احسان سے دے اور ان کی برائیوں کو معاف فرما۔ اے اللہ! تمام مومن مردوں اور مومن عورتوں کو بخش دے، زندہ ہوں یا مردہ، اور ہمارے اور ان کے درمیان بھلائیوں کا سلسلہ قائم رکھ۔",
    "اے میرے آقا! شاید تو نے مجھے اپنے دروازے سے دھتکار دیا ہے، یا اپنی خدمت سے دور کر دیا ہے؟ یا شاید تو نے مجھے اپنے حق کو ہلکا کرتے دیکھا تو ایک طرف کر دیا؟ یا شاید تو نے مجھے اپنی طرف سے منہ پھیرتے دیکھا تو ناراض ہو گیا؟ یا شاید تو نے مجھے جھوٹوں کے مقام میں پایا تو رد کر دیا؟ یا شاید تو نے مجھے اپنی نعمتوں کا ناشکرا پایا تو محروم کر دیا؟ یا شاید تو نے مجھے علماء کی مجالس سے غائب پایا تو تنہا چھوڑ دیا؟ یا شاید تو نے مجھے غافلوں میں دیکھا تو اپنی رحمت سے مایوس کر دیا؟ یا شاید تو نے مجھے لغویات میں مشغول پایا تو انہی کے حوالے کر دیا؟ یا شاید تو نے میری دعا سننا پسند نہ کیا تو دور کر دیا؟ یا شاید تو نے میرے جرم اور خطاؤں کا بدلہ دیا ہے؟ یا شاید بے حیائی کی سزا دی ہے؟ پس اے میرے رب! اگر تو معاف کرے تو تو نے مجھ سے پہلے بہت گناہگاروں کو معاف کیا ہے۔",
    "میں وہ چھوٹا ہوں جسے تو نے پالا، میں وہ جاہل ہوں جسے تو نے سکھایا، میں وہ گمراہ ہوں جسے تو نے ہدایت دی، میں وہ پست ہوں جسے تو نے بلند کیا، میں وہ خوفزدہ ہوں جسے تو نے امن دیا، میں وہ بھوکا ہوں جسے تو نے سیر کیا، میں وہ پیاسا ہوں جسے تو نے سیراب کیا، میں وہ گناہگار ہوں جس کی تو نے پردہ پوشی کی۔",
    "مجھے کیا ہوا کہ میں نہ روؤں؟ میں اپنی جان نکلنے کے لیے روتا ہوں، اپنی قبر کی تاریکی کے لیے روتا ہوں، اپنی قبر کی تنگی کے لیے روتا ہوں، منکر اور نکیر کے سوالوں کے لیے روتا ہوں۔",
    "اے میرے آقا! میرا سہارا تجھ پر ہے، میرا بھروسہ تجھ پر ہے، میری امید تجھ پر ہے، میرا توکل تجھ پر ہے، اور تیری رحمت سے میرا تعلق ہے۔ اے میرے معبود اور آقا! تیری عزت اور جلال کی قسم! اگر تو نے میرے گناہوں کا مطالبہ کیا تو میں تیری معافی کا مطالبہ کروں گا، اور اگر تو نے میری کمینگی کا مطالبہ کیا تو میں تیرے کرم کا مطالبہ کروں گا، اور اگر تو نے مجھے آگ میں ڈالا تو میں آگ والوں کو بتا دوں گا کہ میں تجھ سے محبت کرتا تھا۔",
    "اے میرے معبود! اگر میری موت قریب آ گئی ہے اور میرا عمل مجھے تیرے قریب نہ لا سکا، تو میں اپنے گناہوں کا اعتراف تیرے حضور اپنا وسیلہ بناتا ہوں۔ اے وہ جو تھوڑا قبول کرے اور بہت کچھ معاف کر دے! میرا تھوڑا عمل قبول فرما اور میری بہت سی خطاؤں سے درگزر کر، بیشک تو رحم کرنے والا اور بخشنے والا ہے۔"
)

val HADITH_E_KISA_URDU_SECTIONS: List<Pair<String, List<String>>> = listOf(
    "حدیثِ کساء کا واقعہ" to listOf(
        "یہ حدیث حضرت فاطمہ زہرا سلام اللہ علیہا سے مروی ہے، جس میں آپ فرماتی ہیں کہ ایک دن میرے والد رسول اللہ صلی اللہ علیہ وآلہ میرے پاس تشریف لائے۔",
        "میں نے عرض کیا: بابا جان! میں آپ کو کمزوری سے اللہ کی پناہ میں دیتی ہوں۔ فرمایا: اے فاطمہ! یمنی کساء (چادر) لاؤ اور مجھے اس سے ڈھانپ دو۔",
        "تب میں یمنی چادر لے آئی اور وہ بابا جان کو اوڑھا دی۔ اور میں دیکھ رہی تھی کہ آپ کا چہرۂ مبارک چمک رہا تھا، جس طرح چودھویں رات کو چاند پوری طرح چمکتا ہے۔",
        "پھر تھوڑی ہی دیر گزری تھی کہ میرے بیٹے حسن وہاں آ گئے اور بولے: سلام ہو آپ پر اے والدۂ محترمہ! میں نے کہا: اور تم پر سلام ہو اے میری آنکھ کے تارے اور میرے دل کے ٹکڑے۔",
        "پھر امام حسین علیہ السلام تشریف لائے اور سلام کیا۔ میں نے جواب دیا: اور تم پر بھی سلام ہو اے میرے بیٹے، میرے آنکھ کے تارے اور میرے لخت جگر۔ آپ نے فرمایا: امی جان! میں آپ کے ہاں پاکیزہ خوشبو محسوس کر رہا ہوں، جیسے میرے نانا جان رسول خدا کی خوشبو ہو۔ میں نے کہا: ہاں، وہ تمہارے نانا جان چادر اوڑھے ہوئے ہیں۔",
        "اس پر حسن چادر کی طرف بڑھے اور کہا: سلام ہو آپ پر اے نانا جان، اے خدا کے رسول! کیا مجھے اجازت ہے کہ میں آپ کے پاس چادر میں آ جاؤں؟ آپ نے فرمایا: تم پر بھی سلام ہو اے میرے بیٹے اور اے میرے حوض کے مالک، میں تمہیں اجازت دیتا ہوں۔ پس حسن آپ کے ساتھ چادر میں پہنچ گئے۔",
        "پھر حسین چادر کے قریب آئے اور کہا: سلام ہو آپ پر اے نانا جان! کیا مجھے بھی اجازت ہے کہ میں چادر میں آ جاؤں؟ آپ نے فرمایا: تم پر بھی سلام ہو اے میرے بیٹے اور اے میری امت کی شفاعت کرنے والے، میں تمہیں اجازت دیتا ہوں۔ تب حسین ان دونوں کے پاس چادر میں چلے گئے۔",
        "اس کے بعد ابو الحسن علی بن ابی طالب بھی وہاں آ گئے اور بولے: سلام ہو آپ پر اے رسول خدا کی دختر! میں نے کہا: آپ پر بھی سلام ہو اے ابو الحسن، اے مومنوں کے امیر۔ وہ کہنے لگے: اے فاطمہ! میں آپ کے ہاں پاکیزہ خوشبو محسوس کر رہا ہوں، جیسے میرے بھائی اور میرے چچا زاد رسول خدا کی خوشبو ہو۔ میں نے جواب دیا: ہاں، وہ آپ کے دونوں بیٹوں سمیت چادر کے اندر ہیں۔",
        "پھر علی چادر کے قریب ہوئے اور کہا: سلام ہو آپ پر اے خدا کے رسول! کیا مجھے اجازت ہے کہ میں بھی آپ کے پاس چادر میں آ جاؤں؟ آپ نے ان سے کہا: اور تم پر بھی سلام ہو اے میرے بھائی، میرے قائم مقام، میرے جانشین اور میرے علم بردار، میں تمہیں اجازت دیتا ہوں۔ پس علی بھی چادر میں پہنچ گئے۔"
    ),
    "اہلِ بیتؑ کے بارے میں رسول اللہؐ کی دعا" to listOf(
        "پھر میرے والد رسول اللہ صلی اللہ علیہ وآلہ نے چادر کے دونوں کنارے پکڑے، دائیں ہاتھ سے آسمان کی طرف اشارہ کر کے فرمایا:",
        "اے خدا! یقیناً یہ ہیں میرے اہل بیت، میرے خاص لوگ، اور میرے حامی۔ ان کا گوشت میرا گوشت اور ان کا خون میرا خون ہے۔ جو انہیں ستائے وہ مجھے ستاتا ہے اور جو انہیں رنجیدہ کرے وہ مجھے رنجیدہ کرتا ہے۔ جو ان سے لڑے میں بھی اس سے لڑوں گا، جو ان سے صلح رکھے میں بھی اس سے صلح رکھوں گا۔ میں ان کے دشمن کا دشمن اور ان کے دوست کا دوست ہوں۔ کیونکہ وہ مجھ سے ہیں اور میں ان سے ہوں۔ پس اے خدا تو قرار دے اپنی عنایتیں اور اپنی برکتیں اور اپنی رحمت اور اپنی بخشش اور اپنی خوشنودی، میرے اور ان کیلئے۔ اور ان سے ناپاکی کو دور رکھ، ان کو پاک کر، بہت ہی پاک۔"
    ),
    "اللہ تعالیٰ کا خطاب" to listOf(
        "اس پر خدائے بزرگ و برتر نے فرمایا: اے میرے فرشتو اور اے آسمان میں رہنے والو! بے شک میں نے یہ مضبوط آسمان پیدا نہیں کیا اور نہ پھیلی ہوئی زمین، نہ چمکتا ہوا چاند، نہ روشن تر سورج، نہ گھومتے ہوئے سیارے، نہ تھلکتا ہوا سمندر اور نہ تیرتی ہوئی کشتی، مگر سب چیزیں تم پانچوں کی محبت میں پیدا کی ہیں۔"
    ),
    "جبرائیلؑ کی آمد" to listOf(
        "پھر جبرائیل امین زمین پر اتر آئے اور عرض کی: سلام ہو آپ پر اے خدا کے رسول! خدائے بلند و برتر آپ کو سلام کہتا ہے اور آپ کو درود اور بزرگواری سے خاص کرتا ہے اور آپ سے کہتا ہے: مجھے اپنے عزت و جلال کی قسم، بے شک میں نے نہیں پیدا کیا مضبوط آسمان اور نہ پھیلی ہوئی زمین، نہ چمکتا ہوا چاند، نہ روشن تر سورج، نہ گھومتے ہوئے سیارے، نہ تھلکتا ہوا سمندر اور نہ تیرتی ہوئی کشتی، مگر سب چیزیں تم پانچوں کی محبت میں پیدا کی ہیں۔ اور خدا نے مجھے اجازت دی ہے کہ آپ کے ساتھ چادر میں داخل ہو جاؤں۔ تو اے خدا کے رسول کیا آپ بھی اجازت دیتے ہیں؟",
        "تب رسول خدا نے فرمایا: تم پر بھی سلام ہو اے خدا کی وحی کے امین! ہاں میں تجھے اجازت دیتا ہوں۔ پھر جبرائیل بھی ہمارے ساتھ چادر میں داخل ہو گئے۔"
    ),
    "آیتِ تطہیر" to listOf(
        "پھر جبرائیل نے میرے بابا جان سے کہا کہ یقیناً خدا آپ لوگوں کو وحی بھیجتا اور کہتا ہے:",
        "بے شک خدا نے یہ ارادہ کر لیا ہے کہ آپ لوگوں سے ناپاکی کو دور کرے اے اہل بیت اور آپ کو پاک و پاکیزہ رکھے۔",
        "حوالہ: سورۃ الاحزاب، آیت 33۔"
    ),
    "حدیثِ کساء کی فضیلت" to listOf(
        "تب علی نے میرے بابا جان سے کہا: اے خدا کے رسول! مجھے بتایئے کہ ہم لوگوں کا اس چادر کے اندر آ جانا خدا کے ہاں کیا فضیلت رکھتا ہے؟",
        "تب حضرت رسول خدا صلی اللہ علیہ وآلہ نے فرمایا: اس خدا کی قسم جس نے مجھے سچا نبی بنایا اور لوگوں کی نجات کی خاطر مجھے رسالت کے لیے چنا، اہل زمین کی محفلوں میں سے جس محفل میں ہماری یہ حدیث بیان کی جائے گی اور اس میں ہمارے شیعہ اور دوست دار جمع ہوں گے، تو ان پر خدا کی رحمت نازل ہو گی، فرشتے ان کو حلقے میں لے لیں گے اور جب تک وہ لوگ محفل سے رخصت نہ ہوں گے وہ ان کے لیے بخشش کی دعا کریں گے۔",
        "اس پر علی بولے: خدا کی قسم ہم کامیاب ہو گئے اور رب کعبہ کی قسم ہمارے شیعہ بھی کامیاب ہوں گے۔",
        "تب حضرت رسول نے دوبارہ فرمایا: اے علی، اس خدا کی قسم جس نے مجھے سچا نبی بنایا اور لوگوں کی نجات کی خاطر مجھے رسالت کے لیے چنا، اہل زمین کی محفلوں میں سے جس محفل میں ہماری یہ حدیث بیان کی جائے گی اور اس میں ہمارے شیعہ اور دوست دار جمع ہوں گے، تو ان میں جو کوئی دکھی ہو گا، خدا اس کا دکھ دور کر دے گا، جو کوئی غمزدہ ہو گا، خدا اس کو غم سے چھٹکارا دے گا اور جو کوئی حاجت مند ہو گا، خدا اس کی حاجت پوری کرے گا۔",
        "تب علی کہنے لگے: بخدا ہم نے کامیابی اور برکت پائی اور اسی طرح ہمارے شیعہ بھی دنیا و آخرت میں کامیاب و سعادت مند ہوں گے، رب کعبہ کی قسم۔"
    )
)


