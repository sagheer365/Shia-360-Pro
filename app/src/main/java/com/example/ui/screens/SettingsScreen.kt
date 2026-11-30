package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astronomy.AstronomicalCalculator
import com.example.data.model.HomepageLayoutStyle
import com.example.data.model.JafariCalculationMethod
import com.example.data.model.PageTransitionStyle
import com.example.data.model.PrayerAlarmMode
import com.example.data.model.PrayerKey
import com.example.data.model.QuranTafsirSelection
import com.example.data.model.ThemeMode
import com.example.notifications.DeviceLocationHelper
import com.example.notifications.PrayerNotificationHelper
import com.example.notifications.ResolvedDeviceLocation
import com.example.notifications.ShiaPrayerTimeCalculator
import androidx.compose.ui.zIndex
import com.example.ui.components.parchmentIncomingPageTransition
import com.example.ui.components.parchmentOutgoingPageTransition
import com.example.ui.components.resolveIncomingZIndex
import com.example.ui.components.resolveOutgoingZIndex
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.example.ai.AiCategoryProgress
import com.example.ai.AiContentSettings
import com.example.ai.AiDashboardState
import com.example.data.local.AiCompletedContentEntity
import com.example.data.local.AiContentCategory
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.viewmodel.AppUiState
import com.example.ui.viewmodel.ContentState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun resolveAudioFileName(context: android.content.Context, uriString: String): String {
    if (uriString.isBlank()) return ""
    return runCatching {
        val uri = Uri.parse(uriString)
        var displayName: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx)
                    }
                }
            }
        }
        displayName ?: uri.lastPathSegment?.substringAfterLast('/') ?: uriString
    }.getOrDefault(uriString)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: AppUiState,
    onBack: (() -> Unit)? = null,
    // A. Appearance, Homepage Layout & Page Transition Animation
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentColorKey: (String) -> Unit = {},
    onSetInterfaceFontScale: (Float) -> Unit = {},
    onSetHomepageLayoutStyle: (HomepageLayoutStyle) -> Unit = {},
    onSetPageTransitionStyle: (PageTransitionStyle) -> Unit = {},
    onSetPageTransitionDurationMs: (Int) -> Unit = {},
    // B. Language & Typography
    onSetAppLanguage: (String) -> Unit = {},
    onSetArabicFontSize: (Float) -> Unit,
    onSetUrduFontSize: (Float) -> Unit = {},
    onSetEnglishFontSize: (Float) -> Unit = {},
    // C. Quran Preferences
    onSetShowUrdu: (Boolean) -> Unit = {},
    onSetShowTransliteration: (Boolean) -> Unit,
    onSetShowTranslation: (Boolean) -> Unit,
    onSetShowQuranTranslation: (Boolean) -> Unit = {},
    onSetDefaultTranslationLanguage: (String) -> Unit = {},
    onSetSelectedQuranTafsir: (QuranTafsirSelection) -> Unit = {},
    onSetRememberLastReadQuran: (Boolean) -> Unit = {},
    onRemoveQuranBookmark: (String) -> Unit = {},
    onClearAllQuranBookmarks: () -> Unit = {},
    onOpenSurah: (Int) -> Unit = {},
    // D. Dua & Ziyarat Preferences
    onSetDefaultDuaLanguage: (String) -> Unit = {},
    onSetLineSpacingMultiplier: (Float) -> Unit = {},
    onSetTextAlignmentPref: (String) -> Unit = {},
    onSetRememberLastReadDua: (Boolean) -> Unit = {},
    onOpenDuaZiarat: (String) -> Unit = {},
    // E. Location, Prayer Calculation, Solar Arc, Moon Tracking, 7-Day Sync & Calendar
    onSetUseGpsLocation: (Boolean) -> Unit = {},
    onUpdateGpsLocation: (ResolvedDeviceLocation) -> Unit = {},
    onSelectCity: (String) -> Unit,
    onSetJafariMethod: (JafariCalculationMethod) -> Unit = {},
    onSetSolarArcAnimationEnabled: (Boolean) -> Unit = {},
    onSetShowSunriseSunset: (Boolean) -> Unit = {},
    onSetShowLiveSunPosition: (Boolean) -> Unit = {},
    onSetShowMoonTracking: (Boolean) -> Unit = {},
    onSetShowMoonRiseSet: (Boolean) -> Unit = {},
    onSetShowMoonPhaseDetails: (Boolean) -> Unit = {},
    onSetAutoAstronomicalSyncEnabled: (Boolean) -> Unit = {},
    onSyncAstronomyNow: () -> Unit = {},
    onSetHijriDateAdjustmentDays: (Int) -> Unit = {},
    onSetUse24HourFormat: (Boolean) -> Unit = {},
    onOpenIslamicCalendar: () -> Unit = {},
    // F. Notifications & Smart Alarms
    onSetMasterAlerts: (Boolean) -> Unit,
    onSetReminderMinutes: (Int) -> Unit,
    onSetAlarmMode: (PrayerAlarmMode) -> Unit = {},
    onSetCustomAdhanUri: (String, String) -> Unit = { _, _ -> },
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetVibrateEnabled: (Boolean) -> Unit,
    onSetPrayerEnabled: (PrayerKey, Boolean) -> Unit,
    onAdjustPrayerOffset: (PrayerKey, Int) -> Unit,
    onSetDailyQuranReminder: (Boolean) -> Unit = {},
    onSetDailyDuaReminder: (Boolean) -> Unit = {},
    onSetIslamicEventsNotification: (Boolean) -> Unit = {},
    onSetWiladatNotifications: (Boolean) -> Unit = {},
    onSetShahadatNotifications: (Boolean) -> Unit = {},
    onSetShuhadaKarbalaNotifications: (Boolean) -> Unit = {},
    onSetEventNotifyOnDay: (Boolean) -> Unit = {},
    onSetEventNotify1DayBefore: (Boolean) -> Unit = {},
    onSetEventNotify3DaysBefore: (Boolean) -> Unit = {},
    onSetEventNotify7DaysBefore: (Boolean) -> Unit = {},
    onSetEventNotificationLanguage: (String) -> Unit = {},
    onSetCustomNotificationTime: (Int, Int) -> Unit = { _, _ -> },
    onResetNotificationSettings: () -> Unit = {},
    onSendDemoTestAlert: () -> Boolean = { false },
    onSendTestAlert: () -> Unit,
    onSendTestWiladatAlert: () -> Unit = {},
    onSendTestShahadatAlert: () -> Unit = {},
    // G. Backup Export & Import
    onExportBackupJson: suspend () -> String = { "{}" },
    onImportBackupJson: suspend (String) -> Boolean = { false },
    // H. AI Content Completion System
    aiDashboardState: AiDashboardState = AiDashboardState(),
    onOpenAiContentManager: () -> Unit = {},
    onUpdateAiSettings: ((AiContentSettings) -> AiContentSettings) -> Unit = {},
    onPauseAiProcessing: () -> Unit = {},
    onResumeAiProcessing: () -> Unit = {},
    onRetryFailedAiItems: () -> Unit = {}
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val prefs = uiState.preferences
    val prayerSettings = prefs.prayerSettings
    val summary = uiState.prayerSummary
    val isUrduUi = prefs.appLanguage == "ur"

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonHeaderColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val dividerColor = if (isDark) Color(0xFF1F1F1F) else Color(0xFFDADADA)
    val cardBgColor = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val cardBorderColor = if (isDark) Color(0xFF242424) else Color(0xFFE2E2E2)
    val listState = rememberLazyListState()
    val activeSectionIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }

    // Dialog states
    var showCityPickerDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupJsonText by remember { mutableStateOf("") }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf<String?>(null) }
    var showAiAdditionsReportDialog by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var cacheClearedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cacheBytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            calculateCacheBytes(context.cacheDir)
        }
    }


    // Page Transition Interactive Preview state
    var pendingTransitionStyle by remember(prefs.pageTransitionStyle) {
        mutableStateOf(prefs.pageTransitionStyle)
    }
    var previewCardFront by remember { mutableStateOf(true) }
    val previewOffsetAnim = remember { Animatable(0f) }
    var transitionAppliedBanner by remember { mutableStateOf(false) }

    fun triggerTransitionPreview(style: PageTransitionStyle = pendingTransitionStyle) {
        scope.launch {
            previewOffsetAnim.stop()
            if (style == PageTransitionStyle.NONE) {
                previewOffsetAnim.snapTo(0f)
                previewCardFront = !previewCardFront
                return@launch
            }
            val dur = prefs.pageTransitionDurationMs.coerceIn(100, 1000)
            previewOffsetAnim.snapTo(0f)
            previewOffsetAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing)
            )
            previewCardFront = !previewCardFront
            previewOffsetAnim.snapTo(0f)
        }
    }

    var pendingNotificationAction by remember { mutableStateOf<String?>(null) }
    var showNotificationPermissionDeniedDialog by remember { mutableStateOf(false) }

    fun executeNotificationAction(action: String) {
        if (!PrayerNotificationHelper.areSystemNotificationsEnabled(context)) {
            showNotificationPermissionDeniedDialog = true
            return
        }
        when (action) {
            "MASTER_ENABLE" -> onSetMasterAlerts(true)
            "DEMO_TEST" -> {
                val sent = onSendDemoTestAlert() || PrayerNotificationHelper.sendDemoTestNotification(
                    context = context,
                    soundEnabled = prayerSettings.soundEnabled,
                    vibrateEnabled = prayerSettings.vibrateEnabled
                )
                if (sent) {
                    Toast.makeText(
                        context,
                        "ڈیمو ٹیسٹ نوٹیفکیشن موبائل نوٹیفکیشن پینل میں بھیج دیا گیا ہے",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    showNotificationPermissionDeniedDialog = true
                }
            }
            "PRAYER_TEST" -> {
                onSendTestAlert()
                Toast.makeText(
                    context,
                    "نماز الارم ٹیسٹ نوٹیفکیشن پینل میں بھیج دیا گیا ہے",
                    Toast.LENGTH_SHORT
                ).show()
            }
            "WILADAT_TEST" -> {
                onSendTestWiladatAlert()
                Toast.makeText(
                    context,
                    "ولادت ٹیسٹ نوٹیفکیشن پینل میں بھیج دیا گیا ہے",
                    Toast.LENGTH_SHORT
                ).show()
            }
            "SHAHADAT_TEST" -> {
                onSendTestShahadatAlert()
                Toast.makeText(
                    context,
                    "شہادت ٹیسٹ نوٹیفکیشن پینل میں بھیج دیا گیا ہے",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            when (action) {
                "DEMO_TEST", "PRAYER_TEST", "WILADAT_TEST", "SHAHADAT_TEST" -> {
                    onSetMasterAlerts(true)
                    executeNotificationAction(action)
                }
                else -> onSetMasterAlerts(true)
            }
        } else {
            if (action == "MASTER_ENABLE") {
                onSetMasterAlerts(false)
            }
            showNotificationPermissionDeniedDialog = true
            Toast.makeText(
                context,
                "نوٹیفکیشن کی اجازت نہیں دی گئی۔ براہِ کرم اینڈرائیڈ سیٹنگز سے نوٹیفکیشن آن کریں۔",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun requestOrRunNotificationAction(action: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PrayerNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!PrayerNotificationHelper.areSystemNotificationsEnabled(context)) {
            showNotificationPermissionDeniedDialog = true
        } else {
            executeNotificationAction(action)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onSetUseGpsLocation(true)
            DeviceLocationHelper.fetchAndResolveLocation(
                context = context,
                scope = scope,
                onLocationResolved = onUpdateGpsLocation
            )
        }
    }

    var isPreviewPlaying by remember { mutableStateOf(false) }
    var previewMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                previewMediaPlayer?.stop()
                previewMediaPlayer?.release()
            }
            previewMediaPlayer = null
            isPreviewPlaying = false
        }
    }

    val adhanAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val fileName = resolveAudioFileName(context, uri.toString())
            onSetCustomAdhanUri(uri.toString(), fileName)
            onSetAlarmMode(PrayerAlarmMode.CUSTOM_SOUND)
            Toast.makeText(context, "منتخب شدہ آڈیو محفوظ ہو گئی: $fileName", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Minimalist White-Paper Header matching Quran / Dua / Ziyarat screens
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
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "اعدادات",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonHeaderColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Settings",
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Full-width crimson line below header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0xFFD32F2F))
        )

        // Fast Quick-Jump Category Bar for instant responsive navigation across all 8 sections
        val quickJumpTabs = remember(isUrduUi) {
            if (isUrduUi) {
                listOf("تھیم", "فونٹس", "قرآن", "دعائیں", "مقام", "الارم", "بیک اپ", "معلومات")
            } else {
                listOf("Appearance", "Fonts", "Quran", "Duas", "Location", "Alerts", "Backup", "About")
            }
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) Color(0xFF000000) else Color(0xFFFAFAFA))
                .testTag("settings_quick_jump_bar"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(quickJumpTabs, key = { idx, _ -> "qjump_$idx" }) { idx, label ->
                val isSelected = activeSectionIndex == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) crimsonHeaderColor else cardBgColor,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) crimsonHeaderColor else cardBorderColor
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            scope.launch { listState.animateScrollToItem(idx) }
                        }
                        .testTag("settings_quick_jump_$idx")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // =========================================================================
            // OFFLINE ISLAMIC LIBRARY & AI ADDITIONS REPORT (ZERO-CONFIGURATION)
            // =========================================================================
            item(key = "section_offline_library_updates") {
                val aiSettings = aiDashboardState.settings
                val emeraldColor = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B5E20)
                val goldColor = if (isDark) Color(0xFFFFD54F) else Color(0xFFB8860B)

                SettingsCategoryCard(
                    icon = Icons.Default.AutoAwesome,
                    titleEn = "Offline Library & Additions Report",
                    titleUr = "آف لائن لائبریری اور نئے تراجم کی رپورٹ",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUrduUi) "اردو تراجم اور تفسیر خودکار اپ ڈیٹ" else "Automatic Offline Urdu & Tafseer Library",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    aiDashboardState.totalItems == 0 ->
                                        "Scanning bundled Quran, Duas & Ziyarats to detect missing Urdu content."
                                    aiDashboardState.pendingCount == 0 ->
                                        "All detected Duas, Ziyarats & Quran content are updated offline."
                                    else ->
                                        "${aiDashboardState.activeStageLabel} • ${aiDashboardState.estimatedRemainingLabel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${aiDashboardState.globalCompletionPercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = crimsonHeaderColor
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (aiDashboardState.globalCompletionPercent / 100f).coerceIn(0f, 1f) },
                        color = crimsonHeaderColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    // Top Summary Counters: Total Added, Added Today, Remaining
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibraryStatChip(
                            label = if (isUrduUi) "کل نئے شامل" else "AI Added",
                            value = "${aiDashboardState.totalNewlyAddedCount}",
                            accent = emeraldColor,
                            modifier = Modifier.weight(1f)
                        )
                        LibraryStatChip(
                            label = if (isUrduUi) "آج شامل" else "Added Today",
                            value = "+${aiDashboardState.newlyAddedTodayCount}",
                            accent = goldColor,
                            modifier = Modifier.weight(1f)
                        )
                        LibraryStatChip(
                            label = if (isUrduUi) "باقی" else "Remaining",
                            value = "${aiDashboardState.pendingCount}",
                            accent = crimsonHeaderColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // Per-Category Breakdown (Duas, Ziyarats, Quran Translation, Quran Tafseer, Topics, Events)
                    Text(
                        text = if (isUrduUi) "زمرہ وار مکمل اور نئے شامل کردہ مواد کی رپورٹ" else "Category-Wise Completion & New Additions",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = crimsonHeaderColor
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LibraryCategoryReportRow(
                            titleEn = "Duas (دعائیں)",
                            progress = aiDashboardState.duasProgress,
                            newlyAddedNote = if (aiDashboardState.newlyAddedDuasCount > 0) {
                                "+${aiDashboardState.newlyAddedDuasCount} added (${aiDashboardState.newlyAddedUniqueDuasCount} Dua${if (aiDashboardState.newlyAddedUniqueDuasCount == 1) "" else "s"})"
                            } else null,
                            accentColor = crimsonHeaderColor,
                            addedColor = emeraldColor
                        )
                        LibraryCategoryReportRow(
                            titleEn = "Ziyarat (زیارات)",
                            progress = aiDashboardState.ziaratProgress,
                            newlyAddedNote = if (aiDashboardState.newlyAddedZiaratCount > 0) {
                                "+${aiDashboardState.newlyAddedZiaratCount} added (${aiDashboardState.newlyAddedUniqueZiaratCount} Ziyarat)"
                            } else null,
                            accentColor = crimsonHeaderColor,
                            addedColor = emeraldColor
                        )
                        LibraryCategoryReportRow(
                            titleEn = "Quran Urdu Translation (قرآن ترجمہ)",
                            progress = aiDashboardState.quranTranslationProgress,
                            newlyAddedNote = if (aiDashboardState.newlyAddedQuranTranslationsCount > 0) {
                                "+${aiDashboardState.newlyAddedQuranTranslationsCount} Ayahs added"
                            } else null,
                            accentColor = emeraldColor,
                            addedColor = emeraldColor
                        )
                        LibraryCategoryReportRow(
                            titleEn = "Quran Urdu Tafseer (تفسیرِ قرآن)",
                            progress = aiDashboardState.quranTafseerProgress,
                            newlyAddedNote = if (aiDashboardState.newlyAddedQuranTafseerCount > 0) {
                                "+${aiDashboardState.newlyAddedQuranTafseerCount} Tafseer added"
                            } else null,
                            accentColor = goldColor,
                            addedColor = emeraldColor
                        )
                        if (aiDashboardState.quranExplanationProgress.total > 0) {
                            LibraryCategoryReportRow(
                                titleEn = "Quran Topics & Explanations",
                                progress = aiDashboardState.quranExplanationProgress,
                                newlyAddedNote = null,
                                accentColor = goldColor,
                                addedColor = emeraldColor
                            )
                        }
                        LibraryCategoryReportRow(
                            titleEn = "Masoomeen & Events (معصومین و واقعات)",
                            progress = aiDashboardState.otherIslamicProgress,
                            newlyAddedNote = if (aiDashboardState.newlyAddedOtherCount > 0) {
                                "+${aiDashboardState.newlyAddedOtherCount} added"
                            } else null,
                            accentColor = crimsonHeaderColor,
                            addedColor = emeraldColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // Recent Newly Added Preview + Full Report Button
                    Text(
                        text = if (isUrduUi) "حالیہ نئے شامل کردہ تراجم" else "Recently Translated & Added Offline",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (aiDashboardState.recentCompleted.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = crimsonHeaderColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isUrduUi) {
                                        "انٹرنیٹ دستیاب ہونے پر نئے شامل ہونے والے دعا، زیارت اور قرآن کے اردو تراجم یہاں خودکار نظر آئیں گے۔"
                                    } else {
                                        "Newly translated Duas, Ziyarats, and Quran items will appear here automatically as background sync adds them offline."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            aiDashboardState.recentCompleted.take(3).forEach { completedItem ->
                                RecentAddedSummaryRow(
                                    item = completedItem,
                                    emeraldColor = emeraldColor
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showAiAdditionsReportDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_ai_additions_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = crimsonHeaderColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUrduUi) {
                                "نئے شامل تراجم کی مکمل رپورٹ (${aiDashboardState.totalNewlyAddedCount})"
                            } else {
                                "View Full New Additions Report (${aiDashboardState.totalNewlyAddedCount})"
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = crimsonHeaderColor
                        )
                    }

                    SettingsToggleRow(
                        title = if (isUrduUi) "صرف وائی فائی پر لائبریری اپ ڈیٹ کریں" else "Download Library Updates on Wi-Fi Only",
                        subtitle = if (isUrduUi) "موبائل ڈیٹا بچانے کے لیے صرف وائی فائی استعمال کریں" else "Save mobile data by syncing offline updates only on Wi-Fi",
                        checked = aiSettings.wifiOnly,
                        onCheckedChange = { wifi -> onUpdateAiSettings { it.copy(wifiOnly = wifi) } },
                        testTag = "offline_library_wifi_only_switch"
                    )
                }
            }

            // =========================================================================
            // A. APPEARANCE & PAGE TRANSITION ANIMATION
            // =========================================================================
            item(key = "section_appearance") {
                SettingsCategoryCard(
                    icon = Icons.Default.Palette,
                    titleEn = "A. Appearance",
                    titleUr = "ظاہری شکل و تھیم",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    Text(
                        text = if (isUrduUi) "تھیم موڈ" else "Theme Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.LIGHT,
                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                            label = { Text(if (isUrduUi) "لائٹ" else "Light Mode") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_light_chip")
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.DARK,
                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                            label = { Text(if (isUrduUi) "ڈارک" else "Dark Mode") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_dark_chip")
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.SYSTEM,
                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                            label = { Text(if (isUrduUi) "سسٹم" else "System") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_system_chip")
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    Text(
                        text = if (isUrduUi) "نمایاں رنگ (Accent Color)" else "Accent Color Selection",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    val accentOptions = listOf(
                        Triple("auto", "Auto", Color(0xFF1A73E8)),
                        Triple("crimson", "Crimson", Color(0xFFC61C1C)),
                        Triple("emerald", "Emerald", Color(0xFF0F5C3A)),
                        Triple("gold", "Gold", Color(0xFFA67C1E)),
                        Triple("maroon", "Maroon", Color(0xFF7B1113))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        accentOptions.forEach { (key, label, swatchColor) ->
                            val selected = prefs.accentColorKey == key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetAccentColorKey(key) }
                                    .padding(vertical = 6.dp)
                                    .testTag("accent_color_$key")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = label,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    var localFontScale by remember(prefs.interfaceFontScale) {
                        mutableFloatStateOf(prefs.interfaceFontScale.coerceIn(0.85f, 1.25f))
                    }
                    val scalePercent = (localFontScale * 100).toInt()
                    Text(
                        text = if (isUrduUi) {
                            "انٹرفیس فونٹ سائز: $scalePercent%"
                        } else {
                            "Interface Font Size: $scalePercent%"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = localFontScale,
                        onValueChange = { localFontScale = it },
                        onValueChangeFinished = { onSetInterfaceFontScale(localFontScale) },
                        valueRange = 0.85f..1.25f,
                        modifier = Modifier.testTag("interface_font_scale_slider")
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // HOMEPAGE LAYOUT SELECTION SUBSECTION
                    Text(
                        text = if (isUrduUi) "ہوم پیج لے آؤٹ (Homepage Layout)" else "Homepage Layout",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = crimsonHeaderColor
                    )
                    Text(
                        text = if (isUrduUi) {
                            "ہوم اسکرین کا ڈیزائن منتخب کریں — تبدیلی فوراً نافذ ہو جائے گی"
                        } else {
                            "Select your preferred Homepage design — applies immediately"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomepageLayoutStyle.entries.forEach { layoutOption ->
                            val isSelected = prefs.homepageLayoutStyle == layoutOption
                            val tag = when (layoutOption) {
                                HomepageLayoutStyle.SLIDING_PAPER -> "homepage_layout_sliding_paper"
                                HomepageLayoutStyle.CLASSIC_ISLAMIC -> "homepage_layout_classic_islamic"
                            }
                            Surface(
                                onClick = { onSetHomepageLayoutStyle(layoutOption) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    crimsonHeaderColor.copy(alpha = 0.08f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) crimsonHeaderColor else cardBorderColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tag)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Mini visual preview of each layout
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFD8D0C5), RoundedCornerShape(8.dp))
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (layoutOption == HomepageLayoutStyle.SLIDING_PAPER) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFFF6E7C1),
                                                border = BorderStroke(1.dp, Color(0xFFB38840)),
                                                modifier = Modifier
                                                    .fillMaxWidth(0.76f)
                                                    .height(44.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "قرآن",
                                                        fontFamily = JameelNooriNastaliqFontFamily,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF2B1504)
                                                    )
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                repeat(3) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        repeat(3) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .fillMaxSize()
                                                                    .clip(RoundedCornerShape(3.dp))
                                                                    .background(Color.White)
                                                                    .border(
                                                                        width = 1.dp,
                                                                        color = Color(0xFF7B1515),
                                                                        shape = RoundedCornerShape(3.dp)
                                                                    )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = if (isUrduUi) layoutOption.titleUr else layoutOption.titleEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) crimsonHeaderColor else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = layoutOption.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // ROLLING PAGE ANIMATION SUBSECTION (Single Rolling Page System + Off/None)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Animation,
                            contentDescription = null,
                            tint = crimsonHeaderColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (isUrduUi) "ورق گردانی اینیمیشن (Rolling Page Animation)" else "Rolling Page Animation",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = crimsonHeaderColor
                            )
                            Text(
                                text = "Active: ${prefs.pageTransitionStyle.titleEn} (${prefs.pageTransitionDurationMs} ms)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Live Interactive Preview Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, cardBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("page_transition_preview_container")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(106.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val currentPreviewOffset = previewOffsetAnim.value
                                if (kotlin.math.abs(currentPreviewOffset) > 0.001f) {
                                    val incomingFront = !previewCardFront
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (incomingFront) Color(0xFFFDF8EC) else Color(0xFFF6EFE0),
                                        border = BorderStroke(1.5.dp, Color(0xFFB71C1C)),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .fillMaxWidth(0.78f)
                                            .height(92.dp)
                                            .zIndex(resolveIncomingZIndex(pendingTransitionStyle, currentPreviewOffset))
                                            .parchmentIncomingPageTransition(
                                                style = pendingTransitionStyle,
                                                turnOffset = currentPreviewOffset
                                            )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = if (incomingFront) "قرآن • دُعاء" else "زِيارَت • نَماز",
                                                fontFamily = ScheherazadeNewFontFamily,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF9E0B0F)
                                            )
                                            Text(
                                                text = "${pendingTransitionStyle.titleEn} • ${pendingTransitionStyle.titleUr}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF333333)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (previewCardFront) Color(0xFFFDF8EC) else Color(0xFFF6EFE0),
                                    border = BorderStroke(1.5.dp, Color(0xFFB71C1C)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth(0.78f)
                                        .height(92.dp)
                                        .zIndex(resolveOutgoingZIndex(pendingTransitionStyle, currentPreviewOffset))
                                        .parchmentOutgoingPageTransition(
                                            style = pendingTransitionStyle,
                                            turnOffset = currentPreviewOffset
                                        )
                                        .clickable { triggerTransitionPreview(pendingTransitionStyle) }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = if (previewCardFront) "قرآن • دُعاء" else "زِيارَت • نَماز",
                                            fontFamily = ScheherazadeNewFontFamily,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF9E0B0F)
                                        )
                                        Text(
                                            text = "${pendingTransitionStyle.titleEn} • ${pendingTransitionStyle.titleUr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF333333)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { triggerTransitionPreview(pendingTransitionStyle) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("transition_preview_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isUrduUi) "پریویو" else "Preview")
                                }

                                Button(
                                    onClick = {
                                        onSetPageTransitionStyle(pendingTransitionStyle)
                                        transitionAppliedBanner = true
                                        triggerTransitionPreview(pendingTransitionStyle)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("transition_apply_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isUrduUi) "لاگو کریں (Apply)" else "Apply")
                                }
                            }

                            if (transitionAppliedBanner) {
                                Text(
                                    text = "Applied: ${prefs.pageTransitionStyle.titleEn} (${prefs.pageTransitionDurationMs} ms)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = crimsonHeaderColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isUrduUi) "پیپر اینیمیشن موڈ (صرف سلائیڈنگ پیپر لے آؤٹ کے لیے)" else "Paper Animation Mode (for Sliding Paper Layout)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PageTransitionStyle.entries.forEach { style ->
                            val isApplied = prefs.pageTransitionStyle == style
                            val isSelectedForPreview = pendingTransitionStyle == style
                            FilterChip(
                                selected = isSelectedForPreview,
                                onClick = {
                                    pendingTransitionStyle = style
                                    onSetPageTransitionStyle(style)
                                    triggerTransitionPreview(style)
                                },
                                label = {
                                    Text(
                                        text = if (isApplied) "${style.titleEn} ✓" else style.titleEn,
                                        fontSize = 12.sp
                                    )
                                },
                                modifier = Modifier.testTag("transition_style_${style.name.lowercase()}")
                            )
                        }
                    }

                    // Animation Speed Controls: Slow (700ms), Normal (400ms), Fast (200ms) + Custom Slider (100ms-1000ms)
                    var localTransitionMs by remember(prefs.pageTransitionDurationMs) {
                        mutableFloatStateOf(prefs.pageTransitionDurationMs.toFloat().coerceIn(100f, 1000f))
                    }
                    Text(
                        text = if (isUrduUi) {
                            "اینیمیشن کی رفتار: ${localTransitionMs.toInt()} ms"
                        } else {
                            "Animation Speed: ${localTransitionMs.toInt()} ms"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val speedPresets = listOf(
                            "Slow (700ms)" to 700,
                            "Normal (400ms)" to 400,
                            "Fast (200ms)" to 200
                        )
                        speedPresets.forEach { (label, ms) ->
                            FilterChip(
                                selected = prefs.pageTransitionDurationMs == ms,
                                onClick = {
                                    localTransitionMs = ms.toFloat()
                                    onSetPageTransitionDurationMs(ms)
                                    triggerTransitionPreview(pendingTransitionStyle)
                                },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("transition_speed_$ms")
                            )
                        }
                    }
                    Slider(
                        value = localTransitionMs,
                        onValueChange = { localTransitionMs = it },
                        onValueChangeFinished = { onSetPageTransitionDurationMs(localTransitionMs.toInt()) },
                        valueRange = 100f..1000f,
                        modifier = Modifier.testTag("transition_speed_slider")
                    )
                }
            }

            // =========================================================================
            // B. LANGUAGE & TYPOGRAPHY
            // =========================================================================
            item(key = "section_language_typography") {
                SettingsCategoryCard(
                    icon = Icons.Default.Language,
                    titleEn = "B. Language & Typography",
                    titleUr = "زبان اور خطاطی (فونٹس)",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    Text(
                        text = if (isUrduUi) "ایپلی کیشن کی زبان" else "Application Language",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = prefs.appLanguage == "en",
                            onClick = { onSetAppLanguage("en") },
                            label = { Text("English") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_lang_en")
                        )
                        FilterChip(
                            selected = prefs.appLanguage == "ur",
                            onClick = { onSetAppLanguage("ur") },
                            label = { Text("اردو (Urdu)", fontFamily = JameelNooriNastaliqFontFamily) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_lang_ur")
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Arabic Font Selection",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Scheherazade New (Active • Offline Bundled)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "بِسْمِ اللّٰهِ",
                            fontFamily = ScheherazadeNewFontFamily,
                            fontSize = 22.sp,
                            color = crimsonHeaderColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Urdu Font Selection",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Jameel Noori Nastaleeq (Active • Offline Bundled)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "نستعلیق",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 22.sp,
                            color = crimsonHeaderColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    FontSizeSliderRow(
                        label = "Arabic Font Size: ${prefs.arabicFontSizeSp.toInt()} px",
                        value = prefs.arabicFontSizeSp,
                        onValueChange = onSetArabicFontSize,
                        testTag = "arabic_font_slider"
                    )

                    FontSizeSliderRow(
                        label = "Urdu Font Size: ${prefs.urduFontSizeSp.toInt()} px",
                        value = prefs.urduFontSizeSp,
                        onValueChange = onSetUrduFontSize,
                        testTag = "urdu_font_slider"
                    )

                    FontSizeSliderRow(
                        label = "English Font Size: ${prefs.englishFontSizeSp.toInt()} px",
                        value = prefs.englishFontSizeSp,
                        onValueChange = onSetEnglishFontSize,
                        testTag = "english_font_slider"
                    )
                }
            }

            // =========================================================================
            // C. QURAN PREFERENCES
            // =========================================================================
            item(key = "section_quran_preferences") {
                SettingsCategoryCard(
                    icon = Icons.Default.MenuBook,
                    titleEn = "C. Quran Preferences",
                    titleUr = "قرآنِ کریم کی ترتیبات",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsToggleRow(
                        title = "Show Translation in Quran Reader",
                        subtitle = "Display Urdu / English translation underneath each Ayah",
                        checked = prefs.showQuranTranslation,
                        onCheckedChange = onSetShowQuranTranslation,
                        testTag = "quran_show_translation_switch"
                    )

                    Text(
                        text = "Default Translation Language",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = prefs.defaultTranslationLanguage == "URDU",
                            onClick = { onSetDefaultTranslationLanguage("URDU") },
                            label = { Text("Urdu Only") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prefs.defaultTranslationLanguage == "ENGLISH",
                            onClick = { onSetDefaultTranslationLanguage("ENGLISH") },
                            label = { Text("English Only") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prefs.defaultTranslationLanguage == "BOTH",
                            onClick = { onSetDefaultTranslationLanguage("BOTH") },
                            label = { Text("Both") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SettingsToggleRow(
                        title = "Show Transliteration",
                        subtitle = "Display Roman pronunciation guide under verses",
                        checked = prefs.showTransliteration,
                        onCheckedChange = onSetShowTransliteration,
                        testTag = "quran_show_transliteration_switch"
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    Text(
                        text = if (isUrduUi) "انتخابِ تفسیرِ قرآن (آف لائن)" else "Quran Tafsir Selection (100% Offline)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = crimsonHeaderColor
                    )
                    Text(
                        text = if (isUrduUi) {
                            "قرآنِ مجید کی تلاوت کے دوران جس تفسیر کا مطالعہ کرنا چاہیں اسے منتخب کریں (بغیر انٹرنیٹ کے مکمل آف لائن)"
                        } else {
                            "Choose which classical Shia Tafsir appears under Quran Ayahs (works 100% offline without internet)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuranTafsirSelection.entries.forEach { tafsirOption ->
                            val selected = prefs.selectedQuranTafsir == tafsirOption
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    crimsonHeaderColor.copy(alpha = 0.08f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) crimsonHeaderColor else cardBorderColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSetSelectedQuranTafsir(tafsirOption) }
                                    .testTag("settings_tafsir_${tafsirOption.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tafsirOption.urduTitle,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) crimsonHeaderColor else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = tafsirOption.urduAuthor,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${tafsirOption.englishTitle} • ${tafsirOption.englishAuthor}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = tafsirOption.englishTitle,
                                            tint = crimsonHeaderColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    SettingsToggleRow(
                        title = "Remember Last Read Surah & Ayah",
                        subtitle = "Last read: Surah #${prefs.lastReadSurahNumber}, Ayah #${prefs.lastReadAyahNumber}",
                        checked = prefs.rememberLastReadQuran,
                        onCheckedChange = onSetRememberLastReadQuran,
                        testTag = "quran_remember_last_read_switch"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenSurah(prefs.lastReadSurahNumber) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("resume_last_surah_button")
                        ) {
                            Text("Resume Surah #${prefs.lastReadSurahNumber}")
                        }
                        OutlinedButton(
                            onClick = { showBookmarksDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_bookmarks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bookmarks (${prefs.quranBookmarks.size})")
                        }
                    }
                }
            }

            // =========================================================================
            // D. DUA & ZIYARAT PREFERENCES
            // =========================================================================
            item(key = "section_dua_ziyarat_preferences") {
                SettingsCategoryCard(
                    icon = Icons.Default.Bookmark,
                    titleEn = "D. Dua & Ziyarat Preferences",
                    titleUr = "دعا اور زیارت کی ترتیبات",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    Text(
                        text = "Default Reading Language Tab",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ARABIC" to "عربي", "URDU" to "اردو", "ENGLISH" to "English").forEach { (key, label) ->
                            FilterChip(
                                selected = prefs.defaultDuaLanguage == key,
                                onClick = { onSetDefaultDuaLanguage(key) },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("default_dua_lang_${key.lowercase()}")
                            )
                        }
                    }

                    var localLineSpacing by remember(prefs.lineSpacingMultiplier) {
                        mutableFloatStateOf(prefs.lineSpacingMultiplier.coerceIn(1.4f, 2.4f))
                    }
                    val spacingFormatted = String.format(Locale.US, "%.1fx", localLineSpacing)
                    Text(
                        text = "Line Spacing: $spacingFormatted",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = localLineSpacing,
                        onValueChange = { localLineSpacing = it },
                        onValueChangeFinished = { onSetLineSpacingMultiplier(localLineSpacing) },
                        valueRange = 1.4f..2.4f,
                        modifier = Modifier.testTag("line_spacing_slider")
                    )

                    Text(
                        text = "Arabic / Urdu Text Alignment",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = prefs.textAlignmentPref == "RIGHT",
                            onClick = { onSetTextAlignmentPref("RIGHT") },
                            label = { Text("Right Aligned (Mushaf)") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prefs.textAlignmentPref == "CENTER",
                            onClick = { onSetTextAlignmentPref("CENTER") },
                            label = { Text("Centered") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SettingsToggleRow(
                        title = "Remember Last Reading Position",
                        subtitle = if (prefs.lastReadDuaTitle.isNotBlank()) {
                            "Last read: ${prefs.lastReadDuaTitle}"
                        } else {
                            "Automatically save the last opened Dua or Ziyarat"
                        },
                        checked = prefs.rememberLastReadDua,
                        onCheckedChange = onSetRememberLastReadDua,
                        testTag = "dua_remember_last_read_switch"
                    )

                    if (prefs.lastReadDuaId.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenDuaZiarat(prefs.lastReadDuaId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Resume: ${prefs.lastReadDuaTitle.ifBlank { prefs.lastReadDuaId }}")
                        }
                    }
                }
            }

            // =========================================================================
            // E. LOCATION, PRAYER CALCULATION, SOLAR DISPLAY & ISLAMIC CALENDAR
            // =========================================================================
            item(key = "section_location_calendar") {
                SettingsCategoryCard(
                    icon = Icons.Default.LocationOn,
                    titleEn = "E. Location, Prayer & Islamic Calendar",
                    titleUr = "مقام، اوقاتِ نماز اور اسلامی کیلنڈر",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsToggleRow(
                        title = "Automatic GPS Location Detection",
                        subtitle = "${summary.city.name}, ${summary.city.country} (${String.format(Locale.US, "%.4f, %.4f", summary.city.latitude, summary.city.longitude)}) • ${summary.city.timeZoneId}",
                        checked = prayerSettings.useGpsLocation,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (DeviceLocationHelper.hasLocationPermission(context)) {
                                    onSetUseGpsLocation(true)
                                    DeviceLocationHelper.fetchAndResolveLocation(
                                        context = context,
                                        scope = scope,
                                        onLocationResolved = onUpdateGpsLocation
                                    )
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            } else {
                                onSetUseGpsLocation(false)
                            }
                        },
                        testTag = "auto_gps_location_switch"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCityPickerDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_city_selection_button")
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Select City")
                        }

                        OutlinedButton(
                            onClick = {
                                if (DeviceLocationHelper.hasLocationPermission(context)) {
                                    DeviceLocationHelper.fetchAndResolveLocation(
                                        context = context,
                                        scope = scope,
                                        onLocationResolved = onUpdateGpsLocation
                                    )
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("refresh_gps_button")
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refresh GPS")
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    Text(
                        text = "Shia Ithna Ashari (Ja'fari) Calculation Method",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JafariCalculationMethod.entries.forEach { method ->
                            val selected = prayerSettings.jafariMethod == method
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) crimsonHeaderColor else cardBorderColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetJafariMethod(method) }
                                    .testTag("jafari_method_${method.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = method.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        Text(
                                            text = "Fajr ${method.fajrAngleDeg}° • Maghrib ${method.maghribAngleDeg}° • Isha ${method.ishaAngleDeg}°",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = crimsonHeaderColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // Solar Arc Visualization Preferences
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Solar Arc & Sunrise/Sunset Display",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SettingsToggleRow(
                        title = "Solar Arc Smooth Animation",
                        subtitle = "Animate golden Sun along the dashed arc on the homepage",
                        checked = prayerSettings.solarArcAnimationEnabled,
                        onCheckedChange = onSetSolarArcAnimationEnabled,
                        testTag = "solar_arc_animation_switch"
                    )
                    SettingsToggleRow(
                        title = "Show Sunrise & Sunset Times",
                        subtitle = "Sunrise: ${summary.sunriseFormatted} • Sunset: ${summary.sunsetFormatted}",
                        checked = prayerSettings.showSunriseSunset,
                        onCheckedChange = onSetShowSunriseSunset,
                        testTag = "show_sunrise_sunset_switch"
                    )
                    SettingsToggleRow(
                        title = "Show Live Sun Position",
                        subtitle = "Move Sun dynamically from Sunrise (left, 0.0) to Solar Noon (0.5) to Sunset (right, 1.0)",
                        checked = prayerSettings.showLiveSunPosition,
                        onCheckedChange = onSetShowLiveSunPosition,
                        testTag = "show_live_sun_position_switch"
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // Astronomical Sync & 7-Day Offline Data System
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = crimsonHeaderColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "7-Day Offline Astronomical Data & Sync",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SettingsToggleRow(
                        title = "Automatic Astronomical Sync (When Online)",
                        subtitle = "Pre-fetches 7 days of Sun/Moon rise/set & phases for offline use",
                        checked = prayerSettings.autoAstronomicalSyncEnabled,
                        onCheckedChange = onSetAutoAstronomicalSyncEnabled,
                        testTag = "auto_astro_sync_switch"
                    )

                    val cacheStatus = uiState.cacheStatus
                    val lastSyncFormatted = if (prayerSettings.lastAstronomicalSyncMillis > 0L) {
                        AstronomicalCalculator.formatDateTimeShort(
                            prayerSettings.lastAstronomicalSyncMillis,
                            summary.city.timeZoneId,
                            prayerSettings.use24HourFormat
                        )
                    } else {
                        "Not synced online yet (using local ephemeris)"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(0.8.dp, cardBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Last Sync: $lastSyncFormatted",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Cached Availability: " + if (cacheStatus != null && cacheStatus.cachedDaysCount > 0) {
                                    "${cacheStatus.cachedDaysCount} days (${cacheStatus.oldestDateIso ?: ""} to ${cacheStatus.newestDateIso ?: ""})"
                                } else {
                                    "Offline fallback ready"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "7-Day Offline Status: " + if (cacheStatus?.isOfflineReadyForSevenDays == true) {
                                    "Ready (7 days cached • ${cacheStatus.lastSyncSource})"
                                } else {
                                    "Local Astronomical Fallback (${AstronomicalCalculator.SOURCE_LOCAL_SUNCALC})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = crimsonHeaderColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!uiState.lastSyncMessage.isNullOrBlank()) {
                                Text(
                                    text = uiState.lastSyncMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onSyncAstronomyNow,
                                enabled = !uiState.isSyncingAstronomy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_sync_astro_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.isSyncingAstronomy) "Syncing 7-Day Data..." else "Sync Now")
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // Hijri Date & Adjustment (-2 to +2 days)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Islamic Hijri Date",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${summary.hijriDate}  •  ${summary.hijriDateUrdu}",
                                style = MaterialTheme.typography.bodySmall,
                                color = crimsonHeaderColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Hijri Date Adjustment (Moon Sighting: -2 to +2 days)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(-2, -1, 0, 1, 2).forEach { adj ->
                            val label = when {
                                adj > 0 -> "+$adj d"
                                adj == 0 -> "0 (Auto)"
                                else -> "$adj d"
                            }
                            FilterChip(
                                selected = prayerSettings.hijriDateAdjustmentDays == adj,
                                onClick = { onSetHijriDateAdjustmentDays(adj) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hijri_adj_$adj")
                            )
                        }
                    }

                    Text(
                        text = "Time Format",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !prayerSettings.use24HourFormat,
                            onClick = { onSetUse24HourFormat(false) },
                            label = { Text("12-Hour (AM/PM)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("time_format_12h_chip")
                        )
                        FilterChip(
                            selected = prayerSettings.use24HourFormat,
                            onClick = { onSetUse24HourFormat(true) },
                            label = { Text("24-Hour (HH:mm)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("time_format_24h_chip")
                        )
                    }
                    val sampleMorning = AstronomicalCalculator.formatHourMinute(2, 0, prayerSettings.use24HourFormat)
                    val sampleAfternoon = AstronomicalCalculator.formatHourMinute(14, 0, prayerSettings.use24HourFormat)
                    SettingsToggleRow(
                        title = "24-Hour Clock",
                        subtitle = "Live preview: $sampleMorning • $sampleAfternoon (Current: ${summary.currentLocalTimeFormatted})",
                        checked = prayerSettings.use24HourFormat,
                        onCheckedChange = onSetUse24HourFormat,
                        testTag = "time_format_24h_switch"
                    )

                    Button(
                        onClick = onOpenIslamicCalendar,
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_islamic_calendar_from_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Complete Shia Islamic Calendar")
                    }
                }
            }

            // =========================================================================
            // F. NOTIFICATIONS, SMART ALARMS & SHIA ISLAMIC EVENTS
            // =========================================================================
            item(key = "section_notifications") {
                SettingsCategoryCard(
                    icon = Icons.Default.NotificationsActive,
                    titleEn = "F. Smart Prayer Alarms & Islamic Events",
                    titleUr = "نماز الارم اور اسلامی مواقع کی اطلاعات",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsToggleRow(
                        title = "Master Prayer & Reminder Alerts",
                        subtitle = "Enable offline exact-time prayer alarms & daily reminders",
                        checked = prayerSettings.masterEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled) {
                                requestOrRunNotificationAction("MASTER_ENABLE")
                            } else {
                                onSetMasterAlerts(false)
                            }
                        },
                        testTag = "master_alerts_switch"
                    )

                    // Alarm Mode Selector: Full Adhan, Notification Only, Silent, Custom Sound
                    Text(
                        text = "Prayer Alarm Sound / Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerAlarmMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prayerSettings.alarmMode == mode,
                                onClick = { onSetAlarmMode(mode) },
                                label = { Text(mode.label, fontSize = 12.sp) },
                                modifier = Modifier.testTag("alarm_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    // Dedicated Section: Namaz Alarm Sound (نماز الارم ساؤنڈ)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("namaz_alarm_sound_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "نماز الارم ساؤنڈ",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Namaz Alarm Sound",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // 1. منتخب شدہ آڈیو کا نام (Selected Audio Filename — resolved off main thread)
                            var resolvedFileName by remember(prayerSettings.customAdhanUri, prayerSettings.customAdhanTitle) {
                                mutableStateOf(prayerSettings.customAdhanTitle)
                            }
                            LaunchedEffect(prayerSettings.customAdhanUri, prayerSettings.customAdhanTitle) {
                                resolvedFileName = if (prayerSettings.customAdhanTitle.isNotBlank()) {
                                    prayerSettings.customAdhanTitle
                                } else if (prayerSettings.customAdhanUri.isNotBlank()) {
                                    withContext(Dispatchers.IO) {
                                        resolveAudioFileName(context, prayerSettings.customAdhanUri)
                                    }
                                } else {
                                    ""
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "منتخب شدہ آڈیو کا نام:",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (resolvedFileName.isNotBlank()) Icons.Default.Check else Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (resolvedFileName.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (resolvedFileName.isNotBlank()) {
                                                resolvedFileName
                                            } else {
                                                "ڈیفالٹ سسٹم الارم ساؤنڈ (Default System Sound)"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (resolvedFileName.isNotBlank()) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            modifier = Modifier.testTag("selected_audio_filename_text")
                                        )
                                    }
                                }
                            }

                            // 2. Action Buttons: اپنی آڈیو منتخب کریں & Preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        adhanAudioPickerLauncher.launch(
                                            arrayOf("audio/*", "application/ogg")
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(44.dp)
                                        .testTag("select_custom_audio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "اپنی آڈیو منتخب کریں",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (isPreviewPlaying) {
                                            runCatching {
                                                previewMediaPlayer?.stop()
                                                previewMediaPlayer?.release()
                                            }
                                            previewMediaPlayer = null
                                            isPreviewPlaying = false
                                        } else {
                                            try {
                                                val targetUri = if (prayerSettings.customAdhanUri.isNotBlank()) {
                                                    Uri.parse(prayerSettings.customAdhanUri)
                                                } else {
                                                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                                }
                                                if (targetUri != null) {
                                                    val mp = MediaPlayer().apply {
                                                        setDataSource(context, targetUri)
                                                        setAudioAttributes(
                                                            AudioAttributes.Builder()
                                                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                                                .setUsage(AudioAttributes.USAGE_ALARM)
                                                                .build()
                                                        )
                                                        setOnCompletionListener {
                                                            isPreviewPlaying = false
                                                            previewMediaPlayer = null
                                                        }
                                                        setOnErrorListener { _, _, _ ->
                                                            isPreviewPlaying = false
                                                            previewMediaPlayer = null
                                                            Toast.makeText(context, "آڈیو چلانے میں ناکامی۔ فائل دستیاب نہیں ہے۔", Toast.LENGTH_SHORT).show()
                                                            true
                                                        }
                                                        prepare()
                                                        start()
                                                    }
                                                    previewMediaPlayer = mp
                                                    isPreviewPlaying = true
                                                } else {
                                                    Toast.makeText(context, "کوئی الارم آواز دستیاب نہیں ہے۔", Toast.LENGTH_SHORT).show()
                                                }
                                            } catch (e: Exception) {
                                                isPreviewPlaying = false
                                                previewMediaPlayer = null
                                                Toast.makeText(context, "آڈیو چلانے میں خرابی: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(44.dp)
                                        .testTag("preview_audio_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isPreviewPlaying) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isPreviewPlaying) "روکیں (Stop)" else "آڈیو سن کر چیک کریں",
                                        fontFamily = if (isPreviewPlaying) FontFamily.Default else JameelNooriNastaliqFontFamily,
                                        fontSize = if (isPreviewPlaying) 13.sp else 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // 3. Default Sound پر واپس جائیں (Reset to Default)
                            if (prayerSettings.customAdhanUri.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        if (isPreviewPlaying) {
                                            runCatching {
                                                previewMediaPlayer?.stop()
                                                previewMediaPlayer?.release()
                                            }
                                            previewMediaPlayer = null
                                            isPreviewPlaying = false
                                        }
                                        onSetCustomAdhanUri("", "")
                                        onSetAlarmMode(PrayerAlarmMode.ADHAN_ALARM)
                                        Toast.makeText(context, "ڈیفالٹ الارم ساؤنڈ بحال کر دیا گیا", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reset_default_audio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Default Sound پر واپس جائیں",
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Pre-Prayer Advance Reminder",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = prayerSettings.reminderMinutesBefore == mins,
                                onClick = { onSetReminderMinutes(mins) },
                                label = { Text(if (mins == 0) "On Time" else "$mins m", fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reminder_chip_$mins")
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = "Notification Sound",
                        subtitle = "Play alert tone when notifications arrive",
                        checked = prayerSettings.soundEnabled,
                        onCheckedChange = onSetSoundEnabled,
                        testTag = "sound_switch"
                    )

                    SettingsToggleRow(
                        title = "Vibration",
                        subtitle = "Vibrate device on prayer and event alerts",
                        checked = prayerSettings.vibrateEnabled,
                        onCheckedChange = onSetVibrateEnabled,
                        testTag = "vibrate_switch"
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    Text(
                        text = "Individual Prayer & Sunrise Alarms & Minute Offsets",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    summary.allScheduleItems.forEach { prayer ->
                        val offset = prayerSettings.offsetFor(prayer.key)
                        val enabled = prayerSettings.isPrayerEnabled(prayer.key)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = prayer.key.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = prayer.key.arabicName,
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 16.sp,
                                        color = crimsonHeaderColor
                                    )
                                }
                                Text(
                                    text = "${prayer.formattedTime}  (Offset: ${if (offset >= 0) "+$offset" else "$offset"} min)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onAdjustPrayerOffset(prayer.key, -1) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease offset", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onAdjustPrayerOffset(prayer.key, 1) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase offset", modifier = Modifier.size(16.dp))
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onSetPrayerEnabled(prayer.key, it) },
                                    modifier = Modifier.testTag("prayer_switch_${prayer.key.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    // SHIA ISLAMIC EVENTS & MASUMEEN NOTIFICATIONS
                    Text(
                        text = "Shia Islamic Events & 14 Masumeen (ع) Notifications",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = crimsonHeaderColor
                    )

                    SettingsToggleRow(
                        title = "Enable All Islamic Event Notifications",
                        subtitle = "Master switch for Wiladat, Shahadat, and Karbala occasions",
                        checked = prayerSettings.islamicEventsNotificationEnabled,
                        onCheckedChange = onSetIslamicEventsNotification,
                        testTag = "islamic_events_reminder_switch"
                    )

                    SettingsToggleRow(
                        title = "Wiladat (Birth Anniversary) Notifications",
                        subtitle = "Joyful greetings on Wiladat of 14 Masumeen (ع) & Ahlul Bayt (ع)",
                        checked = prayerSettings.wiladatNotificationsEnabled,
                        onCheckedChange = onSetWiladatNotifications,
                        testTag = "wiladat_notifications_switch"
                    )

                    SettingsToggleRow(
                        title = "Shahadat / Wafat Notifications",
                        subtitle = "Respectful condolences on martyrdom dates of Masumeen (ع)",
                        checked = prayerSettings.shahadatNotificationsEnabled,
                        onCheckedChange = onSetShahadatNotifications,
                        testTag = "shahadat_notifications_switch"
                    )

                    SettingsToggleRow(
                        title = "Shuhada-e-Karbala & Ayyam-e-Aza Alerts",
                        subtitle = "Notifications for Hazrat Abbas (ع), Ali Akbar (ع), Ashura & Arbaeen",
                        checked = prayerSettings.shuhadaKarbalaNotificationsEnabled,
                        onCheckedChange = onSetShuhadaKarbalaNotifications,
                        testTag = "karbala_notifications_switch"
                    )

                    Text(
                        text = "Advance Event Reminder Days",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = prayerSettings.eventNotifyOnDay,
                            onClick = { onSetEventNotifyOnDay(!prayerSettings.eventNotifyOnDay) },
                            label = { Text("On Day", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prayerSettings.eventNotify1DayBefore,
                            onClick = { onSetEventNotify1DayBefore(!prayerSettings.eventNotify1DayBefore) },
                            label = { Text("1d Before", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prayerSettings.eventNotify3DaysBefore,
                            onClick = { onSetEventNotify3DaysBefore(!prayerSettings.eventNotify3DaysBefore) },
                            label = { Text("3d Before", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prayerSettings.eventNotify7DaysBefore,
                            onClick = { onSetEventNotify7DaysBefore(!prayerSettings.eventNotify7DaysBefore) },
                            label = { Text("7d Before", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Event Notification Language",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("URDU" to "اردو", "ARABIC" to "عربي", "ENGLISH" to "English").forEach { (langKey, label) ->
                            FilterChip(
                                selected = prayerSettings.eventNotificationLanguage == langKey,
                                onClick = { onSetEventNotificationLanguage(langKey) },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("event_notif_lang_${langKey.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    val customReminderTimeLabel = AstronomicalCalculator.formatHourMinute(
                        prayerSettings.customNotificationHour,
                        prayerSettings.customNotificationMinute,
                        prayerSettings.use24HourFormat
                    )
                    SettingsToggleRow(
                        title = "Daily Quran Recitation Reminder",
                        subtitle = "Scheduled daily at $customReminderTimeLabel",
                        checked = prayerSettings.dailyQuranReminderEnabled,
                        onCheckedChange = onSetDailyQuranReminder,
                        testTag = "daily_quran_reminder_switch"
                    )

                    SettingsToggleRow(
                        title = "Daily Dua & Ziyarat Reminder",
                        subtitle = "Reminder for morning/evening Duas and daily Ziyarat",
                        checked = prayerSettings.dailyDuaReminderEnabled,
                        onCheckedChange = onSetDailyDuaReminder,
                        testTag = "daily_dua_reminder_switch"
                    )

                    Text(
                        text = "Daily Notification Time",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val timePresets = listOf(
                            6 to 0,
                            9 to 0,
                            20 to 0,
                            21 to 30
                        )
                        timePresets.forEach { (h, m) ->
                            val selected = prayerSettings.customNotificationHour == h &&
                                prayerSettings.customNotificationMinute == m
                            val dynamicLabel = AstronomicalCalculator.formatHourMinute(
                                h,
                                m,
                                prayerSettings.use24HourFormat
                            )
                            FilterChip(
                                selected = selected,
                                onClick = { onSetCustomNotificationTime(h, m) },
                                label = { Text(dynamicLabel, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Demo Notification Test Option (ڈیمو نوٹیفکیشن ٹیسٹ)
                    Button(
                        onClick = { requestOrRunNotificationAction("DEMO_TEST") },
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("demo_notification_test_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ڈیمو نوٹیفکیشن ٹیسٹ (Demo Notification Test)",
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Test Buttons for Prayer Alarm, Wiladat Notification, Shahadat Notification, and Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { requestOrRunNotificationAction("WILADAT_TEST") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_wiladat_alert_button")
                        ) {
                            Text("Test Wiladat", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { requestOrRunNotificationAction("SHAHADAT_TEST") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_shahadat_alert_button")
                        ) {
                            Text("Test Shahadat", fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { requestOrRunNotificationAction("PRAYER_TEST") },
                            colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_alert_button")
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Prayer Alarm", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onResetNotificationSettings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_notifications_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset Alerts", fontSize = 12.sp)
                        }
                    }
                }
            }

            // =========================================================================
            // G. DATA & STORAGE
            // =========================================================================
            item(key = "section_data_storage") {
                SettingsCategoryCard(
                    icon = Icons.Default.Storage,
                    titleEn = "G. Data & Storage",
                    titleUr = "ڈیٹا، اسٹوریج اور بیک اپ",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    val surahCount = (uiState.contentState as? ContentState.Ready)?.surahs?.size ?: 114
                    val duaCount = (uiState.contentState as? ContentState.Ready)?.duas?.size ?: 26
                    val ziaratCount = (uiState.contentState as? ContentState.Ready)?.ziarat?.size ?: 34

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Offline Sacred Library",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$surahCount Surahs • $duaCount Duas • $ziaratCount Ziyaraat",
                            style = MaterialTheme.typography.bodySmall,
                            color = crimsonHeaderColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Temporary App Cache",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatFileSize(cacheBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (cacheClearedBanner) {
                        Text(
                            text = "Temporary cache cleared safely. All Quran, Dua, Ziyarat & Calendar data is preserved.",
                            style = MaterialTheme.typography.labelSmall,
                            color = crimsonHeaderColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clearDirectoryContentsSafely(context.cacheDir)
                                cacheBytes = calculateCacheBytes(context.cacheDir)
                                cacheClearedBanner = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Cache")
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    backupJsonText = onExportBackupJson()
                                    backupStatusMessage = null
                                    showBackupDialog = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("backup_restore_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup / Restore")
                        }
                    }
                }
            }

            // =========================================================================
            // H. ABOUT APPLICATION
            // =========================================================================
            item(key = "section_about") {
                SettingsCategoryCard(
                    icon = Icons.Default.Info,
                    titleEn = "H. About Application",
                    titleUr = "ایپلی کیشن کے بارے میں",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsInfoClickRow(
                        title = "About Shia (360 Pro Edition)",
                        subtitle = "100% Offline Shia Ithna Ashari Quran, Dua, Ziyarat & Calendar",
                        onClick = {
                            showAboutDialog = "Shia is a complete offline Shia Ithna Ashari Islamic companion featuring the complete Holy Quran (114 Surahs) with Urdu translation & Tafsir al-Kausar (Allama Mohsin Ali Najafi), authentic Duas & Ziyaraat from Mafatih al-Jinan, Ja'fari Prayer Times with Solar Arc visualization, and a complete 14 Masumeen (ع) & Shuhada-e-Karbala Calendar."
                        }
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
                    var versionTapCount by remember { mutableIntStateOf(0) }
                    SettingsInfoClickRow(
                        title = "Application Version",
                        subtitle = "Version 1.0.0 (Offline Production Build)",
                        onClick = {
                            versionTapCount++
                            if (versionTapCount >= 7 && !aiDashboardState.settings.developerMonitorUnlocked) {
                                onUpdateAiSettings { it.copy(developerMonitorUnlocked = true) }
                                showAboutDialog = "Developer System Monitor unlocked in About Application."
                            } else if (versionTapCount < 5 || aiDashboardState.settings.developerMonitorUnlocked) {
                                showAboutDialog = "Shia v1.0.0\nPlatform: Android (Jetpack Compose • Material 3)\nOffline Database: Bundled & Verified"
                            }
                        }
                    )
                    if (aiDashboardState.settings.developerMonitorUnlocked) {
                        HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
                        SettingsInfoClickRow(
                            title = "Developer: Autonomous AI System Monitor",
                            subtitle = "Admin telemetry, queue progress & scholar review (Zero user setup required)",
                            onClick = onOpenAiContentManager
                        )
                    }
                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
                    SettingsInfoClickRow(
                        title = "Privacy Policy",
                        subtitle = "Zero tracking • Location used strictly on-device for prayer times",
                        onClick = {
                            showAboutDialog = "Privacy Policy:\n• All Quran, Dua, Ziyarat, and Islamic Calendar records are stored 100% offline on your device.\n• GPS coordinates are used strictly on-device to compute accurate Ja'fari prayer times, Sunrise, and Sunset.\n• No personal data is uploaded or shared with third-party servers."
                        }
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
                    SettingsInfoClickRow(
                        title = "Contact & Feedback",
                        subtitle = "Share suggestions or report textual corrections",
                        onClick = {
                            showAboutDialog = "Contact & Feedback:\nThank you for using Shia. For suggestions on translations, Mafatih al-Jinan entries, or regional Hijri calendar adjustments, please reach out via the project repository or feedback channel."
                        }
                    )
                }
            }
        }
    }

    // =========================================================================
    // DIALOGS: MANUAL CITY PICKER, BOOKMARKS, BACKUP/RESTORE, ABOUT INFO
    // =========================================================================
    if (showCityPickerDialog) {
        AlertDialog(
            onDismissRequest = { showCityPickerDialog = false },
            title = { Text("Select City for Prayer Times") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ShiaPrayerTimeCalculator.supportedCities, key = { it.id }) { city ->
                        val isSelected = !prayerSettings.useGpsLocation && city.id == summary.city.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(1.dp, if (isSelected) crimsonHeaderColor else cardBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectCity(city.id)
                                    showCityPickerDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${city.name}, ${city.country}",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = crimsonHeaderColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPickerDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showBookmarksDialog) {
        val sortedBookmarks = remember(prefs.quranBookmarks) {
            prefs.quranBookmarks.toList().sorted()
        }
        AlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            title = { Text("Quran Bookmarks (${sortedBookmarks.size})") },
            text = {
                if (sortedBookmarks.isEmpty()) {
                    Text(
                        text = "No bookmarked Ayahs yet. Tap the bookmark icon next to any Ayah inside the Quran reader to save it here.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(sortedBookmarks, key = { it }) { bookmarkKey ->
                            val parts = bookmarkKey.split(":")
                            val sNum = parts.getOrNull(0)?.toIntOrNull() ?: 1
                            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: 1
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, cardBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showBookmarksDialog = false
                                        onOpenSurah(sNum)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Surah #$sNum • Ayah #$aNum",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { onRemoveQuranBookmark(bookmarkKey) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove bookmark",
                                            tint = crimsonHeaderColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (sortedBookmarks.isNotEmpty()) {
                    TextButton(onClick = onClearAllQuranBookmarks) {
                        Text("Clear All", color = crimsonHeaderColor)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarksDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Export / Import Settings Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Copy this JSON to back up your bookmarks, fonts, prayer offsets, and preferences, or paste a backup JSON below to restore:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = backupJsonText,
                        onValueChange = { backupJsonText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        textStyle = MaterialTheme.typography.bodySmall
                    )
                    if (backupStatusMessage != null) {
                        Text(
                            text = backupStatusMessage!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = crimsonHeaderColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(backupJsonText))
                            backupStatusMessage = "Backup JSON copied to clipboard."
                        }
                    ) {
                        Text("Copy JSON")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onImportBackupJson(backupJsonText)
                                backupStatusMessage = if (ok) {
                                    "Backup restored successfully!"
                                } else {
                                    "Invalid backup JSON format."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showAboutDialog != null) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = null },
            title = { Text("Shia 360 Pro") },
            text = { Text(showAboutDialog!!) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showNotificationPermissionDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationPermissionDeniedDialog = false },
            title = {
                Text(
                    text = "نوٹیفکیشن کی اجازت درکار ہے (Notification Permission Required)",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "موبائل پر نماز الارم اور اسلامی تاریخوں کے نوٹیفکیشنز حاصل کرنے کے لیے اینڈرائیڈ سیٹنگز (Android Settings) میں جا کر اس ایپ کے نوٹیفکیشنز (Notifications) کو آن کرنا ضروری ہے۔",
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Notification permission is currently disabled. Please enable Notification permission for this app in Android Settings so Namaz alarms and Islamic event notifications can be delivered to your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationPermissionDeniedDialog = false
                        runCatching {
                            val settingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                            }
                            context.startActivity(settingsIntent)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor),
                    modifier = Modifier.testTag("open_android_notification_settings_button")
                ) {
                    Text("اینڈرائیڈ سیٹنگز کھولیں (Open Settings)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationPermissionDeniedDialog = false }) {
                    Text("بند کریں (Close)")
                }
            }
        )
    }

    if (showAiAdditionsReportDialog) {
        val emeraldColor = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B5E20)
        var selectedFilter by remember { mutableStateOf("ALL") }
        val filteredAdditions = remember(aiDashboardState.recentCompleted, selectedFilter) {
            when (selectedFilter) {
                "DUA" -> aiDashboardState.recentCompleted.filter { it.category == AiContentCategory.DUA }
                "ZIARAT" -> aiDashboardState.recentCompleted.filter { it.category == AiContentCategory.ZIARAT }
                "QURAN" -> aiDashboardState.recentCompleted.filter {
                    it.category == AiContentCategory.QURAN_TRANSLATION ||
                        it.category == AiContentCategory.QURAN_TAFSEER ||
                        it.category == AiContentCategory.QURAN_EXPLANATION
                }
                "OTHER" -> aiDashboardState.recentCompleted.filter {
                    it.category == AiContentCategory.MASUM_BIO || it.category == AiContentCategory.ISLAMIC_EVENT
                }
                else -> aiDashboardState.recentCompleted
            }
        }

        AlertDialog(
            onDismissRequest = { showAiAdditionsReportDialog = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isUrduUi) "نئے شامل کردہ تراجم کی رپورٹ" else "AI Additions & Offline Report",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Total Added: ${aiDashboardState.totalNewlyAddedCount} • Today: +${aiDashboardState.newlyAddedTodayCount} • Pending: ${aiDashboardState.pendingCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Category Additions Breakdown Pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filters = listOf(
                            "ALL" to "All (${aiDashboardState.totalNewlyAddedCount})",
                            "DUA" to "Duas (${aiDashboardState.newlyAddedDuasCount})",
                            "ZIARAT" to "Ziyarat (${aiDashboardState.newlyAddedZiaratCount})",
                            "QURAN" to "Quran (${aiDashboardState.newlyAddedQuranTranslationsCount + aiDashboardState.newlyAddedQuranTafseerCount})",
                            "OTHER" to "Events (${aiDashboardState.newlyAddedOtherCount})"
                        )
                        filters.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = crimsonHeaderColor.copy(alpha = 0.14f),
                                    selectedLabelColor = crimsonHeaderColor
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)

                    if (filteredAdditions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No newly added offline items in this category yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredAdditions, key = { it.contentId }) { item ->
                                val categoryBadge = when (item.category) {
                                    AiContentCategory.DUA -> "Dua • دعا"
                                    AiContentCategory.ZIARAT -> "Ziyarat • زیارت"
                                    AiContentCategory.QURAN_TRANSLATION -> "Quran Translation • ترجمہ"
                                    AiContentCategory.QURAN_TAFSEER -> "Quran Tafseer • تفسیر"
                                    AiContentCategory.QURAN_EXPLANATION -> "Quran Topic • موضوع"
                                    AiContentCategory.MASUM_BIO -> "Masoomeen (ع)"
                                    AiContentCategory.ISLAMIC_EVENT -> "Islamic Event • واقعہ"
                                    else -> "Offline Content"
                                }
                                val timeText = remember(item.processedAtMillis) {
                                    SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(item.processedAtMillis))
                                }
                                val previewText = item.urduTranslation.ifBlank { item.urduTafseer }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = emeraldColor.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = categoryBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = emeraldColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = item.titleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )

                                        if (item.titleUr.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = item.titleUr,
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = 15.sp,
                                                    color = crimsonHeaderColor,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textAlign = TextAlign.Right
                                                )
                                            }
                                        }

                                        if (previewText.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = previewText,
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = 22.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textAlign = TextAlign.Right
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAiAdditionsReportDialog = false }) {
                    Text(if (isUrduUi) "بند کریں" else "Close")
                }
            }
        )
    }
}

@Composable
private fun LibraryStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.10f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LibraryCategoryReportRow(
    titleEn: String,
    progress: AiCategoryProgress,
    newlyAddedNote: String?,
    accentColor: Color,
    addedColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleEn,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${progress.completed} / ${progress.total} (${progress.percent}%)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
        LinearProgressIndicator(
            progress = { progress.fraction },
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        if (!newlyAddedNote.isNullOrBlank()) {
            Text(
                text = newlyAddedNote,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = addedColor
            )
        }
    }
}

@Composable
private fun RecentAddedSummaryRow(
    item: AiCompletedContentEntity,
    emeraldColor: Color
) {
    val categoryShort = when (item.category) {
        AiContentCategory.DUA -> "Dua"
        AiContentCategory.ZIARAT -> "Ziyarat"
        AiContentCategory.QURAN_TRANSLATION -> "Quran Tr"
        AiContentCategory.QURAN_TAFSEER -> "Tafseer"
        AiContentCategory.QURAN_EXPLANATION -> "Topic"
        AiContentCategory.MASUM_BIO -> "Masoomeen"
        AiContentCategory.ISLAMIC_EVENT -> "Event"
        else -> "Added"
    }
    val timeText = remember(item.processedAtMillis) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(item.processedAtMillis))
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = emeraldColor,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.titleEn,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$categoryShort • $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (item.titleUr.isNotBlank()) {
                Text(
                    text = item.titleUr,
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = emeraldColor,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    icon: ImageVector,
    titleEn: String,
    titleUr: String,
    crimsonColor: Color,
    cardBgColor: Color,
    cardBorderColor: Color,
    content: @Composable () -> Unit
) {
    var expanded by remember(titleEn) { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBgColor,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = crimsonColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = titleEn,
                        fontFamily = FontFamily.Serif,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = titleUr,
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse $titleEn" else "Expand $titleEn",
                        tint = crimsonColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.2.dp)
                            .background(crimsonColor.copy(alpha = 0.35f))
                    )

                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun FontSizeSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    var localValue by remember(value) { mutableFloatStateOf(value.coerceIn(8f, 54f)) }
    val liveLabel = remember(label, localValue) {
        val baseTitle = label.substringBefore(":")
        if (label.contains(":")) "$baseTitle: ${localValue.toInt()} px" else label
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = liveLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            val updated = (localValue - 2f).coerceIn(8f, 54f)
                            localValue = updated
                            onValueChange(updated)
                        }
                ) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            val updated = (localValue + 2f).coerceIn(8f, 54f)
                            localValue = updated
                            onValueChange(updated)
                        }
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
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onValueChange(localValue) },
            valueRange = 8f..54f,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsInfoClickRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun calculateCacheBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.listFiles()?.forEach { file ->
        total += if (file.isDirectory) calculateCacheBytes(file) else file.length()
    }
    return total
}

private fun clearDirectoryContentsSafely(dir: File?) {
    if (dir == null || !dir.exists()) return
    dir.listFiles()?.forEach { file ->
        runCatching {
            if (file.isDirectory) {
                clearDirectoryContentsSafely(file)
            }
            file.delete()
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
