package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.GreenScrollProgressBar
import com.example.ui.components.UniversalSearchFab
import com.example.ui.components.rememberScrollProgress
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import com.example.audio.ArabicWordToken
import com.example.audio.OfflineMisharyReciter
import com.example.audio.QuranGlobalAyahMapper
import com.example.audio.RecitationWindowState
import com.example.audio.VerseAudioPlaybackManager
import com.example.audio.VerseAudioState
import com.example.audio.VersePlayStatus
import com.example.data.model.Ayah
import com.example.data.model.QuranTafsirSelection
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.repository.MohsinAliNajafiTafsirProvider
import com.example.ui.components.CompactVersePlayButton
import com.example.ui.components.MushafFlourish
import com.example.ui.components.MushafJustifiedArabicText
import com.example.ui.components.buildMushafTextModel
import com.example.ui.theme.ArabicTypography
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.containsUrduScript
import kotlinx.coroutines.delay
import java.util.Locale

private enum class QuranReaderMode {
    TRANSLATION,
    READING
}

private val ARABIC_DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

private fun stripArabicDiacritics(text: String): String =
    text.replace('ٱ', 'ا')
        .replace(ARABIC_DIACRITICS_REGEX, "")
        .trim()

@Composable
fun QuranListScreen(
    surahs: List<Surah>,
    onSelectSurah: (Int) -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val dividerColor = if (isDark) Color(0xFF2D3833) else Color(0xFFC4C4C4)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header matching the attached screenshot: Left Back Arrow | Center "قرآن" | Red Bottom Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("quran_list_back_button")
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
                    text = "قرآن",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 44.sp,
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 2.dp, bottom = 84.dp)
            ) {
                items(surahs, key = { it.number }) { surah ->
                    SurahListRow(
                        surah = surah,
                        crimsonColor = crimsonColor,
                        onClick = { onSelectSurah(surah.number) }
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 0.8.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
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
private fun SurahListRow(
    surah: Surah,
    crimsonColor: Color,
    onClick: () -> Unit
) {
    val cleanArabicTitle = remember(surah.arabicName) {
        stripArabicDiacritics(surah.arabicName)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp)
            .testTag("surah_card_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: 2-digit Surah number (01, 02, 03...)
        Text(
            text = String.format(Locale.US, "%02d", surah.number),
            fontFamily = FontFamily.Serif,
            fontSize = 25.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.width(56.dp)
        )

        // Center: Crimson Arabic Surah Name + Black Serif English Name below
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = cleanArabicTitle,
                fontFamily = ScheherazadeNewFontFamily,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = crimsonColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = surah.englishName,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }

        // Right: "آیات 7" / "آیات 286" in crimson
        Row(
            modifier = Modifier.width(86.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "آیات ",
                fontFamily = JameelNooriNastaliqFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = crimsonColor
            )
            Text(
                text = surah.ayahCount.toString(),
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = crimsonColor
            )
        }
    }
}

@Composable
fun SurahDetailScreen(
    surah: Surah,
    preferences: UserPreferences,
    initialAyahNumber: Int = -1,
    onBack: () -> Unit,
    onAdjustFont: (Float) -> Unit,
    onSetArabicFontSize: (Float) -> Unit = {},
    onSetUrduFontSize: (Float) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onToggleUrdu: (Boolean) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onSelectQuranTafsir: (QuranTafsirSelection) -> Unit = {},
    onSaveLastRead: (Int, Int) -> Unit = { _, _ -> },
    onToggleBookmark: (Int, Int) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val recitationState by OfflineMisharyReciter.state.collectAsStateWithLifecycle()
    val verseAudioState by VerseAudioPlaybackManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        OfflineMisharyReciter.ensureInitialized(context)
    }

    DisposableEffect(surah.number) {
        onDispose {
            OfflineMisharyReciter.stopAndDismiss()
            VerseAudioPlaybackManager.stopAndRelease()
        }
    }

    var expandedTafsirAyah by remember { mutableStateOf<Int?>(null) }
    var readerMode by remember(preferences.showQuranTranslation, initialAyahNumber) {
        mutableStateOf(
            if (initialAyahNumber > 0 || preferences.showQuranTranslation) {
                QuranReaderMode.TRANSLATION
            } else {
                QuranReaderMode.READING
            }
        )
    }
    var highlightedAyah by remember(surah.number, initialAyahNumber) {
        mutableStateOf(if (initialAyahNumber > 0) initialAyahNumber else null)
    }
    val listState = rememberLazyListState()
    var showSettingsMenu by remember { mutableStateOf(false) }
    var isToolbarVisible by remember(surah.number) { mutableStateOf(true) }
    var isProgrammaticJump by remember(surah.number) { mutableStateOf(initialAyahNumber > 0) }

    LaunchedEffect(surah.number, initialAyahNumber) {
        if (initialAyahNumber > 0) {
            isProgrammaticJump = true
            readerMode = QuranReaderMode.TRANSLATION
            val headerCount = if (surah.number != 1 && surah.number != 9) 1 else 0
            val targetIdx = headerCount + (initialAyahNumber - 1).coerceIn(0, (surah.ayahs.size - 1).coerceAtLeast(0))
            listState.scrollToItem(targetIdx)
            isToolbarVisible = true
            isProgrammaticJump = false
            highlightedAyah = initialAyahNumber
            delay(3_500L)
            highlightedAyah = null
        }
    }

    LaunchedEffect(surah.number, preferences.rememberLastReadQuran) {
        if (preferences.rememberLastReadQuran) {
            onSaveLastRead(surah.number, if (initialAyahNumber > 0) initialAyahNumber else 1)
        }
    }

    LaunchedEffect(listState, surah.number) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (!isProgrammaticJump) {
                    if (index == 0 && offset <= 8) {
                        isToolbarVisible = true
                    } else if (index > prevIndex || (index == prevIndex && offset - prevOffset > 12)) {
                        if (!showSettingsMenu) {
                            isToolbarVisible = false
                        }
                    } else if (index < prevIndex || (index == prevIndex && prevOffset - offset > 12)) {
                        isToolbarVisible = true
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }

    val toolbarNestedScrollConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -4f && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8)) {
                    if (!showSettingsMenu) {
                        isToolbarVisible = false
                    }
                } else if (dy > 4f) {
                    isToolbarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    val readingModeChunks = remember(surah.ayahs) {
        if (surah.ayahs.isEmpty()) emptyList() else surah.ayahs.chunked(20)
    }

    val scrollProgress = listState.rememberScrollProgress()
    val animatedScrollProgress by animateFloatAsState(
        targetValue = scrollProgress,
        animationSpec = tween(durationMillis = 120, easing = LinearOutSlowInEasing),
        label = "quran_scroll_progress"
    )

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val goldenActiveBg = if (isDark) Color(0xFFD4AF37) else Color(0xFFD4AF37)
    val goldenActiveContent = Color(0xFF1A1200)
    val goldenBorder = if (isDark) Color(0xFFE5C158) else Color(0xFFB88A14)
    val goldenInactiveBg = if (isDark) Color(0xFF000000) else Color(0xFFFFFCF2)
    val goldenInactiveContent = if (isDark) Color(0xFFE5C158) else Color(0xFF7A5908)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(toolbarNestedScrollConnection)
        ) {
            // 1. Thin green reading progress bar at the very top immediately below Android Status Bar
            GreenScrollProgressBar(progress = animatedScrollProgress)

            // 2. Collapsible toolbar (hides on scroll down, immediately reveals on scroll up)
            AnimatedVisibility(
                visible = isToolbarVisible || showSettingsMenu,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(durationMillis = 150)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
                modifier = Modifier.testTag("quran_toolbar_container")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                        .testTag("quran_reading_toolbar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Corner: Circular Frosted Back Button (.read-circle)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                            .testTag("back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Navigate back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Center: Compact Pill Golden Translation / Reading Switcher (.read-mode-bar pill)
                    Surface(
                        shape = CircleShape,
                        color = goldenInactiveBg,
                        border = BorderStroke(1.dp, goldenBorder.copy(alpha = 0.55f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 8.dp)
                            .widthIn(min = 176.dp, max = 210.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isTransSelected = readerMode == QuranReaderMode.TRANSLATION
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isTransSelected) goldenActiveBg else Color.Transparent)
                                    .clickable { readerMode = QuranReaderMode.TRANSLATION }
                                    .testTag("quran_mode_translation"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Translation",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isTransSelected) goldenActiveContent else goldenInactiveContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val isReadSelected = readerMode == QuranReaderMode.READING
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isReadSelected) goldenActiveBg else Color.Transparent)
                                    .clickable { readerMode = QuranReaderMode.READING }
                                    .testTag("quran_mode_reading"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Reading",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isReadSelected) goldenActiveContent else goldenInactiveContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Right Corner: Circular Frosted Settings Button + Popup Box (.read-circle)
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { showSettingsMenu = true }
                                .testTag("quran_settings_menu_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Quran display settings",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSettingsMenu,
                            onDismissRequest = { showSettingsMenu = false },
                            modifier = Modifier
                                .width(300.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            QuranQuickSettingsPopupContent(
                                preferences = preferences,
                                onAdjustFont = onAdjustFont,
                                onSetArabicFontSize = onSetArabicFontSize,
                                onSetUrduFontSize = onSetUrduFontSize,
                                onSetThemeMode = onSetThemeMode,
                                onToggleUrdu = onToggleUrdu,
                                onToggleTransliteration = onToggleTransliteration,
                                onToggleTranslation = onToggleTranslation,
                                onSelectQuranTafsir = onSelectQuranTafsir
                            )
                        }
                    }
                }
            }

            // 3. Quran Reading Content (.mushaf-page)
            val isReadingMode = readerMode == QuranReaderMode.READING
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("quran_reading_list"),
                contentPadding = PaddingValues(
                    start = if (isReadingMode) 3.dp else 6.dp,
                    end = if (isReadingMode) 3.dp else 6.dp,
                    top = if (isReadingMode) 6.dp else 4.dp,
                    bottom = 88.dp
                )
            ) {
                if (isReadingMode) {
                    // .mushaf-top + .mushaf-banner with golden MushafFlourish ornaments
                    item(key = "mushaf_surah_banner") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Surah ${surah.englishName}",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                                )
                                Text(
                                    text = "${surah.ayahCount} Ayahs",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                                )
                            }
                            MushafFlourish(color = goldenBorder)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = surah.arabicName,
                                    style = ArabicTypography.headerTextStyle(
                                        baseStyle = LocalTextStyle.current,
                                        fontSizeSp = 24f,
                                        lineSpacingMultiplier = 1.75f,
                                        color = MaterialTheme.colorScheme.onBackground
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            MushafFlourish(color = goldenBorder)
                        }
                    }
                }

                // Centered Bismillah header (.mushaf-basmala) — Surah 1 has it as Ayah 1; Surah 9 omits it
                if (surah.number != 1 && surah.number != 9) {
                    item(key = "bismillah_header") {
                        val bismillahKey = QuranGlobalAyahMapper.ayahKey(1, 1)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactVersePlayButton(
                                    audioKey = bismillahKey,
                                    audioState = verseAudioState,
                                    isDark = isDark,
                                    onClick = {
                                        VerseAudioPlaybackManager.toggleQuranAyah(
                                            context = context,
                                            surahNumber = 1,
                                            ayahNumber = 1,
                                            totalAyahsInSurah = 7
                                        )
                                    },
                                    testTagName = "bismillah_play_button"
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                            style = ArabicTypography.headerTextStyle(
                                                baseStyle = LocalTextStyle.current,
                                                fontSizeSp = 29f,
                                                lineSpacingMultiplier = 2.15f,
                                                color = MaterialTheme.colorScheme.onBackground
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(48.dp))
                            }
                        }
                    }
                }

                if (isReadingMode) {
                    items(
                        items = readingModeChunks,
                        key = { chunk -> "reading_chunk_${chunk.first().number}" }
                    ) { chunk ->
                        ContinuousArabicMushafBlock(
                            surahNumber = surah.number,
                            ayahs = chunk,
                            arabicFontSizeSp = preferences.arabicFontSizeSp,
                            lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                            textAlignmentPref = preferences.textAlignmentPref,
                            recitationState = recitationState,
                            verseAudioState = verseAudioState,
                            onTapToken = { srcKey, tokens, hitIdx ->
                                OfflineMisharyReciter.reciteWordByIndex(
                                    context = context,
                                    sourceKey = srcKey,
                                    tokens = tokens,
                                    hitIdx = hitIdx
                                )
                            },
                            onTapAyahPlay = { sNum, aNum ->
                                VerseAudioPlaybackManager.toggleQuranAyah(
                                    context = context,
                                    surahNumber = sNum,
                                    ayahNumber = aNum,
                                    totalAyahsInSurah = surah.ayahCount
                                )
                            }
                        )
                    }
                } else {
                    items(surah.ayahs, key = { it.number }) { ayah ->
                        val isTafsirOpen = expandedTafsirAyah == ayah.number
                        val bookmarkKey = "${surah.number}:${ayah.number}"
                        val isBookmarked = preferences.quranBookmarks.contains(bookmarkKey)

                        MushafAyahBlock(
                            surah = surah,
                            ayah = ayah,
                            arabicFontSizeSp = preferences.arabicFontSizeSp,
                            translationFontSizeSp = preferences.urduFontSizeSp,
                            englishFontSizeSp = preferences.englishFontSizeSp,
                            lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                            textAlignmentPref = preferences.textAlignmentPref,
                            showUrdu = preferences.showUrdu && preferences.showQuranTranslation,
                            showTransliteration = preferences.showTransliteration,
                            showTranslation = preferences.showTranslation && preferences.showQuranTranslation,
                            selectedQuranTafsir = preferences.selectedQuranTafsir,
                            isBookmarked = isBookmarked,
                            isTafsirExpanded = isTafsirOpen,
                            isHighlighted = highlightedAyah == ayah.number,
                            recitationState = recitationState,
                            verseAudioState = verseAudioState,
                            onTogglePlayAyah = {
                                VerseAudioPlaybackManager.toggleQuranAyah(
                                    context = context,
                                    surahNumber = surah.number,
                                    ayahNumber = ayah.number,
                                    totalAyahsInSurah = surah.ayahCount
                                )
                            },
                            onTapToken = { srcKey, tokens, hitIdx ->
                                OfflineMisharyReciter.reciteWordByIndex(
                                    context = context,
                                    sourceKey = srcKey,
                                    tokens = tokens,
                                    hitIdx = hitIdx
                                )
                            },
                            onSelectQuranTafsir = onSelectQuranTafsir,
                            onToggleBookmark = {
                                onToggleBookmark(surah.number, ayah.number)
                                if (preferences.rememberLastReadQuran) {
                                    onSaveLastRead(surah.number, ayah.number)
                                }
                            },
                            onToggleTafsir = {
                                expandedTafsirAyah = if (isTafsirOpen) null else ayah.number
                                if (preferences.rememberLastReadQuran) {
                                    onSaveLastRead(surah.number, ayah.number)
                                }
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranQuickSettingsPopupContent(
    preferences: UserPreferences,
    onAdjustFont: (Float) -> Unit,
    onSetArabicFontSize: (Float) -> Unit,
    onSetUrduFontSize: (Float) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleUrdu: (Boolean) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onSelectQuranTafsir: (QuranTafsirSelection) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Display & Font Settings",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "Theme Mode",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isLight = preferences.themeMode == ThemeMode.LIGHT
            val isDark = preferences.themeMode == ThemeMode.DARK

            FilterChip(
                selected = isLight,
                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                label = { Text("White Mode") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.LightMode,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("popup_theme_light")
            )
            FilterChip(
                selected = isDark,
                onClick = { onSetThemeMode(ThemeMode.DARK) },
                label = { Text("Dark Mode") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("popup_theme_dark")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Arabic Font: Scheherazade New",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "Urdu Font: Jameel Noori Nastaliq",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Arabic Size: ${preferences.arabicFontSizeSp.toInt()} px",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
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
                valueRange = 8f..54f,
                modifier = Modifier.testTag("popup_arabic_font_slider")
            )
        }

        Column {
            Text(
                text = "Urdu / Translation Size: ${preferences.urduFontSizeSp.toInt()} px",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Slider(
                value = preferences.urduFontSizeSp.coerceIn(8f, 54f),
                onValueChange = { onSetUrduFontSize(it) },
                valueRange = 8f..54f,
                modifier = Modifier.testTag("popup_urdu_font_slider")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = preferences.showUrdu,
                onClick = { onToggleUrdu(!preferences.showUrdu) },
                label = { Text("اردو", fontFamily = JameelNooriNastaliqFontFamily) }
            )
            FilterChip(
                selected = preferences.showTransliteration,
                onClick = { onToggleTransliteration(!preferences.showTransliteration) },
                label = { Text("Translit") }
            )
            FilterChip(
                selected = preferences.showTranslation,
                onClick = { onToggleTranslation(!preferences.showTranslation) },
                label = { Text("English") }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        Text(
            text = "انتخابِ تفسیر (Offline Tafsir Selection)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QuranTafsirSelection.entries.forEach { tafsirOption ->
                val isSelected = preferences.selectedQuranTafsir == tafsirOption
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectQuranTafsir(tafsirOption) }
                        .testTag("popup_tafsir_${tafsirOption.name.lowercase()}")
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tafsirOption.urduTitle,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tafsirOption.urduAuthor,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders continuous Arabic-only Mushaf text using Scheherazade New, BiDi-isolated non-breaking
 * ornate Ayah markers `﴿١﴾`, explicit RTL text direction, and balanced `LineBreak.Paragraph`
 * flow so Ayahs continue naturally across the screen width without forced per-Ayah line breaks.
 */
@Composable
private fun ContinuousArabicMushafBlock(
    surahNumber: Int,
    ayahs: List<Ayah>,
    arabicFontSizeSp: Float,
    lineSpacingMultiplier: Float,
    textAlignmentPref: String,
    recitationState: RecitationWindowState = RecitationWindowState(),
    verseAudioState: VerseAudioState = VerseAudioState(),
    onTapToken: (String, List<ArabicWordToken>, Int) -> Unit = { _, _, _ -> },
    onTapAyahPlay: (Int, Int) -> Unit = { _, _ -> }
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val circleRingColor = if (isDark) Color(0xFFE5C158) else Color(0xFFC29218)
    val circleTextColor = if (isDark) Color(0xFFFFF1C1) else Color(0xFF5A3B00)
    val isCentered = textAlignmentPref == "CENTER"
    val sourceKey = remember(surahNumber, ayahs.firstOrNull()?.number) {
        "quran_read_${surahNumber}_${ayahs.firstOrNull()?.number ?: 0}"
    }

    val mushafModel = remember(surahNumber, ayahs) {
        buildMushafTextModel(
            segments = ayahs.map { it.arabic to "$surahNumber:${it.number}" },
            isCompactOrb = false
        )
    }

    val activeErrorInChunk = remember(verseAudioState, surahNumber, ayahs) {
        if (verseAudioState.status == VersePlayStatus.ERROR &&
            !verseAudioState.errorMessage.isNullOrBlank() &&
            ayahs.any { QuranGlobalAyahMapper.ayahKey(surahNumber, it.number) == verseAudioState.activeKey }
        ) {
            verseAudioState.errorMessage
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 10.dp)
    ) {
        MushafJustifiedArabicText(
            model = mushafModel,
            sourceKey = sourceKey,
            recitationState = recitationState,
            arabicFontSizeSp = arabicFontSizeSp,
            lineSpacingMultiplier = lineSpacingMultiplier,
            textColor = MaterialTheme.colorScheme.onBackground,
            ringColor = circleRingColor,
            badgeTextColor = circleTextColor,
            isCentered = isCentered,
            isDark = isDark,
            onTapToken = { hitIdx -> onTapToken(sourceKey, mushafModel.tokens, hitIdx) },
            showInlinePlayTriangles = true,
            verseAudioState = verseAudioState,
            onTapAyahPlay = onTapAyahPlay,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continuous_reading_block_${ayahs.first().number}")
        )
        if (!activeErrorInChunk.isNullOrBlank()) {
            Text(
                text = activeErrorInChunk,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp, start = 6.dp)
            )
        }
    }
}

@Composable
private fun MushafAyahBlock(
    surah: Surah,
    ayah: Ayah,
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float,
    englishFontSizeSp: Float,
    lineSpacingMultiplier: Float,
    textAlignmentPref: String,
    showUrdu: Boolean,
    showTransliteration: Boolean,
    showTranslation: Boolean,
    selectedQuranTafsir: QuranTafsirSelection = QuranTafsirSelection.AL_MIZAN,
    isBookmarked: Boolean,
    isTafsirExpanded: Boolean,
    isHighlighted: Boolean = false,
    recitationState: RecitationWindowState = RecitationWindowState(),
    verseAudioState: VerseAudioState = VerseAudioState(),
    onTogglePlayAyah: () -> Unit = {},
    onTapToken: (String, List<ArabicWordToken>, Int) -> Unit = { _, _, _ -> },
    onSelectQuranTafsir: (QuranTafsirSelection) -> Unit = {},
    onToggleBookmark: () -> Unit,
    onToggleTafsir: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val circleRingColor = if (isDark) Color(0xFFE5C158) else Color(0xFFC29218)
    val circleTextColor = if (isDark) Color(0xFFFFF1C1) else Color(0xFF5A3B00)
    val isCentered = textAlignmentPref == "CENTER"
    val translationAlign = if (isCentered) TextAlign.Center else TextAlign.Right
    val sourceKey = remember(surah.number, ayah.number) {
        "quran_ayah_${surah.number}_${ayah.number}"
    }
    val ayahAudioKey = remember(surah.number, ayah.number) {
        QuranGlobalAyahMapper.ayahKey(surah.number, ayah.number)
    }
    val isThisAudioActive = verseAudioState.activeKey == ayahAudioKey &&
        (verseAudioState.status == VersePlayStatus.PLAYING ||
            verseAudioState.status == VersePlayStatus.PAUSED ||
            verseAudioState.status == VersePlayStatus.LOADING)
    val isThisAudioError = verseAudioState.activeKey == ayahAudioKey &&
        verseAudioState.status == VersePlayStatus.ERROR &&
        !verseAudioState.errorMessage.isNullOrBlank()

    val mushafModel = remember(surah.number, ayah.number, ayah.arabic) {
        buildMushafTextModel(
            segments = listOf(ayah.arabic to "${surah.number}:${ayah.number}"),
            isCompactOrb = false
        )
    }

    val tafsirContext = androidx.compose.ui.platform.LocalContext.current
    var aiSavedTafseer by remember(surah.number, ayah.number) {
        mutableStateOf<com.example.data.local.AiCompletedContentEntity?>(null)
    }
    LaunchedEffect(surah.number, ayah.number, isTafsirExpanded) {
        if (isTafsirExpanded && aiSavedTafseer == null) {
            aiSavedTafseer = com.example.data.repository.OfflineContentRepository(tafsirContext)
                .getAiTafseerForAyah(surah.number, ayah.number)
        }
    }

    val offlineUrduTafsir = remember(surah.number, ayah.number, selectedQuranTafsir, isTafsirExpanded) {
        if (isTafsirExpanded) {
            MohsinAliNajafiTafsirProvider.getTafsir(surah, ayah, selectedQuranTafsir)
        } else {
            ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    isHighlighted -> Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                    isThisAudioActive -> Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFD54F).copy(alpha = 0.12f))
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                    else -> Modifier.padding(horizontal = 2.dp, vertical = 6.dp)
                }
            )
    ) {
        MushafJustifiedArabicText(
            model = mushafModel,
            sourceKey = sourceKey,
            recitationState = recitationState,
            arabicFontSizeSp = arabicFontSizeSp,
            lineSpacingMultiplier = lineSpacingMultiplier,
            textColor = MaterialTheme.colorScheme.onBackground,
            ringColor = circleRingColor,
            badgeTextColor = circleTextColor,
            isCentered = isCentered,
            isDark = isDark,
            onTapToken = { hitIdx -> onTapToken(sourceKey, mushafModel.tokens, hitIdx) },
            showInlinePlayTriangles = true,
            verseAudioState = verseAudioState,
            onTapAyahPlay = { _, _ -> onTogglePlayAyah() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quran_ayah_arabic_${ayah.number}")
        )
        if (isThisAudioError) {
            Text(
                text = verseAudioState.errorMessage.orEmpty(),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp)
            )
        }

        if (showUrdu && ayah.urduTranslation.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = ayah.urduTranslation.trim(),
                    style = LocalTextStyle.current.copy(
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = translationFontSizeSp.sp,
                        lineHeight = (translationFontSizeSp * maxOf(lineSpacingMultiplier, 2.45f)).sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                        textAlign = translationAlign,
                        lineBreak = LineBreak.Simple
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showTransliteration && ayah.transliteration.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = ayah.transliteration,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontSize = englishFontSizeSp.sp,
                    lineHeight = (englishFontSizeSp * 1.45f).sp,
                    lineBreak = LineBreak.Simple
                ),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showTranslation && ayah.translation.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = ayah.translation,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = if (containsUrduScript(ayah.translation)) {
                        JameelNooriNastaliqFontFamily
                    } else {
                        MaterialTheme.typography.bodyLarge.fontFamily
                    },
                    fontSize = englishFontSizeSp.sp,
                    lineHeight = (englishFontSizeSp * 1.5f).sp,
                    lineBreak = LineBreak.Simple
                ),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            text = "تفسير (${selectedQuranTafsir.urduTitle})",
            fontFamily = JameelNooriNastaliqFontFamily,
            fontSize = 13.sp,
            color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFF5252) else Color(0xFFD32F2F),
            modifier = Modifier
                .offset(y = (-4).dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onToggleTafsir)
                .padding(vertical = 1.dp, horizontal = 4.dp)
                .testTag("tafsir_toggle_${ayah.number}")
        )

        AnimatedVisibility(visible = isTafsirExpanded) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-4).dp)
                    .padding(top = 2.dp)
                    .testTag("tafsir_card_${ayah.number}"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quick Tafsir selector chips inside expanded card
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuranTafsirSelection.entries.forEach { option ->
                                val selected = option == selectedQuranTafsir
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectQuranTafsir(option) },
                                    label = {
                                        Text(
                                            text = option.urduTitle,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 14.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("ayah_${ayah.number}_tafsir_chip_${option.name.lowercase()}")
                                )
                            }
                        }

                        // Selected Tafsir Title & Author Header
                        Text(
                            text = "${selectedQuranTafsir.urduTitle} — ${selectedQuranTafsir.urduAuthor}",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = (translationFontSizeSp + 2f).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFF8A80) else Color(0xFF9E0B0F),
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        Text(
                            text = offlineUrduTafsir,
                            style = LocalTextStyle.current.copy(
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = translationFontSizeSp.sp,
                                lineHeight = (translationFontSizeSp * lineSpacingMultiplier.coerceIn(1.4f, 2.4f)).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Right,
                                lineBreak = LineBreak.Simple
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        val aiTafseerEntry = aiSavedTafseer
                        if (aiTafseerEntry != null && aiTafseerEntry.urduTafseer.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            Text(
                                text = "AI تفسیری وضاحت (${aiTafseerEntry.verificationStatus}) — ${aiTafseerEntry.sourceReferences}",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = (translationFontSizeSp - 1f).coerceAtLeast(13f).sp,
                                fontWeight = FontWeight.Bold,
                                color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFFD54F) else Color(0xFFB8860B),
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = aiTafseerEntry.urduTafseer,
                                style = LocalTextStyle.current.copy(
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = translationFontSizeSp.sp,
                                    lineHeight = (translationFontSizeSp * lineSpacingMultiplier.coerceIn(1.4f, 2.4f)).sp,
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
    }
}
