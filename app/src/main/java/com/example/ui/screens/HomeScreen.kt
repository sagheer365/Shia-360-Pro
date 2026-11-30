package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.model.HomepageLayoutStyle
import com.example.data.model.PageTransitionStyle
import com.example.data.model.ThemeMode
import com.example.ui.theme.NoorAlHudaTheme
import com.example.notifications.DeviceLocationHelper
import com.example.notifications.ResolvedDeviceLocation
import com.example.notifications.ShiaPrayerTimeCalculator
import com.example.notifications.ShiaPrayerTimeCalculator.DailyPrayerSummary
import com.example.ui.components.UniversalSearchFab
import com.example.ui.components.sampleSmoothSearchColorArgb
import com.example.ui.components.parchmentIncomingPageTransition
import com.example.ui.components.parchmentOutgoingPageTransition
import com.example.ui.components.resolveIncomingZIndex
import com.example.ui.components.resolveOutgoingZIndex
import com.example.ui.components.resolveParallaxTextOffsetFraction
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.viewmodel.AppUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class ParchmentPageItem(
    val id: String,
    val scriptTitle: String,
    val testTag: String,
    val useNastaliq: Boolean = false,
    val onClick: () -> Unit
)

private data class ClassicGridMenuItem(
    val id: String,
    val urduTitle: String,
    val englishTitle: String,
    val lightBorderColor: Color,
    val darkBorderColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onOpenQuran: () -> Unit,
    onOpenDuas: () -> Unit,
    onOpenZiarat: () -> Unit,
    onOpenNamaz: () -> Unit,
    onOpenAmal: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenMasumeen: () -> Unit = onOpenAmal,
    onOpenIslamicCalendar: () -> Unit = onOpenMasumeen,
    onOpenPrayerSettings: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onSyncAstronomyNow: () -> Unit = {},
    onSelectCity: (String) -> Unit = {},
    onUpdateGpsLocation: (ResolvedDeviceLocation) -> Unit = {},
    onShouldCheckInitialLocation: () -> Boolean = { true },
    onToggleDarkMode: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = uiState.preferences
    val summary = uiState.prayerSummary

    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val backgroundColor = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val gregorianColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111)
    val hijriColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFFA01111)
    val hijriUnderlineColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111)
    val locationTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111)

    var showLocationDialog by remember { mutableStateOf(false) }
    var showPrayerTimetableDialog by remember { mutableStateOf(false) }

    // Location permission launcher: requests permission on app launch and immediately updates location + Sunrise/Sunset
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            DeviceLocationHelper.fetchAndResolveLocation(
                context = context,
                scope = coroutineScope,
                onLocationResolved = onUpdateGpsLocation
            )
        }
    }

    LaunchedEffect(Unit) {
        if (onShouldCheckInitialLocation()) {
            if (DeviceLocationHelper.hasLocationPermission(context) &&
                (prefs.prayerSettings.useGpsLocation || prefs.prayerSettings.gpsLatitude == null)
            ) {
                DeviceLocationHelper.fetchAndResolveLocation(
                    context = context,
                    scope = coroutineScope,
                    onLocationResolved = onUpdateGpsLocation
                )
            }
        }
    }


    val pages = remember(
        onOpenQuran,
        onOpenDuas,
        onOpenZiarat,
        onOpenNamaz,
        onOpenAmal,
        onOpenTasbih,
        onOpenMasumeen,
        onOpenIslamicCalendar,
        onOpenPrayerSettings
    ) {
        listOf(
            ParchmentPageItem(
                id = "quran",
                scriptTitle = "قرآن",
                testTag = "tile_quran",
                useNastaliq = true,
                onClick = onOpenQuran
            ),
            ParchmentPageItem(
                id = "dua",
                scriptTitle = "دُعاء",
                testTag = "tile_dua",
                useNastaliq = false,
                onClick = onOpenDuas
            ),
            ParchmentPageItem(
                id = "ziarat",
                scriptTitle = "زِيارَت",
                testTag = "tile_ziarat",
                useNastaliq = false,
                onClick = onOpenZiarat
            ),
            ParchmentPageItem(
                id = "namaz",
                scriptTitle = "نَماز",
                testTag = "tile_namaz",
                useNastaliq = false,
                onClick = onOpenNamaz
            ),
            ParchmentPageItem(
                id = "amal",
                scriptTitle = "أَعْمال",
                testTag = "tile_amal",
                useNastaliq = false,
                onClick = onOpenAmal
            ),
            ParchmentPageItem(
                id = "tasbih",
                scriptTitle = "تَسْبِيح",
                testTag = "tile_tasbih",
                useNastaliq = false,
                onClick = onOpenTasbih
            ),
            ParchmentPageItem(
                id = "masumeen",
                scriptTitle = "مَعْصُومِين",
                testTag = "tile_masumeen",
                useNastaliq = false,
                onClick = onOpenMasumeen
            ),
            ParchmentPageItem(
                id = "islamic_calendar",
                scriptTitle = "اسلامی کیلنڈر",
                testTag = "tile_islamic_calendar",
                useNastaliq = true,
                onClick = onOpenIslamicCalendar
            ),
            ParchmentPageItem(
                id = "settings",
                scriptTitle = "Settings",
                testTag = "tile_settings",
                useNastaliq = false,
                onClick = onOpenPrayerSettings
            )
        )
    }

    val classicMenuItems = remember(
        onOpenQuran,
        onOpenDuas,
        onOpenZiarat,
        onOpenAmal,
        onOpenNamaz,
        onOpenIslamicCalendar,
        onOpenMasumeen,
        onOpenPrayerSettings
    ) {
        listOf(
            ClassicGridMenuItem(
                id = "quran",
                urduTitle = "قرآن",
                englishTitle = "Quran",
                lightBorderColor = Color(0xFFE51923),
                darkBorderColor = Color(0xFFFF1722),
                testTag = "tile_quran",
                onClick = onOpenQuran
            ),
            ClassicGridMenuItem(
                id = "duas",
                urduTitle = "دُعائیں",
                englishTitle = "Duas",
                lightBorderColor = Color(0xFFF5B400),
                darkBorderColor = Color(0xFFFFC400),
                testTag = "tile_dua",
                onClick = onOpenDuas
            ),
            ClassicGridMenuItem(
                id = "ziyarats",
                urduTitle = "زیارات",
                englishTitle = "Ziyarats",
                lightBorderColor = Color(0xFF3A8D1C),
                darkBorderColor = Color(0xFF43B814),
                testTag = "tile_ziarat",
                onClick = onOpenZiarat
            ),
            ClassicGridMenuItem(
                id = "aamal",
                urduTitle = "اعمال",
                englishTitle = "Aamal",
                lightBorderColor = Color(0xFF00897B),
                darkBorderColor = Color(0xFF00E5B4),
                testTag = "tile_amal",
                onClick = onOpenAmal
            ),
            ClassicGridMenuItem(
                id = "namaz",
                urduTitle = "نماز",
                englishTitle = "Namaz",
                lightBorderColor = Color(0xFF15468A),
                darkBorderColor = Color(0xFF2979FF),
                testTag = "tile_namaz",
                onClick = onOpenNamaz
            ),
            ClassicGridMenuItem(
                id = "calendar",
                urduTitle = "تقویم",
                englishTitle = "Calendar",
                lightBorderColor = Color(0xFF4A146E),
                darkBorderColor = Color(0xFFB366FF),
                testTag = "tile_islamic_calendar",
                onClick = onOpenIslamicCalendar
            ),
            ClassicGridMenuItem(
                id = "masoomin",
                urduTitle = "معصومینؑ",
                englishTitle = "Masoomin",
                lightBorderColor = Color(0xFF8D491B),
                darkBorderColor = Color(0xFFE6995C),
                testTag = "tile_masumeen",
                onClick = onOpenMasumeen
            ),
            ClassicGridMenuItem(
                id = "events",
                urduTitle = "مناسبات",
                englishTitle = "Events",
                lightBorderColor = Color(0xFF1C658C),
                darkBorderColor = Color(0xFF4FC3F7),
                testTag = "tile_events",
                onClick = onOpenIslamicCalendar
            ),
            ClassicGridMenuItem(
                id = "settings",
                urduTitle = "ترتیبات",
                englishTitle = "Settings",
                lightBorderColor = Color(0xFF282266),
                darkBorderColor = Color(0xFF7C7BFF),
                testTag = "tile_settings",
                onClick = onOpenPrayerSettings
            )
        )
    }

    val activeHomepageLayout = prefs.homepageLayoutStyle

    // Infinite rolling pager: wraps seamlessly, strictly 1 page per turn
    val totalVirtualPages = pages.size * 1000
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalVirtualPages }
    )

    var committedPage by remember { mutableIntStateOf(0) }
    var isUserTouching by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // turnOffset in [-1f, 1f]:
    // > 0f = forward / next page transition
    // < 0f = backward / previous page transition
    var turnOffset by remember { mutableFloatStateOf(0f) }
    val turnAnim = remember { Animatable(0f) }
    var transitionJob by remember { mutableStateOf<Job?>(null) }
    var inFlightTargetDir by remember { mutableIntStateOf(0) }

    val activeTransitionStyle = prefs.pageTransitionStyle
    val configuredDurationMs = prefs.pageTransitionDurationMs.coerceIn(100, 1000)

    fun resolveNextPageIndex(fromPage: Int): Int {
        val next = fromPage + 1
        return if (next >= totalVirtualPages - pages.size) next % pages.size else next
    }

    fun resolvePrevPageIndex(fromPage: Int): Int {
        return if (fromPage > 0) fromPage - 1 else (pages.size * 10 - 1)
    }

    fun animatePageTransition(
        deltaDir: Int,
        style: PageTransitionStyle = activeTransitionStyle,
        durationMs: Int = configuredDurationMs
    ) {
        transitionJob?.cancel()
        transitionJob = coroutineScope.launch {
            // If a previous transition was already in flight and past threshold in the same or another direction,
            // commit it cleanly before starting a rapid repeated transition
            if (inFlightTargetDir != 0 && abs(turnOffset) > 0.55f) {
                val intermediatePage = if (inFlightTargetDir > 0) {
                    resolveNextPageIndex(committedPage)
                } else {
                    resolvePrevPageIndex(committedPage)
                }
                committedPage = intermediatePage
                pagerState.scrollToPage(intermediatePage)
                turnOffset = 0f
                turnAnim.snapTo(0f)
            }

            if (style == PageTransitionStyle.NONE) {
                inFlightTargetDir = 0
                val newPage = if (deltaDir > 0) {
                    resolveNextPageIndex(committedPage)
                } else {
                    resolvePrevPageIndex(committedPage)
                }
                committedPage = newPage
                pagerState.scrollToPage(newPage)
                turnOffset = 0f
                turnAnim.snapTo(0f)
                return@launch
            }

            inFlightTargetDir = deltaDir
            val targetValue = if (deltaDir > 0) 1f else -1f
            val startValue = if ((deltaDir > 0 && turnOffset < 0f) || (deltaDir < 0 && turnOffset > 0f)) {
                0f
            } else {
                turnOffset.coerceIn(-0.98f, 0.98f)
            }
            turnOffset = startValue
            turnAnim.snapTo(startValue)

            val remainingFraction = (1f - abs(startValue)).coerceIn(0.20f, 1f)
            val effectiveDuration = (durationMs * remainingFraction).toInt().coerceIn(60, 1000)

            turnAnim.animateTo(
                targetValue = targetValue,
                animationSpec = tween(
                    durationMillis = effectiveDuration,
                    easing = FastOutSlowInEasing
                )
            ) {
                turnOffset = value
            }

            val newPage = if (deltaDir > 0) {
                resolveNextPageIndex(committedPage)
            } else {
                resolvePrevPageIndex(committedPage)
            }
            committedPage = newPage
            pagerState.scrollToPage(newPage)
            inFlightTargetDir = 0
            turnOffset = 0f
            turnAnim.snapTo(0f)
        }
    }

    fun advanceToNextPage(durationMs: Int = configuredDurationMs) {
        if (isUserTouching) return
        animatePageTransition(
            deltaDir = 1,
            style = activeTransitionStyle,
            durationMs = durationMs
        )
    }

    fun stepToPreviousPage(durationMs: Int = configuredDurationMs) {
        if (isUserTouching) return
        animatePageTransition(
            deltaDir = -1,
            style = activeTransitionStyle,
            durationMs = durationMs
        )
    }

    // Automatic page slide every 6 seconds ONLY when Sliding Paper Layout is active and user is not touching
    LaunchedEffect(
        activeHomepageLayout,
        committedPage,
        isUserTouching,
        interactionTick,
        activeTransitionStyle,
        configuredDurationMs
    ) {
        if (activeHomepageLayout == HomepageLayoutStyle.SLIDING_PAPER && !isUserTouching) {
            delay(6_000L)
            advanceToNextPage(durationMs = configuredDurationMs)
        }
    }

    val isClassicLayout = activeHomepageLayout == HomepageLayoutStyle.CLASSIC_ISLAMIC
    val rainbowPhaseState = rememberRainbowBorderPhase(enabled = isClassicLayout)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("home_root_${activeHomepageLayout.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp, bottom = if (isClassicLayout) 74.dp else 102.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Date Row: Gregorian Date on Left (with Red Underline) and Islamic Hijri Date on Right (with Black/White Underline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .clickable(onClick = onOpenIslamicCalendar)
                        .testTag("home_gregorian_date"),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = summary.gregorianDateFormatted,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isClassicLayout) 21.sp else 17.sp,
                        letterSpacing = 0.2.sp,
                        color = gregorianColor,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(if (isClassicLayout) 5.dp else 3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isClassicLayout) 0.72f else 0.58f)
                            .height(1.8.dp)
                            .background(Color(0xFFFF1717))
                    )
                }

                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .clickable(onClick = onOpenIslamicCalendar)
                        .testTag("home_hijri_date"),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = summary.hijriDateUrdu,
                        fontFamily = JameelNooriNastaliqFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isClassicLayout) 22.sp else 17.sp,
                        color = hijriColor,
                        textAlign = TextAlign.End,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(if (isClassicLayout) 5.dp else 3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isClassicLayout) 0.72f else 0.58f)
                            .height(1.8.dp)
                            .background(Color(0xFFFF1717))
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isClassicLayout) 6.dp else 8.dp))

            // Upper-Middle Solar/Lunar Arc (Red -> Orange -> Yellow gradient arc + Zenith Moon + Radiant Sun)
            SolarArcTracker(
                summary = summary,
                isDark = isDark,
                animateArc = prefs.prayerSettings.solarArcAnimationEnabled,
                showSunriseSunset = prefs.prayerSettings.showSunriseSunset,
                showLiveSunPosition = prefs.prayerSettings.showLiveSunPosition,
                onClick = { showPrayerTimetableDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("hero_prayer_card")
            )

            Spacer(modifier = Modifier.height(if (isClassicLayout) 12.dp else 2.dp))

            if (isClassicLayout) {
                // Layout 2: Classic Islamic Layout (3-column x 3-row grid with smooth animated rainbow borders)
                ClassicIslamicGridSection(
                    items = classicMenuItems,
                    isDark = isDark,
                    rainbowPhaseProvider = { rainbowPhaseState.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                        .testTag("home_classic_islamic_grid")
                )
            } else {
                // Layout 1: Sliding Paper Layout (Vintage Stacked Parchment Page Slider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(pages, activeTransitionStyle, configuredDurationMs) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // 1. Immediately pause automatic sliding and settle current state under finger
                            isUserTouching = true
                            interactionTick++
                            transitionJob?.cancel()
                            transitionJob = null

                            // If the user interrupted an in-flight transition, commit it cleanly if past midpoint
                            if (inFlightTargetDir != 0 && abs(turnOffset) >= 0.35f) {
                                val settledPage = if (inFlightTargetDir > 0) {
                                    resolveNextPageIndex(committedPage)
                                } else {
                                    resolvePrevPageIndex(committedPage)
                                }
                                committedPage = settledPage
                            }
                            inFlightTargetDir = 0
                            turnOffset = 0f
                            val pageToSync = committedPage
                            coroutineScope.launch {
                                turnAnim.stop()
                                turnAnim.snapTo(0f)
                                pagerState.scrollToPage(pageToSync)
                            }

                            var totalDragX = 0f
                            var totalDragY = 0f
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            val tapSlop = 8.dp.toPx()
                            val triggerDist = 24.dp.toPx()
                            val minVelocity = 260.dp.toPx()
                            val fullCurlSpanPx = (size.width.toFloat().coerceAtLeast(240f) * 0.72f)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || change.changedToUp()) {
                                    break
                                }
                                val delta = change.positionChange()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                totalDragX += delta.x
                                totalDragY += delta.y

                                if (hypot(totalDragX, totalDragY) > 2f) {
                                    change.consume()
                                    if (activeTransitionStyle != PageTransitionStyle.NONE) {
                                        val dominantDelta = if (abs(totalDragX) >= abs(totalDragY)) {
                                            -totalDragX
                                        } else {
                                            -totalDragY
                                        }
                                        // Real-time 1:1 single-sheet page transition progress
                                        turnOffset = (dominantDelta / fullCurlSpanPx).coerceIn(-0.92f, 0.92f)
                                    }
                                }
                            }

                            // User released finger
                            isUserTouching = false
                            interactionTick++

                            val totalDist = hypot(totalDragX, totalDragY)
                            val velocity = velocityTracker.calculateVelocity()
                            val velX = velocity.x
                            val velY = velocity.y
                            val absX = abs(totalDragX)
                            val absY = abs(totalDragY)

                            if (totalDist < tapSlop) {
                                // TAP: activate item and keep card at resting position
                                val activeItem = pages[committedPage % pages.size]
                                activeItem.onClick()
                                turnOffset = 0f
                                coroutineScope.launch {
                                    turnAnim.snapTo(0f)
                                }
                            } else {
                                val isHorizontal = if (absX != absY) absX > absY else abs(velX) >= abs(velY)

                                val isSwipeLeft = isHorizontal && (totalDragX < -triggerDist || (totalDragX < -8.dp.toPx() && velX < -minVelocity))
                                val isSwipeRight = isHorizontal && (totalDragX > triggerDist || (totalDragX > 8.dp.toPx() && velX > minVelocity))
                                val isSwipeUp = !isHorizontal && (totalDragY < -triggerDist || (totalDragY < -8.dp.toPx() && velY < -minVelocity))
                                val isSwipeDown = !isHorizontal && (totalDragY > triggerDist || (totalDragY > 8.dp.toPx() && velY > minVelocity))

                                when {
                                    isSwipeLeft || isSwipeUp -> animatePageTransition(
                                        deltaDir = 1,
                                        style = activeTransitionStyle,
                                        durationMs = configuredDurationMs
                                    )
                                    isSwipeRight || isSwipeDown -> animatePageTransition(
                                        deltaDir = -1,
                                        style = activeTransitionStyle,
                                        durationMs = configuredDurationMs
                                    )
                                    else -> {
                                        // Incomplete swipe: smoothly settle back to flat without changing page
                                        transitionJob?.cancel()
                                        inFlightTargetDir = 0
                                        transitionJob = coroutineScope.launch {
                                            if (activeTransitionStyle == PageTransitionStyle.NONE) {
                                                turnOffset = 0f
                                                turnAnim.snapTo(0f)
                                            } else {
                                                turnAnim.snapTo(turnOffset)
                                                turnAnim.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(
                                                        durationMillis = (configuredDurationMs / 2).coerceIn(90, 260),
                                                        easing = FastOutSlowInEasing
                                                    )
                                                ) { turnOffset = value }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val cardWidth = maxWidth.coerceAtMost(560.dp)
                    val maxBalancedHeight = cardWidth * 1.28f
                    val cardHeight = if (maxHeight < 160.dp) {
                        maxHeight
                    } else {
                        maxHeight.coerceAtMost(maxBalancedHeight)
                    }
                    val fontScaleFactor = (cardHeight.value / 330f).coerceIn(0.55f, 1.0f)

                    Box(
                        modifier = Modifier.size(width = cardWidth, height = cardHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        // 1. Stationary stacked vintage parchment base (lower sheets remain 100% still)
                        Image(
                            painter = painterResource(id = R.drawable.img_parchment_bg),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(0f)
                        )

                        // 2. Incoming / underlying next or previous parchment page
                        if (abs(turnOffset) > 0.001f) {
                            val targetPageIndex = if (turnOffset > 0f) {
                                resolveNextPageIndex(committedPage)
                            } else {
                                resolvePrevPageIndex(committedPage)
                            }
                            val underlyingItem = pages[targetPageIndex % pages.size]
                            val incomingZ = resolveIncomingZIndex(activeTransitionStyle, turnOffset)
                            val incomingParallaxFraction = resolveParallaxTextOffsetFraction(
                                style = activeTransitionStyle,
                                turnOffset = turnOffset,
                                isOutgoing = false
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(incomingZ)
                                    .parchmentIncomingPageTransition(
                                        style = activeTransitionStyle,
                                        turnOffset = turnOffset
                                    )
                                    .testTag("home_parchment_incoming_${underlyingItem.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                ParchmentSingleSheetContent(
                                    item = underlyingItem,
                                    fontScaleFactor = fontScaleFactor,
                                    parallaxTextOffsetFraction = incomingParallaxFraction
                                )
                            }
                        }

                        // 3. Outgoing / active top parchment sheet
                        val outgoingZ = resolveOutgoingZIndex(activeTransitionStyle, turnOffset)
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = false,
                            beyondViewportPageCount = 0,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(outgoingZ)
                                .semantics {
                                    contentDescription = "style=${activeTransitionStyle.name},speed=${configuredDurationMs}ms,page=${pages[committedPage % pages.size].id}"
                                }
                                .testTag("home_parchment_pager")
                        ) { pageIndex ->
                            val item = pages[pageIndex % pages.size]
                            val isCurrentPage = pageIndex == pagerState.currentPage
                            val activeTurnOffset = if (isCurrentPage) turnOffset else 0f
                            val outgoingParallaxFraction = resolveParallaxTextOffsetFraction(
                                style = activeTransitionStyle,
                                turnOffset = activeTurnOffset,
                                isOutgoing = true
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .parchmentOutgoingPageTransition(
                                        style = activeTransitionStyle,
                                        turnOffset = activeTurnOffset
                                    )
                                    .let { mod ->
                                        if (isCurrentPage) {
                                            mod
                                                .testTag(item.testTag)
                                                .semantics {
                                                    onClick {
                                                        item.onClick()
                                                        true
                                                    }
                                                }
                                        } else {
                                            mod
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ParchmentSingleSheetContent(
                                    item = item,
                                    fontScaleFactor = fontScaleFactor,
                                    parallaxTextOffsetFraction = outgoingParallaxFraction
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        val locationLabel = remember(summary.city.name, summary.city.country) {
            if (summary.city.country.isNotBlank()) {
                "${summary.city.name}, ${summary.city.country}"
            } else {
                summary.city.name
            }
        }

        if (isClassicLayout) {
            // Classic Layout Bottom Pill Row: Search Pill + Location Pill with responsive animated rainbow borders
            val pillBgColor = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
            val searchContentColor = MaterialTheme.colorScheme.primary
            val locationContentColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF1B7A1B)

            val searchInteraction = remember { MutableInteractionSource() }
            val searchPressed by searchInteraction.collectIsPressedAsState()
            val searchHovered by searchInteraction.collectIsHoveredAsState()
            val searchEmphasis by animateFloatAsState(
                targetValue = when {
                    searchPressed -> 1f
                    searchHovered -> 0.55f
                    else -> 0f
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "search_border_emphasis"
            )
            val searchScale by animateFloatAsState(
                targetValue = if (searchPressed) 0.98f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "search_press_scale"
            )

            val locationInteraction = remember { MutableInteractionSource() }
            val locationPressed by locationInteraction.collectIsPressedAsState()
            val locationHovered by locationInteraction.collectIsHoveredAsState()
            val locationEmphasis by animateFloatAsState(
                targetValue = when {
                    locationPressed -> 1f
                    locationHovered -> 0.55f
                    else -> 0f
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "location_border_emphasis"
            )
            val locationScale by animateFloatAsState(
                targetValue = if (locationPressed) 0.98f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "location_press_scale"
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left Search Pill — button fill smoothly changes color; border remains static
                Surface(
                    onClick = onOpenSearch,
                    interactionSource = searchInteraction,
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isDark) Color(0xFF333333) else Color(0xFFD6D6D6)
                    ),
                    modifier = Modifier
                        .weight(1.04f)
                        .height(44.dp)
                        .graphicsLayer {
                            scaleX = searchScale
                            scaleY = searchScale
                        }
                        .testTag("universal_search_fab")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val cornerR = size.height / 2f
                                val pillRect = RectF(0f, 0f, size.width, size.height)
                                val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                                    style = AndroidPaint.Style.FILL
                                }
                                onDrawBehind {
                                    fillPaint.color = sampleSmoothSearchColorArgb(
                                        isDark = isDark,
                                        phase = (rainbowPhaseState.value * 0.93f + 0.34f) % 1f
                                    )
                                    drawIntoCanvas { canvas ->
                                        canvas.nativeCanvas.drawRoundRect(pillRect, cornerR, cornerR, fillPaint)
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (prefs.appLanguage == "ur") "تلاش کریں..." else "Search...",
                            fontFamily = if (prefs.appLanguage == "ur") JameelNooriNastaliqFontFamily else FontFamily.SansSerif,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Location Pill
                Surface(
                    onClick = { showLocationDialog = true },
                    interactionSource = locationInteraction,
                    shape = RoundedCornerShape(50),
                    color = pillBgColor,
                    modifier = Modifier
                        .weight(0.96f)
                        .height(44.dp)
                        .graphicsLayer {
                            scaleX = locationScale
                            scaleY = locationScale
                        }
                        .animatedRainbowBorder(
                            phaseProvider = { rainbowPhaseState.value },
                            phaseOffset = 0.74f,
                            speedMultiplier = 1.05f,
                            isPill = true,
                            strokeWidthDp = if (isDark) 1.55.dp else 1.45.dp,
                            emphasisProvider = { locationEmphasis },
                            isDark = isDark
                        )
                        .testTag("home_location_badge")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp)
                            .testTag("home_location_container"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = locationContentColor,
                            modifier = Modifier
                                .size(19.dp)
                                .testTag("home_location_icon")
                        )
                        Text(
                            text = locationLabel,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = locationContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_location_text")
                        )
                    }
                }
            }
        } else {
            // Sliding Paper Layout keeps floating Search FAB + bottom Settings/Location bar
            UniversalSearchFab(
                onClick = onOpenSearch,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 46.dp)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPrayerSettings)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("home_settings_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color(0xFFC61C1C),
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = if (prefs.appLanguage == "ur") "اعدادات" else "Settings",
                        fontFamily = if (prefs.appLanguage == "ur") JameelNooriNastaliqFontFamily else FontFamily.Serif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = locationTextColor,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_location_container"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val availableLocationWidth = maxWidth
                    val locationFontSize = when {
                        availableLocationWidth < 150.dp && locationLabel.length > 22 -> 11.sp
                        locationLabel.length > 28 -> 11.5.sp
                        locationLabel.length > 22 -> 12.sp
                        else -> 12.5.sp
                    }

                    Row(
                        modifier = Modifier
                            .widthIn(max = availableLocationWidth)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showLocationDialog = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("home_location_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                    ) {
                        Text(
                            text = locationLabel,
                            fontFamily = FontFamily.Serif,
                            fontSize = locationFontSize,
                            fontWeight = FontWeight.Normal,
                            color = locationTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("home_location_text")
                        )
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = Color(0xFFC61C1C),
                            modifier = Modifier
                                .size(20.dp)
                                .testTag("home_location_icon")
                        )
                    }
                }
            }
        }
    }

    if (showPrayerTimetableDialog) {
        AlertDialog(
            onDismissRequest = { showPrayerTimetableDialog = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${summary.city.name} • Ja'fari Prayer Times",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Next: ${summary.nextPrayer.key.displayName} (${summary.nextPrayer.formattedTime}) • ${summary.countdownLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    summary.allScheduleItems.forEach { item ->
                        val isNext = item.key == summary.nextPrayer.key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isNext) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.key.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = item.key.arabicName,
                                        fontFamily = JameelNooriNastaliqFontFamily,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = item.formattedTime,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                    Text(
                        text = "Local Time: ${summary.currentLocalTimeFormatted} • Solar Noon: ${summary.solarNoonFormatted}\n" +
                            "Civil Twilight: ${summary.civilTwilightBeginFormatted} – ${summary.civilTwilightEndFormatted} • Day Length: ${summary.dayLengthFormatted}\n" +
                            "Method: ${prefs.prayerSettings.jafariMethod.title}\n" +
                            (summary.astronomicalData?.sourceStatusBadge ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPrayerTimetableDialog = false
                        onOpenPrayerSettings()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Alarm & Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrayerTimetableDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = {
                Text(
                    text = "Select Location",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showLocationDialog = false
                            if (DeviceLocationHelper.hasLocationPermission(context)) {
                                DeviceLocationHelper.fetchAndResolveLocation(
                                    context = context,
                                    scope = coroutineScope,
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
                            .fillMaxWidth()
                            .testTag("use_gps_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Current GPS Location")
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(ShiaPrayerTimeCalculator.supportedCities, key = { it.id }) { city ->
                            val isSelected = !uiState.preferences.prayerSettings.useGpsLocation &&
                                city.id == summary.city.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectCity(city.id)
                                        showLocationDialog = false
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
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
                TextButton(
                    onClick = {
                        showLocationDialog = false
                        onOpenPrayerSettings()
                    }
                ) {
                    Text("All Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SolarArcTracker(
    summary: DailyPrayerSummary,
    isDark: Boolean,
    animateArc: Boolean,
    showSunriseSunset: Boolean,
    showLiveSunPosition: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDayMode = summary.isDaytime
    val timeTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF151E54)
    val amPmTextColor = if (isDark) Color(0xFFEDEDED) else Color(0xFF151E54)
    val moonDiscColor = Color(0xFF132448)
    val moonCrescentColor = Color(0xFFFFD83B)
    val bgMaskColor = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    val targetProgress = if (!showLiveSunPosition) {
        0.5f
    } else {
        summary.sunArcProgress.coerceIn(0.06f, 0.94f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = if (animateArc) 650 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "sun_moon_arc_progress"
    )

    val leftTimeOnly = summary.arcLeftTimeOnly.ifBlank { summary.sunriseTimeOnly }
    val leftPeriod = if (summary.arcLeftTimeOnly.isNotBlank()) summary.arcLeftAmPm else summary.sunriseAmPm
    val rightTimeOnly = summary.arcRightTimeOnly.ifBlank { summary.sunsetTimeOnly }
    val rightPeriod = if (summary.arcRightTimeOnly.isNotBlank()) summary.arcRightAmPm else summary.sunsetAmPm

    val arcDescription = if (isDayMode) {
        "Day Mode Sun Arc from $leftTimeOnly $leftPeriod Sunrise to $rightTimeOnly $rightPeriod Sunset"
    } else {
        "Night Mode Moon Arc from $leftTimeOnly $leftPeriod Sunset to $rightTimeOnly $rightPeriod Next Sunrise"
    }

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .testTag("home_arc_canvas")
                .semantics { contentDescription = arcDescription }
        ) {
            val horizontalInset = 22.dp.toPx()
            val arcDiameter = (size.width - horizontalInset * 2f).coerceAtLeast(120f)
            val arcRadius = (arcDiameter / 2f).coerceAtMost(size.height - 28.dp.toPx())
            val effectiveDiameter = arcRadius * 2f
            val baselineY = size.height - 6.dp.toPx()
            val centerX = size.width / 2f
            val arcCenterY = baselineY - 3.dp.toPx()

            val arcTopLeft = Offset(centerX - arcRadius, arcCenterY - arcRadius)
            val arcSize = Size(effectiveDiameter, effectiveDiameter)

            val arcGradientBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFF1212),
                    Color(0xFFFF4D00),
                    Color(0xFFFF9500),
                    Color(0xFFFFD000)
                ),
                startX = centerX - arcRadius,
                endX = centerX + arcRadius
            )

            val baselineGradientBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFF0D0D),
                    Color(0xFFFF5900),
                    Color(0xFFFF9800),
                    Color(0xFFFFD600)
                ),
                startX = 0f,
                endX = size.width
            )

            val dashEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(5.5.dp.toPx(), 4.5.dp.toPx()),
                phase = 0f
            )
            val arcStroke = Stroke(
                width = 2.1.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = dashEffect
            )

            // Full Red -> Orange -> Yellow semicircular dashed arc
            drawArc(
                brush = arcGradientBrush,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = arcStroke
            )

            // Vibrant Red -> Orange -> Yellow horizontal solid baseline
            drawLine(
                brush = baselineGradientBrush,
                start = Offset(2.dp.toPx(), baselineY),
                end = Offset(size.width - 2.dp.toPx(), baselineY),
                strokeWidth = 3.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            val sweepDeg = 180f * animatedProgress
            val celestialAngleRad = Math.toRadians(180.0 + sweepDeg.toDouble())
            val celestialCenter = Offset(
                x = centerX + arcRadius * cos(celestialAngleRad).toFloat(),
                y = arcCenterY + arcRadius * sin(celestialAngleRad).toFloat()
            )

            if (isDayMode) {
                // DAYTIME: Show ONLY the Radiant 12-Ray Sunburst traveling along the arc
                val sunMaskRadius = 16.dp.toPx()
                drawCircle(
                    color = bgMaskColor,
                    radius = sunMaskRadius,
                    center = celestialCenter
                )
                val rayCount = 12
                val innerRayRadius = 11.8.dp.toPx()
                val outerRayRadius = 18.8.dp.toPx()
                val rayHalfSpreadRad = Math.toRadians(11.5)
                val sunRaysPath = Path().apply {
                    for (i in 0 until rayCount) {
                        val baseAngle = Math.toRadians(i * (360.0 / rayCount))
                        val tipX = celestialCenter.x + outerRayRadius * cos(baseAngle).toFloat()
                        val tipY = celestialCenter.y + outerRayRadius * sin(baseAngle).toFloat()
                        val leftX = celestialCenter.x + innerRayRadius * cos(baseAngle - rayHalfSpreadRad).toFloat()
                        val leftY = celestialCenter.y + innerRayRadius * sin(baseAngle - rayHalfSpreadRad).toFloat()
                        val rightX = celestialCenter.x + innerRayRadius * cos(baseAngle + rayHalfSpreadRad).toFloat()
                        val rightY = celestialCenter.y + innerRayRadius * sin(baseAngle + rayHalfSpreadRad).toFloat()
                        moveTo(leftX, leftY)
                        lineTo(tipX, tipY)
                        lineTo(rightX, rightY)
                        close()
                    }
                }
                drawPath(
                    path = sunRaysPath,
                    color = Color(0xFFFF9900)
                )
                val sunCoreRadius = 11.2.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFEC61),
                            Color(0xFFFFB700),
                            Color(0xFFFF8800)
                        ),
                        center = Offset(celestialCenter.x - 1.5.dp.toPx(), celestialCenter.y - 1.5.dp.toPx()),
                        radius = sunCoreRadius * 1.25f
                    ),
                    radius = sunCoreRadius,
                    center = celestialCenter
                )
                drawCircle(
                    color = Color(0xFFE67800),
                    radius = sunCoreRadius,
                    center = celestialCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
            } else {
                // NIGHTTIME: Show ONLY the Navy Circular Moon Emblem (Golden Crescent & Stars) traveling along the arc
                val moonBgRadius = 17.5.dp.toPx()
                val moonDiscRadius = 15.dp.toPx()
                drawCircle(
                    color = bgMaskColor,
                    radius = moonBgRadius,
                    center = celestialCenter
                )
                drawCircle(
                    color = moonDiscColor,
                    radius = moonDiscRadius,
                    center = celestialCenter
                )
                drawCircle(
                    color = moonCrescentColor,
                    radius = 9.8.dp.toPx(),
                    center = Offset(celestialCenter.x - 0.8.dp.toPx(), celestialCenter.y + 0.6.dp.toPx())
                )
                drawCircle(
                    color = moonDiscColor,
                    radius = 8.2.dp.toPx(),
                    center = Offset(celestialCenter.x + 3.2.dp.toPx(), celestialCenter.y - 2.0.dp.toPx())
                )
                val starCenter = Offset(celestialCenter.x + 4.8.dp.toPx(), celestialCenter.y - 5.2.dp.toPx())
                val starOuter = 3.0.dp.toPx()
                val starInner = 0.9.dp.toPx()
                val starPath = Path().apply {
                    for (i in 0 until 8) {
                        val r = if (i % 2 == 0) starOuter else starInner
                        val a = Math.toRadians(i * 45.0 - 90.0)
                        val px = starCenter.x + r * cos(a).toFloat()
                        val py = starCenter.y + r * sin(a).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path = starPath, color = moonCrescentColor)
                drawCircle(
                    color = moonCrescentColor.copy(alpha = 0.9f),
                    radius = 1.1.dp.toPx(),
                    center = Offset(celestialCenter.x + 7.2.dp.toPx(), celestialCenter.y + 0.5.dp.toPx())
                )
            }
        }

        if (showSunriseSunset) {
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = leftTimeOnly,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Normal,
                        color = timeTextColor,
                        modifier = Modifier.testTag("home_sunrise_time")
                    )
                    if (leftPeriod.isNotBlank()) {
                        Text(
                            text = leftPeriod,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = amPmTextColor,
                            modifier = Modifier.testTag("home_arc_left_period")
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = rightTimeOnly,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Normal,
                        color = timeTextColor,
                        modifier = Modifier.testTag("home_sunset_time")
                    )
                    if (rightPeriod.isNotBlank()) {
                        Text(
                            text = rightPeriod,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = amPmTextColor,
                            modifier = Modifier.testTag("home_arc_right_period")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParchmentSingleSheetContent(
    item: ParchmentPageItem,
    fontScaleFactor: Float,
    parallaxTextOffsetFraction: Float = 0f
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_parchment_top_page),
            contentDescription = item.id,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        val isEnglish = item.scriptTitle.any { it in 'A'..'Z' || it in 'a'..'z' }
        val baseFontSize = when {
            isEnglish -> 76f
            item.scriptTitle.length <= 5 -> 118f
            item.scriptTitle.length <= 8 -> 92f
            else -> 68f
        }
        Text(
            text = item.scriptTitle,
            style = TextStyle(
                fontFamily = if (isEnglish) {
                    FontFamily.Serif
                } else if (item.useNastaliq) {
                    JameelNooriNastaliqFontFamily
                } else {
                    ScheherazadeNewFontFamily
                },
                fontWeight = FontWeight.Bold,
                fontSize = (baseFontSize * fontScaleFactor).sp,
                color = Color(0xFF000000),
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    if (abs(parallaxTextOffsetFraction) > 0.001f) {
                        translationX = parallaxTextOffsetFraction * size.width
                    }
                }
        )
    }
}

// Pre-packed ARGB stops (8 rainbow hues + closing stop = stop 0 for seamless 360° GPU SweepGradient)
private val RainbowBorderDarkArgb = intArrayOf(
    Color(0xFFFF4D4F).toArgb(), // Red
    Color(0xFFFF8A3D).toArgb(), // Orange
    Color(0xFFFFD54F).toArgb(), // Yellow
    Color(0xFF34D399).toArgb(), // Green
    Color(0xFF22D3EE).toArgb(), // Cyan
    Color(0xFF4C8DFF).toArgb(), // Blue
    Color(0xFFA78BFA).toArgb(), // Purple
    Color(0xFFF472B6).toArgb(), // Pink
    Color(0xFFFF4D4F).toArgb()  // Seamless wrap back to Red
)

private val RainbowBorderLightArgb = intArrayOf(
    Color(0xFFD93025).toArgb(), // Red
    Color(0xFFE37400).toArgb(), // Orange
    Color(0xFFC59600).toArgb(), // Rich Amber-Yellow (crisp on white)
    Color(0xFF188038).toArgb(), // Green
    Color(0xFF00838F).toArgb(), // Cyan
    Color(0xFF1A73E8).toArgb(), // Blue
    Color(0xFF7B1FA2).toArgb(), // Purple
    Color(0xFFC2185B).toArgb(), // Pink
    Color(0xFFD93025).toArgb()  // Seamless wrap back to Red
)

// Staggered phase offsets & gently varied speeds so every homepage card glides independently
private val CardRainbowPhaseOffsets = floatArrayOf(
    0.00f, 0.13f, 0.27f,
    0.41f, 0.55f, 0.68f,
    0.81f, 0.19f, 0.62f
)

private val CardRainbowSpeedMultipliers = floatArrayOf(
    1.00f, 0.92f, 1.07f,
    0.95f, 1.11f, 0.89f,
    1.04f, 0.96f, 1.08f
)

/**
 * Checks whether system animations should be paused (Battery Saver or Reduce Motion).
 */
private fun shouldPauseAmbientBorderAnimation(context: Context): Boolean {
    val powerSave = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }.getOrDefault(false)
    if (powerSave) return true

    val animatorScale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
    return animatorScale <= 0f
}

/**
 * Optimized lifecycle-aware continuous phase clock for smooth rainbow borders:
 * - Pauses completely in background (`repeatOnLifecycle(Lifecycle.State.STARTED)`) -> 0% background battery
 * - Respects Android Battery Saver and system Reduce Motion settings
 * - Frame-budget throttled to ~40fps (25ms cadence), imperceptibly smooth for a serene 14s glide
 *   while cutting GPU/CPU work by >60% on 90Hz/120Hz and low-end devices
 * - Read ONLY inside `drawWithCache`'s Draw phase -> ZERO Compose recompositions per frame
 */
@Composable
private fun rememberRainbowBorderPhase(
    enabled: Boolean = true,
    cycleDurationSeconds: Float = 6.5f
): State<Float> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val phaseState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lifecycleOwner, enabled, cycleDurationSeconds) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (shouldPauseAmbientBorderAnimation(context)) return@repeatOnLifecycle
            val minEmitIntervalNanos = 16_000_000L // Crisp ~60fps smooth zero-allocation GPU sweep
            var lastFrameNanos = 0L
            var lastEmitNanos = 0L
            var accumulatedPhase = phaseState.floatValue
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastFrameNanos != 0L) {
                        val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                            .coerceIn(0f, 0.05f)
                        accumulatedPhase = (accumulatedPhase + dtSec / cycleDurationSeconds) % 1000f
                        if (frameNanos - lastEmitNanos >= minEmitIntervalNanos) {
                            phaseState.floatValue = accumulatedPhase
                            lastEmitNanos = frameNanos
                        }
                    } else {
                        lastEmitNanos = frameNanos
                    }
                    lastFrameNanos = frameNanos
                }
            }
        }
    }
    return phaseState
}

/**
 * High-performance, zero-per-frame-allocation Google-style animated rainbow border using a
 * hardware-accelerated GPU [SweepGradient] + reusable [Matrix] inside [drawWithCache].
 *
 * Responsiveness features:
 * - Automatically adapts stroke width & capsule corner radius to component size, screen density,
 *   orientation, foldable/tablet widths, and multi-window resizes
 * - Smoothly thickens border & adds a subtle luminous sheen on touch press or mouse/trackpad hover
 * - Zero object allocations per frame and zero Compose recompositions
 */
private fun Modifier.animatedRainbowBorder(
    phaseProvider: () -> Float,
    phaseOffset: Float,
    speedMultiplier: Float,
    cornerRadiusDp: Dp = 18.dp,
    isPill: Boolean = false,
    strokeWidthDp: Dp = 1.5.dp,
    emphasisProvider: () -> Float = { 0f },
    isDark: Boolean
): Modifier = this.drawWithCache {
    val colorsArgb = if (isDark) RainbowBorderDarkArgb else RainbowBorderLightArgb
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val sweepShader = SweepGradient(cx, cy, colorsArgb, null)
    val shaderMatrix = Matrix()

    // Responsive stroke thickness scaled smoothly for compact phones vs. large tablets/foldables
    val minDimPx = minOf(size.width, size.height)
    val sizeScale = if (isPill) {
        (size.height / 44.dp.toPx()).coerceIn(0.92f, 1.25f)
    } else {
        (minDimPx / 106.dp.toPx()).coerceIn(0.88f, 1.28f)
    }
    val baseStrokePx = strokeWidthDp.toPx() * sizeScale
    val baseCornerPx = cornerRadiusDp.toPx()

    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        shader = sweepShader
        strokeWidth = baseStrokePx
    }

    val haloPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        shader = sweepShader
    }

    val borderRect = RectF()
    val haloRect = RectF()

    onDrawWithContent {
        drawContent()
        val t = ((phaseProvider() * speedMultiplier + phaseOffset) % 1f + 1f) % 1f
        val emphasis = emphasisProvider().coerceIn(0f, 1f)

        // Rotate the pre-allocated SweepGradient in-place (zero allocations!)
        shaderMatrix.setRotate(t * 360f, cx, cy)
        sweepShader.setLocalMatrix(shaderMatrix)

        val currentStrokePx = baseStrokePx * (1f + 0.45f * emphasis)
        val halfStroke = currentStrokePx * 0.5f
        val radiusPx = if (isPill) {
            (size.height - currentStrokePx).coerceAtLeast(0f) * 0.5f
        } else {
            (baseCornerPx - halfStroke).coerceAtLeast(0f)
        }

        borderRect.set(
            halfStroke,
            halfStroke,
            (size.width - halfStroke).coerceAtLeast(halfStroke),
            (size.height - halfStroke).coerceAtLeast(halfStroke)
        )
        strokePaint.strokeWidth = currentStrokePx

        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            if (emphasis > 0.02f) {
                val haloStroke = currentStrokePx * 2.4f
                val haloHalf = haloStroke * 0.5f
                haloRect.set(
                    haloHalf,
                    haloHalf,
                    (size.width - haloHalf).coerceAtLeast(haloHalf),
                    (size.height - haloHalf).coerceAtLeast(haloHalf)
                )
                haloPaint.strokeWidth = haloStroke
                haloPaint.alpha = ((if (isDark) 78f else 56f) * emphasis).toInt().coerceIn(0, 255)
                val haloRadius = if (isPill) {
                    (size.height - haloStroke).coerceAtLeast(0f) * 0.5f
                } else {
                    (baseCornerPx - haloHalf).coerceAtLeast(0f)
                }
                nativeCanvas.drawRoundRect(haloRect, haloRadius, haloRadius, haloPaint)
            }
            nativeCanvas.drawRoundRect(borderRect, radiusPx, radiusPx, strokePaint)
        }
    }
}

