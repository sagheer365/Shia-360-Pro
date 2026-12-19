package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyPrayerTrackEntity
import com.example.data.local.GoodDeedEntity
import com.example.data.local.JournalDiaryEntity
import com.example.data.local.PersonalDuaEntity
import com.example.data.local.QuranReadingLogEntity
import com.example.data.model.Surah
import com.example.data.repository.SpiritualJournalRepository
import com.example.data.repository.SpiritualJournalSnapshot
import com.example.data.repository.SpiritualMood
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

enum class SpiritualJournalTab(val titleEn: String, val titleUr: String) {
    PROGRESS("Progress", "روحانی پیشرفت"),
    DIARY("Diary & History", "ذاتی ڈائری"),
    MY_DUAS("My Duas", "میری دعائیں"),
    PRAYERS("Prayer Tracker", "نماز ٹریکر"),
    QURAN("Quran Tracker", "قرآن ٹریکر"),
    GOOD_DEEDS("Good Deeds", "نیک اعمال")
}

private sealed interface DeleteConfirmationTarget {
    data class Diary(val item: JournalDiaryEntity) : DeleteConfirmationTarget
    data class PersonalDua(val item: PersonalDuaEntity) : DeleteConfirmationTarget
    data class QuranLog(val item: QuranReadingLogEntity) : DeleteConfirmationTarget
    data class GoodDeed(val item: GoodDeedEntity) : DeleteConfirmationTarget
}

