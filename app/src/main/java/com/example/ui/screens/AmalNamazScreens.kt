package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AmalEntry
import com.example.data.model.IslamicOccasion
import com.example.data.model.MasumBiography
import com.example.data.model.MasumInfo
import com.example.data.model.NamazGuide
import com.example.data.model.UrduBioChapter
import com.example.data.model.UrduMasumResearchBiography
import com.example.data.model.UrduResearchProjectMetadata
import com.example.data.model.UserPreferences
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.BilingualSacredCard
import com.example.ui.components.NoorDetailTopBar
import com.example.ui.components.ReadingControlsBar
import com.example.ui.components.UniversalSearchFab
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
import com.example.ui.components.rememberScrollProgress
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.delay

enum class AmalHubTab(val label: String) {
    NAMAZ("Namaz"),
    AMAL("A'mal"),
    TASBIH("Tasbih"),
    MASUMEEN("Masumeen & Dates")
}

private fun urduNamazTitle(guide: NamazGuide): String {
    if (guide.urduTitle.isNotBlank()) return guide.urduTitle
    return when (guide.id) {
        "namaz_wudhu" -> "جعفری وضو کا طریقہ"
        "namaz_daily_structure" -> "پنجگانہ واجب نمازیں"
        "namaz_ghufaylah" -> "نمازِ غفیلہ"
        "namaz_shab" -> "نمازِ شب (تہجد)"
        else -> guide.arabicTitle
    }
}

private fun urduAmalTitle(amal: AmalEntry): String {
    if (amal.urduTitle.isNotBlank()) return amal.urduTitle
    return when (amal.id) {
        "amal_taqibat" -> "تسبیح حضرت زہراؑ و تعقیباتِ نماز"
        "amal_jumuah" -> "اعمالِ شب و روزِ جمعہ"
        "amal_laylatul_qadr" -> "اعمالِ شبِ قدر (19، 21، 23 رمضان)"
        "amal_ashura" -> "اعمالِ روزِ عاشورا"
        else -> amal.arabicTitle
    }
}

private fun urduMasumTitle(masum: MasumInfo): String {
    if (masum.urduName.isNotBlank()) return masum.urduName
    return when (masum.order) {
        1 -> "حضرت محمد مصطفیٰ ﷺ"
        2 -> "امام علی المرتضیٰ ؑ"
        3 -> "حضرت فاطمہ زہرا ؑ"
        4 -> "امام حسن المجتبیٰ ؑ"
        5 -> "امام حسین سید الشہداء ؑ"
        6 -> "امام علی زین العابدین ؑ"
        7 -> "امام محمد باقر ؑ"
        8 -> "امام جعفر صادق ؑ"
        9 -> "امام موسیٰ کاظم ؑ"
        10 -> "امام علی رضا ؑ"
        11 -> "امام محمد تقی الجواد ؑ"
        12 -> "امام علی نقی الہادی ؑ"
        13 -> "امام حسن عسکری ؑ"
        14 -> "امام مہدی صاحب الزمان عج"
        else -> masum.name
    }
}

private fun mapUrduResearchIdToLegacyOrder(researchId: String, researchOrder: Int): Int =
    when (researchId) {
        "prophet_muhammad" -> 1
        "fatimah_al_zahra" -> 3
        "imam_ali" -> 2
        else -> researchOrder
    }