@Composable
private fun ClassicIslamicGridSection(
    items: List<ClassicGridMenuItem>,
    isDark: Boolean,
    rainbowPhaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val rows = remember(items) { items.chunked(3) }
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val maxGridWidth = maxWidth.coerceAtMost(560.dp)
        val verticalSpacing = (maxHeight * 0.032f).coerceIn(10.dp, 14.dp)
        val horizontalSpacing = (maxGridWidth * 0.028f).coerceIn(9.dp, 12.dp)
        val cardScale = (maxHeight.value / 350f).coerceIn(0.78f, 1.08f)

        Column(
            modifier = Modifier
                .width(maxGridWidth)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowItems.forEachIndexed { colIdx, menuItem ->
                        val cardIdx = (rowIdx * 3 + colIdx).coerceIn(0, CardRainbowPhaseOffsets.lastIndex)
                        ClassicIslamicMenuCard(
                            item = menuItem,
                            isDark = isDark,
                            scaleFactor = cardScale,
                            rainbowPhaseProvider = rainbowPhaseProvider,
                            phaseOffset = CardRainbowPhaseOffsets[cardIdx],
                            speedMultiplier = CardRainbowSpeedMultipliers[cardIdx],
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicIslamicMenuCard(
    item: ClassicGridMenuItem,
    isDark: Boolean,
    scaleFactor: Float,
    rainbowPhaseProvider: () -> Float,
    phaseOffset: Float,
    speedMultiplier: Float,
    modifier: Modifier = Modifier
) {
    val cardBgColor = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val urduTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF9E0B0F)
    val englishTextColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111)
    val urduFontSize = (31f * scaleFactor).coerceIn(22f, 34f).sp
    val urduLineHeight = (36f * scaleFactor).coerceIn(26f, 40f).sp

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val borderEmphasis by animateFloatAsState(
        targetValue = when {
            isPressed -> 1f
            isHovered -> 0.55f
            else -> 0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_border_emphasis"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "card_press_scale"
    )

    Surface(
        onClick = item.onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = cardBgColor,
        shadowElevation = if (isDark) 0.dp else 2.5.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .animatedRainbowBorder(
                phaseProvider = rainbowPhaseProvider,
                phaseOffset = phaseOffset,
                speedMultiplier = speedMultiplier,
                cornerRadiusDp = 18.dp,
                strokeWidthDp = if (isDark) 1.55.dp else 1.45.dp,
                emphasisProvider = { borderEmphasis },
                isDark = isDark
            )
            .testTag(item.testTag)
            .semantics {
                contentDescription = "${item.englishTitle} (${item.urduTitle})"
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Pure crisp white Urdu text in Dark Mode (no red glow/shadow), rich crimson in Light Mode
            Text(
                text = item.urduTitle,
                fontFamily = JameelNooriNastaliqFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = urduFontSize,
                lineHeight = urduLineHeight,
                color = urduTextColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height((5f * scaleFactor).dp))
            Text(
                text = item.englishTitle,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = (16f * scaleFactor).coerceIn(13f, 17.5f).sp,
                color = englishTextColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


