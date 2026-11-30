package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.LazyColumnScrollProgressBar
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.ShiaEventType
import com.example.data.repository.ShiaIslamicEvent
import com.example.data.repository.ShiaIslamicEventsRepository
import com.example.notifications.PrayerNotificationHelper
import com.example.notifications.ShiaPrayerTimeCalculator
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.viewmodel.AppUiState

@Composable
fun IslamicCalendarScreen(
    uiState: AppUiState,
    onBack: (() -> Unit)? = null,
    onSelectEvent: (String) -> Unit,
    onOpenDuaZiarat: (String) -> Unit = {},
    onAdjustHijriDays: (Int) -> Unit = {},
    onSetIslamicEventsEnabled: (Boolean) -> Unit = {},
    onSetWiladatEnabled: (Boolean) -> Unit = {},
    onSetShahadatEnabled: (Boolean) -> Unit = {},
    onSetShuhadaKarbalaEnabled: (Boolean) -> Unit = {},
    onSetEventNotifyOnDay: (Boolean) -> Unit = {},
    onSetEventNotify1Day: (Boolean) -> Unit = {},
    onSetEventNotify3Days: (Boolean) -> Unit = {},
    onSetEventNotify7Days: (Boolean) -> Unit = {},
    onSetEventLanguage: (String) -> Unit = {}
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val summary = uiState.prayerSummary
    val prefs = uiState.preferences
    val ps = prefs.prayerSettings

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val wiladatGreen = if (isDark) Color(0xFF4CAF50) else Color(0xFF1B7A43)
    val shahadatDarkRed = if (isDark) Color(0xFFE57373) else Color(0xFF8B0000)
    val occasionGold = if (isDark) Color(0xFFFFD54F) else Color(0xFFB8860B)
    val dividerColor = if (isDark) Color(0xFF2D3833) else Color(0xFFE0E0E0)

    var displayedHijriYear by remember(summary.hijriYear) { mutableIntStateOf(summary.hijriYear) }
    var displayedHijriMonth by remember(summary.hijriMonth) { mutableIntStateOf(summary.hijriMonth) }
    var selectedHijriDay by remember(summary.hijriDay) { mutableIntStateOf(summary.hijriDay) }

    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var selectedUpcomingHorizonDays by remember { mutableIntStateOf(30) } // 7, 15, 30, 365
    var showGregorianDatesOnGrid by remember { mutableStateOf(true) }
    var selectedRegionConvention by remember { mutableStateOf("Indo-Pak / Local Sighting") }
    var showCalendarSettingsDialog by remember { mutableStateOf(false) }

    val monthlyGrid = remember(
        displayedHijriYear,
        displayedHijriMonth,
        ps.hijriDateAdjustmentDays,
        summary.city.timeZoneId
    ) {
        ShiaIslamicEventsRepository.buildMonthlyCalendarGrid(
            targetHijriYear = displayedHijriYear,
            targetHijriMonth = displayedHijriMonth,
            hijriAdjustmentDays = ps.hijriDateAdjustmentDays,
            timeZoneId = summary.city.timeZoneId
        )
    }

    val todayEvents = remember(summary.hijriMonth, summary.hijriDay) {
        ShiaIslamicEventsRepository.getEventsForHijriDate(summary.hijriMonth, summary.hijriDay)
    }

    val selectedDayCell = remember(monthlyGrid, selectedHijriDay) {
        monthlyGrid.firstOrNull { it.hijriDay == selectedHijriDay } ?: monthlyGrid.firstOrNull()
    }

    val upcomingEvents = remember(ps.hijriDateAdjustmentDays, summary.city.timeZoneId) {
        ShiaIslamicEventsRepository.getUpcomingEvents(
            hijriAdjustmentDays = ps.hijriDateAdjustmentDays,
            timeZoneId = summary.city.timeZoneId
        )
    }

    val filteredUpcomingEvents = remember(
        upcomingEvents,
        selectedCategoryFilter,
        selectedUpcomingHorizonDays
    ) {
        upcomingEvents.filter { item ->
            val withinHorizon = if (selectedCategoryFilter != "ALL") {
                true
            } else {
                item.daysUntil <= selectedUpcomingHorizonDays
            }
            withinHorizon && item.event.matchesFilter(selectedCategoryFilter)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Minimalist Top Header matching Shia 360 Pro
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
                        .testTag("calendar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "اسلامی کیلنڈر",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        displayedHijriYear = summary.hijriYear
                        displayedHijriMonth = summary.hijriMonth
                        selectedHijriDay = summary.hijriDay
                    },
                    modifier = Modifier.testTag("calendar_jump_today_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = "Jump to Today",
                        tint = crimsonColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = { showCalendarSettingsDialog = true },
                    modifier = Modifier.testTag("calendar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Calendar Settings",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Full-width crimson line below header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0xFFD32F2F))
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("islamic_calendar_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. TOP SECTION: Current Hijri & Gregorian Date + Location/Region
            item(key = "calendar_top_banner") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = summary.hijriDateUrdu,
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${summary.gregorianDateFormatted}  •  ${ShiaPrayerTimeCalculator.englishHijriMonthName(summary.hijriMonth)} ${summary.hijriYear} AH",
                            fontFamily = FontFamily.Serif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${summary.city.name}, ${summary.city.country}  |  $selectedRegionConvention" +
                                if (ps.hijriDateAdjustmentDays != 0) " (${if (ps.hijriDateAdjustmentDays > 0) "+${ps.hijriDateAdjustmentDays}" else "${ps.hijriDateAdjustmentDays}"}d)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 2. DAILY & TOMORROW ISLAMIC EVENT CARD ("آج اور کل کا اسلامی دن")
            item(key = "daily_islamic_event_card") {
                val tomorrowEvents = remember(upcomingEvents) {
                    upcomingEvents.filter { it.daysUntil == 1 }.map { it.event }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = when {
                            todayEvents.any { it.eventType == ShiaEventType.SHAHADAT } ||
                                tomorrowEvents.any { it.eventType == ShiaEventType.SHAHADAT } -> shahadatDarkRed
                            todayEvents.any { it.eventType == ShiaEventType.WILADAT || it.eventType == ShiaEventType.EID } ||
                                tomorrowEvents.any { it.eventType == ShiaEventType.WILADAT || it.eventType == ShiaEventType.EID } -> wiladatGreen
                            else -> dividerColor
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_islamic_event_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ڈبل ریمائنڈر (کل اور آج)",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = wiladatGreen
                            )
                            Text(
                                text = "آج اور کل کا اسلامی دن",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor
                            )
                        }

                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                        if (todayEvents.isEmpty() && tomorrowEvents.isEmpty()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "آج یا کل کوئی خاص مناسبت درج نہیں ہے۔ (${summary.hijriDateUrdu})",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            todayEvents.forEach { ev ->
                                val badgeColor = when (ev.eventType) {
                                    ShiaEventType.WILADAT, ShiaEventType.EID -> wiladatGreen
                                    ShiaEventType.SHAHADAT -> shahadatDarkRed
                                    ShiaEventType.OCCASION -> occasionGold
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectEvent(ev.id) }
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = badgeColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "آج • ${ev.eventType.labelUr}",
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = 16.sp,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = ev.personalityNameUr,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = ev.buildPolishedUrduHeading(daysBefore = 0),
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = ev.shortBiographyUr,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ev.shortEnglishTagline(),
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeColor
                                        )
                                        TextButton(onClick = { onSelectEvent(ev.id) }) {
                                            Text(
                                                text = "تفصیل دیکھیں ←",
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = 17.sp,
                                                color = crimsonColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            tomorrowEvents.forEach { ev ->
                                val badgeColor = when (ev.eventType) {
                                    ShiaEventType.WILADAT, ShiaEventType.EID -> wiladatGreen
                                    ShiaEventType.SHAHADAT -> shahadatDarkRed
                                    ShiaEventType.OCCASION -> occasionGold
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectEvent(ev.id) }
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = badgeColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "کل • ${ev.eventType.labelUr}",
                                                fontFamily = JameelNooriNastaliqFontFamily,
                                                fontSize = 16.sp,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = ev.personalityNameUr,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = ev.buildPolishedUrduHeading(daysBefore = 1),
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Text(
                                        text = ev.shortEnglishTagline(),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. MONTHLY HIJRI CALENDAR (7-DAY GRID)
            item(key = "monthly_hijri_calendar_grid") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Month Switcher Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (displayedHijriMonth <= 1) {
                                        displayedHijriMonth = 12
                                        displayedHijriYear -= 1
                                    } else {
                                        displayedHijriMonth -= 1
                                    }
                                    selectedHijriDay = 1
                                },
                                modifier = Modifier.testTag("calendar_prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Hijri Month"
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${ShiaPrayerTimeCalculator.urduHijriMonthName(displayedHijriMonth)} $displayedHijriYear ھ",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                Text(
                                    text = "${ShiaPrayerTimeCalculator.englishHijriMonthName(displayedHijriMonth)} $displayedHijriYear AH (${monthlyGrid.size} Days)",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (displayedHijriMonth >= 12) {
                                        displayedHijriMonth = 1
                                        displayedHijriYear += 1
                                    } else {
                                        displayedHijriMonth += 1
                                    }
                                    selectedHijriDay = 1
                                },
                                modifier = Modifier.testTag("calendar_next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Hijri Month"
                                )
                            }
                        }

                        // Legend for Green (Wiladat), Black/Red (Shahadat), Gold (Occasion)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(color = wiladatGreen, label = "ولادت / عید (Wiladat)")
                            Spacer(modifier = Modifier.width(12.dp))
                            LegendDot(color = shahadatDarkRed, label = "شہادت / عزا (Shahadat)")
                            Spacer(modifier = Modifier.width(12.dp))
                            LegendDot(color = occasionGold, label = "مناسبت (Occasion)")
                        }

                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                        // 7-Day Weekday Header
                        val weekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdays.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dayName == "Fri") crimsonColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 7-Column Calendar Cells
                        val leadingEmptyCells = monthlyGrid.firstOrNull()?.dayOfWeekIndex ?: 0
                        val totalSlots = leadingEmptyCells + monthlyGrid.size
                        val rowCount = (totalSlots + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (rowIdx in 0 until rowCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (colIdx in 0 until 7) {
                                        val slotIndex = rowIdx * 7 + colIdx
                                        val cellIndex = slotIndex - leadingEmptyCells
                                        if (cellIndex in monthlyGrid.indices) {
                                            val cell = monthlyGrid[cellIndex]
                                            val isSelected = cell.hijriDay == selectedHijriDay
                                            val hasShahadat = cell.events.any { it.eventType == ShiaEventType.SHAHADAT }
                                            val hasWiladat = cell.events.any {
                                                it.eventType == ShiaEventType.WILADAT || it.eventType == ShiaEventType.EID
                                            }
                                            val hasOccasion = cell.events.any { it.eventType == ShiaEventType.OCCASION }

                                            val indicatorColor = when {
                                                hasShahadat -> shahadatDarkRed
                                                hasWiladat -> wiladatGreen
                                                hasOccasion -> occasionGold
                                                else -> Color.Transparent
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.92f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> crimsonColor.copy(alpha = 0.14f)
                                                            cell.isToday -> crimsonColor.copy(alpha = 0.07f)
                                                            hasShahadat -> shahadatDarkRed.copy(alpha = 0.06f)
                                                            hasWiladat -> wiladatGreen.copy(alpha = 0.06f)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .border(
                                                        width = if (cell.isToday || isSelected) 1.4.dp else 0.6.dp,
                                                        color = when {
                                                            cell.isToday -> crimsonColor
                                                            isSelected -> crimsonColor.copy(alpha = 0.8f)
                                                            else -> dividerColor.copy(alpha = 0.7f)
                                                        },
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        selectedHijriDay = cell.hijriDay
                                                        if (cell.events.size == 1) {
                                                            onSelectEvent(cell.events.first().id)
                                                        }
                                                    }
                                                    .padding(2.dp)
                                                    .testTag("calendar_day_${cell.hijriDay}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = cell.hijriDay.toString(),
                                                        fontFamily = FontFamily.Serif,
                                                        fontSize = 15.sp,
                                                        fontWeight = if (cell.isToday || cell.events.isNotEmpty()) {
                                                            FontWeight.ExtraBold
                                                        } else {
                                                            FontWeight.Normal
                                                        },
                                                        color = when {
                                                            cell.isToday -> crimsonColor
                                                            hasShahadat -> shahadatDarkRed
                                                            hasWiladat -> wiladatGreen
                                                            else -> MaterialTheme.colorScheme.onBackground
                                                        }
                                                    )
                                                    if (showGregorianDatesOnGrid) {
                                                        Text(
                                                            text = cell.gregorianLabel,
                                                            fontSize = 8.5.sp,
                                                            maxLines = 1,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (indicatorColor != Color.Transparent) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Box(
                                                            modifier = Modifier
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(indicatorColor)
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.92f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Date Events Summary below the grid
                        if (selectedDayCell != null) {
                            HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedDayCell.fullGregorianFormatted,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${selectedDayCell.hijriDay} ${ShiaPrayerTimeCalculator.urduHijriMonthName(selectedDayCell.hijriMonth)} ${selectedDayCell.hijriYear}ھ",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                            }

                            if (selectedDayCell.events.isEmpty()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "اس تاریخ پر کوئی خاص مناسبت درج نہیں ہے۔",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                selectedDayCell.events.forEach { ev ->
                                    CalendarEventRowCard(
                                        event = ev,
                                        daysUntilLabel = "منتخب تاریخ",
                                        daysUntil = if (selectedDayCell.isToday) 0 else -1,
                                        gregorianDate = selectedDayCell.fullGregorianFormatted,
                                        wiladatGreen = wiladatGreen,
                                        shahadatDarkRed = shahadatDarkRed,
                                        occasionGold = occasionGold,
                                        dividerColor = dividerColor,
                                        onClick = { onSelectEvent(ev.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. CATEGORY FILTERS
            item(key = "calendar_search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Category Filter Chips: All Events, Wiladat, Shahadat, Eid, Ayyam-e-Aza, Other Occasions
                    val filters = listOf(
                        "ALL" to "All Events",
                        "WILADAT" to "Wiladat (ولادت)",
                        "SHAHADAT" to "Shahadat (شہادت)",
                        "EID" to "Eid (عید)",
                        "AYYAM_E_AZA" to "Ayyam-e-Aza (ایامِ عزا)",
                        "OCCASION" to "Other Occasions"
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedCategoryFilter == key,
                                onClick = { selectedCategoryFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("calendar_filter_$key")
                            )
                        }
                    }

                    // Horizon Filter Chips: Next 7 Days, Next 15 Days, Next 30 Days, Full Year
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upcoming:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            7 to "Next 7 Days",
                            15 to "Next 15 Days",
                            30 to "Next 30 Days",
                            365 to "All Year (${upcomingEvents.size})"
                        ).forEach { (days, label) ->
                            FilterChip(
                                selected = selectedUpcomingHorizonDays == days,
                                onClick = { selectedUpcomingHorizonDays = days },
                                label = { Text(label) },
                                modifier = Modifier.testTag("calendar_horizon_$days")
                            )
                        }
                    }
                }
            }

            // 5. UPCOMING SHIA ISLAMIC EVENTS LIST
            item(key = "upcoming_events_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming Shia Islamic Events (${filteredUpcomingEvents.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "آئندہ اسلامی مناسبات",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )
                }
            }

            if (filteredUpcomingEvents.isEmpty()) {
                item(key = "no_matching_events") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, dividerColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No events in the selected $selectedUpcomingHorizonDays-day window.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { selectedUpcomingHorizonDays = 365 }) {
                                Text("Show Full Year Events", color = crimsonColor)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredUpcomingEvents,
                    key = { "upcoming_${it.event.id}" }
                ) { item ->
                    val countdownText = when (item.daysUntil) {
                        0 -> "آج کا دن"
                        1 -> "کل کا دن (۱ دن پہلے)"
                        else -> "${item.daysUntil} دن بعد"
                    }
                    CalendarEventRowCard(
                        event = item.event,
                        daysUntilLabel = countdownText,
                        daysUntil = item.daysUntil,
                        gregorianDate = item.estimatedGregorianFormatted,
                        wiladatGreen = wiladatGreen,
                        shahadatDarkRed = shahadatDarkRed,
                        occasionGold = occasionGold,
                        dividerColor = dividerColor,
                        onClick = { onSelectEvent(item.event.id) }
                    )
                }
            }
        }
    }

    if (showCalendarSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showCalendarSettingsDialog = false },
            title = {
                Text(
                    text = "Shia Calendar & Event Notifications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Hijri Date Adjustment (Moon Sighting Correction)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (-2..2).forEach { adj ->
                                FilterChip(
                                    selected = ps.hijriDateAdjustmentDays == adj,
                                    onClick = { onAdjustHijriDays(adj) },
                                    label = { Text(if (adj > 0) "+$adj" else "$adj") }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Regional Shia Calendar Convention",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                        val regions = listOf(
                            "Indo-Pak / Local Sighting",
                            "Najaf al-Ashraf (Iraq)",
                            "Qom / Tehran (Iran)",
                            "Global Astronomical"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            regions.forEach { reg ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedRegionConvention = reg }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(reg, style = MaterialTheme.typography.bodyMedium)
                                    if (selectedRegionConvention == reg) {
                                        Text("Active", color = crimsonColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Gregorian Dates on Grid", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = showGregorianDatesOnGrid,
                                onCheckedChange = { showGregorianDatesOnGrid = it }
                            )
                        }
                    }

                    item {
                        HorizontalDivider(color = dividerColor)
                        Text(
                            text = "Automatic Event Notifications",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Islamic Event Alerts", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = ps.islamicEventsNotificationEnabled,
                                onCheckedChange = onSetIslamicEventsEnabled
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Wiladat Notifications (🌙 💚)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = ps.wiladatNotificationsEnabled,
                                onCheckedChange = onSetWiladatEnabled
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shahadat Notifications (🖤 🥀 😭)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = ps.shahadatNotificationsEnabled,
                                onCheckedChange = onSetShahadatEnabled
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shuhada-e-Karbala Alerts", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = ps.shuhadaKarbalaNotificationsEnabled,
                                onCheckedChange = onSetShuhadaKarbalaEnabled
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Advance Reminder Schedule",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = ps.eventNotifyOnDay,
                                onClick = { onSetEventNotifyOnDay(!ps.eventNotifyOnDay) },
                                label = { Text("On Event Day") }
                            )
                            FilterChip(
                                selected = ps.eventNotify1DayBefore,
                                onClick = { onSetEventNotify1Day(!ps.eventNotify1DayBefore) },
                                label = { Text("1 Day Before") }
                            )
                            FilterChip(
                                selected = ps.eventNotify3DaysBefore,
                                onClick = { onSetEventNotify3Days(!ps.eventNotify3DaysBefore) },
                                label = { Text("3 Days Before") }
                            )
                            FilterChip(
                                selected = ps.eventNotify7DaysBefore,
                                onClick = { onSetEventNotify7Days(!ps.eventNotify7DaysBefore) },
                                label = { Text("7 Days Before") }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Notification Language",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("URDU" to "اردو", "ARABIC" to "عربي", "ENGLISH" to "English").forEach { (code, label) ->
                                FilterChip(
                                    selected = ps.eventNotificationLanguage == code,
                                    onClick = { onSetEventLanguage(code) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val sampleWiladat = ShiaIslamicEventsRepository.getEventById("imam_ali_wiladat")
                                        ?: ShiaIslamicEventsRepository.allEvents.first()
                                    PrayerNotificationHelper.showDoubleEventReminderNotifications(
                                        context = context,
                                        event = sampleWiladat,
                                        language = ps.eventNotificationLanguage,
                                        soundEnabled = ps.soundEnabled,
                                        vibrateEnabled = ps.vibrateEnabled,
                                        baseNotificationId = 801
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Test Wiladat (کل + آج)", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val sampleShahadat = ShiaIslamicEventsRepository.getEventById("imam_ali_shahadat")
                                        ?: ShiaIslamicEventsRepository.allEvents.first()
                                    PrayerNotificationHelper.showDoubleEventReminderNotifications(
                                        context = context,
                                        event = sampleShahadat,
                                        language = ps.eventNotificationLanguage,
                                        soundEnabled = ps.soundEnabled,
                                        vibrateEnabled = ps.vibrateEnabled,
                                        baseNotificationId = 805
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Test Shahadat (کل + آج)", fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCalendarSettingsDialog = false }) {
                    Text("Done", color = crimsonColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarEventRowCard(
    event: ShiaIslamicEvent,
    daysUntilLabel: String,
    daysUntil: Int = -1,
    gregorianDate: String,
    wiladatGreen: Color,
    shahadatDarkRed: Color,
    occasionGold: Color,
    dividerColor: Color,
    onClick: () -> Unit
) {
    val badgeColor = when (event.eventType) {
        ShiaEventType.WILADAT, ShiaEventType.EID -> wiladatGreen
        ShiaEventType.SHAHADAT -> shahadatDarkRed
        ShiaEventType.OCCASION -> occasionGold
    }

    val urduPolishedLine = when (daysUntil) {
        0 -> event.buildPolishedUrduHeading(daysBefore = 0)
        1 -> event.buildPolishedUrduHeading(daysBefore = 1)
        else -> when (event.eventType) {
            ShiaEventType.WILADAT -> "🌙 ${event.personalityNameUr} کی ولادت کا دن ہے، مبارک ہو!"
            ShiaEventType.EID -> "🌙 ${event.personalityNameUr} کا بابرکت دن ہے، مبارک ہو!"
            ShiaEventType.SHAHADAT -> "🖤 ${event.personalityNameUr} کی شہادت کا دن ہے"
            ShiaEventType.OCCASION -> "✨ ${event.personalityNameUr} کا بابرکت دن ہے"
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, dividerColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("calendar_event_card_${event.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = event.eventType.labelUr,
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = daysUntilLabel,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = event.personalityNameUr,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = urduPolishedLine,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = event.shortEnglishTagline(),
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${event.hijriDateFormattedUr()} • $gregorianDate",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

/**
 * Dedicated Shia Islamic Event Details Page showing Urdu & Arabic titles,
 * short English greeting tagline only (e.g., Happy Birthday Mola Ali),
 * Double Reminder preview (1 Day Before "کل" + On the Day "آج"),
 * Urdu Biography & Historical Information, and Linked Dua/Ziyarat.
 */
@Composable
fun IslamicEventDetailScreen(
    event: ShiaIslamicEvent,
    uiState: AppUiState,
    onBack: () -> Unit,
    onOpenDuaZiarat: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val ps = uiState.preferences.prayerSettings
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val wiladatGreen = if (isDark) Color(0xFF4CAF50) else Color(0xFF1B7A43)
    val shahadatDarkRed = if (isDark) Color(0xFFE57373) else Color(0xFF8B0000)
    val occasionGold = if (isDark) Color(0xFFFFD54F) else Color(0xFFB8860B)
    val dividerColor = if (isDark) Color(0xFF2D3833) else Color(0xFFE0E0E0)

    val accentColor = when (event.eventType) {
        ShiaEventType.WILADAT, ShiaEventType.EID -> wiladatGreen
        ShiaEventType.SHAHADAT -> shahadatDarkRed
        ShiaEventType.OCCASION -> occasionGold
    }

    val upcomingMatch = remember(event.id, ps.hijriDateAdjustmentDays) {
        ShiaIslamicEventsRepository.getUpcomingEvents(
            hijriAdjustmentDays = ps.hijriDateAdjustmentDays,
            timeZoneId = uiState.prayerSummary.city.timeZoneId
        ).firstOrNull { it.event.id == event.id }
    }

    val listState = rememberLazyListState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumnScrollProgressBar(state = listState)

            // Top Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("event_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = event.eventType.labelUr,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentColor)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("islamic_event_detail_content"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Title Card in Urdu, Arabic, and Short English Tagline ONLY
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = event.personalityNameUr,
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = event.personalityNameAr,
                                fontFamily = ScheherazadeNewFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = event.shortEnglishTagline(),
                                fontFamily = FontFamily.Serif,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                textAlign = TextAlign.Center
                            )

                            HorizontalDivider(
                                color = dividerColor,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = upcomingMatch?.estimatedGregorianFormatted?.ifBlank { event.hijriYearText }
                                        ?: event.hijriYearText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "اسلامی تاریخ: ${event.hijriDateFormattedUr()}",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                            }
                        }
                    }
                }

                // Double Reminder Card (1 Day Before "کل" & On Event Day "آج")
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_double_reminder_card")
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "🔔 ڈبل ریمائنڈر نوٹیفکیشن (ایک دن پہلے اور خاص دن)",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                HorizontalDivider(color = dividerColor)

                                Text(
                                    text = "۱۔ ایک دن پہلے کا نوٹیفکیشن (کل):",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = event.buildPolishedUrduHeading(daysBefore = 1),
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = event.buildNotificationBody("URDU", daysBefore = 1),
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 18.sp,
                                    lineHeight = 32.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                HorizontalDivider(color = dividerColor)

                                Text(
                                    text = "۲۔ مناسبت کے دن کا نوٹیفکیشن (آج):",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = event.buildPolishedUrduHeading(daysBefore = 0),
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = event.buildNotificationBody("URDU", daysBefore = 0),
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 18.sp,
                                    lineHeight = 32.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Biography & Historical Description (Urdu Only)
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, dividerColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "تعارف و تاریخی معلومات",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    text = event.shortBiographyUr,
                                    style = LocalTextStyle.current.copy(
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 36.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Right,
                                        lineBreak = LineBreak.Simple
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    text = event.historicalInfoUr,
                                    style = LocalTextStyle.current.copy(
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 19.sp,
                                        lineHeight = 34.sp,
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

                // Linked Dua or Ziyarat Button
                if (event.relatedDuaZiaratId.isNotBlank()) {
                    item {
                        Button(
                            onClick = { onOpenDuaZiarat(event.relatedDuaZiaratId) },
                            colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("event_open_dua_ziarat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Book,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مخصوص دعا / زیارت پڑھیں",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Test Double Reminder Notification Preview for this Event
                item {
                    OutlinedButton(
                        onClick = {
                            PrayerNotificationHelper.showDoubleEventReminderNotifications(
                                context = context,
                                event = event,
                                language = ps.eventNotificationLanguage,
                                soundEnabled = ps.soundEnabled,
                                vibrateEnabled = ps.vibrateEnabled,
                                baseNotificationId = 850
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("event_test_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = crimsonColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ڈبل ریمائنڈر چیک کریں (کل اور آج کا نوٹیفکیشن)",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 19.sp,
                            color = crimsonColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