@Composable
fun AmalNamazHubScreen(
    namazGuides: List<NamazGuide>,
    amalList: List<AmalEntry>,
    masumeen: List<MasumInfo>,
    occasions: List<IslamicOccasion>,
    preferences: UserPreferences,
    urduResearchBiographies: List<UrduMasumResearchBiography> = emptyList(),
    urduResearchMetadata: UrduResearchProjectMetadata? = null,
    initialTab: AmalHubTab = AmalHubTab.NAMAZ,
    onBack: (() -> Unit)? = null,
    onSelectNamaz: (String) -> Unit,
    onSelectAmal: (String) -> Unit,
    onOpenAmalPdf: (pdfPageNumber: Int, titleUr: String, questionUr: String) -> Unit = { _, _, _ -> },
    onSelectMasum: (Int) -> Unit = {},
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSelectTasbihPhase: (Int) -> Unit,
    onOpenSearch: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val activeTab = initialTab
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val dividerColor = if (isDark) Color(0xFF2D3833) else Color(0xFFC4C4C4)
    val arrowColor = if (isDark) Color(0xFFB0B8B4) else Color(0xFF333333)
    var showResearchSourcesDialog by remember { mutableStateOf(false) }

    val urduHeaderTitle = when (activeTab) {
        AmalHubTab.NAMAZ -> "نماز"
        AmalHubTab.AMAL -> "اعمال و مسائل"
        AmalHubTab.TASBIH -> "تسبیح"
        AmalHubTab.MASUMEEN -> "معصومینؑ"
    }

    AdaptiveScreenBox(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { metrics ->
        val hubListSidePad = adaptiveCenteredHorizontalPadding(
            availableWidth = metrics.maxWidth,
            basePadding = if (metrics.isNarrowPhone) 6.dp else 12.dp,
            maxContentWidth = metrics.listMaxWidth
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Header matching screenshot: Left Back Arrow | Center Urdu Nastaliq Header | Red Bottom Line
        Box(
            modifier = Modifier
                .adaptiveMaxWidth(metrics.listMaxWidth)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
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
                fontSize = if (metrics.isNarrowPhone) 36.sp else 44.sp,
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

        when (activeTab) {
            AmalHubTab.NAMAZ -> {
                if (namazGuides.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (metrics.gridColumns >= 2) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(metrics.gridColumns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = hubListSidePad, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gridItems(namazGuides, key = { it.id }) { guide ->
                            val urduTitle = remember(guide.id, guide.urduTitle) { urduNamazTitle(guide) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, dividerColor.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CleanCenterListRow(
                                    urduTitle = urduTitle,
                                    englishSubtitle = "",
                                    crimsonColor = crimsonColor,
                                    arrowColor = arrowColor,
                                    showArrow = true,
                                    testTag = "namaz_card_${guide.id}",
                                    onClick = { onSelectNamaz(guide.id) }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(namazGuides, key = { it.id }) { guide ->
                            val urduTitle = remember(guide.id, guide.urduTitle) { urduNamazTitle(guide) }
                            CleanCenterListRow(
                                urduTitle = urduTitle,
                                englishSubtitle = "",
                                crimsonColor = crimsonColor,
                                arrowColor = arrowColor,
                                showArrow = true,
                                testTag = "namaz_card_${guide.id}",
                                onClick = { onSelectNamaz(guide.id) }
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

            AmalHubTab.AMAL -> {
                val titleGroups = remember(context) {
                    com.example.data.AmalTozihRepository.loadTitleGroups(context)
                }
                val amalSidePad = adaptiveCenteredHorizontalPadding(
                    availableWidth = metrics.maxWidth,
                    basePadding = 12.dp,
                    maxContentWidth = metrics.readerMaxWidth
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("amal_tozih_list"),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 92.dp, start = amalSidePad, end = amalSidePad),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "tozih_header_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = crimsonColor.copy(alpha = if (isDark) 0.18f else 0.08f),
                            border = BorderStroke(1.dp, crimsonColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "توضیح المسائل — عناوین اور مسائل (پہلے ۱۵ صفحات)",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = crimsonColor
                                    )
                                    Text(
                                        text = "کسی بھی عنوان یا مسئلے پر کلک کریں تاکہ اصل PDF کا متعلقہ صفحہ براہِ راست کھل جائے۔",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(titleGroups, key = { "group_${it.title}" }) { group ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, dividerColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Title Header Row (clicking jumps to the first related question's PDF page)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(crimsonColor.copy(alpha = if (isDark) 0.22f else 0.10f))
                                            .clickable {
                                                onOpenAmalPdf(
                                                    group.firstPdfPageNumber,
                                                    group.title,
                                                    group.items.firstOrNull()?.question.orEmpty()
                                                )
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("amal_title_${group.firstPdfPageNumber}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = group.title,
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = 26.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = crimsonColor
                                            )
                                            Text(
                                                text = "${group.category} • ${group.items.size} مسائل",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = crimsonColor
                                        ) {
                                            Text(
                                                text = "صفحہ ${group.firstPdfPageNumber}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Questions under this Title
                                    group.items.forEachIndexed { index, item ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = dividerColor.copy(alpha = 0.45f),
                                                thickness = 0.7.dp,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onOpenAmalPdf(
                                                        item.pdfPageNumber,
                                                        item.title,
                                                        item.question
                                                    )
                                                }
                                                .padding(horizontal = 16.dp, vertical = 11.dp)
                                                .testTag("amal_question_${item.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "• ${item.question}",
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 28.sp
                                                )
                                                Text(
                                                    text = item.answer,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = "صفحہ ${item.pdfPageNumber}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (amalList.isNotEmpty()) {
                        item(key = "legacy_amal_header") {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "روزمرہ اور مخصوص اعمال",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp)
                                )
                            }
                        }
                        items(amalList, key = { it.id }) { amal ->
                            val urduTitle = remember(amal.id, amal.urduTitle) { urduAmalTitle(amal) }
                            val subtitleText = amal.urduTiming.ifBlank { amal.title }
                            CleanCenterListRow(
                                urduTitle = urduTitle,
                                englishSubtitle = subtitleText,
                                crimsonColor = crimsonColor,
                                arrowColor = arrowColor,
                                showArrow = true,
                                testTag = "amal_card_${amal.id}",
                                onClick = { onSelectAmal(amal.id) }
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

            AmalHubTab.TASBIH -> {
                TasbihFatimahPane(
                    count = preferences.tasbihCount,
                    phase = preferences.tasbihPhase,
                    onIncrement = onIncrementTasbih,
                    onReset = onResetTasbih,
                    onSelectPhase = onSelectTasbihPhase
                )
            }

            AmalHubTab.MASUMEEN -> {
                if (masumeen.isEmpty() && urduResearchBiographies.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = hubListSidePad, vertical = 4.dp)
                    ) {
                        // Research Sources & Verification Summary Banner
                        item(key = "urdu_research_banner") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, crimsonColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .clickable { showResearchSourcesDialog = true }
                                    .testTag("masumeen_research_sources_banner")
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "چودہ معصومین علیہم السلام — جامع تحقیقی و مستند سوانح حیات",
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = crimsonColor
                                        )
                                        Text(
                                            text = "ہر معصوم کی مکمل سوانح 16 تحقیقی ابواب پر مشتمل ہے (ماخوذ از: کتاب الارشاد شیخ مفیدؒ، اصولِ کافی، اعلام الوریٰ اور WOFIS)۔ تحقیقی مآخذ اور تصدیقی رپورٹ دیکھنے کے لیے یہاں ٹیپ کریں۔",
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 17.sp,
                                            lineHeight = 26.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (urduResearchBiographies.isNotEmpty()) {
                            items(urduResearchBiographies, key = { it.id }) { researchBio ->
                                val legacyOrder = remember(researchBio.id, researchBio.order) {
                                    mapUrduResearchIdToLegacyOrder(researchBio.id, researchBio.order)
                                }
                                CleanCenterListRow(
                                    urduTitle = "${researchBio.order}. ${researchBio.name_ur}",
                                    englishSubtitle = "لقب: ${researchBio.title_ur} • کنیت: ${researchBio.kunya_ur} • ولادت: ${researchBio.birth.date_hijri_ur}",
                                    crimsonColor = crimsonColor,
                                    arrowColor = arrowColor,
                                    showArrow = true,
                                    testTag = "masum_row_$legacyOrder",
                                    onClick = { onSelectMasum(legacyOrder) }
                                )
                                HorizontalDivider(
                                    color = dividerColor,
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        } else {
                            items(masumeen, key = { it.order }) { masum ->
                                val urduTitle = remember(masum.order, masum.urduName) { urduMasumTitle(masum) }
                                CleanCenterListRow(
                                    urduTitle = urduTitle,
                                    englishSubtitle = "${masum.name} • ${masum.restingPlace}",
                                    crimsonColor = crimsonColor,
                                    arrowColor = arrowColor,
                                    showArrow = true,
                                    testTag = "masum_row_${masum.order}",
                                    onClick = { onSelectMasum(masum.order) }
                                )
                                HorizontalDivider(
                                    color = dividerColor,
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        items(occasions, key = { it.title }) { occ ->
                            CleanCenterListRow(
                                urduTitle = occ.hijriDate,
                                englishSubtitle = "${occ.title} — ${occ.summary}",
                                crimsonColor = crimsonColor,
                                arrowColor = arrowColor,
                                showArrow = false,
                                testTag = "occ_row_${occ.title}",
                                onClick = {}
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
        }
        }

        if (showResearchSourcesDialog && urduResearchMetadata != null) {
            UrduResearchSourcesDialog(
                metadata = urduResearchMetadata,
                crimsonColor = crimsonColor,
                onDismiss = { showResearchSourcesDialog = false }
            )
        }

        if (activeTab == AmalHubTab.AMAL && onOpenSearch != null) {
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
private fun CleanCenterListRow(
    urduTitle: String,
    englishSubtitle: String,
    crimsonColor: Color,
    arrowColor: Color,
    showArrow: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showArrow) {
            Spacer(modifier = Modifier.width(26.dp))
        }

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
            if (englishSubtitle.isNotBlank()) {
                val isUrduSub = com.example.ui.theme.containsUrduScript(englishSubtitle)
                Text(
                    text = englishSubtitle,
                    fontFamily = if (isUrduSub) JameelNooriNastaliqFontFamily else FontFamily.Serif,
                    fontSize = if (isUrduSub) 19.sp else 17.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = arrowColor,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun TasbihFatimahPane(
    count: Int,
    phase: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSelectPhase: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val phases = listOf(
        Triple("Allahu Akbar", "اللَّهُ أَكْبَرُ", 34),
        Triple("Alhamdulillah", "الْحَمْدُ لِلَّهِ", 33),
        Triple("Subhanallah", "سُبْحَانَ اللَّهِ", 33)
    )
    val (englishDhikr, arabicDhikr, target) = phases[phase.coerceIn(0, 2)]
    val progress = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.secondary

    AdaptiveScreenBox(modifier = Modifier.fillMaxSize()) { metrics ->
        val useTwoPaneTasbih = metrics.isLandscape || (metrics.isCompactHeight && metrics.maxWidth >= 500.dp)
        val circleSize = if (useTwoPaneTasbih) {
            (minOf(metrics.maxHeight * 0.72f, metrics.maxWidth * 0.38f)).coerceIn(135.dp, 260.dp)
        } else {
            (minOf(metrics.maxWidth, metrics.maxHeight) * 0.45f).coerceIn(145.dp, 280.dp)
        }
        val strokePxDp = (circleSize * 0.07f).coerceIn(10.dp, 18.dp)
        val counterFontSp = (circleSize.value * 0.22f).coerceIn(32f, 56f)

        @Composable
        fun tasbihDial(modifier: Modifier = Modifier) {
            Box(
                modifier = modifier
                    .size(circleSize)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrement()
                    }
                    .testTag("tasbih_tap_circle"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePxDp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokePxDp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = counterFontSp.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "of $target",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to count",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        @Composable
        fun tasbihPhaseChips() {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                phases.forEachIndexed { idx, (name, _, limit) ->
                    FilterChip(
                        selected = phase == idx,
                        onClick = { onSelectPhase(idx) },
                        label = {
                            Text(
                                text = "$name ($limit)",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        @Composable
        fun tasbihActionButtons() {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("tasbih_reset_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrement()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1.4f).height(50.dp).testTag("tasbih_count_button")
                ) {
                    Text("Recite (+1)")
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (useTwoPaneTasbih) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 980.dp)
                        .fillMaxSize()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        tasbihPhaseChips()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = arabicDhikr,
                                fontFamily = ScheherazadeNewFontFamily,
                                fontSize = if (metrics.isCompactHeight) 30.sp else 36.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = englishDhikr,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        tasbihActionButtons()
                    }
                    Box(
                        modifier = Modifier.weight(0.9f),
                        contentAlignment = Alignment.Center
                    ) {
                        tasbihDial()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxSize()
                        .then(if (metrics.maxHeight < 460.dp) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = metrics.horizontalPadding, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    tasbihPhaseChips()

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = arabicDhikr,
                            fontFamily = ScheherazadeNewFontFamily,
                            fontSize = if (metrics.isNarrowPhone) 30.sp else 36.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = englishDhikr,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    tasbihDial()

                    tasbihActionButtons()
                }
            }
        }
    }
}

private enum class NamazReaderLang {
    ARABIC_URDU,
    ARABIC_ONLY
}

@Composable
fun NamazDetailScreen(
    guide: NamazGuide,
    preferences: UserPreferences,
    initialStepIndex: Int = -1,
    onBack: () -> Unit,
    onAdjustFont: (Float) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var readerLang by remember { mutableStateOf(NamazReaderLang.ARABIC_URDU) }
    val displayUrduTitle = remember(guide.id, guide.urduTitle) { urduNamazTitle(guide) }
    val listState = rememberLazyListState()
    var highlightedStepIdx by remember(guide.id, initialStepIndex) {
        mutableStateOf(if (initialStepIndex >= 0) initialStepIndex else null)
    }

    LaunchedEffect(guide.id, initialStepIndex) {
        if (initialStepIndex >= 0 && guide.steps.isNotEmpty()) {
            val safeIdx = initialStepIndex.coerceIn(0, guide.steps.lastIndex)
            listState.scrollToItem(2 + safeIdx)
            highlightedStepIdx = safeIdx
            delay(3_500L)
            highlightedStepIdx = null
        }
    }

    Scaffold(
        topBar = {
            NoorDetailTopBar(
                title = displayUrduTitle,
                arabicSubtitle = guide.arabicTitle,
                onBack = onBack,
                scrollProgress = listState.rememberScrollProgress()
            )
        }
    ) { innerPadding ->
        AdaptiveScreenBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { metrics ->
            val readerPad = adaptiveCenteredHorizontalPadding(
                availableWidth = metrics.maxWidth,
                basePadding = 16.dp,
                maxContentWidth = metrics.readerMaxWidth
            )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = readerPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language Mode Switcher (Urdu/Arabic only) + Share + Font Size Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = readerLang == NamazReaderLang.ARABIC_URDU,
                        onClick = { readerLang = NamazReaderLang.ARABIC_URDU },
                        label = { Text("عربي + اردو", fontFamily = JameelNooriNastaliqFontFamily) },
                        modifier = Modifier.testTag("namaz_lang_urdu")
                    )
                    FilterChip(
                        selected = readerLang == NamazReaderLang.ARABIC_ONLY,
                        onClick = { readerLang = NamazReaderLang.ARABIC_ONLY },
                        label = { Text("عربي فقط", fontFamily = ScheherazadeNewFontFamily) },
                        modifier = Modifier.testTag("namaz_lang_arabic")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { onAdjustFont(-2f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${preferences.arabicFontSizeSp.toInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    IconButton(
                        onClick = { onAdjustFont(2f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("$displayUrduTitle (${guide.arabicTitle})")
                                if (guide.urduSummary.isNotBlank() && !guide.urduSummary.equals("Coming Soon", ignoreCase = true)) {
                                    appendLine(guide.urduSummary)
                                }
                                appendLine()
                                guide.steps.forEach { step ->
                                    appendLine("مرحلہ ${step.stepNumber}: ${step.urduTitle}")
                                    appendLine(step.arabic)
                                    if (step.urduTranslation.isNotBlank() && !step.urduTranslation.equals("Coming Soon", ignoreCase = true)) {
                                        appendLine(step.urduTranslation)
                                    }
                                    appendLine()
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, displayUrduTitle)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, displayUrduTitle))
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                    }
                }
            }

            // Overview & Niyyat Card (Urdu & Arabic only)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = displayUrduTitle,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (readerLang == NamazReaderLang.ARABIC_URDU &&
                                guide.urduSummary.isNotBlank() &&
                                !guide.urduSummary.equals("Coming Soon", ignoreCase = true)
                            ) {
                                Text(
                                    text = guide.urduSummary,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 19.sp,
                                    lineHeight = 32.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (guide.niyyatArabic.isNotBlank() ||
                                (guide.niyyatUrdu.isNotBlank() && !guide.niyyatUrdu.equals("Coming Soon", ignoreCase = true))
                            ) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    text = "نیتِ نماز (نية الصلاة)",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (guide.niyyatArabic.isNotBlank()) {
                                    Text(
                                        text = guide.niyyatArabic,
                                        fontFamily = ScheherazadeNewFontFamily,
                                        fontSize = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (readerLang == NamazReaderLang.ARABIC_URDU &&
                                    guide.niyyatUrdu.isNotBlank() &&
                                    !guide.niyyatUrdu.equals("Coming Soon", ignoreCase = true)
                                ) {
                                    Text(
                                        text = guide.niyyatUrdu,
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 19.sp,
                                        lineHeight = 32.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(guide.steps, key = { _, step -> step.stepNumber }) { idx, step ->
                val translationBody = when (readerLang) {
                    NamazReaderLang.ARABIC_ONLY -> ""
                    NamazReaderLang.ARABIC_URDU -> {
                        val uTrans = step.urduTranslation.takeIf {
                            it.isNotBlank() && !it.equals("Coming Soon", ignoreCase = true)
                        }.orEmpty()
                        val uInst = step.urduInstruction.takeIf {
                            it.isNotBlank() && !it.equals("Coming Soon", ignoreCase = true)
                        }.orEmpty()
                        buildString {
                            if (uTrans.isNotBlank()) append(uTrans)
                            if (uInst.isNotBlank()) {
                                if (isNotEmpty()) append("\n\n")
                                append("ہدایت: $uInst")
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BilingualSacredCard(
                        badgeLabel = "مرحلہ ${step.stepNumber}",
                        sectionTitle = step.urduTitle,
                        arabicText = step.arabic,
                        transliteration = "",
                        translation = translationBody,
                        arabicFontSizeSp = preferences.arabicFontSizeSp,
                        translationFontSizeSp = preferences.urduFontSizeSp,
                        showTransliteration = false,
                        showTranslation = readerLang == NamazReaderLang.ARABIC_URDU && translationBody.isNotBlank(),
                        isHighlighted = highlightedStepIdx == idx
                    )
                }
            }
        }
        }
    }
}

private enum class AmalReaderLang {
    URDU_BILINGUAL,
    URDU_ARABIC,
    ARABIC_ONLY
}

@Composable
fun AmalDetailScreen(
    amal: AmalEntry,
    preferences: UserPreferences,
    initialItemIndex: Int = -1,
    onBack: () -> Unit,
    onAdjustFont: (Float) -> Unit,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleTranslation: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var readerLang by remember { mutableStateOf(AmalReaderLang.URDU_BILINGUAL) }
    val displayUrduTitle = remember(amal.id, amal.urduTitle) { urduAmalTitle(amal) }
    val listState = rememberLazyListState()
    var highlightedItemIdx by remember(amal.id, initialItemIndex) {
        mutableStateOf(if (initialItemIndex >= 0) initialItemIndex else null)
    }

    val urduDesc = amal.urduDescription.takeIf {
        it.isNotBlank() && !it.equals("Coming Soon", ignoreCase = true)
    }.orEmpty()
    val urduTiming = amal.urduTiming.ifBlank { amal.timing }
    val urduHow = amal.urduHowToPerform
    val urduWhy = amal.urduWhyPerform

    LaunchedEffect(amal.id, initialItemIndex) {
        if (initialItemIndex >= 0 && amal.items.isNotEmpty()) {
            val safeIdx = initialItemIndex.coerceIn(0, amal.items.lastIndex)
            listState.scrollToItem(2 + safeIdx)
            highlightedItemIdx = safeIdx
            delay(3_500L)
            highlightedItemIdx = null
        }
    }

    Scaffold(
        topBar = {
            NoorDetailTopBar(
                title = displayUrduTitle,
                arabicSubtitle = "${amal.arabicTitle} • ${amal.title}",
                onBack = onBack,
                scrollProgress = listState.rememberScrollProgress()
            )
        }
    ) { innerPadding ->
        AdaptiveScreenBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { metrics ->
            val readerPad = adaptiveCenteredHorizontalPadding(
                availableWidth = metrics.maxWidth,
                basePadding = 16.dp,
                maxContentWidth = metrics.readerMaxWidth
            )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = readerPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language Mode Switcher + Font Size + Share Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = readerLang == AmalReaderLang.URDU_BILINGUAL,
                        onClick = { readerLang = AmalReaderLang.URDU_BILINGUAL },
                        label = { Text("اردو + English", fontFamily = JameelNooriNastaliqFontFamily) },
                        modifier = Modifier.testTag("amal_lang_bilingual")
                    )
                    FilterChip(
                        selected = readerLang == AmalReaderLang.URDU_ARABIC,
                        onClick = { readerLang = AmalReaderLang.URDU_ARABIC },
                        label = { Text("اردو + عربی", fontFamily = JameelNooriNastaliqFontFamily) },
                        modifier = Modifier.testTag("amal_lang_urdu")
                    )
                    FilterChip(
                        selected = readerLang == AmalReaderLang.ARABIC_ONLY,
                        onClick = { readerLang = AmalReaderLang.ARABIC_ONLY },
                        label = { Text("عربي فقط", fontFamily = ScheherazadeNewFontFamily) },
                        modifier = Modifier.testTag("amal_lang_arabic")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { onAdjustFont(-2f) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease Font", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${preferences.arabicFontSizeSp.toInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    IconButton(
                        onClick = { onAdjustFont(2f) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase Font", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("$displayUrduTitle (${amal.title})")
                                appendLine(amal.arabicTitle)
                                appendLine("وقت: $urduTiming")
                                if (urduDesc.isNotBlank()) {
                                    appendLine("\nیہ عمل کیا ہے؟\n$urduDesc")
                                }
                                if (urduHow.isNotBlank()) {
                                    appendLine("\nکیسے کرنا ہے؟\n$urduHow")
                                }
                                if (urduWhy.isNotBlank()) {
                                    appendLine("\nکیوں کرنا ہے؟ (فضیلت و مقصد)\n$urduWhy")
                                }
                                appendLine()
                                amal.items.forEachIndexed { i, item ->
                                    appendLine("عمل ${i + 1}: ${item.urduHeading.ifBlank { item.heading }}")
                                    if (item.urduInstruction.isNotBlank() && !item.urduInstruction.equals("Coming Soon", true)) {
                                        appendLine("طریقہ: ${item.urduInstruction}")
                                    }
                                    if (item.urduWhyPerform.isNotBlank()) {
                                        appendLine("فضیلت: ${item.urduWhyPerform}")
                                    }
                                    appendLine(item.arabic)
                                    if (item.urduTranslation.isNotBlank() && !item.urduTranslation.equals("Coming Soon", true)) {
                                        appendLine("ترجمہ: ${item.urduTranslation}")
                                    }
                                    appendLine()
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, displayUrduTitle)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, displayUrduTitle))
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Amal", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Comprehensive Urdu + Bilingual Guide Card: What is this Amal, When, How to Perform, and Why to Perform
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = displayUrduTitle,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // کب کرنا ہے (Timing in Urdu)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "وقت / کب کرنا ہے: $urduTiming",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 28.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                if (readerLang != AmalReaderLang.ARABIC_ONLY) {
                                    // 1. یہ عمل کیا ہے؟ (What is this Amal?)
                                    if (urduDesc.isNotBlank()) {
                                        AmalUrduExplainSection(
                                            badgeTitle = "یہ عمل کیا ہے؟ (تعارف)",
                                            bodyUrdu = urduDesc,
                                            accentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    // 2. کیسے کرنا ہے؟ (How to perform?)
                                    if (urduHow.isNotBlank()) {
                                        AmalUrduExplainSection(
                                            badgeTitle = "کیسے کرنا ہے؟ (طریقہ کار)",
                                            bodyUrdu = urduHow,
                                            accentColor = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    // 3. کیوں کرنا ہے؟ (Why to perform / Fazilat?)
                                    if (urduWhy.isNotBlank()) {
                                        AmalUrduExplainSection(
                                            badgeTitle = "کیوں کرنا ہے؟ (فضیلت و مقصد)",
                                            bodyUrdu = urduWhy,
                                            accentColor = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }

                        if (readerLang == AmalReaderLang.URDU_BILINGUAL) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            Text(
                                text = "Timing: ${amal.timing}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = amal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(amal.items.indices.toList(), key = { it }) { idx ->
                val item = amal.items[idx]
                val uHeading = item.urduHeading.takeIf { it.isNotBlank() }.orEmpty()
                val uInst = item.urduInstruction.takeIf {
                    it.isNotBlank() && !it.equals("Coming Soon", ignoreCase = true)
                }.orEmpty()
                val uWhy = item.urduWhyPerform.takeIf { it.isNotBlank() }.orEmpty()
                val uTrans = item.urduTranslation.takeIf {
                    it.isNotBlank() && !it.equals("Coming Soon", ignoreCase = true)
                }.orEmpty()

                val sectionTitleDisplay = when (readerLang) {
                    AmalReaderLang.URDU_ARABIC -> uHeading.ifBlank { item.heading }
                    AmalReaderLang.URDU_BILINGUAL -> if (uHeading.isNotBlank()) "$uHeading\n${item.heading}" else item.heading
                    AmalReaderLang.ARABIC_ONLY -> uHeading.ifBlank { item.heading }
                }

                val combinedTranslation = when (readerLang) {
                    AmalReaderLang.ARABIC_ONLY -> ""
                    AmalReaderLang.URDU_ARABIC -> buildString {
                        if (uInst.isNotBlank()) {
                            append("کیسے کرنا ہے (طریقہ کار):\n$uInst")
                        }
                        if (uWhy.isNotBlank()) {
                            if (isNotEmpty()) append("\n\n")
                            append("کیوں کرنا ہے (فضیلت و مقصد):\n$uWhy")
                        }
                        if (uTrans.isNotBlank()) {
                            if (isNotEmpty()) append("\n\n")
                            append("اردو ترجمہ:\n$uTrans")
                        }
                    }
                    AmalReaderLang.URDU_BILINGUAL -> buildString {
                        if (uInst.isNotBlank()) {
                            append("کیسے کرنا ہے (طریقہ کار):\n$uInst")
                        }
                        if (uWhy.isNotBlank()) {
                            if (isNotEmpty()) append("\n\n")
                            append("کیوں کرنا ہے (فضیلت و مقصد):\n$uWhy")
                        }
                        if (uTrans.isNotBlank()) {
                            if (isNotEmpty()) append("\n\n")
                            append("اردو ترجمہ:\n$uTrans")
                        }
                        if (item.translation.isNotBlank() || item.instruction.isNotBlank()) {
                            if (isNotEmpty()) append("\n\n──────────\n")
                            if (item.instruction.isNotBlank()) {
                                append("How to perform: ${item.instruction}\n\n")
                            }
                            if (item.translation.isNotBlank()) {
                                append("Translation: ${item.translation}")
                            }
                        }
                    }
                }

                BilingualSacredCard(
                    badgeLabel = "عمل ${idx + 1} • Amal ${idx + 1}",
                    sectionTitle = sectionTitleDisplay,
                    arabicText = item.arabic,
                    transliteration = item.transliteration,
                    translation = combinedTranslation,
                    arabicFontSizeSp = preferences.arabicFontSizeSp,
                    translationFontSizeSp = preferences.urduFontSizeSp.coerceAtLeast(18f),
                    showTransliteration = readerLang == AmalReaderLang.URDU_BILINGUAL && preferences.showTransliteration,
                    showTranslation = readerLang != AmalReaderLang.ARABIC_ONLY && combinedTranslation.isNotBlank(),
                    isHighlighted = highlightedItemIdx == idx
                )
            }
        }
        }
    }
}

@Composable
private fun AmalUrduExplainSection(
    badgeTitle: String,
    bodyUrdu: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = badgeTitle,
                fontFamily = JameelNooriNastaliqFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = bodyUrdu,
                fontFamily = JameelNooriNastaliqFontFamily,
                fontSize = 19.sp,
                lineHeight = 32.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private enum class BioLanguageMode {
    ENGLISH,
    URDU,
    BILINGUAL
}

@Composable
fun MasumBiographyDetailScreen(
    biography: MasumBiography,
    preferences: UserPreferences,
    urduResearchBiography: UrduMasumResearchBiography? = null,
    initialSectionKey: String = "",
    onBack: () -> Unit,
    onAdjustFont: (Float) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var langMode by remember(urduResearchBiography != null) {
        mutableStateOf(if (urduResearchBiography != null) BioLanguageMode.URDU else BioLanguageMode.BILINGUAL)
    }

    val expandedUrduChapters = remember(urduResearchBiography?.id) {
        mutableStateMapOf<String, Boolean>().apply {
            urduResearchBiography?.biography?.forEach { ch ->
                this[ch.id] = true
            }
            this["urdu_references"] = true
        }
    }

    val expandedSections = remember(biography.order, initialSectionKey) {
        mutableStateMapOf(
            "bio" to true,
            "childhood" to (initialSectionKey == "childhood" || initialSectionKey == ""),
            "education" to (initialSectionKey == "education"),
            "character" to (initialSectionKey == "character"),
            "events" to true,
            "family" to (initialSectionKey == "family"),
            "martyrdom" to true,
            "legacy" to (initialSectionKey == "legacy"),
            "teachings" to true,
            "hadith" to true,
            "sermons" to (initialSectionKey == "sermons"),
            "miracles" to (initialSectionKey == "miracles"),
            "sources" to true
        ).apply {
            if (initialSectionKey.isNotBlank()) {
                this[initialSectionKey] = true
            }
        }
    }

    LaunchedEffect(biography.order, initialSectionKey) {
        if (initialSectionKey.isNotBlank()) {
            expandedSections[initialSectionKey] = true
            val hasSermons = biography.sermons_duas_verses.isNotEmpty()
            val hasMiracles = biography.miracles_karamaat.isNotEmpty()
            val targetIndex = when (initialSectionKey) {
                "hero" -> 1
                "bio" -> 2
                "childhood" -> 3
                "education" -> 4
                "character" -> 5
                "events" -> 6
                "family" -> 7
                "martyrdom" -> 8
                "legacy" -> 9
                "teachings" -> 10
                "hadith" -> 11
                "sermons" -> if (hasSermons) 12 else 11
                "miracles" -> 12 + (if (hasSermons) 1 else 0)
                "sources" -> 12 + (if (hasSermons) 1 else 0) + (if (hasMiracles) 1 else 0)
                else -> 1
            }
            listState.scrollToItem(targetIndex)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val bodyFontSize = preferences.urduFontSizeSp.coerceIn(14f, 34f)
    val topBarTitle = urduResearchBiography?.let { "${it.order}. ${it.name_ur}" }
        ?: "${biography.order}. ${biography.name_en}"
    val topBarSubtitle = urduResearchBiography?.name_ar
        ?: "${biography.name_ar} (${biography.respectful_title})"

    Scaffold(
        topBar = {
            NoorDetailTopBar(
                title = topBarTitle,
                arabicSubtitle = topBarSubtitle,
                onBack = onBack,
                scrollProgress = listState.rememberScrollProgress()
            )
        }
    ) { innerPadding ->
        AdaptiveScreenBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { metrics ->
            val bioPad = adaptiveCenteredHorizontalPadding(
                availableWidth = metrics.maxWidth,
                basePadding = 16.dp,
                maxContentWidth = metrics.readerMaxWidth
            )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("masum_biography_detail_list"),
            contentPadding = PaddingValues(horizontal = bioPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Controls Bar: Language Switcher + Font Size + Share
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = langMode == BioLanguageMode.URDU,
                        onClick = { langMode = BioLanguageMode.URDU },
                        label = { Text("اردو (16 ابواب)", fontFamily = JameelNooriNastaliqFontFamily) }
                    )
                    FilterChip(
                        selected = langMode == BioLanguageMode.BILINGUAL,
                        onClick = { langMode = BioLanguageMode.BILINGUAL },
                        label = { Text("اردو + English") }
                    )
                    FilterChip(
                        selected = langMode == BioLanguageMode.ENGLISH,
                        onClick = { langMode = BioLanguageMode.ENGLISH },
                        label = { Text("English") }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { onAdjustFont(-2f) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease Font", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onAdjustFont(2f) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase Font", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            val text = buildString {
                                if (urduResearchBiography != null) {
                                    appendLine(urduResearchBiography.name_ur)
                                    appendLine(urduResearchBiography.name_ar)
                                    appendLine("القاب: ${urduResearchBiography.title_ur}")
                                    appendLine("کنیت: ${urduResearchBiography.kunya_ur}")
                                    appendLine("والدِ ماجد: ${urduResearchBiography.father_ur}")
                                    appendLine("والدہ ماجدہ: ${urduResearchBiography.mother_ur}")
                                    appendLine("ولادت: ${urduResearchBiography.birth.date_hijri_ur} (${urduResearchBiography.birth.location_ur})")
                                    appendLine("شہادت / کیفیت: ${urduResearchBiography.martyrdom.date_hijri_ur} — ${urduResearchBiography.martyrdom.burial_place_ur}")
                                    appendLine()
                                    urduResearchBiography.biography.forEachIndexed { index, ch ->
                                        appendLine("${index + 1}. ${ch.title_ur}")
                                        appendLine(ch.content_ur)
                                        appendLine()
                                    }
                                    appendLine("مآخذ و حوالہ جات:")
                                    urduResearchBiography.references.forEach { ref ->
                                        appendLine("• $ref")
                                    }
                                } else {
                                    appendLine("${biography.name_en} — ${biography.name_ar} (${biography.respectful_title})")
                                    appendLine(biography.name_ur)
                                    appendLine("Father: ${biography.father.name_en} (${biography.father.name_ur})")
                                    appendLine("Mother: ${biography.mother.name_en} (${biography.mother.name_ur})")
                                    appendLine("Birth: ${biography.birth.date_hijri} (${biography.birth.date_gregorian}) — ${biography.birth.place_en}")
                                    appendLine("Martyrdom/Status: ${biography.death.date_hijri} — ${biography.death.place_en}")
                                    appendLine("Shrine: ${biography.burial_shrine.english}")
                                    appendLine()
                                    appendLine(biography.biography.english)
                                    appendLine()
                                    appendLine(biography.biography.urdu)
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, urduResearchBiography?.name_ur ?: biography.name_en)
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Biography"))
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Biography")
                    }
                }
            }

            // Complete 16-Chapter Urdu Research Biography View
            if (urduResearchBiography != null && langMode != BioLanguageMode.ENGLISH) {
                item(key = "urdu_research_hero_${urduResearchBiography.id}") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = urduResearchBiography.name_ur,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = urduResearchBiography.name_ar,
                                    fontFamily = ScheherazadeNewFontFamily,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                UrduBioKeyValueRow("مرتبہ و ترتیب", "معصوم نمبر ${urduResearchBiography.order} (از چودہ معصومین علیہم السلام)")
                                UrduBioKeyValueRow("مشہور القاب", urduResearchBiography.title_ur)
                                UrduBioKeyValueRow("کنیتِ مبارکہ", urduResearchBiography.kunya_ur)
                                UrduBioKeyValueRow("والدِ ماجد", urduResearchBiography.father_ur)
                                UrduBioKeyValueRow("والدہ ماجدہ", urduResearchBiography.mother_ur)
                                UrduBioKeyValueRow(
                                    "ولادتِ باسعادت",
                                    "${urduResearchBiography.birth.date_hijri_ur} (${urduResearchBiography.birth.date_gregorian_ur}) • مقام: ${urduResearchBiography.birth.location_ur}"
                                )
                                if (urduResearchBiography.birth.disputed_notes_ur.isNotBlank()) {
                                    Text(
                                        text = "تحقیقی نوٹ برائے تاریخِ ولادت: ${urduResearchBiography.birth.disputed_notes_ur}",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 17.sp,
                                        lineHeight = 27.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                UrduBioKeyValueRow(
                                    "شہادت / وفات / غیبت",
                                    "${urduResearchBiography.martyrdom.status_ur} — ${urduResearchBiography.martyrdom.date_hijri_ur} (${urduResearchBiography.martyrdom.date_gregorian_ur})"
                                )
                                UrduBioKeyValueRow(
                                    "عمر مبارک اور سبب",
                                    "عمر: ${urduResearchBiography.martyrdom.age_ur} • ${urduResearchBiography.martyrdom.cause_ur}"
                                )
                                UrduBioKeyValueRow(
                                    "مقامِ تدفین و روضہ اقدس",
                                    urduResearchBiography.martyrdom.burial_place_ur
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    urduResearchBiography.biography,
                    key = { _, ch -> "urdu_ch_${urduResearchBiography.id}_${ch.id}" }
                ) { index, chapter ->
                    val isExpanded = expandedUrduChapters[chapter.id] ?: true
                    UrduResearchChapterCard(
                        chapterNumber = index + 1,
                        chapter = chapter,
                        expanded = isExpanded,
                        fontSizeSp = bodyFontSize,
                        crimsonColor = crimsonColor,
                        onToggle = { expandedUrduChapters[chapter.id] = !isExpanded }
                    )
                }

                item(key = "urdu_research_refs_${urduResearchBiography.id}") {
                    val refsExpanded = expandedUrduChapters["urdu_references"] ?: true
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedUrduChapters["urdu_references"] = !refsExpanded }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "مستند تاریخی اور حدیثی مآخذ و حوالہ جات (${urduResearchBiography.references.size})",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = crimsonColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (refsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AnimatedVisibility(visible = refsExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                                        urduResearchBiography.references.forEachIndexed { idx, ref ->
                                            Text(
                                                text = "${idx + 1}. $ref",
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = 18.sp,
                                                lineHeight = 29.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (urduResearchBiography == null || langMode != BioLanguageMode.URDU) {
            // Hero Personal Information Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = biography.name_ur,
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${biography.name_ar} (${biography.respectful_title})",
                            fontFamily = ScheherazadeNewFontFamily,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        BioKeyValueRow("Father / والد", "${biography.father.name_en} • ${biography.father.name_ur}")
                        if (biography.father.note.isNotBlank()) {
                            Text(
                                text = biography.father.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        BioKeyValueRow("Mother / والدہ", "${biography.mother.name_en} • ${biography.mother.name_ur}")
                        BioKeyValueRow(
                            "Wiladat (Birth) / ولادت",
                            "${biography.birth.date_hijri} (${biography.birth.date_gregorian}) • ${biography.birth.place_en} (${biography.birth.place_ur})"
                        )
                        if (biography.birth.alternative_reports.isNotBlank()) {
                            Text(
                                text = "Scholarly Date Note: ${biography.birth.alternative_reports}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        BioKeyValueRow(
                            "Shahadat / Status / شہادت",
                            "${biography.death.date_hijri} (${biography.death.date_gregorian}) • ${biography.death.place_en}"
                        )
                        BioKeyValueRow("Cause & Age / سبب و عمر", "${biography.death.cause_en} • Age: ${biography.death.age}")
                        BioKeyValueRow("Sacred Shrine / روضہ مبارک", "${biography.burial_shrine.english}\n${biography.burial_shrine.urdu}")
                        BioKeyValueRow("Kunyat / کنیت", biography.kunyat.joinToString(", "))
                        BioKeyValueRow("Famous Titles (Alqab) / القاب", biography.titles.joinToString(" • "))
                        BioKeyValueRow("Spouses / ازواج", biography.spouses.joinToString(" • "))
                        BioKeyValueRow("Children / اولاد", biography.children.joinToString(" • "))
                        BioKeyValueRow("Siblings / بہن بھائی", biography.siblings.joinToString(" • "))
                        BioKeyValueRow(
                            "Relation to Other Masumeen",
                            "${biography.family_relationships.english}\n${biography.family_relationships.urdu}"
                        )
                        if (biography.disputed_dates_note.isNotBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Historical Date Verification: ${biography.disputed_dates_note}",
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // 1. Full Biography Summary
            item {
                ExpandableBioSectionCard(
                    titleEn = "Complete Biography Overview",
                    titleUr = "جامع سوانح حیات",
                    expanded = expandedSections["bio"] == true,
                    onToggle = { expandedSections["bio"] = !(expandedSections["bio"] ?: true) }
                ) {
                    if (biography.biography.arabic.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = biography.biography.arabic,
                                fontFamily = ScheherazadeNewFontFamily,
                                fontSize = (bodyFontSize + 4f).sp,
                                color = crimsonColor,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            )
                        }
                    }
                    BilingualSectionBody(
                        urdu = biography.biography.urdu,
                        english = biography.biography.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 2. Childhood & Early Life
            item {
                ExpandableBioSectionCard(
                    titleEn = "Childhood & Early Life",
                    titleUr = "بچپن اور ابتدائی زندگی",
                    expanded = expandedSections["childhood"] == true,
                    onToggle = { expandedSections["childhood"] = !(expandedSections["childhood"] ?: false) }
                ) {
                    BilingualSectionBody(
                        urdu = biography.childhood.urdu,
                        english = biography.childhood.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 3. Knowledge & Spiritual Training
            item {
                ExpandableBioSectionCard(
                    titleEn = "Knowledge, Education & Spiritual Station",
                    titleUr = "علم و حکمت اور روحانی مقام",
                    expanded = expandedSections["education"] == true,
                    onToggle = { expandedSections["education"] = !(expandedSections["education"] ?: false) }
                ) {
                    BilingualSectionBody(
                        urdu = biography.education.urdu,
                        english = biography.education.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 4. Character & Worship
            item {
                ExpandableBioSectionCard(
                    titleEn = "Noble Character, Worship & Generosity",
                    titleUr = "اخلاقِ حسنہ، عبادت اور سخاوت",
                    expanded = expandedSections["character"] == true,
                    onToggle = { expandedSections["character"] = !(expandedSections["character"] ?: false) }
                ) {
                    BilingualSectionBody(
                        urdu = biography.character.urdu,
                        english = biography.character.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 5. Major Historical Events
            item {
                ExpandableBioSectionCard(
                    titleEn = "Major Historical Events & Turning Points",
                    titleUr = "اہم تاریخی واقعات",
                    expanded = expandedSections["events"] == true,
                    onToggle = { expandedSections["events"] = !(expandedSections["events"] ?: true) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        biography.historical_events.forEach { ev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(
                                        text = "${ev.title_en} • ${ev.title_ur}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = crimsonColor
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    BilingualSectionBody(
                                        urdu = ev.description_ur,
                                        english = ev.description_en,
                                        langMode = langMode,
                                        fontSizeSp = bodyFontSize
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Family Life
            item {
                ExpandableBioSectionCard(
                    titleEn = "Family & Household",
                    titleUr = "خاندانی زندگی اور اہلِ خانہ",
                    expanded = expandedSections["family"] == true,
                    onToggle = { expandedSections["family"] = !(expandedSections["family"] ?: false) }
                ) {
                    BilingualSectionBody(
                        urdu = biography.family_life.urdu,
                        english = biography.family_life.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 7. Martyrdom / Wafat / Occultation
            item {
                ExpandableBioSectionCard(
                    titleEn = "Martyrdom / Wafat / Occultation",
                    titleUr = "شہادت / وفات / غیبت",
                    expanded = expandedSections["martyrdom"] == true,
                    onToggle = { expandedSections["martyrdom"] = !(expandedSections["martyrdom"] ?: true) }
                ) {
                    BilingualSectionBody(
                        urdu = biography.martyrdom.urdu,
                        english = biography.martyrdom.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 8. Legacy & Contributions
            item {
                ExpandableBioSectionCard(
                    titleEn = "Legacy & Contributions to Islam",
                    titleUr = "اسلامی خدمات اور علمی میراث",
                    expanded = expandedSections["legacy"] == true,
                    onToggle = { expandedSections["legacy"] = !(expandedSections["legacy"] ?: false) }
                ) {
                    BilingualSectionBody(
                        urdu = biography.legacy.urdu,
                        english = biography.legacy.english,
                        langMode = langMode,
                        fontSizeSp = bodyFontSize
                    )
                }
            }

            // 9. Core Teachings
            item {
                ExpandableBioSectionCard(
                    titleEn = "Core Spiritual & Moral Teachings",
                    titleUr = "بنیادی تعلیمات و ہدایات",
                    expanded = expandedSections["teachings"] == true,
                    onToggle = { expandedSections["teachings"] = !(expandedSections["teachings"] ?: true) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        biography.teachings.forEach { t ->
                            BilingualSectionBody(
                                urdu = "• ${t.urdu}",
                                english = "• ${t.english}",
                                langMode = langMode,
                                fontSizeSp = bodyFontSize
                            )
                        }
                    }
                }
            }

            // 10. Famous Hadith & Sayings
            item {
                ExpandableBioSectionCard(
                    titleEn = "Famous Hadith & Golden Sayings",
                    titleUr = "مشہور احادیث اور اقوالِ زریں",
                    expanded = expandedSections["hadith"] == true,
                    onToggle = { expandedSections["hadith"] = !(expandedSections["hadith"] ?: true) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        biography.famous_hadith.forEach { h ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = h.arabic,
                                            fontFamily = ScheherazadeNewFontFamily,
                                            fontSize = (bodyFontSize + 5f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = crimsonColor,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    BilingualSectionBody(
                                        urdu = h.urdu,
                                        english = h.english,
                                        langMode = langMode,
                                        fontSizeSp = bodyFontSize
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Reference: ${h.reference}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 11. Sermons, Duas & Quranic Verses
            if (biography.sermons_duas_verses.isNotEmpty()) {
                item {
                    ExpandableBioSectionCard(
                        titleEn = "Sermons, Duas & Quranic Verses",
                        titleUr = "خطبات، دعائیں اور قرآنی آیات",
                        expanded = expandedSections["sermons"] == true,
                        onToggle = { expandedSections["sermons"] = !(expandedSections["sermons"] ?: false) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            biography.sermons_duas_verses.forEach { s ->
                                Text(
                                    text = "${s.title_en} • ${s.title_ur}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                BilingualSectionBody(
                                    urdu = s.description_ur,
                                    english = s.description_en,
                                    langMode = langMode,
                                    fontSizeSp = bodyFontSize
                                )
                            }
                        }
                    }
                }
            }

            // 12. Miracles & Karamaat
            if (biography.miracles_karamaat.isNotEmpty()) {
                item {
                    ExpandableBioSectionCard(
                        titleEn = "Miracles & Karamaat",
                        titleUr = "معجزات اور کرامات",
                        expanded = expandedSections["miracles"] == true,
                        onToggle = { expandedSections["miracles"] = !(expandedSections["miracles"] ?: false) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            biography.miracles_karamaat.forEach { m ->
                                Text(
                                    text = "${m.title_en} • ${m.title_ur}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                BilingualSectionBody(
                                    urdu = m.description_ur,
                                    english = m.description_en,
                                    langMode = langMode,
                                    fontSizeSp = bodyFontSize
                                )
                            }
                        }
                    }
                }
            }

            // 13. Authentic Sources
            item {
                ExpandableBioSectionCard(
                    titleEn = "Authentic Historical & Hadith Sources",
                    titleUr = "مستند تاریخی اور حدیثی مآخذ",
                    expanded = expandedSections["sources"] == true,
                    onToggle = { expandedSections["sources"] = !(expandedSections["sources"] ?: true) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        biography.sources.forEach { src ->
                            Text(
                                text = "• $src",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun UrduBioKeyValueRow(labelUr: String, valueUr: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = labelUr,
            fontFamily = JameelNooriNastaliqFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = valueUr,
            fontFamily = JameelNooriNastaliqFontFamily,
            fontSize = 19.sp,
            lineHeight = 29.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun UrduResearchChapterCard(
    chapterNumber: Int,
    chapter: UrduBioChapter,
    expanded: Boolean,
    fontSizeSp: Float,
    crimsonColor: Color,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggle)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = crimsonColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "باب $chapterNumber",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = chapter.title_ur,
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.padding(bottom = 10.dp))
                        Text(
                            text = chapter.content_ur,
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = (fontSizeSp + 3f).sp,
                            lineHeight = ((fontSizeSp + 3f) * 1.68f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrduResearchSourcesDialog(
    metadata: UrduResearchProjectMetadata,
    crimsonColor: Color,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("بند کریں (Close)", fontFamily = JameelNooriNastaliqFontFamily)
            }
        },
        title = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = metadata.projectTitleUr,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonColor
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(
                                    text = "تصدیقی رپورٹ: ${metadata.totalPersonalitiesVerified} معصومینؑ • ${metadata.totalChaptersVerified} تحقیقی ابواب (${metadata.verificationStatus})",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = metadata.methodologyUr,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 26.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    items(metadata.sources, key = { it.id }) { src ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = src.title_ur,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                Text(
                                    text = "${src.author_ur} (${src.title_en})",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = src.usage_notes_ur,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 25.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun BioKeyValueRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ExpandableBioSectionCard(
    titleEn: String,
    titleUr: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleUr,
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 10.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun BilingualSectionBody(
    urdu: String,
    english: String,
    langMode: BioLanguageMode,
    fontSizeSp: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (langMode == BioLanguageMode.URDU || langMode == BioLanguageMode.BILINGUAL) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = urdu.ifBlank { "Coming Soon" },
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = (fontSizeSp + 2f).sp,
                    lineHeight = ((fontSizeSp + 2f) * 1.65f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (langMode == BioLanguageMode.ENGLISH || langMode == BioLanguageMode.BILINGUAL) {
            Text(
                text = english.ifBlank { "Coming Soon" },
                fontFamily = FontFamily.Serif,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.5f).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