@Composable
fun SpiritualJournalScreen(
    snapshot: SpiritualJournalSnapshot,
    surahs: List<Surah>,
    onBack: () -> Unit,
    onSaveDiaryEntry: (Long, String, String, String, String, Long) -> Unit,
    onDeleteDiaryEntry: (Long) -> Unit,
    onSavePersonalDua: (Long, String, String, String, String, Boolean, Long) -> Unit,
    onTogglePersonalDuaFavorite: (PersonalDuaEntity) -> Unit,
    onDeletePersonalDua: (Long) -> Unit,
    onSetPrayerCompleted: (String, String, Boolean) -> Unit,
    onSaveQuranLog: (Long, String, Int, String, Int, Int, Int, String, Long) -> Unit,
    onDeleteQuranLog: (Long) -> Unit,
    onSaveDailyMood: (String, String, String) -> Unit,
    onSaveGoodDeed: (Long, String, String, String, Long) -> Unit,
    onDeleteGoodDeed: (Long) -> Unit,
    onSetJournalLock: (Boolean, String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onExportJournalBackup: () -> String
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val emeraldColor = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B7A43)
    val goldColor = if (isDark) Color(0xFFFFD54F) else Color(0xFFB8860B)

    var isUnlocked by remember(snapshot.lockPreferences.isLockEnabled) {
        mutableStateOf(!snapshot.lockPreferences.isLockEnabled)
    }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var showLockSettingsDialog by remember { mutableStateOf(false) }

    var activeTab by remember { mutableStateOf(SpiritualJournalTab.PROGRESS) }
    var deleteTarget by remember { mutableStateOf<DeleteConfirmationTarget?>(null) }

    // Diary Editor state (supports auto-save)
    var showDiaryEditor by remember { mutableStateOf(false) }
    var editingDiaryEntity by remember { mutableStateOf<JournalDiaryEntity?>(null) }

    // Personal Dua Editor dialog state
    var showDuaEditorDialog by remember { mutableStateOf(false) }
    var editingDuaEntity by remember { mutableStateOf<PersonalDuaEntity?>(null) }

    // Quran Log Editor dialog state
    var showQuranLogDialog by remember { mutableStateOf(false) }
    var editingQuranLog by remember { mutableStateOf<QuranReadingLogEntity?>(null) }

    // Good Deed Editor dialog state
    var showGoodDeedDialog by remember { mutableStateOf(false) }
    var editingGoodDeed by remember { mutableStateOf<GoodDeedEntity?>(null) }

    val todayIso = remember { SpiritualJournalRepository.todayIso() }
    val last7DaysIso = remember { SpiritualJournalRepository.lastNDaysIso(7) }
    val last30DaysIso = remember { SpiritualJournalRepository.lastNDaysIso(30) }

    if (!isUnlocked && snapshot.lockPreferences.isLockEnabled) {
        JournalPinLockGate(
            pinInput = pinInput,
            pinError = pinError,
            crimsonColor = crimsonColor,
            onPinChange = {
                pinInput = it.filter { ch -> ch.isDigit() }.take(4)
                pinError = false
                if (pinInput.length == 4) {
                    if (onVerifyPin(pinInput)) {
                        isUnlocked = true
                    } else {
                        pinError = true
                    }
                }
            },
            onUnlockClick = {
                if (onVerifyPin(pinInput)) {
                    isUnlocked = true
                } else {
                    pinError = true
                }
            },
            onBack = onBack
        )
        return
    }

    if (showDiaryEditor) {
        AutoSavingDiaryEditorScreen(
            initialEntry = editingDiaryEntity,
            todayIso = todayIso,
            crimsonColor = crimsonColor,
            onAutoOrManualSave = { id, title, content, moodKey, dateIso, createdAt ->
                onSaveDiaryEntry(id, title, content, moodKey, dateIso, createdAt)
            },
            onClose = {
                showDiaryEditor = false
                editingDiaryEntity = null
            }
        )
        return
    }

    Scaffold(
        floatingActionButton = {
            when (activeTab) {
                SpiritualJournalTab.DIARY -> {
                    FloatingActionButton(
                        onClick = {
                            editingDiaryEntity = null
                            showDiaryEditor = true
                        },
                        containerColor = crimsonColor,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("journal_fab_add_diary")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Diary Entry")
                    }
                }
                SpiritualJournalTab.MY_DUAS -> {
                    FloatingActionButton(
                        onClick = {
                            editingDuaEntity = null
                            showDuaEditorDialog = true
                        },
                        containerColor = crimsonColor,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("journal_fab_add_dua")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Personal Dua")
                    }
                }
                SpiritualJournalTab.QURAN -> {
                    FloatingActionButton(
                        onClick = {
                            editingQuranLog = null
                            showQuranLogDialog = true
                        },
                        containerColor = crimsonColor,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("journal_fab_add_quran")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Record Quran Reading")
                    }
                }
                SpiritualJournalTab.GOOD_DEEDS -> {
                    FloatingActionButton(
                        onClick = {
                            editingGoodDeed = null
                            showGoodDeedDialog = true
                        },
                        containerColor = crimsonColor,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("journal_fab_add_deed")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Record Good Deed")
                    }
                }
                else -> {}
            }
        }
    ) { innerPadding ->
        AdaptiveScreenBox(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) { metrics ->
            val journalSidePad = adaptiveCenteredHorizontalPadding(
                availableWidth = metrics.maxWidth,
                basePadding = if (metrics.isNarrowPhone) 10.dp else 14.dp,
                maxContentWidth = 880.dp
            )
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar matching Shia app design language
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .adaptiveMaxWidth(880.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .testTag("journal_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "روحانی ڈائری",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = if (metrics.isNarrowPhone) 28.sp else 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Spiritual Journal • 100% Offline & Private",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showLockSettingsDialog = true },
                                modifier = Modifier.testTag("journal_lock_settings_button")
                            ) {
                                Icon(
                                    imageVector = if (snapshot.lockPreferences.isLockEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = "Privacy Lock Settings",
                                    tint = if (snapshot.lockPreferences.isLockEnabled) emeraldColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    val jsonBackup = onExportJournalBackup()
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "Shia Spiritual Journal Offline Backup")
                                        putExtra(Intent.EXTRA_TEXT, jsonBackup)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Export Spiritual Journal Backup"))
                                },
                                modifier = Modifier.testTag("journal_export_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Export Offline Backup",
                                    tint = crimsonColor
                                )
                            }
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

                // Horizontal Section Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = journalSidePad, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpiritualJournalTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = {
                                Text(
                                    text = "${tab.titleUr} • ${tab.titleEn}",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 16.sp
                                )
                            },
                            modifier = Modifier.testTag("journal_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.adaptiveMaxWidth(880.dp).fillMaxSize()) {

            when (activeTab) {
                SpiritualJournalTab.PROGRESS -> {
                    SpiritualProgressDashboardPane(
                        snapshot = snapshot,
                        todayIso = todayIso,
                        last7DaysIso = last7DaysIso,
                        last30DaysIso = last30DaysIso,
                        crimsonColor = crimsonColor,
                        emeraldColor = emeraldColor,
                        goldColor = goldColor,
                        onSaveDailyMood = onSaveDailyMood,
                        onNavigateToTab = { activeTab = it },
                        onOpenNewDiary = {
                            editingDiaryEntity = null
                            showDiaryEditor = true
                        }
                    )
                }

                SpiritualJournalTab.DIARY -> {
                    PersonalDiaryAndHistoryPane(
                        entries = snapshot.diaryEntries,
                        todayIso = todayIso,
                        last7DaysIso = last7DaysIso,
                        last30DaysIso = last30DaysIso,
                        crimsonColor = crimsonColor,
                        onNewEntry = {
                            editingDiaryEntity = null
                            showDiaryEditor = true
                        },
                        onEditEntry = { entry ->
                            editingDiaryEntity = entry
                            showDiaryEditor = true
                        },
                        onRequestDelete = { entry ->
                            deleteTarget = DeleteConfirmationTarget.Diary(entry)
                        }
                    )
                }

                SpiritualJournalTab.MY_DUAS -> {
                    MyPersonalDuasPane(
                        personalDuas = snapshot.personalDuas,
                        crimsonColor = crimsonColor,
                        onAddDua = {
                            editingDuaEntity = null
                            showDuaEditorDialog = true
                        },
                        onEditDua = { dua ->
                            editingDuaEntity = dua
                            showDuaEditorDialog = true
                        },
                        onToggleFavorite = onTogglePersonalDuaFavorite,
                        onRequestDelete = { dua ->
                            deleteTarget = DeleteConfirmationTarget.PersonalDua(dua)
                        }
                    )
                }

                SpiritualJournalTab.PRAYERS -> {
                    PrayerTrackerPane(
                        prayerTracks = snapshot.prayerTracks,
                        todayIso = todayIso,
                        last7DaysIso = last7DaysIso,
                        crimsonColor = crimsonColor,
                        emeraldColor = emeraldColor,
                        onSetPrayerCompleted = onSetPrayerCompleted
                    )
                }

                SpiritualJournalTab.QURAN -> {
                    QuranTrackerPane(
                        quranLogs = snapshot.quranLogs,
                        todayIso = todayIso,
                        last7DaysIso = last7DaysIso,
                        crimsonColor = crimsonColor,
                        emeraldColor = emeraldColor,
                        onAddLog = {
                            editingQuranLog = null
                            showQuranLogDialog = true
                        },
                        onEditLog = { log ->
                            editingQuranLog = log
                            showQuranLogDialog = true
                        },
                        onRequestDelete = { log ->
                            deleteTarget = DeleteConfirmationTarget.QuranLog(log)
                        }
                    )
                }

                SpiritualJournalTab.GOOD_DEEDS -> {
                    DailyGoodDeedsPane(
                        goodDeeds = snapshot.goodDeeds,
                        crimsonColor = crimsonColor,
                        emeraldColor = emeraldColor,
                        onAddDeed = {
                            editingGoodDeed = null
                            showGoodDeedDialog = true
                        },
                        onEditDeed = { deed ->
                            editingGoodDeed = deed
                            showGoodDeedDialog = true
                        },
                        onRequestDelete = { deed ->
                            deleteTarget = DeleteConfirmationTarget.GoodDeed(deed)
                        }
                    )
                }
            }
            }
        }
        }
    }
    }

    // Delete Confirmation Dialog (Required by Privacy & Offline Storage rules)
    deleteTarget?.let { target ->
        val itemLabel = when (target) {
            is DeleteConfirmationTarget.Diary -> "diary entry \"${target.item.title}\""
            is DeleteConfirmationTarget.PersonalDua -> "personal dua \"${target.item.title}\""
            is DeleteConfirmationTarget.QuranLog -> "Quran reading record (${target.item.surahName})"
            is DeleteConfirmationTarget.GoodDeed -> "good deed \"${target.item.title}\""
        }
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Confirm Permanent Deletion / حذف کرنے کی تصدیق") },
            text = {
                Text("Are you sure you want to permanently delete this $itemLabel from your device? This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is DeleteConfirmationTarget.Diary -> onDeleteDiaryEntry(target.item.id)
                            is DeleteConfirmationTarget.PersonalDua -> onDeletePersonalDua(target.item.id)
                            is DeleteConfirmationTarget.QuranLog -> onDeleteQuranLog(target.item.id)
                            is DeleteConfirmationTarget.GoodDeed -> onDeleteGoodDeed(target.item.id)
                        }
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                    modifier = Modifier.testTag("journal_confirm_delete_button")
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Privacy PIN Lock Configuration Dialog
    if (showLockSettingsDialog) {
        JournalLockConfigDialog(
            isCurrentlyEnabled = snapshot.lockPreferences.isLockEnabled,
            currentPin = snapshot.lockPreferences.pinCode,
            onSave = { enabled, newPin ->
                onSetJournalLock(enabled, newPin)
                showLockSettingsDialog = false
            },
            onDismiss = { showLockSettingsDialog = false }
        )
    }

    // Personal Dua Editor Dialog
    if (showDuaEditorDialog) {
        PersonalDuaEditorDialog(
            initialDua = editingDuaEntity,
            crimsonColor = crimsonColor,
            onSave = { id, title, arabic, personal, category, fav, createdAt ->
                onSavePersonalDua(id, title, arabic, personal, category, fav, createdAt)
                showDuaEditorDialog = false
                editingDuaEntity = null
            },
            onDismiss = {
                showDuaEditorDialog = false
                editingDuaEntity = null
            }
        )
    }

    // Quran Reading Log Dialog
    if (showQuranLogDialog) {
        QuranReadingLogEditorDialog(
            initialLog = editingQuranLog,
            surahs = surahs,
            todayIso = todayIso,
            crimsonColor = crimsonColor,
            onSave = { id, dateIso, surahNum, surahName, startAyah, endAyah, count, notes, createdAt ->
                onSaveQuranLog(id, dateIso, surahNum, surahName, startAyah, endAyah, count, notes, createdAt)
                showQuranLogDialog = false
                editingQuranLog = null
            },
            onDismiss = {
                showQuranLogDialog = false
                editingQuranLog = null
            }
        )
    }

    // Good Deed Editor Dialog
    if (showGoodDeedDialog) {
        GoodDeedEditorDialog(
            initialDeed = editingGoodDeed,
            todayIso = todayIso,
            crimsonColor = crimsonColor,
            onSave = { id, dateIso, title, details, createdAt ->
                onSaveGoodDeed(id, dateIso, title, details, createdAt)
                showGoodDeedDialog = false
                editingGoodDeed = null
            },
            onDismiss = {
                showGoodDeedDialog = false
                editingGoodDeed = null
            }
        )
    }
}

@Composable
private fun SpiritualProgressDashboardPane(
    snapshot: SpiritualJournalSnapshot,
    todayIso: String,
    last7DaysIso: List<String>,
    last30DaysIso: List<String>,
    crimsonColor: Color,
    emeraldColor: Color,
    goldColor: Color,
    onSaveDailyMood: (String, String, String) -> Unit,
    onNavigateToTab: (SpiritualJournalTab) -> Unit,
    onOpenNewDiary: () -> Unit
) {
    val todayPrayer = snapshot.prayerTracks.firstOrNull { it.dateIso == todayIso }
    val todayPrayersCompleted = todayPrayer?.completedCount ?: 0

    val prayerMapByDate = remember(snapshot.prayerTracks) {
        snapshot.prayerTracks.associateBy { it.dateIso }
    }
    val weeklyPrayersCompleted = remember(last7DaysIso, prayerMapByDate) {
        last7DaysIso.sumOf { prayerMapByDate[it]?.completedCount ?: 0 }
    }
    val monthlyPrayersCompleted = remember(last30DaysIso, prayerMapByDate) {
        last30DaysIso.sumOf { prayerMapByDate[it]?.completedCount ?: 0 }
    }

    val todayQuranVerses = remember(snapshot.quranLogs, todayIso) {
        snapshot.quranLogs.filter { it.dateIso == todayIso }.sumOf { it.versesReadCount }
    }
    val weeklyQuranVerses = remember(snapshot.quranLogs, last7DaysIso) {
        val set = last7DaysIso.toSet()
        snapshot.quranLogs.filter { it.dateIso in set }.sumOf { it.versesReadCount }
    }
    val monthlyQuranVerses = remember(snapshot.quranLogs, last30DaysIso) {
        val set = last30DaysIso.toSet()
        snapshot.quranLogs.filter { it.dateIso in set }.sumOf { it.versesReadCount }
    }

    val monthlyDiaryCount = remember(snapshot.diaryEntries, last30DaysIso) {
        val set = last30DaysIso.toSet()
        snapshot.diaryEntries.count { it.dateIso in set }
    }
    val monthlyGoodDeedsCount = remember(snapshot.goodDeeds, last30DaysIso) {
        val set = last30DaysIso.toSet()
        snapshot.goodDeeds.count { it.dateIso in set }
    }

    val todayMood = remember(snapshot.moodLogs, todayIso) {
        snapshot.moodLogs.firstOrNull { it.dateIso == todayIso }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("spiritual_progress_dashboard"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Daily Prayer Ring + Weekly Summary Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clickable { onNavigateToTab(SpiritualJournalTab.PRAYERS) },
                        contentAlignment = Alignment.Center
                    ) {
                        val progress = (todayPrayersCompleted / 5f).coerceIn(0f, 1f)
                        val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = emeraldColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$todayPrayersCompleted/5",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "نمازِ یومیہ",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 15.sp,
                                color = emeraldColor
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "آج کی روحانی پیشرفت",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                        Text(
                            text = "Daily Prayers: $todayPrayersCompleted / 5 • Weekly: $weeklyPrayersCompleted / 35",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Quran Today: $todayQuranVerses verses • Weekly: $weeklyQuranVerses verses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Diary Entries: ${snapshot.diaryEntries.size} • Personal Duas: ${snapshot.personalDuas.size} • Good Deeds: ${snapshot.goodDeeds.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. E. Mood Tracker Card (Happy, Peaceful, Sad, Worried, Grateful, Hopeful)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Mood Tracker",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "آج کی قلبی و روحانی کیفیت",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = crimsonColor
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpiritualMood.entries.forEach { mood ->
                            val isSelected = todayMood?.moodKey == mood.key
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) crimsonColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) crimsonColor else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clickable { onSaveDailyMood(todayIso, mood.key, "") }
                                    .testTag("mood_chip_${mood.key.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = mood.emoji, fontSize = 24.sp)
                                    Text(
                                        text = mood.labelUr,
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) crimsonColor else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mood.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly Prayer Statistics Chart (7-day visual bars)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Weekly Prayer Statistics ($weeklyPrayersCompleted / 35)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { onNavigateToTab(SpiritualJournalTab.PRAYERS) }) {
                            Text("Mark Prayers")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        last7DaysIso.reversed().forEach { dateIso ->
                            val count = prayerMapByDate[dateIso]?.completedCount ?: 0
                            val fraction = (count / 5f).coerceIn(0.08f, 1f)
                            val dayLabel = dateIso.takeLast(2)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$count/5",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((68f * fraction).dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (count == 5) emeraldColor else crimsonColor)
                                    )
                                }
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (dateIso == todayIso) FontWeight.Bold else FontWeight.Normal,
                                    color = if (dateIso == todayIso) crimsonColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Monthly Spiritual Activity Summary (30 Days)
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
                    Text(
                        text = "ماہانہ روحانی خلاصہ • Monthly Spiritual Activity Summary",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatTile(
                            titleUr = "نمازیں (30 دن)",
                            titleEn = "Prayers Completed",
                            value = "$monthlyPrayersCompleted / 150",
                            accent = emeraldColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTab(SpiritualJournalTab.PRAYERS) }
                        )
                        SummaryStatTile(
                            titleUr = "تلاوتِ قرآن",
                            titleEn = "Verses Read (30d)",
                            value = "$monthlyQuranVerses آیات",
                            accent = goldColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTab(SpiritualJournalTab.QURAN) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatTile(
                            titleUr = "ذاتی ڈائری",
                            titleEn = "Journal Entries (30d)",
                            value = "$monthlyDiaryCount تحریریں",
                            accent = crimsonColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTab(SpiritualJournalTab.DIARY) }
                        )
                        SummaryStatTile(
                            titleUr = "نیک اعمال و دعائیں",
                            titleEn = "Good Deeds & Duas",
                            value = "$monthlyGoodDeedsCount اعمال • ${snapshot.personalDuas.size} دعائیں",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTab(SpiritualJournalTab.GOOD_DEEDS) }
                        )
                    }

                    Button(
                        onClick = onOpenNewDiary,
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                        modifier = Modifier.fillMaxWidth().testTag("dashboard_write_diary_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Write Today's Reflection / آج کی ڈائری لکھیں")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    titleUr: String,
    titleEn: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = titleUr,
                fontFamily = JameelNooriNastaliqFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = titleEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// A. Personal Diary & H. Journal History Pane (Search, Date Filter, Chronological Order, Tap to Edit)
@Composable
private fun PersonalDiaryAndHistoryPane(
    entries: List<JournalDiaryEntity>,
    todayIso: String,
    last7DaysIso: List<String>,
    last30DaysIso: List<String>,
    crimsonColor: Color,
    onNewEntry: () -> Unit,
    onEditEntry: (JournalDiaryEntity) -> Unit,
    onRequestDelete: (JournalDiaryEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("ALL") } // ALL, TODAY, WEEK, MONTH

    val filteredEntries = remember(entries, searchQuery, dateFilter, todayIso, last7DaysIso, last30DaysIso) {
        val q = searchQuery.trim()
        val weekSet = last7DaysIso.toSet()
        val monthSet = last30DaysIso.toSet()
        entries.filter { entry ->
            val matchesDate = when (dateFilter) {
                "TODAY" -> entry.dateIso == todayIso
                "WEEK" -> entry.dateIso in weekSet
                "MONTH" -> entry.dateIso in monthSet
                else -> true
            }
            val matchesSearch = q.isEmpty() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.content.contains(q, ignoreCase = true) ||
                entry.dateIso.contains(q, ignoreCase = true)
            matchesDate && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search Diary & History / ڈائری میں تلاش کریں") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("journal_diary_search_input")
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to "All History (${entries.size})",
                "TODAY" to "Today",
                "WEEK" to "Last 7 Days",
                "MONTH" to "Last 30 Days"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = dateFilter == key,
                    onClick = { dateFilter = key },
                    label = { Text(label) }
                )
            }
        }

        if (filteredEntries.isEmpty()) {
            JournalEmptyStateCard(
                titleUr = "کوئی تحریر موجود نہیں ہے",
                titleEn = "No Personal Diary Entries Yet",
                subtitle = "Write your personal reflections, gratitude, or spiritual thoughts. All entries auto-save locally on your device.",
                actionLabel = "Write First Diary Entry",
                crimsonColor = crimsonColor,
                onAction = onNewEntry
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredEntries, key = { it.id }) { entry ->
                    val mood = SpiritualMood.fromKey(entry.moodKey)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditEntry(entry) }
                            .testTag("diary_entry_card_${entry.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDateAndTimeMillis(entry.updatedAtMillis, entry.dateIso),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (mood != null) {
                                        Text(
                                            text = "${mood.emoji} ${mood.labelUr}",
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 16.sp,
                                            color = crimsonColor,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditEntry(entry) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Entry", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onRequestDelete(entry) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Entry",
                                            tint = crimsonColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoSavingDiaryEditorScreen(
    initialEntry: JournalDiaryEntity?,
    todayIso: String,
    crimsonColor: Color,
    onAutoOrManualSave: (Long, String, String, String, String, Long) -> Unit,
    onClose: () -> Unit
) {
    val entryId by remember { mutableLongStateOf(initialEntry?.id ?: 0L) }
    val createdAt by remember { mutableLongStateOf(initialEntry?.createdAtMillis ?: System.currentTimeMillis()) }
    val dateIso by remember { mutableStateOf(initialEntry?.dateIso ?: todayIso) }
    var title by remember { mutableStateOf(initialEntry?.title.orEmpty()) }
    var content by remember { mutableStateOf(initialEntry?.content.orEmpty()) }
    var moodKey by remember { mutableStateOf(initialEntry?.moodKey.orEmpty()) }
    var autoSaveStatus by remember { mutableStateOf("Auto-save enabled (Offline)") }

    fun triggerSaveNow() {
        if (title.isNotBlank() || content.isNotBlank()) {
            onAutoOrManualSave(entryId, title, content, moodKey, dateIso, createdAt)
            autoSaveStatus = "Saved automatically • ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())}"
        }
    }

    BackHandler {
        triggerSaveNow()
        onClose()
    }

    LaunchedEffect(title, content, moodKey) {
        if (title.isNotBlank() || content.isNotBlank()) {
            delay(750L)
            onAutoOrManualSave(entryId, title, content, moodKey, dateIso, createdAt)
            autoSaveStatus = "Auto-saved • ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())}"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .adaptiveMaxWidth(840.dp)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    triggerSaveNow()
                    onClose()
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Save & Back")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (initialEntry == null) "نئی تحریر (ذاتی ڈائری)" else "تحریر میں ترمیم",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonColor
                )
                Text(
                    text = autoSaveStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Button(
                onClick = {
                    triggerSaveNow()
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                modifier = Modifier.testTag("diary_save_done_button")
            ) {
                Text("Done")
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpiritualMood.entries.forEach { mood ->
                FilterChip(
                    selected = moodKey == mood.key,
                    onClick = { moodKey = if (moodKey == mood.key) "" else mood.key },
                    label = { Text("${mood.emoji} ${mood.labelUr} (${mood.labelEn})") }
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title / عنوان") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("diary_title_input")
        )

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("Write your personal thoughts, reflections, or gratitude... / اپنے خیالات لکھیں") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("diary_content_input")
        )
        }
    }
}

// B. My Duas Pane (Separate from main Dua library)
@Composable
private fun MyPersonalDuasPane(
    personalDuas: List<PersonalDuaEntity>,
    crimsonColor: Color,
    onAddDua: () -> Unit,
    onEditDua: (PersonalDuaEntity) -> Unit,
    onToggleFavorite: (PersonalDuaEntity) -> Unit,
    onRequestDelete: (PersonalDuaEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredDuas = remember(personalDuas, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            personalDuas
        } else {
            personalDuas.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.arabicText.contains(q, ignoreCase = true) ||
                    it.personalText.contains(q, ignoreCase = true) ||
                    it.category.contains(q, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search My Personal Duas / اپنی محفوظ دعائیں تلاش کریں") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("journal_my_duas_search_input")
        )

        if (filteredDuas.isEmpty()) {
            JournalEmptyStateCard(
                titleUr = "آپ کی ذاتی دعاؤں کی فہرست خالی ہے",
                titleEn = "No Personal Duas Saved Yet",
                subtitle = "Write and save your personal supplications, hajat prayers, and private munajat (kept separate from the main Dua library).",
                actionLabel = "Add Personal Dua",
                crimsonColor = crimsonColor,
                onAction = onAddDua
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredDuas, key = { it.id }) { dua ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditDua(dua) }
                            .testTag("personal_dua_card_${dua.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dua.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        onClick = { onToggleFavorite(dua) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (dua.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (dua.isFavorite) crimsonColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditDua(dua) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onRequestDelete(dua) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = crimsonColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (dua.arabicText.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = dua.arabicText,
                                        fontFamily = ScheherazadeNewFontFamily,
                                        fontSize = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (dua.personalText.isNotBlank()) {
                                Text(
                                    text = dua.personalText,
                                    style = MaterialTheme.typography.bodyMedium,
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

// C. Prayer Tracker Pane (Manual 5 Daily Prayers — Never auto-marked)
@Composable
private fun PrayerTrackerPane(
    prayerTracks: List<DailyPrayerTrackEntity>,
    todayIso: String,
    last7DaysIso: List<String>,
    crimsonColor: Color,
    emeraldColor: Color,
    onSetPrayerCompleted: (String, String, Boolean) -> Unit
) {
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    val trackByDate = remember(prayerTracks) { prayerTracks.associateBy { it.dateIso } }
    val currentTrack = trackByDate[selectedDateIso] ?: DailyPrayerTrackEntity(dateIso = selectedDateIso)
    val weeklyTotal = remember(last7DaysIso, trackByDate) {
        last7DaysIso.sumOf { trackByDate[it]?.completedCount ?: 0 }
    }

    val prayers = listOf(
        Triple("FAJR", "Fajr Prayer", "نمازِ فجر"),
        Triple("DHUHR", "Dhuhr Prayer", "نمازِ ظہر"),
        Triple("ASR", "Asr Prayer", "نمازِ عصر"),
        Triple("MAGHRIB", "Maghrib Prayer", "نمازِ مغرب"),
        Triple("ISHA", "Isha Prayer", "نمازِ عشاء")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "پنجگانہ نماز ٹریکر • Daily & Weekly Prayer Statistics",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )
                    Text(
                        text = "Selected Date ($selectedDateIso): ${currentTrack.completedCount} / 5 completed • Last 7 Days: $weeklyTotal / 35 (${(weeklyTotal * 100) / 35}%)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { currentTrack.completedCount / 5f },
                        color = emeraldColor,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        last7DaysIso.forEach { dateIso ->
                            val dayCount = trackByDate[dateIso]?.completedCount ?: 0
                            FilterChip(
                                selected = selectedDateIso == dateIso,
                                onClick = { selectedDateIso = dateIso },
                                label = {
                                    Text(
                                        if (dateIso == todayIso) "Today ($dayCount/5)" else "${dateIso.takeLast(5)} ($dayCount/5)"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        items(prayers, key = { it.first }) { (key, labelEn, labelUr) ->
            val isCompleted = when (key) {
                "FAJR" -> currentTrack.fajrCompleted
                "DHUHR" -> currentTrack.dhuhrCompleted
                "ASR" -> currentTrack.asrCompleted
                "MAGHRIB" -> currentTrack.maghribCompleted
                "ISHA" -> currentTrack.ishaCompleted
                else -> false
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isCompleted) emeraldColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isCompleted) emeraldColor else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSetPrayerCompleted(selectedDateIso, key, !isCompleted) }
                    .testTag("prayer_track_row_${key.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Checkbox(
                            checked = isCompleted,
                            onCheckedChange = { checked ->
                                onSetPrayerCompleted(selectedDateIso, key, checked)
                            }
                        )
                        Column {
                            Text(
                                text = labelEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isCompleted) "Alhamdulillah • Completed" else "Tap to mark completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCompleted) emeraldColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = labelUr,
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) emeraldColor else crimsonColor
                    )
                }
            }
        }
    }
}

// D. Quran Tracker Pane
@Composable
private fun QuranTrackerPane(
    quranLogs: List<QuranReadingLogEntity>,
    todayIso: String,
    last7DaysIso: List<String>,
    crimsonColor: Color,
    emeraldColor: Color,
    onAddLog: () -> Unit,
    onEditLog: (QuranReadingLogEntity) -> Unit,
    onRequestDelete: (QuranReadingLogEntity) -> Unit
) {
    val todayVerses = remember(quranLogs, todayIso) {
        quranLogs.filter { it.dateIso == todayIso }.sumOf { it.versesReadCount }
    }
    val weeklyVerses = remember(quranLogs, last7DaysIso) {
        val set = last7DaysIso.toSet()
        quranLogs.filter { it.dateIso in set }.sumOf { it.versesReadCount }
    }
    val totalVersesAllTime = remember(quranLogs) {
        quranLogs.sumOf { it.versesReadCount }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "تلاوتِ قرآن ٹریکر • Daily & Weekly Reading Progress",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonColor
                )
                Text(
                    text = "Today: $todayVerses verses • Last 7 Days: $weeklyVerses verses • Total Logged: $totalVersesAllTime verses",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = emeraldColor
                )
            }
        }

        if (quranLogs.isEmpty()) {
            JournalEmptyStateCard(
                titleUr = "تلاوتِ قرآن کا کوئی ریکارڈ درج نہیں",
                titleEn = "No Quran Reading Sessions Logged Yet",
                subtitle = "Record the Surah name and verses read each day to track your daily and weekly Quran progress.",
                actionLabel = "Log Quran Reading",
                crimsonColor = crimsonColor,
                onAction = onAddLog
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(quranLogs, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditLog(log) }
                            .testTag("quran_log_card_${log.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${log.surahNumber}. ${log.surahName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                Text(
                                    text = "Verses ${log.startAyah}–${log.endAyah} (${log.versesReadCount} verses read) • ${log.dateIso}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (log.notes.isNotBlank()) {
                                    Text(
                                        text = log.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onRequestDelete(log) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = crimsonColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

// F. Daily Good Deeds Pane
@Composable
private fun DailyGoodDeedsPane(
    goodDeeds: List<GoodDeedEntity>,
    crimsonColor: Color,
    emeraldColor: Color,
    onAddDeed: () -> Unit,
    onEditDeed: (GoodDeedEntity) -> Unit,
    onRequestDelete: (GoodDeedEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (goodDeeds.isEmpty()) {
            JournalEmptyStateCard(
                titleUr = "نیک اعمال کی فہرست خالی ہے",
                titleEn = "No Daily Good Deeds Recorded Yet",
                subtitle = "Record your daily acts of charity (Sadaqah), kindness, helping parents, Salawat, or service to others.",
                actionLabel = "Record Good Deed",
                crimsonColor = crimsonColor,
                onAction = onAddDeed
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(goodDeeds, key = { it.id }) { deed ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditDeed(deed) }
                            .testTag("good_deed_card_${deed.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = deed.dateIso,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = emeraldColor
                                )
                                Text(
                                    text = deed.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (deed.details.isNotBlank()) {
                                    Text(
                                        text = deed.details,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditDeed(deed) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { onRequestDelete(deed) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = crimsonColor)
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
private fun JournalEmptyStateCard(
    titleUr: String,
    titleEn: String,
    subtitle: String,
    actionLabel: String,
    crimsonColor: Color,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = titleUr,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonColor)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun PersonalDuaEditorDialog(
    initialDua: PersonalDuaEntity?,
    crimsonColor: Color,
    onSave: (Long, String, String, String, String, Boolean, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialDua?.title.orEmpty()) }
    var arabicText by remember { mutableStateOf(initialDua?.arabicText.orEmpty()) }
    var personalText by remember { mutableStateOf(initialDua?.personalText.orEmpty()) }
    var category by remember { mutableStateOf(initialDua?.category ?: "Personal") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialDua == null) "Add Personal Dua / ذاتی دعا محفوظ کریں" else "Edit Personal Dua") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Dua Title / دعا کا عنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = arabicText,
                    onValueChange = { arabicText = it },
                    label = { Text("Arabic Supplication (Optional) / عربی متن") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = personalText,
                    onValueChange = { personalText = it },
                    label = { Text("Personal Dua / Urdu or English Munajat") },
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialDua?.id ?: 0L,
                        title,
                        arabicText,
                        personalText,
                        category,
                        initialDua?.isFavorite ?: false,
                        initialDua?.createdAtMillis ?: System.currentTimeMillis()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = crimsonColor)
            ) {
                Text("Save Dua")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun QuranReadingLogEditorDialog(
    initialLog: QuranReadingLogEntity?,
    surahs: List<Surah>,
    todayIso: String,
    crimsonColor: Color,
    onSave: (Long, String, Int, String, Int, Int, Int, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var surahNumberText by remember { mutableStateOf((initialLog?.surahNumber ?: 1).toString()) }
    var surahName by remember {
        mutableStateOf(
            initialLog?.surahName ?: surahs.firstOrNull()?.englishName ?: "Al-Fatihah"
        )
    }
    var startAyahText by remember { mutableStateOf((initialLog?.startAyah ?: 1).toString()) }
    var endAyahText by remember { mutableStateOf((initialLog?.endAyah ?: 7).toString()) }
    var versesCountText by remember { mutableStateOf((initialLog?.versesReadCount ?: 7).toString()) }
    var notes by remember { mutableStateOf(initialLog?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Quran Reading / تلاوتِ قرآن درج کریں") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = surahNumberText,
                        onValueChange = { input ->
                            surahNumberText = input.filter { it.isDigit() }.take(3)
                            val num = surahNumberText.toIntOrNull()
                            if (num != null) {
                                surahs.firstOrNull { it.number == num }?.let { matched ->
                                    surahName = "${matched.englishName} (${matched.arabicName})"
                                }
                            }
                        },
                        label = { Text("Surah #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(92.dp)
                    )
                    OutlinedTextField(
                        value = surahName,
                        onValueChange = { surahName = it },
                        label = { Text("Surah Name / سورہ کا نام") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startAyahText,
                        onValueChange = {
                            startAyahText = it.filter { ch -> ch.isDigit() }
                            val s = startAyahText.toIntOrNull() ?: 1
                            val e = endAyahText.toIntOrNull() ?: s
                            if (e >= s) {
                                versesCountText = (e - s + 1).toString()
                            }
                        },
                        label = { Text("From Ayah") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endAyahText,
                        onValueChange = {
                            endAyahText = it.filter { ch -> ch.isDigit() }
                            val s = startAyahText.toIntOrNull() ?: 1
                            val e = endAyahText.toIntOrNull() ?: s
                            if (e >= s) {
                                versesCountText = (e - s + 1).toString()
                            }
                        },
                        label = { Text("To Ayah") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = versesCountText,
                        onValueChange = { versesCountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Verses") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Reflection / تدبر و نوٹ (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sNum = surahNumberText.toIntOrNull()?.coerceIn(1, 114) ?: 1
                    val sAyah = startAyahText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val eAyah = endAyahText.toIntOrNull()?.coerceAtLeast(sAyah) ?: sAyah
                    val count = versesCountText.toIntOrNull()?.coerceAtLeast(1) ?: (eAyah - sAyah + 1)
                    onSave(
                        initialLog?.id ?: 0L,
                        initialLog?.dateIso ?: todayIso,
                        sNum,
                        surahName,
                        sAyah,
                        eAyah,
                        count,
                        notes,
                        initialLog?.createdAtMillis ?: System.currentTimeMillis()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = crimsonColor)
            ) {
                Text("Save Reading")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GoodDeedEditorDialog(
    initialDeed: GoodDeedEntity?,
    todayIso: String,
    crimsonColor: Color,
    onSave: (Long, String, String, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialDeed?.title.orEmpty()) }
    var details by remember { mutableStateOf(initialDeed?.details.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialDeed == null) "Record Good Deed / نیک عمل درج کریں" else "Edit Good Deed") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Good Deed / نیک عمل (e.g., Sadaqah, Helping Someone)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Details or Note (Optional) / تفصیل") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialDeed?.id ?: 0L,
                        initialDeed?.dateIso ?: todayIso,
                        title,
                        details,
                        initialDeed?.createdAtMillis ?: System.currentTimeMillis()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = crimsonColor)
            ) {
                Text("Save Good Deed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun JournalPinLockGate(
    pinInput: String,
    pinError: Boolean,
    crimsonColor: Color,
    onPinChange: (String) -> Unit,
    onUnlockClick: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Journal Locked",
                    tint = crimsonColor,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "روحانی ڈائری مقفل ہے",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonColor
                )
                Text(
                    text = "Enter your 4-digit privacy PIN to unlock your personal offline journal.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = onPinChange,
                    label = { Text("4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = pinError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_pin_unlock_input")
                )
                if (pinError) {
                    Text(
                        text = "Incorrect PIN. Please try again.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back")
                    }
                    Button(
                        onClick = onUnlockClick,
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                        modifier = Modifier.weight(1f).testTag("journal_pin_unlock_button")
                    ) {
                        Text("Unlock")
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalLockConfigDialog(
    isCurrentlyEnabled: Boolean,
    currentPin: String,
    onSave: (Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    var lockEnabled by remember { mutableStateOf(isCurrentlyEnabled) }
    var pinCode by remember { mutableStateOf(currentPin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Journal Privacy Lock / پرائیویسی لاک") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "All diary entries and personal duas are stored 100% offline on your device. Enable a 4-digit PIN lock for extra privacy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Journal PIN Lock", fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = lockEnabled,
                        onCheckedChange = { lockEnabled = it }
                    )
                }
                if (lockEnabled) {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Set 4-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(lockEnabled && pinCode.length == 4, pinCode) },
                enabled = !lockEnabled || pinCode.length == 4
            ) {
                Text("Save Privacy Setting")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatDateAndTimeMillis(timestampMillis: Long, dateIso: String): String {
    val timePart = runCatching {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestampMillis))
    }.getOrDefault("")
    return if (timePart.isNotBlank()) "$dateIso • $timePart" else dateIso
}
