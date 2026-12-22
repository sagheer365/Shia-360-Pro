package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.GreenScrollProgressBar
import com.example.ui.components.PullUpNextContainer
import com.example.ui.components.UniversalSearchFab
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
import com.example.ui.components.animatedSmoothRainbowBorder
import com.example.ui.components.rememberScrollProgress
import com.example.ui.components.rememberShiaScrollProgressColor
import com.example.ui.components.rememberSmoothBorderPhase
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.audio.ArabicWordToken
import com.example.audio.OfflineMisharyReciter
import com.example.audio.QuranGlobalAyahMapper
import com.example.audio.RecitationWindowState
import com.example.audio.SurahAudioDownloadStatus
import com.example.audio.SurahOfflineAudioDownloader
import com.example.audio.TtsVoiceGender
import com.example.audio.VerseAudioPlaybackManager
import com.example.audio.VerseAudioState
import com.example.audio.VersePlayStatus
import com.example.data.model.Ayah
import com.example.data.model.QuranTafsirSelection
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.repository.MohsinAliNajafiTafsirProvider
import com.example.ui.components.CompactQuranNotepadButton
import com.example.ui.components.CompactVersePlayButton
import com.example.ui.components.MushafFlourish
import com.example.ui.components.MushafJustifiedArabicText
import com.example.ui.components.QuranOfflineNotepadDialog
import com.example.ui.components.buildMushafTextModel
import com.example.ui.theme.ArabicTypography
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.containsUrduScript
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private enum class QuranReaderMode {
    TRANSLATION,
    READING
}

private val ARABIC_DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

private fun stripArabicDiacritics(text: String): String =
    text.replace('ٱ', 'ا')
        .replace(ARABIC_DIACRITICS_REGEX, "")
        .trim()

private fun buildAyahShareText(
    surah: Surah,
    ayah: Ayah,
    includeUrdu: Boolean = true,
    includeEnglish: Boolean = false
): String = buildString {
    appendLine(ayah.arabic.trim())
    if (includeUrdu && ayah.urduTranslation.isNotBlank()) {
        appendLine()
        appendLine(ayah.urduTranslation.trim())
    }
    if (includeEnglish && ayah.translation.isNotBlank()) {
        appendLine()
        appendLine(ayah.translation.trim())
    }
    appendLine()
    append("— القرآن الكريم (${surah.arabicName} • Surah ${surah.englishName} ${surah.number}:${ayah.number})")
}

