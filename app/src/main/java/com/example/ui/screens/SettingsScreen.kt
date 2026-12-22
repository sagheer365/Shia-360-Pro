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
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.astronomy.AstronomicalCalculator
import com.example.audio.OfflineMisharyReciter
import com.example.audio.TtsVoiceGender
import com.example.data.model.HomepageLayoutStyle
import com.example.data.model.JafariCalculationMethod
import com.example.data.model.PageTransitionStyle
import com.example.data.model.PrayerAlarmMode
import com.example.data.model.PrayerKey
import com.example.data.model.QuranTafsirSelection
import com.example.notifications.AzanAlarmPlaybackService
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.EventAnimationDemoOverlay
import com.example.ui.components.HomepageEventEffect
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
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
    onImportBackupJson: suspend (String) -> Boolean = { false }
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
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var cacheClearedBanner by remember { mutableStateOf(false) }

    val ttsVoiceGender by OfflineMisharyReciter.voiceGenderState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        OfflineMisharyReciter.ensureInitialized(context)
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
    var demoAnimationEffect by remember { mutableStateOf(HomepageEventEffect.NONE) }
    var demoAnimationToken by remember { mutableIntStateOf(0) }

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

    val isAlarmPlaying by AzanAlarmPlaybackService.isPlayingState.collectAsStateWithLifecycle()
    val activeAlarmNotifId by AzanAlarmPlaybackService.activeNotificationIdState.collectAsStateWithLifecycle()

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
            val readable = runCatching {
                context.contentResolver.openInputStream(uri)?.use { true } ?: false
            }.getOrDefault(false)
            if (readable) {
                val fileName = resolveAudioFileName(context, uri.toString())
                onSetCustomAdhanUri(uri.toString(), fileName)
                onSetAlarmMode(PrayerAlarmMode.CUSTOM_SOUND)
                Toast.makeText(context, "منتخب شدہ آڈیو محفوظ ہو گئی: $fileName", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "آڈیو فائل نہیں کھل سکی۔ ڈیفالٹ اذان استعمال ہوگی۔", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AdaptiveScreenBox(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { metrics ->
        val settingsSidePad = adaptiveCenteredHorizontalPadding(
            availableWidth = metrics.maxWidth,
            basePadding = if (metrics.isNarrowPhone) 8.dp else 12.dp,
            maxContentWidth = 840.dp
        )
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Single-Row Header
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .adaptiveMaxWidth(840.dp)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(38.dp)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Settings",
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "•",
                    fontSize = 14.sp,
                    color = crimsonHeaderColor
                )
                Text(
                    text = "اعدادات",
                    fontFamily = JameelNooriNastaliqFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = crimsonHeaderColor
                )
            }
            }
        }

        // Full-width crimson line below header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Color(0xFFD32F2F))
        )

        // Compact Quick-Jump Category Bar
        val quickJumpTabs = remember(isUrduUi) {
            if (isUrduUi) {
                listOf("آواز", "تھیم", "فونٹس", "قرآن و دعا", "مقام و نماز", "الارم", "اسٹوریج")
            } else {
                listOf("TTS", "Theme", "Fonts", "Quran & Dua", "Location", "Alarms", "System")
            }
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) Color(0xFF000000) else Color(0xFFFAFAFA))
                .testTag("settings_quick_jump_bar"),
            contentPadding = PaddingValues(horizontal = settingsSidePad, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_lazy_column"),
            contentPadding = PaddingValues(horizontal = settingsSidePad, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // =========================================================================
            // 0. TTS SPEECH VOICE (COMPACT SINGLE-ROW MALE / FEMALE SELECTOR)
            // =========================================================================
            item(key = "section_tts_voice") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardBgColor,
                    border = BorderStroke(1.dp, cardBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = crimsonHeaderColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = if (isUrduUi) "تلاوت آواز (TTS Voice)" else "TTS Speech Voice",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonHeaderColor
                                )
                                Text(
                                    text = if (ttsVoiceGender == TtsVoiceGender.MALE) "Male (Tartil)" else "Female (Madd Speed)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val isMaleSelected = ttsVoiceGender == TtsVoiceGender.MALE
                            val isFemaleSelected = ttsVoiceGender == TtsVoiceGender.FEMALE

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isMaleSelected) crimsonHeaderColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isMaleSelected) crimsonHeaderColor else cardBorderColor
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        OfflineMisharyReciter.setVoiceGender(context, TtsVoiceGender.MALE)
                                    }
                                    .testTag("settings_tts_male_button")
                            ) {
                                Text(
                                    text = "♂ Male",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMaleSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isFemaleSelected) crimsonHeaderColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isFemaleSelected) crimsonHeaderColor else cardBorderColor
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        OfflineMisharyReciter.setVoiceGender(context, TtsVoiceGender.FEMALE)
                                    }
                                    .testTag("settings_tts_female_button")
                            ) {
                                Text(
                                    text = "♀ Female",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFemaleSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // 1. APPEARANCE, LAYOUT & ANIMATION (COMPACT)
            // =========================================================================
            item(key = "section_appearance") {
                SettingsCategoryCard(
                    icon = Icons.Default.Palette,
                    titleEn = "Appearance & Layout",
                    titleUr = "تھیم اور ہوم لے آؤٹ",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    // Single-row Theme Mode chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val themeModes = listOf(
                            Triple(ThemeMode.AUTO, if (isUrduUi) "خودکار" else "Auto", "theme_auto_chip"),
                            Triple(ThemeMode.SYSTEM, if (isUrduUi) "سسٹم" else "System", "theme_system_chip"),
                            Triple(ThemeMode.LIGHT, if (isUrduUi) "لائٹ" else "Light", "theme_light_chip"),
                            Triple(ThemeMode.DARK, if (isUrduUi) "ڈارک" else "Dark", "theme_dark_chip")
                        )
                        themeModes.forEach { (mode, label, tag) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .testTag(tag)
                            )
                        }
                    }

                    // Compact Single-Row Horizontal Scrollable Accent Color Swatches
                    val accentOptions = listOf(
                        Triple("auto", "Auto", Color(0xFF1A73E8)),
                        Triple("crimson", "Crimson", Color(0xFFC61C1C)),
                        Triple("emerald", "Emerald", Color(0xFF0F9D58)),
                        Triple("cobalt", "Cobalt", Color(0xFF1565C0)),
                        Triple("teal", "Teal", Color(0xFF00796B)),
                        Triple("violet", "Violet", Color(0xFF6A1B9A)),
                        Triple("gold", "Gold", Color(0xFFB8860B)),
                        Triple("orange", "Orange", Color(0xFFE65100)),
                        Triple("maroon", "Maroon", Color(0xFF7B1113)),
                        Triple("sky_light", "Sky", Color(0xFF4FC3F7)),
                        Triple("mint_light", "Mint", Color(0xFF4DD0B8)),
                        Triple("lavender_light", "Lavender", Color(0xFFB39DDB)),
                        Triple("rose_light", "Rose", Color(0xFFF48FB1))
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(accentOptions, key = { it.first }) { (key, label, swatchColor) ->
                            val selected = prefs.accentColorKey == key
                            val checkTint = if (swatchColor.luminance() > 0.55f) Color(0xFF111111) else Color.White
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else swatchColor.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .clickable { onSetAccentColorKey(key) }
                                    .testTag("accent_color_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = label,
                                        tint = checkTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Homepage Layout Selector (2 side-by-side pills)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrduUi) "ہوم ڈیزائن:" else "Home Layout:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        HomepageLayoutStyle.entries.forEach { layoutOption ->
                            val isSelected = prefs.homepageLayoutStyle == layoutOption
                            val tag = when (layoutOption) {
                                HomepageLayoutStyle.SLIDING_PAPER -> "homepage_layout_sliding_paper"
                                HomepageLayoutStyle.CLASSIC_ISLAMIC -> "homepage_layout_classic_islamic"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSetHomepageLayoutStyle(layoutOption) },
                                label = {
                                    Text(
                                        text = if (isUrduUi) layoutOption.titleUr else layoutOption.titleEn,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .testTag(tag)
                            )
                        }
                    }

                    // Compact Page Turn Animation + Speed row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrduUi) "ورق اینیمیشن:" else "Page Turn:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        PageTransitionStyle.entries.forEach { style ->
                            val isSelected = prefs.pageTransitionStyle == style
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    pendingTransitionStyle = style
                                    onSetPageTransitionStyle(style)
                                },
                                label = { Text(style.titleEn, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("transition_style_${style.name.lowercase()}")
                            )
                        }
                        if (prefs.pageTransitionStyle != PageTransitionStyle.NONE) {
                            val speedPresets = listOf("Slow" to 700, "Norm" to 400, "Fast" to 200)
                            speedPresets.forEach { (label, ms) ->
                                FilterChip(
                                    selected = prefs.pageTransitionDurationMs == ms,
                                    onClick = { onSetPageTransitionDurationMs(ms) },
                                    label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("transition_speed_$ms")
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // 2. LANGUAGE & FONTS (COMPACT)
            // =========================================================================
            item(key = "section_language_typography") {
                SettingsCategoryCard(
                    icon = Icons.Default.Language,
                    titleEn = "Language & Font Sizes",
                    titleUr = "زبان اور فونٹ سائز",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrduUi) "ایپ زبان:" else "App Language:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(0.9f)
                        )
                        FilterChip(
                            selected = prefs.appLanguage == "en",
                            onClick = { onSetAppLanguage("en") },
                            label = { Text("English", fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("app_lang_en")
                        )
                        FilterChip(
                            selected = prefs.appLanguage == "ur",
                            onClick = { onSetAppLanguage("ur") },
                            label = { Text("اردو (Urdu)", fontFamily = JameelNooriNastaliqFontFamily, fontSize = 14.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("app_lang_ur")
                        )
                    }

                    FontSizeSliderRow(
                        label = "Arabic Font: ${prefs.arabicFontSizeSp.toInt()} px",
                        value = prefs.arabicFontSizeSp,
                        onValueChange = onSetArabicFontSize,
                        testTag = "arabic_font_slider"
                    )

                    FontSizeSliderRow(
                        label = "Urdu Font: ${prefs.urduFontSizeSp.toInt()} px",
                        value = prefs.urduFontSizeSp,
                        onValueChange = onSetUrduFontSize,
                        testTag = "urdu_font_slider"
                    )

                    FontSizeSliderRow(
                        label = "English Font: ${prefs.englishFontSizeSp.toInt()} px",
                        value = prefs.englishFontSizeSp,
                        onValueChange = onSetEnglishFontSize,
                        testTag = "english_font_slider"
                    )
                }
            }

            // =========================================================================
            // 3. QURAN, DUA & ZIYARAT (MERGED & COMPACT)
            // =========================================================================
            item(key = "section_quran_preferences") {
                SettingsCategoryCard(
                    icon = Icons.Default.MenuBook,
                    titleEn = "Quran, Dua & Ziyarat",
                    titleUr = "قرآن، دعا اور زیارت",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsToggleRow(
                        title = "Show Quran Translation",
                        subtitle = null,
                        checked = prefs.showQuranTranslation,
                        onCheckedChange = onSetShowQuranTranslation,
                        testTag = "quran_show_translation_switch"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Translation:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        listOf("URDU" to "Urdu", "ENGLISH" to "English", "BOTH" to "Both").forEach { (key, label) ->
                            FilterChip(
                                selected = prefs.defaultTranslationLanguage == key,
                                onClick = { onSetDefaultTranslationLanguage(key) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = "Show Roman Transliteration",
                        subtitle = null,
                        checked = prefs.showTransliteration,
                        onCheckedChange = onSetShowTransliteration,
                        testTag = "quran_show_transliteration_switch"
                    )

                    // Compact side-by-side Tafsir selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrduUi) "تفسیر:" else "Tafsir:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        QuranTafsirSelection.entries.forEach { tafsirOption ->
                            val selected = prefs.selectedQuranTafsir == tafsirOption
                            FilterChip(
                                selected = selected,
                                onClick = { onSetSelectedQuranTafsir(tafsirOption) },
                                label = {
                                    Text(
                                        text = tafsirOption.urduTitle,
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 15.sp,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("settings_tafsir_${tafsirOption.name.lowercase()}")
                            )
                        }
                    }

                    // Compact Dua Default Language & Alignment in two compact rows
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dua Tab:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        listOf("ARABIC" to "عربي", "URDU" to "اردو", "ENGLISH" to "English").forEach { (key, label) ->
                            FilterChip(
                                selected = prefs.defaultDuaLanguage == key,
                                onClick = { onSetDefaultDuaLanguage(key) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .testTag("default_dua_lang_${key.lowercase()}")
                            )
                        }
                    }

                    // Resume & Bookmarks row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenSurah(prefs.lastReadSurahNumber) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("resume_last_surah_button")
                        ) {
                            Text("Resume Surah #${prefs.lastReadSurahNumber}", fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showBookmarksDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("manage_bookmarks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bookmarks (${prefs.quranBookmarks.size})", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }

            // =========================================================================
            // 4. LOCATION, PRAYER CALCULATION & CALENDAR (COMPACT)
            // =========================================================================
            item(key = "section_location_calendar") {
                SettingsCategoryCard(
                    icon = Icons.Default.LocationOn,
                    titleEn = "Location, Prayer & Hijri",
                    titleUr = "مقام، اوقاتِ نماز اور ہجری",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsToggleRow(
                        title = "Auto GPS (${summary.city.name}, ${summary.city.country})",
                        subtitle = null,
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCityPickerDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("manual_city_selection_button")
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Select City", fontSize = 11.sp)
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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("refresh_gps_button")
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refresh GPS", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = onOpenIslamicCalendar,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("open_islamic_calendar_from_settings")
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Calendar", fontSize = 11.sp)
                        }
                    }

                    // Compact Ja'fari Method chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ja'fari:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        JafariCalculationMethod.entries.forEach { method ->
                            val selected = prayerSettings.jafariMethod == method
                            val shortTitle = if (method == JafariCalculationMethod.LEVA_QUM) "Qum (16°/4°)" else "Tehran (17.7°/4.5°)"
                            FilterChip(
                                selected = selected,
                                onClick = { onSetJafariMethod(method) },
                                label = { Text(shortTitle, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .testTag("jafari_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    // Compact Hijri Date Adjustment (-2 to +2 days)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hijri:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        listOf(-2, -1, 0, 1, 2).forEach { adj ->
                            val label = when {
                                adj > 0 -> "+$adj"
                                adj == 0 -> "0"
                                else -> "$adj"
                            }
                            FilterChip(
                                selected = prayerSettings.hijriDateAdjustmentDays == adj,
                                onClick = { onSetHijriDateAdjustmentDays(adj) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .testTag("hijri_adj_$adj")
                            )
                        }
                    }

                    // Compact Time Format Row (12h / 24h)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Clock:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FilterChip(
                            selected = !prayerSettings.use24HourFormat,
                            onClick = { onSetUse24HourFormat(false) },
                            label = { Text("12-Hour (AM/PM)", fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .testTag("time_format_12h_chip")
                        )
                        FilterChip(
                            selected = prayerSettings.use24HourFormat,
                            onClick = { onSetUse24HourFormat(true) },
                            label = { Text("24-Hour (HH:mm)", fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .testTag("time_format_24h_chip")
                        )
                    }
                }
            }

            // =========================================================================
            // 5. PRAYER ALARMS & NOTIFICATIONS (COMPACT)
            // =========================================================================
            item(key = "section_notifications") {
                SettingsCategoryCard(
                    icon = Icons.Default.NotificationsActive,
                    titleEn = "Prayer Alarms & Alerts",
                    titleUr = "نماز الارم اور نوٹیفکیشن",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    SettingsToggleRow(
                        title = "Master Prayer & Event Alerts",
                        subtitle = null,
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

                    // Compact Sound & Vibrate + Alarm Mode chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerAlarmMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prayerSettings.alarmMode == mode,
                                onClick = { onSetAlarmMode(mode) },
                                label = { Text(mode.label, fontSize = 10.sp, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .testTag("alarm_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    // Compact Custom Namaz Alarm Audio Row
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
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(0.8.dp, cardBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("namaz_alarm_sound_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (resolvedFileName.isNotBlank()) "Audio: $resolvedFileName" else "Audio: Default Azan (1m 48s Built-in)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("selected_audio_filename_text")
                                )
                                if (prayerSettings.customAdhanUri.isNotBlank()) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = crimsonHeaderColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clickable {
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
                                            }
                                            .padding(start = 8.dp)
                                            .testTag("reset_default_audio_button")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        adhanAudioPickerLauncher.launch(arrayOf("audio/*", "application/ogg"))
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .testTag("select_custom_audio_button")
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("اپنی آڈیو منتخب کریں", fontFamily = JameelNooriNastaliqFontFamily, fontSize = 15.sp)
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
                                            val audioAttrs = AudioAttributes.Builder()
                                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                                .setUsage(AudioAttributes.USAGE_ALARM)
                                                .build()
                                            var started = false
                                            if (prayerSettings.customAdhanUri.isNotBlank()) {
                                                started = runCatching {
                                                    val mp = MediaPlayer().apply {
                                                        setDataSource(context, Uri.parse(prayerSettings.customAdhanUri))
                                                        setAudioAttributes(audioAttrs)
                                                        isLooping = false
                                                        setOnCompletionListener {
                                                            isPreviewPlaying = false
                                                            previewMediaPlayer = null
                                                        }
                                                        setOnErrorListener { _, _, _ ->
                                                            isPreviewPlaying = false
                                                            previewMediaPlayer = null
                                                            true
                                                        }
                                                        prepare()
                                                        start()
                                                    }
                                                    previewMediaPlayer = mp
                                                    true
                                                }.getOrDefault(false)
                                            }
                                            if (!started) {
                                                started = runCatching {
                                                    val mp = MediaPlayer().apply {
                                                        context.resources.openRawResourceFd(R.raw.azan_alarm).use { afd ->
                                                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                                        }
                                                        setAudioAttributes(audioAttrs)
                                                        isLooping = false
                                                        setOnCompletionListener {
                                                            isPreviewPlaying = false
                                                            previewMediaPlayer = null
                                                        }
                                                        setOnErrorListener { _, _, _ ->
                                                            isPreviewPlaying = false
                                                            previewMediaPlayer = null
                                                            true
                                                        }
                                                        prepare()
                                                        start()
                                                    }
                                                    previewMediaPlayer = mp
                                                    true
                                                }.getOrDefault(false)
                                            }
                                            isPreviewPlaying = started
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height(34.dp)
                                        .testTag("preview_audio_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (isPreviewPlaying) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isPreviewPlaying) "Stop" else "Preview", fontSize = 11.sp)
                                }
                            }

                            if (isAlarmPlaying) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            PrayerNotificationHelper.stopActiveAlarmSound(
                                                context = context,
                                                notificationId = activeAlarmNotifId,
                                                cancelNotification = false
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(32.dp)
                                            .testTag("stop_active_azan_button")
                                    ) {
                                        Text("Stop Azan", fontSize = 11.sp, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PrayerNotificationHelper.stopActiveAlarmSound(
                                                context = context,
                                                notificationId = activeAlarmNotifId,
                                                cancelNotification = true
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(32.dp)
                                            .testTag("dismiss_active_azan_button")
                                    ) {
                                        Text("Dismiss Alarm", fontSize = 11.sp)
                                    }
                                }
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                !PrayerNotificationHelper.canScheduleExactAlarms(context)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val exactIntent = Intent(
                                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                            context.startActivity(exactIntent)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .testTag("allow_exact_alarms_button")
                                ) {
                                    Text("Allow Exact Alarms Permission", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Compact Pre-Prayer Reminder chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Remind:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        listOf(0, 5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = prayerSettings.reminderMinutesBefore == mins,
                                onClick = { onSetReminderMinutes(mins) },
                                label = { Text(if (mins == 0) "0m" else "${mins}m", fontSize = 10.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .testTag("reminder_chip_$mins")
                            )
                        }
                    }

                    // Compact Individual Prayer Switches & Minute Offsets
                    summary.allScheduleItems.forEach { prayer ->
                        val offset = prayerSettings.offsetFor(prayer.key)
                        val enabled = prayerSettings.isPrayerEnabled(prayer.key)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = prayer.key.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = prayer.formattedTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = crimsonHeaderColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (offset != 0) {
                                    Text(
                                        text = "(${if (offset > 0) "+$offset" else "$offset"}m)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { onAdjustPrayerOffset(prayer.key, -1) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease offset", modifier = Modifier.size(14.dp))
                                }
                                IconButton(
                                    onClick = { onAdjustPrayerOffset(prayer.key, 1) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase offset", modifier = Modifier.size(14.dp))
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onSetPrayerEnabled(prayer.key, it) },
                                    modifier = Modifier
                                        .scale(0.78f)
                                        .testTag("prayer_switch_${prayer.key.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.6.dp)

                    // Compact Islamic Event & Daily Reminder toggles
                    SettingsToggleRow(
                        title = "14 Masumeen (ع) Wiladat & Shahadat Alerts",
                        subtitle = null,
                        checked = prayerSettings.islamicEventsNotificationEnabled,
                        onCheckedChange = onSetIslamicEventsNotification,
                        testTag = "islamic_events_reminder_switch"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                demoAnimationEffect = HomepageEventEffect.BIRTHDAY_CONFETTI
                                demoAnimationToken++
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("demo_wiladat_animation_button")
                        ) {
                            Text("🎉 Wiladat Demo", fontSize = 11.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                demoAnimationEffect = HomepageEventEffect.DEATH_DAY_TEARS
                                demoAnimationToken++
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("demo_shahadat_animation_button")
                        ) {
                            Text("😭 Shahadat Demo", fontSize = 11.sp, maxLines = 1)
                        }
                    }

                    SettingsToggleRow(
                        title = "Daily Quran & Dua Reminder",
                        subtitle = null,
                        checked = prayerSettings.dailyQuranReminderEnabled,
                        onCheckedChange = {
                            onSetDailyQuranReminder(it)
                            onSetDailyDuaReminder(it)
                        },
                        testTag = "daily_quran_reminder_switch"
                    )

                    // Single Compact Row of Test & Reset Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { requestOrRunNotificationAction("PRAYER_TEST") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = crimsonHeaderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("test_alert_button")
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test Alarm", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { requestOrRunNotificationAction("DEMO_TEST") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("demo_notification_test_button")
                        ) {
                            Text("Demo Alert", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = onResetNotificationSettings,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(34.dp)
                                .testTag("reset_notifications_button")
                        ) {
                            Text("Reset", fontSize = 11.sp)
                        }
                    }
                }
            }

            // =========================================================================
            // 6. STORAGE, BACKUP & ABOUT (MERGED COMPACT CARD)
            // =========================================================================
            item(key = "section_data_storage") {
                SettingsCategoryCard(
                    icon = Icons.Default.Storage,
                    titleEn = "Storage, Backup & About",
                    titleUr = "اسٹوریج، بیک اپ اور معلومات",
                    crimsonColor = crimsonHeaderColor,
                    cardBgColor = cardBgColor,
                    cardBorderColor = cardBorderColor
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Offline Library: 114 Surahs • Duas • Ziyaraat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Cache: ${formatFileSize(cacheBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = crimsonHeaderColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (cacheClearedBanner) {
                        Text(
                            text = "Cache cleared safely.",
                            style = MaterialTheme.typography.labelSmall,
                            color = crimsonHeaderColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clearDirectoryContentsSafely(context.cacheDir)
                                cacheBytes = calculateCacheBytes(context.cacheDir)
                                cacheClearedBanner = true
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Cache", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    backupJsonText = onExportBackupJson()
                                    backupStatusMessage = null
                                    showBackupDialog = true
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("backup_restore_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup", fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                showAboutDialog = """
                                    Shia is your Islamic companion, bringing you closer to Allah and the teachings of Ahlul Bayt (ع). Explore the Holy Quran, Duas, Ziyarat, Islamic Calendar, and more — all in one place.

                                    Our mission is to make Islamic knowledge and spirituality accessible to everyone.

                                    For reporting errors or requesting new features, contact us at:

                                    sagheersangi@gmail.com

                                    © 2026 Shia. All Rights Reserved.
                                """.trimIndent()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(34.dp)
                                .testTag("about_button")
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("About", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        }
        EventAnimationDemoOverlay(
            effect = demoAnimationEffect,
            playToken = demoAnimationToken,
            onFinished = { demoAnimationEffect = HomepageEventEffect.NONE },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(60f)
        )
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
            title = {
                Text(
                    text = "About Shia",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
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
        shape = RoundedCornerShape(12.dp),
        color = cardBgColor,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = crimsonColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = titleEn,
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = titleUr,
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = crimsonColor
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse $titleEn" else "Expand $titleEn",
                        tint = crimsonColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(crimsonColor.copy(alpha = 0.3f))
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
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .scale(0.8f)
                .height(28.dp)
                .testTag(testTag)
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
        if (label.contains(":")) "$baseTitle: ${localValue.toInt()}px" else label
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = liveLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.width(110.dp)
        )
        Slider(
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onValueChange(localValue) },
            valueRange = 8f..54f,
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag(testTag)
        )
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
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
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
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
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
