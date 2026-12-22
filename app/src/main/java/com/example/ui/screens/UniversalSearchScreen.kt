package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.search.MatchType
import com.example.search.SearchCategory
import com.example.search.SearchFilterGroup
import com.example.search.SearchSyncStatus
import com.example.search.SmartTopicInsight
import com.example.search.TopicSectionKind
import com.example.search.UniversalSearchResult
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.containsUrduScript
import com.example.ui.viewmodel.UniversalSearchUiState

private val HIGHLIGHT_QUERY_SPLIT_REGEX = Regex("[\\s:,;/\\-]+")

private sealed interface SearchResultListEntry {
    val key: String

    data class CategoryHeader(
        val category: SearchCategory,
        val totalInCategory: Int
    ) : SearchResultListEntry {
        override val key: String = "cat_header_${category.name}"
    }

    data class ResultItem(
        val result: UniversalSearchResult,
        val resultIndex: Int
    ) : SearchResultListEntry {
        override val key: String = result.docKey
    }
}

private fun categorySectionTarteebTitle(cat: SearchCategory): String = when (cat) {
    SearchCategory.QURAN_AYAT -> "Holy Quran • Surah Order"
    SearchCategory.DUAS -> "Duas • Summary & Sections"
    SearchCategory.ZIARAT -> "Ziyarat • Summary & Sections"
    SearchCategory.AMAAL -> "Amal & PDF Index • صفحہ وار فہرست"
    SearchCategory.MASAIL -> "Verified Islamic Masail • مستند فقہی مسائل (توضیح المسائل)"
    SearchCategory.NAMAZ -> "Namaz Guides • Step Order"
    SearchCategory.MASUMEEN -> "14 Masumeen (ع) • Biography Order"
    SearchCategory.HADITH -> "Hadith & Golden Sayings"
    SearchCategory.SHUHADA_KARBALA -> "Shuhada-e-Karbala"
    SearchCategory.ISLAMIC_CALENDAR -> "Islamic Calendar & Events"
    SearchCategory.OTHER -> "Other Islamic Content"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalSearchScreen(
    uiState: UniversalSearchUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onSelectFilter: (SearchFilterGroup) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onTriggerOnlineSearch: () -> Unit = {},
    onSyncPendingNow: () -> Unit = {},
    onDismissPendingSearch: (String) -> Unit = {},
    onConfirmTopicReview: (String) -> Unit = {},
    onRejectTopicReview: (String, String) -> Unit = { _, _ -> },
    onConsumeRefineRequest: () -> Unit = {},
    onPrewarmSearch: () -> Unit = {},
    onRecordHistory: (String) -> Unit = {},
    onSelectResult: (UniversalSearchResult) -> Unit,
    onOpenDirectQuranTarget: (Int, Int) -> Unit
) {
    BackHandler(onBack = onBack)

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val goldAccent = if (isDark) Color(0xFFFFD54F) else Color(0xFFB8860B)
    val cardBg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF242424) else Color(0xFFE3DDD5)
    val highlightBg = if (isDark) Color(0x55FFD54F) else Color(0x40FFD54F)

    var localQuery by remember { mutableStateOf(uiState.query) }
    LaunchedEffect(uiState.query) {
        if (uiState.query != localQuery) {
            localQuery = uiState.query
        }
    }

    LaunchedEffect(Unit) {
        onPrewarmSearch()
    }

    LaunchedEffect(uiState.response.query, uiState.selectedFilter) {
        listState.scrollToItem(0)
    }

    var visibleLimit by remember(uiState.response.query, uiState.selectedFilter) { mutableIntStateOf(30) }

    val filteredResults = remember(uiState.response.results, uiState.selectedFilter) {
        if (uiState.selectedFilter == SearchFilterGroup.ALL) {
            uiState.response.results
        } else {
            uiState.response.results.filter { it.category.filterGroup == uiState.selectedFilter }
        }
    }
    val displayedResults = remember(filteredResults, visibleLimit) {
        filteredResults.take(visibleLimit)
    }
    val groupedResultEntries = remember(displayedResults, filteredResults) {
        if (displayedResults.isEmpty()) {
            emptyList()
        } else {
            val countsByCat = filteredResults.groupingBy { it.category }.eachCount()
            val orderedGroups = LinkedHashMap<SearchCategory, MutableList<Pair<Int, UniversalSearchResult>>>()
            displayedResults.forEachIndexed { idx, res ->
                orderedGroups.getOrPut(res.category) { mutableListOf() }.add(idx to res)
            }
            val rows = ArrayList<SearchResultListEntry>(displayedResults.size + orderedGroups.size)
            orderedGroups.forEach { (category, items) ->
                rows.add(
                    SearchResultListEntry.CategoryHeader(
                        category = category,
                        totalInCategory = countsByCat[category] ?: items.size
                    )
                )
                items.forEach { (origIdx, res) ->
                    rows.add(SearchResultListEntry.ResultItem(result = res, resultIndex = origIdx))
                }
            }
            rows
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        AdaptiveScreenBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { metrics ->
            val resultsSidePad = adaptiveCenteredHorizontalPadding(
                availableWidth = metrics.maxWidth,
                basePadding = if (metrics.isNarrowPhone) 10.dp else 14.dp,
                maxContentWidth = 860.dp
            )
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Search Bar Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .adaptiveMaxWidth(860.dp)
                                .padding(horizontal = if (metrics.isNarrowPhone) 8.dp else 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("search_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedTextField(
                            value = localQuery,
                            onValueChange = { next ->
                                localQuery = next
                                onQueryChange(next)
                            },
                            placeholder = {
                                Text(
                                    text = "Search Quran, Dua, Ziyarat, Amal, Masail (e.g. Safar mein roza?)...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 14.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (localQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            localQuery = ""
                                            onQueryChange("")
                                        },
                                        modifier = Modifier.testTag("search_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    onSubmitQuery(localQuery)
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = cardBorder,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("universal_search_input")
                        )
                    }

                    // Filter Chips Row with result counts (All, Quran, Dua, Ziyarat, Amal, Masail + active groups)
                    val primaryFilterGroups = remember {
                        setOf(
                            SearchFilterGroup.ALL,
                            SearchFilterGroup.QURAN,
                            SearchFilterGroup.DUA,
                            SearchFilterGroup.ZIARAT,
                            SearchFilterGroup.AMAL,
                            SearchFilterGroup.MASAIL
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SearchFilterGroup.entries.forEach { group ->
                            val count = if (group == SearchFilterGroup.ALL) {
                                uiState.response.results.size
                            } else {
                                uiState.response.filterCounts[group] ?: 0
                            }
                            if (group in primaryFilterGroups || count > 0 || uiState.selectedFilter == group) {
                                val selected = uiState.selectedFilter == group
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectFilter(group) },
                                    label = {
                                        Text(
                                            text = if (uiState.query.isNotBlank() && count > 0) "${group.label} ($count)" else group.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = crimsonColor,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("search_filter_${group.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Live Offline / Online Status Indicator Pill + Discover Online button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusIcon = when (uiState.syncStatus) {
                            SearchSyncStatus.AVAILABLE_OFFLINE -> Icons.Default.OfflinePin
                            SearchSyncStatus.SEARCHING_ONLINE -> Icons.Default.CloudSync
                            SearchSyncStatus.WAITING_FOR_INTERNET -> Icons.Default.CloudOff
                            SearchSyncStatus.DOWNLOADING -> Icons.Default.CloudDownload
                            SearchSyncStatus.SAVED_OFFLINE -> Icons.Default.CloudDone
                        }
                        val statusTint = when (uiState.syncStatus) {
                            SearchSyncStatus.AVAILABLE_OFFLINE, SearchSyncStatus.SAVED_OFFLINE ->
                                if (isDark) Color(0xFF66BB6A) else Color(0xFF1B5E20)
                            SearchSyncStatus.SEARCHING_ONLINE, SearchSyncStatus.DOWNLOADING -> crimsonColor
                            SearchSyncStatus.WAITING_FOR_INTERNET -> goldAccent
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusTint.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, statusTint.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("search_sync_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = uiState.syncStatus.label,
                                    tint = statusTint,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = uiState.syncStatus.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusTint
                                )
                            }
                        }

                        if (uiState.query.trim().length >= 2) {
                            TextButton(
                                onClick = {
                                    onTriggerOnlineSearch()
                                    keyboardController?.hide()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("search_discover_online_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = crimsonColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (uiState.isOnline) "Search Online & Save Offline" else "Queue for Auto-Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                            }
                        }
                    }

                    if (uiState.isIndexing || uiState.isSearching ||
                        uiState.syncStatus == SearchSyncStatus.SEARCHING_ONLINE ||
                        uiState.syncStatus == SearchSyncStatus.DOWNLOADING
                    ) {
                        LinearProgressIndicator(
                            color = crimsonColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    }
                }
            }

            HorizontalDivider(color = crimsonColor.copy(alpha = 0.6f), thickness = 1.5.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("universal_search_results_list"),
                contentPadding = PaddingValues(horizontal = resultsSidePad, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Indexing notice or Library summary badge when idle
                if (uiState.isIndexing) {
                    item(key = "indexing_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Building offline FTS index across Quran, Duas, Ziyarat, Namaz, Amaal, 14 Masumeen & Hadith...",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // 1b. Subtle Auto-Correction indicator when a typo was automatically fixed
                val autoFixed = uiState.response.autoCorrectedQuery
                if (!autoFixed.isNullOrBlank() && uiState.query.isNotBlank()) {
                    item(key = "auto_corrected_banner") {
                        val accent = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B7A43)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = if (isDark) 0.16f else 0.09f),
                            border = BorderStroke(0.7.dp, accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_auto_corrected_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Auto-corrected: \"$autoFixed\"",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2. Direct Quran Reference Card (visible only for All or Quran filter)
                val qRef = uiState.response.parsedQuranRef
                val showQuranRefBanner = uiState.selectedFilter == SearchFilterGroup.ALL ||
                    uiState.selectedFilter == SearchFilterGroup.QURAN
                if (qRef != null && uiState.query.isNotBlank() && showQuranRefBanner) {
                    item(key = "quran_ref_banner") {
                        if (qRef.isValid && qRef.surah != null && qRef.ayahNumber != null) {
                            val surah = qRef.surah
                            val ayahObj = surah.ayahs.getOrNull(qRef.ayahNumber - 1)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = crimsonColor.copy(alpha = if (isDark) 0.20f else 0.08f),
                                border = BorderStroke(1.2.dp, crimsonColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onRecordHistory(uiState.query)
                                        onOpenDirectQuranTarget(surah.number, qRef.ayahNumber)
                                    }
                                    .testTag("quran_direct_ref_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Book,
                                                contentDescription = null,
                                                tint = crimsonColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Direct Quran Jump • ${surah.number}:${qRef.ayahNumber}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = crimsonColor
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Open Ayah",
                                            tint = crimsonColor
                                        )
                                    }
                                    Text(
                                        text = "${surah.englishName} (${surah.arabicName}) — Ayah ${qRef.ayahNumber} of ${surah.ayahCount}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    if (ayahObj != null) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = ayahObj.arabic,
                                                fontFamily = ScheherazadeNewFontFamily,
                                                fontSize = 20.sp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (ayahObj.urduTranslation.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = ayahObj.urduTranslation,
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = 15.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!qRef.validationMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quran_ref_error_card")
                            ) {
                                Text(
                                    text = qRef.validationMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Semantic concept banner if meaning-based search expanded terms (only in All view)
                if (uiState.query.isNotBlank() && uiState.selectedFilter == SearchFilterGroup.ALL && uiState.response.expandedConcepts.isNotEmpty()) {
                    item(key = "semantic_concepts_strip") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = goldAccent.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = goldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Semantic match: ${uiState.response.expandedConcepts.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // 3b. Pending Offline-to-Online Search Queue Card (only in All view)
                if (uiState.selectedFilter == SearchFilterGroup.ALL && uiState.pendingQueue.isNotEmpty()) {
                    item(key = "pending_search_queue_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_search_queue_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Pending Offline Search Queue (${uiState.pendingQueue.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = crimsonColor
                                    )
                                    TextButton(
                                        onClick = onSyncPendingNow,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = if (uiState.isOnline) "Sync Now" else "Auto-Sync When Online",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                uiState.pendingQueue.take(4).forEach { pending ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSubmitQuery(pending.originalQuery) }
                                            .padding(vertical = 3.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pending.originalQuery,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${pending.status} • ${pending.resultCount} verified refs",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDismissPendingSearch(pending.normalizedQuery) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Remove pending search",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3c. Structured Smart Topic Sections (only in All view so category filters stay strictly pure)
                val insights = uiState.response.topicInsights
                if (uiState.query.isNotBlank() && uiState.selectedFilter == SearchFilterGroup.ALL && insights.isNotEmpty()) {
                    val personalities = insights.filter { it.sectionKind == TopicSectionKind.PROPHET_PERSONALITY }
                    val historical = insights.filter {
                        it.sectionKind == TopicSectionKind.HISTORICAL_EVENT ||
                            it.sectionKind == TopicSectionKind.NATION_PLACE
                    }
                    val tafseerOrTopics = insights.filter {
                        it.sectionKind == TopicSectionKind.AHLUL_BAYT_THEMATIC
                    }

                    if (personalities.isNotEmpty()) {
                        item(key = "section_prophets_personalities") {
                            SmartTopicSectionBlock(
                                sectionHeader = "Prophets & Personalities",
                                insights = personalities,
                                crimsonColor = crimsonColor,
                                goldAccent = goldAccent,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                onSelectRelatedTopic = { topic ->
                                    onSubmitQuery(topic)
                                    keyboardController?.hide()
                                }
                            )
                        }
                    }
                    if (historical.isNotEmpty()) {
                        item(key = "section_historical_events") {
                            SmartTopicSectionBlock(
                                sectionHeader = "Historical Events & Nations",
                                insights = historical,
                                crimsonColor = crimsonColor,
                                goldAccent = goldAccent,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                onSelectRelatedTopic = { topic ->
                                    onSubmitQuery(topic)
                                    keyboardController?.hide()
                                }
                            )
                        }
                    }
                    if (tafseerOrTopics.isNotEmpty()) {
                        item(key = "section_tafseer_explanations") {
                            SmartTopicSectionBlock(
                                sectionHeader = "Tafseer & Explanations",
                                insights = tafseerOrTopics,
                                crimsonColor = crimsonColor,
                                goldAccent = goldAccent,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                onSelectRelatedTopic = { topic ->
                                    onSubmitQuery(topic)
                                    keyboardController?.hide()
                                }
                            )
                        }
                    }
                }

                // 3d. Related Topics Clickable Strip (only in All view)
                if (uiState.query.isNotBlank() && uiState.selectedFilter == SearchFilterGroup.ALL && uiState.response.relatedTopicSuggestions.isNotEmpty()) {
                    item(key = "section_related_topics") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Related Topics",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    uiState.response.relatedTopicSuggestions.forEach { rel ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = crimsonColor.copy(alpha = 0.10f),
                                            border = BorderStroke(0.8.dp, crimsonColor.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    onSubmitQuery(rel)
                                                    keyboardController?.hide()
                                                }
                                        ) {
                                            Text(
                                                text = rel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = crimsonColor,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Granular category breakdown pills + speed telemetry
                if (uiState.query.isNotBlank() && uiState.response.results.isNotEmpty()) {
                    item(key = "category_breakdown_row") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (uiState.selectedFilter == SearchFilterGroup.ALL) {
                                        "${filteredResults.size} offline results (${uiState.response.elapsedMs} ms)"
                                    } else {
                                        "${filteredResults.size} ${uiState.selectedFilter.label} results (${uiState.response.elapsedMs} ms)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (uiState.indexedDocCount > 0) {
                                    Text(
                                        text = "${uiState.indexedDocCount} indexed entries",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (uiState.selectedFilter == SearchFilterGroup.ALL) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SearchCategory.entries.forEach { cat ->
                                        val c = uiState.response.categoryCounts[cat] ?: 0
                                        if (c > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                border = BorderStroke(0.6.dp, cardBorder),
                                                modifier = Modifier.clickable {
                                                    onSelectFilter(cat.filterGroup)
                                                }
                                            ) {
                                                Text(
                                                    text = "${cat.displayLabel}: $c",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Autocomplete / Completion Suggestions at top when idle or no results
                if (uiState.suggestions.isNotEmpty() && (uiState.query.isBlank() || filteredResults.isEmpty())) {
                    item(key = "suggestions_section") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_suggestions_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (uiState.query.isBlank()) {
                                        "Suggested & Popular Searches"
                                    } else {
                                        "Complete Query / Related Suggestions"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    uiState.suggestions.forEachIndexed { idx, suggestion ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            border = BorderStroke(0.8.dp, cardBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    onSubmitQuery(suggestion.text)
                                                    keyboardController?.hide()
                                                }
                                                .testTag("search_suggestion_$idx")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = suggestion.text,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = suggestion.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Recent Searches & Favorites when query is blank
                if (uiState.query.isBlank() && uiState.history.isNotEmpty()) {
                    item(key = "history_section") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_history_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = crimsonColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Recent & Favorite Searches",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    TextButton(
                                        onClick = onClearHistory,
                                        modifier = Modifier.testTag("clear_search_history_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = "Clear history",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Clear", fontSize = 12.sp)
                                    }
                                }

                                uiState.history.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onSubmitQuery(item.query)
                                                keyboardController?.hide()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("search_history_item_$idx"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onToggleFavorite(item.query) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                contentDescription = if (item.isFavorite) "Remove favorite" else "Favorite search",
                                                tint = if (item.isFavorite) goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = item.query,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (item.isFavorite) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = { onDeleteHistoryItem(item.query) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Remove query",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Quick Multilingual Capabilities Overview when query is blank
                if (uiState.query.isBlank()) {
                    item(key = "search_capabilities_info") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "100% Offline Smart Islamic Search",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                Text(
                                    text = "• Languages: العربية • اردو • English • Roman Urdu\n" +
                                        "• Direct Quran References: \"2 3\", \"2:255\", \"36:58\", \"Surah Baqarah 3\", \"البقرة 3\"\n" +
                                        "• Meaning & Emotions: \"Gham\", \"Sabr\", \"Gunahon ki maafi\", \"Rizq\", \"Shifa\", \"Karbala\"\n" +
                                        "• Typo-tolerant: \"Husain\", \"Ziarat\", \"Kumeil\", \"Magfirat\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                // 8. Quranic Verses & Library Search Results Cards (Grouped in Tarteeb)
                itemsIndexed(
                    items = groupedResultEntries,
                    key = { _, entry -> entry.key }
                ) { _, entry ->
                    when (entry) {
                        is SearchResultListEntry.CategoryHeader -> {
                            val headerAccent = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B7A43)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(headerAccent)
                                        )
                                        Text(
                                            text = categorySectionTarteebTitle(entry.category),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = headerAccent.copy(alpha = if (isDark) 0.20f else 0.12f),
                                        border = BorderStroke(0.6.dp, headerAccent.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "${entry.totalInCategory}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = headerAccent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.8.dp,
                                    color = headerAccent.copy(alpha = if (isDark) 0.28f else 0.22f)
                                )
                            }
                        }

                        is SearchResultListEntry.ResultItem -> {
                            val result = entry.result
                            SearchResultCard(
                                result = result,
                                query = uiState.response.query.ifBlank { uiState.query },
                                crimsonColor = crimsonColor,
                                goldAccent = goldAccent,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                highlightBg = highlightBg,
                                onOpenRelatedRef = { refText ->
                                    onSubmitQuery(refText)
                                    keyboardController?.hide()
                                },
                                onClick = {
                                    onRecordHistory(uiState.query)
                                    onSelectResult(result)
                                },
                                modifier = Modifier.testTag("search_result_card_${entry.resultIndex}")
                            )
                        }
                    }
                }

                // 9. Pagination Load More button
                if (filteredResults.size > displayedResults.size) {
                    item(key = "load_more_results") {
                        OutlinedButton(
                            onClick = { visibleLimit += 30 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_load_more_button")
                        ) {
                            Text("Show more results (${filteredResults.size - displayedResults.size} remaining)")
                        }
                    }
                }

                // 9b. Related completion suggestions below results when query has < 5 hits
                if (uiState.suggestions.isNotEmpty() && uiState.query.isNotBlank() && filteredResults.size in 1..4) {
                    item(key = "suggestions_section_after_results") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_suggestions_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Complete Query / Related Suggestions",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    uiState.suggestions.forEachIndexed { idx, suggestion ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            border = BorderStroke(0.8.dp, cardBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    onSubmitQuery(suggestion.text)
                                                    keyboardController?.hide()
                                                }
                                                .testTag("search_suggestion_$idx")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = suggestion.text,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = suggestion.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 10. Error Banner if an unexpected search error occurred
                if (uiState.query.isNotBlank() && !uiState.isSearching && !uiState.response.errorMessage.isNullOrBlank()) {
                    item(key = "search_error_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_error_state")
                        ) {
                            Text(
                                text = uiState.response.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // 11. Helpful No-Results Empty State (only after current query finishes without error)
                val queryMatchesResponse = uiState.response.query.trim().equals(uiState.query.trim(), ignoreCase = true)
                if (uiState.query.isNotBlank() &&
                    !uiState.isSearching &&
                    !uiState.isIndexing &&
                    queryMatchesResponse &&
                    uiState.response.errorMessage.isNullOrBlank() &&
                    filteredResults.isEmpty()
                ) {
                    item(key = "no_results_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = com.example.data.VerifiedMasailRepository.UNVERIFIED_FALLBACK_MESSAGE_UR,
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 30.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = crimsonColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unverified_masala_fallback_text")
                                    )
                                }
                                Text(
                                    text = "No Results Found — No matching verified offline records found for \"${uiState.query}\"",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (uiState.selectedFilter != SearchFilterGroup.ALL) {
                                        "Try switching the category filter to 'All' or search with a shorter keyword or Quran format like '2:255'."
                                    } else {
                                        "Check spelling or try Urdu, Arabic, English, Roman Urdu (e.g. Safar mein roza, Sabr, Gham, Kumayl), or a Quran reference (e.g. 2:255)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (uiState.selectedFilter != SearchFilterGroup.ALL) {
                                    Button(
                                        onClick = { onSelectFilter(SearchFilterGroup.ALL) },
                                        colors = ButtonDefaults.buttonColors(containerColor = crimsonColor)
                                    ) {
                                        Text("Show All Categories (${uiState.response.results.size})")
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

    // Refine mode hint from "Not What I Wanted" notification button
    LaunchedEffect(uiState.refineRequested) {
        if (uiState.refineRequested) {
            onConsumeRefineRequest()
        }
    }

    // Step 5: User Confirmation & Feedback Dialog for newly downloaded offline topic
    val pendingReview = uiState.unreviewedTopic
    if (pendingReview != null) {
        AlertDialog(
            onDismissRequest = { onConfirmTopicReview(pendingReview.normalizedQuery) },
            title = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "کیا آپ یہی معلومات تلاش کر رہے تھے؟",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Topic: ${pendingReview.displayTitleEn}" +
                            if (pendingReview.displayTitleUr.isNotBlank()) " (${pendingReview.displayTitleUr})" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Verified Quranic References: ${pendingReview.verseCount}\n" +
                            "• Mention Type: ${if (pendingReview.isDirectQuranMention) "Direct Quranic Mention" else "Contextual / Indirect Tafseer Reference"}\n" +
                            "• Translations: ${pendingReview.availableTranslations}\n" +
                            "• Sources: ${pendingReview.sourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp
                    )
                    if (pendingReview.mentionNoteUr.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = pendingReview.mentionNoteUr,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            onConfirmTopicReview(pendingReview.normalizedQuery)
                            onSubmitQuery(pendingReview.originalQuery)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Yes, This Is What I Wanted • View Content")
                    }
                    OutlinedButton(
                        onClick = {
                            onRejectTopicReview(pendingReview.normalizedQuery, pendingReview.originalQuery)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("No, Search Again")
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartTopicSectionBlock(
    sectionHeader: String,
    insights: List<SmartTopicInsight>,
    crimsonColor: Color,
    goldAccent: Color,
    cardBg: Color,
    cardBorder: Color,
    onSelectRelatedTopic: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = sectionHeader,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = crimsonColor
        )
        insights.forEach { insight ->
            var expanded by remember(insight.id) { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, if (insight.isDirectQuranMention) crimsonColor.copy(alpha = 0.45f) else goldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { expanded = !expanded }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (insight.isDirectQuranMention) crimsonColor else goldAccent).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (insight.isDirectQuranMention) {
                                    "Direct Quranic Mention • ${insight.verseCount} verses"
                                } else {
                                    "Contextual / Tafseer Reference • ${insight.verseCount} verses"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (insight.isDirectQuranMention) crimsonColor else goldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "${insight.titleEn} • ${insight.titleAr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (insight.titleUr.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = insight.titleUr,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Text(
                        text = insight.mentionClarityEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (insight.summaryUr.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = insight.summaryUr,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 16.sp,
                                lineHeight = 26.sp,
                                maxLines = if (expanded) 12 else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (expanded) {
                        if (insight.summaryEn.isNotBlank()) {
                            Text(
                                text = insight.summaryEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (insight.tafseerSummaryUr.isNotBlank()) {
                            HorizontalDivider(color = cardBorder)
                            Text(
                                text = "Tafseer & Historical Context:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = insight.tafseerSummaryUr,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 26.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (insight.tafseerSummaryEn.isNotBlank()) {
                            Text(
                                text = insight.tafseerSummaryEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (insight.relatedTopics.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                insight.relatedTopics.forEach { rel ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onSelectRelatedTopic(rel) }
                                    ) {
                                        Text(
                                            text = rel,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Source: ${insight.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: UniversalSearchResult,
    query: String,
    crimsonColor: Color,
    goldAccent: Color,
    cardBg: Color,
    cardBorder: Color,
    highlightBg: Color,
    onOpenRelatedRef: (String) -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkCard = cardBg.luminance() < 0.5f
    val greenAccent = if (isDarkCard) Color(0xFF66BB6A) else Color(0xFF1B7A43)
    val isDirectQuran = result.matchType == MatchType.QURAN_REFERENCE

    val headlineText = remember(result) {
        when {
            result.titleUr.isNotBlank() -> result.titleUr.trim()
            result.titleAr.isNotBlank() -> result.titleAr.trim()
            result.titleEn.isNotBlank() -> result.titleEn.trim()
            result.previewSnippet.isNotBlank() -> result.previewSnippet.trim().lineSequence().firstOrNull().orEmpty().trim()
            else -> result.category.displayLabel
        }
    }
    val headlineIsUrdu = remember(headlineText) { containsUrduScript(headlineText) }
    val headlineIsRtl = remember(headlineText, headlineIsUrdu) {
        headlineIsUrdu || headlineText.any { it in '\u0600'..'\u06FF' }
    }

    val subtitleText = remember(result, headlineText) {
        val parts = mutableListOf<String>()
        if (result.referenceLabel.isNotBlank()) {
            parts.add(result.referenceLabel.trim())
        } else if (result.masalaPdfPageNumber != null) {
            parts.add("PDF صفحہ ${result.masalaPdfPageNumber}")
        } else {
            parts.add(result.category.displayLabel)
        }
        val secondaryTitle = when {
            result.titleEn.isNotBlank() && result.titleEn.trim() != headlineText && result.category != SearchCategory.NAMAZ ->
                result.titleEn.trim()
            result.titleAr.isNotBlank() && result.titleAr.trim() != headlineText ->
                result.titleAr.trim()
            else -> ""
        }
        if (secondaryTitle.isNotBlank() && !secondaryTitle.equals(result.referenceLabel.trim(), ignoreCase = true)) {
            parts.add(secondaryTitle)
        }
        parts.joinToString("  •  ")
    }
    val subtitleIsUrdu = remember(subtitleText) { containsUrduScript(subtitleText) }

    val compactArabicPreview = remember(result, headlineText) {
        val raw = result.arabicText.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        if (raw.isNotBlank() && raw != headlineText) raw else ""
    }
    val compactTranslationPreview = remember(result, headlineText, compactArabicPreview) {
        val ur = result.urduTranslation.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val en = result.englishTranslation.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        when {
            ur.isNotBlank() && ur != headlineText && ur != compactArabicPreview -> ur
            en.isNotBlank() && en != headlineText && en != compactArabicPreview -> en
            else -> result.previewSnippet.lineSequence()
                .map { it.trim() }
                .firstOrNull { line ->
                    line.isNotBlank() && line != headlineText && line != compactArabicPreview
                }.orEmpty()
        }
    }
    val translationIsUrdu = remember(compactTranslationPreview) {
        containsUrduScript(compactTranslationPreview)
    }
    val translationIsRtl = remember(compactTranslationPreview, translationIsUrdu) {
        translationIsUrdu || compactTranslationPreview.any { it in '\u0600'..'\u06FF' }
    }
    val hasPreviewLines = compactArabicPreview.isNotBlank() || compactTranslationPreview.isNotBlank()

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (isDirectQuran) 1.2.dp else 0.75.dp,
            color = if (isDirectQuran) greenAccent else greenAccent.copy(alpha = if (isDarkCard) 0.28f else 0.20f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(if (hasPreviewLines) 44.dp else 26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isDirectQuran) crimsonColor else greenAccent)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (headlineIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = headlineText,
                        fontFamily = when {
                            headlineIsUrdu -> JameelNooriNastaliqFontFamily
                            headlineIsRtl -> ScheherazadeNewFontFamily
                            else -> FontFamily.SansSerif
                        },
                        fontSize = when {
                            headlineIsUrdu -> 15.5.sp
                            headlineIsRtl -> 15.sp
                            else -> 13.5.sp
                        },
                        lineHeight = if (headlineIsRtl) 22.sp else 17.sp,
                        fontWeight = if (headlineIsRtl) FontWeight.Normal else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        fontFamily = if (subtitleIsUrdu) JameelNooriNastaliqFontFamily else FontFamily.SansSerif,
                        fontSize = if (subtitleIsUrdu) 12.sp else 11.sp,
                        lineHeight = if (subtitleIsUrdu) 17.sp else 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (isDirectQuran) crimsonColor else greenAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (compactArabicPreview.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = compactArabicPreview,
                            fontFamily = ScheherazadeNewFontFamily,
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (compactTranslationPreview.isNotBlank()) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (translationIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = compactTranslationPreview,
                            fontFamily = when {
                                translationIsUrdu -> JameelNooriNastaliqFontFamily
                                translationIsRtl -> ScheherazadeNewFontFamily
                                else -> FontFamily.SansSerif
                            },
                            fontSize = when {
                                translationIsUrdu -> 13.5.sp
                                translationIsRtl -> 13.sp
                                else -> 11.5.sp
                            },
                            lineHeight = if (translationIsRtl) 20.sp else 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = greenAccent.copy(alpha = 0.78f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun buildHighlightedSnippet(
    snippet: String,
    terms: List<String>,
    query: String,
    highlightBg: Color,
    highlightFg: Color
): AnnotatedString {
    if (snippet.isBlank()) return AnnotatedString("")
    val candidates = (terms + query.split(HIGHLIGHT_QUERY_SPLIT_REGEX) + query.trim())
        .map { it.trim() }
        .filter { it.length >= 2 }
        .distinct()
        .sortedByDescending { it.length }

    if (candidates.isEmpty()) return AnnotatedString(snippet)

    val ranges = mutableListOf<IntRange>()

    // 1. Direct case-insensitive substring matching
    val lowerSnippet = snippet.lowercase()
    for (term in candidates) {
        val needle = term.lowercase()
        var start = 0
        while (start < lowerSnippet.length) {
            val found = lowerSnippet.indexOf(needle, startIndex = start)
            if (found < 0) break
            ranges.add(found until (found + needle.length))
            start = found + needle.length.coerceAtLeast(1)
        }
    }

    // 2. Diacritic-agnostic Arabic/Urdu highlighting when raw text contains harakat/tashkeel
    val hasArabicOrUrdu = snippet.any { it in '\u0600'..'\u06FF' }
    if (hasArabicOrUrdu) {
        val strippedChars = StringBuilder(snippet.length)
        val origIndexMap = IntArray(snippet.length)
        var outLen = 0
        for (i in snippet.indices) {
            val ch = snippet[i]
            val code = ch.code
            val isDiacritic = (code in 0x064B..0x065F) || code == 0x0670 ||
                (code in 0x06D6..0x06ED) || (code in 0x0610..0x061A) ||
                code == 0x0640 || ch == 'ء' || code == 0x200C || code == 0x200D
            if (!isDiacritic) {
                val mapped = when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ة', 'ھ', 'ہ', 'ۀ', 'ۃ', 'ۂ' -> 'ه'
                    'ى', 'ی', 'ے', 'ئ', 'ۓ' -> 'ي'
                    'ک' -> 'ك'
                    'ؤ' -> 'و'
                    else -> ch.lowercaseChar()
                }
                origIndexMap[outLen++] = i
                strippedChars.append(mapped)
            }
        }
        val normSnippet = strippedChars.toString()
        for (term in candidates) {
            if (!term.any { it in '\u0600'..'\u06FF' }) continue
            val normTerm = com.example.search.SearchTextNormalizer.normalizeArabicAndUrdu(term)
            if (normTerm.length < 2) continue
            var start = 0
            while (start < normSnippet.length) {
                val found = normSnippet.indexOf(normTerm, startIndex = start)
                if (found < 0) break
                val endNormIdx = (found + normTerm.length - 1).coerceAtMost(outLen - 1)
                val origStart = origIndexMap[found]
                var origEnd = origIndexMap[endNormIdx]
                // Include trailing harakat belonging to the last character
                while (origEnd + 1 < snippet.length) {
                    val c = snippet[origEnd + 1].code
                    if ((c in 0x064B..0x065F) || c == 0x0670 || (c in 0x06D6..0x06ED)) {
                        origEnd++
                    } else {
                        break
                    }
                }
                ranges.add(origStart..origEnd)
                start = found + normTerm.length.coerceAtLeast(1)
            }
        }
    }

    if (ranges.isEmpty()) return AnnotatedString(snippet)

    val sorted = ranges.sortedBy { it.first }
    val merged = mutableListOf<IntRange>()
    for (r in sorted) {
        val last = merged.lastOrNull()
        if (last != null && r.first <= last.last + 1) {
            merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
        } else {
            merged.add(r)
        }
    }

    return buildAnnotatedString {
        var cursor = 0
        for (r in merged) {
            if (r.first > cursor) {
                append(snippet.substring(cursor, r.first))
            }
            val safeEnd = (r.last + 1).coerceAtMost(snippet.length)
            if (r.first < safeEnd) {
                pushStyle(
                    SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.Bold
                    )
                )
                append(snippet.substring(r.first, safeEnd))
                pop()
            }
            cursor = safeEnd
        }
        if (cursor < snippet.length) {
            append(snippet.substring(cursor))
        }
    }
}