private fun shareQuranAyah(
    context: Context,
    surah: Surah,
    ayah: Ayah,
    includeUrdu: Boolean = true,
    includeEnglish: Boolean = false
) {
    val formattedText = buildAyahShareText(
        surah = surah,
        ayah = ayah,
        includeUrdu = includeUrdu,
        includeEnglish = includeEnglish
    )
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Surah ${surah.englishName} (${surah.number}:${ayah.number})")
            putExtra(Intent.EXTRA_TEXT, formattedText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Ayah ${surah.number}:${ayah.number}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

private fun copyQuranAyahToClipboard(
    context: Context,
    surah: Surah,
    ayah: Ayah,
    includeUrdu: Boolean = true,
    includeEnglish: Boolean = false
) {
    val formattedText = buildAyahShareText(
        surah = surah,
        ayah = ayah,
        includeUrdu = includeUrdu,
        includeEnglish = includeEnglish
    )
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newPlainText("Quran ${surah.number}:${ayah.number}", formattedText)
        )
        Toast.makeText(context, "آیت ${surah.number}:${ayah.number} کاپی ہو گئی", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun QuranListScreen(
    surahs: List<Surah>,
    onSelectSurah: (Int) -> Unit,
    preferences: UserPreferences = UserPreferences(),
    onBack: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    onSelectSurahAyah: ((Int, Int) -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val dividerColor = if (isDark) Color(0xFF4CAF50) else Color(0xFF1B7A43)
    val sortedBookmarks = remember(preferences.quranBookmarks) {
        preferences.quranBookmarks.mapNotNull { key ->
            val parts = key.split(':')
            val s = parts.getOrNull(0)?.toIntOrNull()
            val a = parts.getOrNull(1)?.toIntOrNull()
            if (s != null && a != null && s > 0 && a > 0) s to a else null
        }.sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
    }

    var showNotepadDialog by remember { mutableStateOf(false) }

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
            // Header: Left Back Arrow | Center "قرآن" | Right Compact Notepad Button | Red Bottom Line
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
                    fontSize = if (metrics.isNarrowPhone) 38.sp else 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )

                CompactQuranNotepadButton(
                    onClick = { showNotepadDialog = true },
                    modifier = Modifier.align(Alignment.CenterEnd),
                    isCircularToolbarStyle = false,
                    testTagName = "quran_list_notepad_button"
                )
            }

            // Full-width red underline below header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color(0xFFD32F2F))
            )

            if (sortedBookmarks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .adaptiveMaxWidth(metrics.listMaxWidth)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("quran_bookmarks_bar"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Bookmarks",
                        tint = Color(0xFFD4AF37),
                        modifier = Modifier.size(14.dp)
                    )
                    sortedBookmarks.forEach { (sNum, aNum) ->
                        val surahName = surahs.firstOrNull { it.number == sNum }?.englishName ?: "S$sNum"
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            border = BorderStroke(0.75.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (onSelectSurahAyah != null) {
                                        onSelectSurahAyah(sNum, aNum)
                                    } else {
                                        onSelectSurah(sNum)
                                    }
                                }
                                .testTag("quran_bookmark_chip_${sNum}_${aNum}")
                        ) {
                            Text(
                                text = "$surahName $sNum:$aNum",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    color = dividerColor.copy(alpha = 0.55f),
                    thickness = 0.6.dp
                )
            }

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
                    gridItems(surahs, key = { it.number }) { surah ->
                        val progress = (preferences.surahReadProgress[surah.number] ?: 0f).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                0.8.dp,
                                if (progress > 0f) dividerColor.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SurahListRow(
                                    surah = surah,
                                    crimsonColor = crimsonColor,
                                    onClick = { onSelectSurah(surah.number) }
                                )
                                SurahReadingProgressLine(
                                    progress = progress,
                                    progressColor = dividerColor,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 2.dp,
                        bottom = 84.dp
                    )
                ) {
                    items(surahs, key = { it.number }) { surah ->
                        val progress = (preferences.surahReadProgress[surah.number] ?: 0f).coerceIn(0f, 1f)
                        SurahListRow(
                            surah = surah,
                            crimsonColor = crimsonColor,
                            onClick = { onSelectSurah(surah.number) }
                        )
                        SurahReadingProgressLine(
                            progress = progress,
                            progressColor = dividerColor,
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

        if (showNotepadDialog) {
            QuranOfflineNotepadDialog(
                onDismiss = { showNotepadDialog = false }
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
    val juzNumberOnly = remember(surah.juz) {
        surah.juz.removePrefix("Juz ").trim().ifBlank { "1" }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("surah_card_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Surah number (01..114)
        Text(
            text = String.format(Locale.US, "%02d", surah.number),
            fontFamily = FontFamily.Serif,
            fontSize = if (surah.number >= 100) 20.sp else 23.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier.width(46.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Center: Crimson Arabic Surah Name + Serif English Name below
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = cleanArabicTitle,
                fontFamily = ScheherazadeNewFontFamily,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = crimsonColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = surah.englishName,
                fontFamily = FontFamily.Serif,
                fontSize = 15.5.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right: Juz number only ("1", "2", "1-3", ..., "30") in crimson
        Row(
            modifier = Modifier
                .widthIn(min = 48.dp)
                .semantics { contentDescription = "Juz $juzNumberOnly" }
                .testTag("surah_juz_badge_${surah.number}"),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = juzNumberOnly,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = crimsonColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SurahReadingProgressLine(
    progress: Float,
    progressColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(progressColor)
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
    onSetEnglishFontSize: (Float) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onToggleUrdu: (Boolean) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onSelectQuranTafsir: (QuranTafsirSelection) -> Unit = {},
    onSaveLastRead: (Int, Int) -> Unit = { _, _ -> },
    onSaveSurahProgress: (Int, Float) -> Unit = { _, _ -> },
    onToggleBookmark: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToSurah: ((Int) -> Unit)? = null,
    nextSurahTitle: String? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val recitationState by OfflineMisharyReciter.state.collectAsStateWithLifecycle()
    val verseAudioState by VerseAudioPlaybackManager.state.collectAsStateWithLifecycle()
    val surahDownloadMap by SurahOfflineAudioDownloader.downloads.collectAsStateWithLifecycle()
    val surahDownloadStatus = surahDownloadMap[surah.number] ?: SurahAudioDownloadStatus(
        surahNumber = surah.number,
        totalAyahs = surah.ayahCount
    )

    LaunchedEffect(Unit) {
        OfflineMisharyReciter.ensureInitialized(context)
    }

    LaunchedEffect(surah.number) {
        SurahOfflineAudioDownloader.refreshSurahCacheStatus(context, surah.number, surah.ayahCount)
    }

    DisposableEffect(surah.number) {
        onDispose {
            OfflineMisharyReciter.stopAndDismiss()
            VerseAudioPlaybackManager.stopAndRelease()
        }
    }

    var expandedTafsirAyah by remember { mutableStateOf<Int?>(null) }
    var longPressedAyah by remember(surah.number) { mutableStateOf<Ayah?>(null) }
    var readerMode by remember(surah.number, initialAyahNumber) {
        mutableStateOf(QuranReaderMode.TRANSLATION)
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

    val density = LocalDensity.current
    val currentSaveSurahProgress by rememberUpdatedState(onSaveSurahProgress)
    val currentIsProgrammaticJump by rememberUpdatedState(isProgrammaticJump)
    val maxTrackedProgress = remember(surah.number) {
        mutableFloatStateOf((preferences.surahReadProgress[surah.number] ?: 0f).coerceIn(0f, 1f))
    }

    LaunchedEffect(listState, surah.number, readerMode, density) {
        val sampleIntervalMs = 200L
        val maxSlowScrollDpPerSec = 90f
        val fastScrollCooldownMs = 1_500L
        val isReadingMode = readerMode == QuranReaderMode.READING
        val localChunks = if (isReadingMode && surah.ayahs.isNotEmpty()) surah.ayahs.chunked(20) else emptyList()
        val chunkSizes = if (isReadingMode) localChunks.map { it.size } else emptyList()
        val chunkStartToIdx = if (isReadingMode) {
            localChunks.withIndex().associate { (idx, chunk) -> chunk.first().number to idx }
        } else {
            emptyMap()
        }
        val totalUnits = if (isReadingMode) localChunks.size else surah.ayahCount
        if (totalUnits <= 0) return@LaunchedEffect

        // Restore already-saved sequential frontier without losing existing progress
        val initialSaved = maxTrackedProgress.floatValue
        var confirmedUpToUnit = when {
            initialSaved >= 0.99f -> totalUnits
            initialSaved > 0f -> (initialSaved * totalUnits).toInt().coerceIn(0, totalUnits - 1)
            else -> 0
        }

        val unitDwellMs = HashMap<Int, Long>()
        val unitRequiredMs = HashMap<Int, Long>()

        var prevFirstVis = -1
        var prevFirstOffsetPx = 0
        var prevFirstSizePx = 0
        var prevSampleMs = 0L
        var cooldownRemainingMs = 0L

        while (true) {
            delay(sampleIntervalMs)
            val now = android.os.SystemClock.elapsedRealtime()
            val info = listState.layoutInfo
            val firstItem = info.visibleItemsInfo.firstOrNull()
            if (info.totalItemsCount <= 0 || firstItem == null) {
                prevSampleMs = now
                continue
            }

            val firstVis = firstItem.index
            val firstOffsetPx = firstItem.offset
            val firstSizePx = firstItem.size

            if (prevSampleMs == 0L) {
                prevFirstVis = firstVis
                prevFirstOffsetPx = firstOffsetPx
                prevFirstSizePx = firstSizePx
                prevSampleMs = now
                continue
            }

            val dtMs = (now - prevSampleMs).coerceIn(1L, 500L)
            val dtSec = dtMs / 1000f
            val spacingPx = info.mainAxisItemSpacing
            val avgItemPx = info.visibleItemsInfo.map { it.size }.average().toFloat().coerceAtLeast(1f)
            val rawDeltaPx = when (firstVis - prevFirstVis) {
                0 -> abs(firstOffsetPx - prevFirstOffsetPx).toFloat()
                1 -> (prevFirstSizePx + spacingPx + prevFirstOffsetPx - firstOffsetPx).coerceAtLeast(0).toFloat()
                -1 -> (firstSizePx + spacingPx + firstOffsetPx - prevFirstOffsetPx).coerceAtLeast(0).toFloat()
                else -> abs(firstVis - prevFirstVis) * (avgItemPx + spacingPx)
            }
            val dpPerSec = with(density) { rawDeltaPx.toDp().value } / dtSec
            val indexJump = abs(firstVis - prevFirstVis)

            prevFirstVis = firstVis
            prevFirstOffsetPx = firstOffsetPx
            prevFirstSizePx = firstSizePx
            prevSampleMs = now

            // Any programmatic jump, multi-item skip, or scroll faster than calm reading speed triggers cooldown
            if (currentIsProgrammaticJump || indexJump > 1 || dpPerSec > maxSlowScrollDpPerSec) {
                cooldownRemainingMs = fastScrollCooldownMs
                continue
            }

            // Wait out cooldown after any fast scroll so fake scroll-stop-scroll pauses cannot earn credit
            if (cooldownRemainingMs > 0L) {
                cooldownRemainingMs = (cooldownRemainingMs - dtMs).coerceAtLeast(0L)
                continue
            }

            // Credit genuine dwell time to each meaningfully visible ayah/chunk (headers ignored)
            val viewportStart = info.viewportStartOffset
            val viewportEnd = info.viewportEndOffset
            val viewportPx = (viewportEnd - viewportStart).coerceAtLeast(1)

            for (item in info.visibleItemsInfo) {
                val unitNumber: Int = if (isReadingMode) {
                    val keyStr = item.key as? String ?: continue
                    if (!keyStr.startsWith("reading_chunk_")) continue
                    val startAyah = keyStr.removePrefix("reading_chunk_").toIntOrNull() ?: continue
                    val chunkIdx = chunkStartToIdx[startAyah] ?: continue
                    chunkIdx + 1 // 1-based unit index
                } else {
                    val ayahNum = item.key as? Int ?: continue
                    if (ayahNum !in 1..totalUnits) continue
                    ayahNum
                }

                // Already completed unit doesn't need more dwell tracking
                if (unitNumber <= confirmedUpToUnit) continue

                val visTop = maxOf(item.offset, viewportStart)
                val visBottom = minOf(item.offset + item.size, viewportEnd)
                val visPx = (visBottom - visTop).coerceAtLeast(0)
                val isMeaningfullyVisible = item.size > 0 && (
                    visPx >= (item.size * 0.45f) || visPx >= (viewportPx * 0.45f)
                )
                if (!isMeaningfullyVisible) continue

                if (!unitRequiredMs.containsKey(unitNumber)) {
                    val reqMs = if (isReadingMode) {
                        val count = chunkSizes.getOrElse(unitNumber - 1) { 20 }
                        (count * 1_100L).coerceIn(3_500L, 12_000L)
                    } else {
                        val heightDp = with(density) { item.size.toDp().value }
                        (2_500L + (heightDp.coerceIn(0f, 600f) * 9f).toLong()).coerceIn(3_000L, 8_000L)
                    }
                    unitRequiredMs[unitNumber] = reqMs
                }

                unitDwellMs[unitNumber] = (unitDwellMs[unitNumber] ?: 0L) + dtMs
            }

            // Advance frontier strictly sequentially (cannot skip over unread ayahs/chunks)
            var advanced = false
            while (confirmedUpToUnit < totalUnits) {
                val nextUnit = confirmedUpToUnit + 1
                val req = unitRequiredMs[nextUnit] ?: break
                val earned = unitDwellMs[nextUnit] ?: 0L
                if (earned >= req) {
                    confirmedUpToUnit = nextUnit
                    advanced = true
                } else {
                    break
                }
            }

            if (advanced) {
                val computed = if (confirmedUpToUnit >= totalUnits) {
                    1f
                } else {
                    (confirmedUpToUnit.toFloat() / totalUnits.toFloat()).coerceIn(0.02f, 0.99f)
                }
                if (computed > maxTrackedProgress.floatValue) {
                    maxTrackedProgress.floatValue = computed
                    currentSaveSurahProgress(surah.number, computed)
                }
            }
        }
    }

    DisposableEffect(surah.number) {
        onDispose {
            val latest = maxTrackedProgress.floatValue
            if (latest > 0f) {
                currentSaveSurahProgress(surah.number, if (latest >= 0.99f) 1f else latest)
            }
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
    val goldenActiveBg = if (isDark) Color(0xFFD4AF37).copy(alpha = 0.84f) else Color(0xFFD4AF37).copy(alpha = 0.86f)
    val goldenActiveContent = Color(0xFF1A1200)
    val goldenBorder = if (isDark) Color(0xFFE5C158) else Color(0xFFB88A14)
    val goldenInactiveBg = if (isDark) Color(0xFF000000).copy(alpha = 0.34f) else Color(0xFFFFFCF2).copy(alpha = 0.46f)
    val goldenInactiveContent = if (isDark) Color(0xFFE5C158) else Color(0xFF7A5908)
    val controlGlassBg = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.48f else 0.56f)
    val controlGlassBorder = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.32f else 0.28f)

    AdaptiveScreenBox(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { metrics ->
        val isReadingMode = readerMode == QuranReaderMode.READING
        val surahFullAudioKey = remember(surah.number) {
            VerseAudioPlaybackManager.surahFullKey(surah.number)
        }
        val hasNextSurah = surah.number < 114 && onNavigateToSurah != null
        val resolvedNextSurahTitle = remember(surah.number, nextSurahTitle) {
            nextSurahTitle?.takeIf { it.isNotBlank() } ?: "Surah ${surah.number + 1}"
        }
        val readerHorizontalPad = adaptiveCenteredHorizontalPadding(
            availableWidth = metrics.maxWidth,
            basePadding = if (isReadingMode) 3.dp else 6.dp,
            maxContentWidth = metrics.readerMaxWidth
        )
        val nextSurahCircleGreen = rememberShiaScrollProgressColor()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(toolbarNestedScrollConnection)
        ) {
            // 3. Quran Reading Content (.mushaf-page) — extends all the way to the top edge under the transparent mode bar
            PullUpNextContainer(
                listState = listState,
                hasNext = hasNextSurah,
                nextTypeLabel = "اگلی سورت",
                nextTitle = resolvedNextSurahTitle,
                accentColor = nextSurahCircleGreen,
                solidFill = true,
                onNavigateNext = {
                    if (surah.number < 114) {
                        onNavigateToSurah?.invoke(surah.number + 1)
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("quran_reading_list"),
                    contentPadding = PaddingValues(
                        start = readerHorizontalPad,
                        end = readerHorizontalPad,
                        top = if (isReadingMode) 58.dp else 56.dp,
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
                            if (surah.number == 1 || surah.number == 9) {
                                val isBannerActive = verseAudioState.activeKey == surahFullAudioKey
                                val bannerPlayStatus = if (isBannerActive) verseAudioState.status else VersePlayStatus.IDLE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompactVersePlayButton(
                                        audioKey = surahFullAudioKey,
                                        audioState = verseAudioState,
                                        isDark = isDark,
                                        onClick = {
                                            VerseAudioPlaybackManager.toggleQuranFullSurah(
                                                context = context,
                                                surahNumber = surah.number,
                                                totalAyahsInSurah = surah.ayahCount
                                            )
                                        },
                                        testTagName = "quran_bismillah_play_button"
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = surah.arabicName,
                                            style = ArabicTypography.headerTextStyle(
                                                baseStyle = LocalTextStyle.current,
                                                fontSizeSp = 24f,
                                                lineSpacingMultiplier = 1.75f,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        )
                                    }
                                }
                                if (isBannerActive && bannerPlayStatus == VersePlayStatus.ERROR && !verseAudioState.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = verseAudioState.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            } else {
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
                            }
                            MushafFlourish(color = goldenBorder)
                        }
                    }
                }

                // Centered Bismillah header (.mushaf-basmala) — Surah 1 has it as Ayah 1; Surah 9 omits it
                if (surah.number != 1 && surah.number != 9) {
                    item(key = "bismillah_header") {
                        if (isReadingMode) {
                            val isBismillahActive = verseAudioState.activeKey == surahFullAudioKey
                            val bismillahPlayStatus = if (isBismillahActive) verseAudioState.status else VersePlayStatus.IDLE
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompactVersePlayButton(
                                        audioKey = surahFullAudioKey,
                                        audioState = verseAudioState,
                                        isDark = isDark,
                                        onClick = {
                                            VerseAudioPlaybackManager.toggleQuranFullSurah(
                                                context = context,
                                                surahNumber = surah.number,
                                                totalAyahsInSurah = surah.ayahCount
                                            )
                                        },
                                        testTagName = "quran_bismillah_play_button"
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                            style = ArabicTypography.headerTextStyle(
                                                baseStyle = LocalTextStyle.current,
                                                fontSizeSp = 28f,
                                                lineSpacingMultiplier = 2.05f,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        )
                                    }
                                }
                                if (isBismillahActive && bismillahPlayStatus == VersePlayStatus.ERROR && !verseAudioState.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = verseAudioState.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 14.dp),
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
                        }
                    }
                }

                if (isReadingMode) {
                    items(
                        items = readingModeChunks,
                        key = { chunk -> "reading_chunk_${chunk.first().number}" }
                    ) { chunk ->
                        val haptic = LocalHapticFeedback.current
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
                            },
                            onLongPressAyah = { _, aNum ->
                                surah.ayahs.firstOrNull { it.number == aNum }?.let { targetAyah ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    longPressedAyah = targetAyah
                                }
                            }
                        )
                    }
                } else {
                    items(surah.ayahs, key = { it.number }) { ayah ->
                        val isTafsirOpen = expandedTafsirAyah == ayah.number
                        val bookmarkKey = "${surah.number}:${ayah.number}"
                        val isBookmarked = preferences.quranBookmarks.contains(bookmarkKey)
                        val haptic = LocalHapticFeedback.current

                        MushafAyahBlock(
                            surah = surah,
                            ayah = ayah,
                            arabicFontSizeSp = preferences.arabicFontSizeSp,
                            translationFontSizeSp = preferences.urduFontSizeSp,
                            englishFontSizeSp = preferences.englishFontSizeSp,
                            lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                            textAlignmentPref = preferences.textAlignmentPref,
                            showUrdu = true,
                            showTransliteration = preferences.showTransliteration,
                            showTranslation = preferences.showTranslation,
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
                            },
                            onLongPressAyah = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                longPressedAyah = ayah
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

            // Floating top progress bar + transparent collapsible Translation / Reading toolbar
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(10f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GreenScrollProgressBar(progress = animatedScrollProgress)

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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .adaptiveMaxWidth(840.dp)
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                                .testTag("quran_reading_toolbar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Left Corner: Translucent Frosted Back Button
                            Surface(
                                shape = CircleShape,
                                color = controlGlassBg,
                                border = BorderStroke(1.dp, controlGlassBorder),
                                shadowElevation = 0.dp,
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

                            // Center: Transparent Golden Translation / Reading Switcher Pill
                            Surface(
                                shape = CircleShape,
                                color = goldenInactiveBg,
                                border = BorderStroke(1.dp, goldenBorder.copy(alpha = 0.55f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(horizontal = 6.dp)
                                    .widthIn(min = 148.dp, max = 176.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isTransSelected = readerMode == QuranReaderMode.TRANSLATION
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(29.dp)
                                            .clip(CircleShape)
                                            .background(if (isTransSelected) goldenActiveBg else Color.Transparent)
                                            .clickable { readerMode = QuranReaderMode.TRANSLATION }
                                            .testTag("quran_mode_translation"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Translation",
                                            fontSize = 11.5.sp,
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
                                            .height(29.dp)
                                            .clip(CircleShape)
                                            .background(if (isReadSelected) goldenActiveBg else Color.Transparent)
                                            .clickable { readerMode = QuranReaderMode.READING }
                                            .testTag("quran_mode_reading"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Reading",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isReadSelected) goldenActiveContent else goldenInactiveContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Right Corner: Colorful Solid Color-Changing Settings Button + Solid White Popup
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    val settingsColorPhase by rememberSmoothBorderPhase(
                                        enabled = true,
                                        cycleDurationSeconds = 6.0f
                                    )
                                    val solidButtonPalette = remember {
                                        listOf(
                                            Color(0xFF0D9F6E), // Emerald
                                            Color(0xFF2563EB), // Royal Blue
                                            Color(0xFF7C3AED), // Vivid Violet
                                            Color(0xFFE11D48), // Rose Crimson
                                            Color(0xFFD97706), // Deep Amber
                                            Color(0xFF0891B2)  // Teal Cyan
                                        )
                                    }
                                    val scaledBtn = ((settingsColorPhase % 1f) + 1f) % 1f * solidButtonPalette.size
                                    val btnIdxA = scaledBtn.toInt() % solidButtonPalette.size
                                    val btnIdxB = (btnIdxA + 1) % solidButtonPalette.size
                                    val btnBlendT = scaledBtn - scaledBtn.toInt()
                                    val activeSolidButtonColor = lerp(
                                        solidButtonPalette[btnIdxA],
                                        solidButtonPalette[btnIdxB],
                                        btnBlendT
                                    )

                                    Surface(
                                        shape = CircleShape,
                                        color = activeSolidButtonColor,
                                        shadowElevation = 3.dp,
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
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    if (showSettingsMenu) {
                                        val popupOffsetY = with(density) { 44.dp.roundToPx() }
                                        val popupShape = RoundedCornerShape(18.dp)
                                        val baseScheme = MaterialTheme.colorScheme
                                        val solidWhitePopupScheme = baseScheme.copy(
                                            surface = Color.White,
                                            background = Color.White,
                                            onSurface = Color(0xFF1A1A1A),
                                            onBackground = Color(0xFF1A1A1A),
                                            surfaceVariant = Color(0xFFF1F3F5),
                                            onSurfaceVariant = Color(0xFF4B5563),
                                            outline = Color(0xFFCBD5E1),
                                            primaryContainer = Color(0xFFE0F2FE),
                                            onPrimaryContainer = Color(0xFF0C4A6E),
                                            secondaryContainer = Color(0xFFEEF2F6),
                                            onSecondaryContainer = Color(0xFF1E293B),
                                            errorContainer = Color(0xFFFEE2E2),
                                            onErrorContainer = Color(0xFF991B1B)
                                        )

                                        Popup(
                                            alignment = Alignment.TopEnd,
                                            offset = IntOffset(0, popupOffsetY),
                                            onDismissRequest = { showSettingsMenu = false },
                                            properties = PopupProperties(
                                                focusable = true,
                                                dismissOnBackPress = true,
                                                dismissOnClickOutside = true
                                            )
                                        ) {
                                            Box(modifier = Modifier.padding(6.dp)) {
                                                Surface(
                                                    shape = popupShape,
                                                    color = Color.White,
                                                    shadowElevation = 10.dp,
                                                    border = BorderStroke(
                                                        1.2.dp,
                                                        activeSolidButtonColor.copy(alpha = 0.35f)
                                                    ),
                                                    modifier = Modifier
                                                        .width(276.dp)
                                                        .testTag("quran_solid_white_settings_popup")
                                                ) {
                                                    MaterialTheme(colorScheme = solidWhitePopupScheme) {
                                                        Box(
                                                            modifier = Modifier
                                                                .background(Color.White)
                                                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                                                .verticalScroll(rememberScrollState())
                                                        ) {
                                                            QuranQuickSettingsPopupContent(
                                                                downloadStatus = surahDownloadStatus,
                                                                onDownloadSurahAudio = {
                                                                    SurahOfflineAudioDownloader.downloadSurahPackage(
                                                                        context = context,
                                                                        surahNumber = surah.number,
                                                                        totalAyahs = surah.ayahCount
                                                                    )
                                                                },
                                                                onCancelDownloadAudio = {
                                                                    SurahOfflineAudioDownloader.cancelDownload(
                                                                        context = context,
                                                                        surahNumber = surah.number,
                                                                        totalAyahs = surah.ayahCount
                                                                    )
                                                                },
                                                                onDeleteSurahAudio = {
                                                                    SurahOfflineAudioDownloader.deleteSurahOfflineAudio(
                                                                        context = context,
                                                                        surahNumber = surah.number,
                                                                        totalAyahs = surah.ayahCount
                                                                    )
                                                                },
                                                                preferences = preferences,
                                                                onAdjustFont = onAdjustFont,
                                                                onSetArabicFontSize = onSetArabicFontSize,
                                                                onSetUrduFontSize = onSetUrduFontSize,
                                                                onSetEnglishFontSize = onSetEnglishFontSize,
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
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val activeLongPressedAyah = longPressedAyah
        if (activeLongPressedAyah != null) {
            val bookmarkKey = "${surah.number}:${activeLongPressedAyah.number}"
            val isBookmarked = preferences.quranBookmarks.contains(bookmarkKey)
            AyahLongPressActionDialog(
                surah = surah,
                ayah = activeLongPressedAyah,
                isBookmarked = isBookmarked,
                onDismiss = { longPressedAyah = null },
                onToggleBookmark = {
                    val willBookmark = !isBookmarked
                    onToggleBookmark(surah.number, activeLongPressedAyah.number)
                    if (preferences.rememberLastReadQuran) {
                        onSaveLastRead(surah.number, activeLongPressedAyah.number)
                    }
                    val toastMsg = if (willBookmark) {
                        "آیت ${surah.number}:${activeLongPressedAyah.number} بک مارک ہو گئی"
                    } else {
                        "آیت ${surah.number}:${activeLongPressedAyah.number} بک مارک سے ہٹا دی گئی"
                    }
                    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                    longPressedAyah = null
                },
                onShareAyah = {
                    shareQuranAyah(
                        context = context,
                        surah = surah,
                        ayah = activeLongPressedAyah,
                        includeUrdu = true,
                        includeEnglish = preferences.showTranslation
                    )
                    longPressedAyah = null
                },
                onCopyAyah = {
                    copyQuranAyahToClipboard(
                        context = context,
                        surah = surah,
                        ayah = activeLongPressedAyah,
                        includeUrdu = true,
                        includeEnglish = preferences.showTranslation
                    )
                    longPressedAyah = null
                }
            )
        }
    }
}

@Composable
private fun QuranQuickSettingsPopupContent(
    downloadStatus: SurahAudioDownloadStatus,
    onDownloadSurahAudio: () -> Unit,
    onCancelDownloadAudio: () -> Unit,
    onDeleteSurahAudio: () -> Unit,
    preferences: UserPreferences,
    onAdjustFont: (Float) -> Unit,
    onSetArabicFontSize: (Float) -> Unit,
    onSetUrduFontSize: (Float) -> Unit,
    onSetEnglishFontSize: (Float) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleUrdu: (Boolean) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onSelectQuranTafsir: (QuranTafsirSelection) -> Unit = {}
) {
    val context = LocalContext.current
    val ttsVoiceGender by OfflineMisharyReciter.voiceGenderState.collectAsStateWithLifecycle()

    var localArabicSize by remember(preferences.arabicFontSizeSp) {
        mutableStateOf(preferences.arabicFontSizeSp.coerceIn(8f, 54f))
    }
    var localUrduSize by remember(preferences.urduFontSizeSp) {
        mutableStateOf(preferences.urduFontSizeSp.coerceIn(8f, 54f))
    }
    var localEnglishSize by remember(preferences.englishFontSizeSp) {
        mutableStateOf(preferences.englishFontSizeSp.coerceIn(8f, 54f))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 0. Compact Male / Female TTS Speech Voice Selector Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TTS Speech",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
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
                        .testTag("quran_menu_tts_male_button")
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
                        .testTag("quran_menu_tts_female_button")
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

        // 1. Offline Surah Audio Download Button
        val isError = !downloadStatus.errorMessage.isNullOrBlank()
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = when {
                downloadStatus.isCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    downloadStatus.isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .then(
                    if (!downloadStatus.isDownloading && !downloadStatus.isCompleted) {
                        Modifier.clickable(onClick = onDownloadSurahAudio)
                    } else {
                        Modifier
                    }
                )
                .testTag("quran_download_surah_audio_button")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                downloadStatus.isCompleted -> Icons.Default.CheckCircle
                                isError -> Icons.Default.Refresh
                                else -> Icons.Default.Download
                            },
                            contentDescription = "Download Audio",
                            tint = when {
                                downloadStatus.isCompleted -> MaterialTheme.colorScheme.primary
                                isError -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = when {
                                downloadStatus.isDownloading ->
                                    "${downloadStatus.cachedAyahs}/${downloadStatus.totalAyahs}"
                                downloadStatus.isCompleted ->
                                    "Downloaded (${downloadStatus.totalAyahs})"
                                isError ->
                                    "Retry Download"
                                downloadStatus.cachedAyahs > 0 ->
                                    "Download (${downloadStatus.cachedAyahs}/${downloadStatus.totalAyahs})"
                                else ->
                                    "Download Audio"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (downloadStatus.isDownloading) {
                        IconButton(
                            onClick = onCancelDownloadAudio,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("quran_cancel_download_audio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel download",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else if (downloadStatus.isCompleted) {
                        IconButton(
                            onClick = onDeleteSurahAudio,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("quran_delete_surah_audio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove offline audio",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (downloadStatus.isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadStatus.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        // 2. Quick Font A- / A+ & Theme Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val nextAr = (localArabicSize - 2f).coerceIn(8f, 54f)
                        val nextUr = (localUrduSize - 1.5f).coerceIn(8f, 54f)
                        val nextEn = (localEnglishSize - 1f).coerceIn(8f, 54f)
                        localArabicSize = nextAr
                        localUrduSize = nextUr
                        localEnglishSize = nextEn
                        onAdjustFont(-2f)
                        onSetUrduFontSize(nextUr)
                        onSetEnglishFontSize(nextEn)
                    }
                    .testTag("font_decrease_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("A-", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val nextAr = (localArabicSize + 2f).coerceIn(8f, 54f)
                        val nextUr = (localUrduSize + 1.5f).coerceIn(8f, 54f)
                        val nextEn = (localEnglishSize + 1f).coerceIn(8f, 54f)
                        localArabicSize = nextAr
                        localUrduSize = nextUr
                        localEnglishSize = nextEn
                        onAdjustFont(2f)
                        onSetUrduFontSize(nextUr)
                        onSetEnglishFontSize(nextEn)
                    }
                    .testTag("font_increase_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("A+", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            val isLight = preferences.themeMode == ThemeMode.LIGHT
            val isDark = preferences.themeMode == ThemeMode.DARK
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isLight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSetThemeMode(ThemeMode.LIGHT) }
                    .testTag("popup_theme_light")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LightMode, contentDescription = "Light", modifier = Modifier.size(17.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSetThemeMode(ThemeMode.DARK) }
                    .testTag("popup_theme_dark")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.DarkMode, contentDescription = "Dark", modifier = Modifier.size(17.dp))
                }
            }
        }

        // 3. Fast & Responsive AR / UR Font Sliders (no extra numbers)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "AR",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(26.dp)
            )
            Slider(
                value = localArabicSize,
                onValueChange = { newVal ->
                    localArabicSize = newVal
                    onSetArabicFontSize(newVal)
                },
                valueRange = 8f..54f,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("popup_arabic_font_slider")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "UR",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(26.dp)
            )
            Slider(
                value = localUrduSize,
                onValueChange = { newVal ->
                    localUrduSize = newVal
                    onSetUrduFontSize(newVal)
                },
                valueRange = 8f..54f,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("popup_urdu_font_slider")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.width(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "EN",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 12.sp
                )
                Text(
                    text = "RM",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 9.sp
                )
            }
            Slider(
                value = localEnglishSize,
                onValueChange = { newVal ->
                    localEnglishSize = newVal
                    onSetEnglishFontSize(newVal)
                },
                valueRange = 8f..54f,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("popup_english_font_slider")
            )
        }

        // 4. Compact Tafsir Selector (Single Row)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                QuranTafsirSelection.entries.forEach { tafsirOption ->
                    val isSelected = preferences.selectedQuranTafsir == tafsirOption
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectQuranTafsir(tafsirOption) },
                        label = {
                            Text(
                                text = tafsirOption.urduTitle,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 13.5.sp,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("popup_tafsir_${tafsirOption.name.lowercase()}")
                    )
                }
            }
        }

        // 5. Roman Translation (Transliteration) Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            FilterChip(
                selected = preferences.showTransliteration,
                onClick = { onToggleTransliteration(!preferences.showTransliteration) },
                label = {
                    Text(
                        text = "Roman Translation",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                },
                modifier = Modifier
                    .height(34.dp)
                    .testTag("popup_roman_translation_toggle")
            )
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
    onTapAyahPlay: (Int, Int) -> Unit = { _, _ -> },
    onLongPressAyah: (Int, Int) -> Unit = { _, _ -> }
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val circleRingColor = if (isDark) Color(0xFFE0E0E0) else Color(0xFF000000)
    val circleTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
    val isCentered = textAlignmentPref == "CENTER"
    val sourceKey = remember(surahNumber, ayahs.firstOrNull()?.number) {
        "quran_read_${surahNumber}_${ayahs.firstOrNull()?.number ?: 0}"
    }

    val mushafModel = remember(surahNumber, ayahs) {
        buildMushafTextModel(
            segments = ayahs.map { it.arabic to "$surahNumber:${it.number}" },
            isCompactOrb = false,
            isSmallRoundCircle = true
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
            .padding(horizontal = 2.dp, vertical = 3.dp)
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
            showInlinePlayTriangles = false,
            verseAudioState = verseAudioState,
            onTapAyahPlay = onTapAyahPlay,
            onLongPressAyah = onLongPressAyah,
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

@OptIn(ExperimentalFoundationApi::class)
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
    onToggleTafsir: () -> Unit,
    onLongPressAyah: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val circleRingColor = if (isDark) Color(0xFFE0E0E0) else Color(0xFF000000)
    val circleTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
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
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                    isThisAudioActive -> Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFD54F).copy(alpha = 0.12f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                    else -> Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                }
            )
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressAyah
            )
            .testTag("quran_ayah_block_${ayah.number}")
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
            onLongPressAyah = { _, _ -> onLongPressAyah() },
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
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = ayah.urduTranslation.trim(),
                    style = LocalTextStyle.current.copy(
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = translationFontSizeSp.sp,
                        lineHeight = (translationFontSizeSp * 1.55f).sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                        textAlign = translationAlign,
                        lineBreak = LineBreak.Simple
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showTransliteration && ayah.transliteration.isNotBlank()) {
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = ayah.transliteration,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontSize = englishFontSizeSp.sp,
                    lineHeight = (englishFontSizeSp * 1.4f).sp,
                    lineBreak = LineBreak.Simple
                ),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showTranslation && ayah.translation.isNotBlank()) {
            Spacer(modifier = Modifier.height(1.dp))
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-5).dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "تفسير (${selectedQuranTafsir.urduTitle})",
                fontFamily = JameelNooriNastaliqFontFamily,
                fontSize = 13.sp,
                color = if (isDark) Color(0xFFFF5252) else Color(0xFFD32F2F),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onToggleTafsir)
                    .padding(vertical = 1.dp, horizontal = 4.dp)
                    .testTag("tafsir_toggle_${ayah.number}")
            )

            if (isBookmarked) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggleBookmark)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("ayah_bookmarked_badge_${ayah.number}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Bookmarked Ayah",
                        tint = Color(0xFFD4AF37),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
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

                        // Selected Classical Tafsir Title & Author Header
                        Text(
                            text = "${selectedQuranTafsir.urduTitle} — ${selectedQuranTafsir.urduAuthor}",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = (translationFontSizeSp + 2f).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFFF8A80) else Color(0xFF9E0B0F),
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        Text(
                            text = offlineUrduTafsir,
                            style = LocalTextStyle.current.copy(
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = translationFontSizeSp.sp,
                                lineHeight = (translationFontSizeSp * 1.45f).sp,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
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

@Composable
private fun AyahLongPressActionDialog(
    surah: Surah,
    ayah: Ayah,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShareAyah: () -> Unit,
    onCopyAyah: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val goldAccent = Color(0xFFD4AF37)
    val crimsonAccent = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f)),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ayah_long_press_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Compact single-line header: Surah + Ayah reference + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${surah.englishName} (${surah.number}:${ayah.number})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = crimsonAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• ${surah.arabicName}",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("ayah_action_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Compact 1-line Arabic snippet
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = ayah.arabic.trim(),
                        fontFamily = ScheherazadeNewFontFamily,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Compact 3-button horizontal action row: Bookmark | Share | Copy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Bookmark
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isBookmarked) {
                            goldAccent.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isBookmarked) goldAccent else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleBookmark)
                            .testTag("ayah_action_bookmark_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove Bookmark" else "Bookmark Ayah",
                                tint = if (isBookmarked) goldAccent else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBookmarked) "Saved" else "Bookmark",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 2. Share
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(0.95f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onShareAyah)
                            .testTag("ayah_action_share_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Ayah",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 3. Copy
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .weight(0.95f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onCopyAyah)
                            .testTag("ayah_action_copy_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Ayah",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
