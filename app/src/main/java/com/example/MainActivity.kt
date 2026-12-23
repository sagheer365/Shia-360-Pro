package com.example

import android.Manifest
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.example.data.repository.ShiaIslamicEventsRepository
import com.example.notifications.DailyWisdomRepository
import com.example.notifications.DeviceLocationHelper
import com.example.notifications.NotificationDeliveryGate
import com.example.notifications.PrayerNotificationHelper
import com.example.search.SearchNavigationTarget
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.components.buildNavEnterTransition
import com.example.ui.components.buildNavExitTransition
import com.example.ui.screens.AmalDetailScreen
import com.example.ui.screens.AmalHubTab
import com.example.ui.screens.AmalNamazHubScreen
import com.example.ui.screens.DuaZiaratDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IslamicCalendarScreen
import com.example.ui.screens.IslamicEventDetailScreen
import com.example.ui.screens.MasumBiographyDetailScreen
import com.example.ui.screens.NamazDetailScreen
import com.example.ui.screens.SacredLibraryPagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpiritualJournalScreen
import com.example.ui.screens.SurahDetailScreen
import com.example.ui.screens.UniversalSearchScreen
import com.example.ui.screens.duaZiaratNextDisplayTitle
import com.example.ui.screens.sortDuasByPriority
import com.example.ui.screens.sortZiaratByPriority
import com.example.ui.theme.NoorAlHudaTheme
import com.example.ui.viewmodel.ContentState
import com.example.ui.viewmodel.MainViewModel

sealed class TopNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : TopNavDestination("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    data object Quran : TopNavDestination("quran", "Quran", Icons.Filled.Book, Icons.Outlined.Book)
    data object DuaZiarat : TopNavDestination("dua_ziarat", "Duas", Icons.Filled.Mosque, Icons.Outlined.Mosque)
    data object AmalNamaz : TopNavDestination("amal_namaz", "Amal", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
    data object IslamicCalendar : TopNavDestination("islamic_calendar", "Islamic Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth)
    data object Settings : TopNavDestination("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private var pendingEventId by mutableStateOf<String?>(null)
    private var pendingOpenDest by mutableStateOf<String?>(null)
    private var pendingWisdomNumber by mutableStateOf<Int?>(null)
    private var pendingSearchQuery by mutableStateOf<String?>(null)
    private var pendingSearchRefineMode by mutableStateOf(false)

    private fun handleIncomingNotificationIntent(incoming: Intent?) {
        if (incoming == null) return
        val readNotifId = incoming.getIntExtra(PrayerNotificationHelper.EXTRA_READ_NOTIFICATION_ID, -1)
        if (readNotifId > 0) {
            NotificationDeliveryGate.onNotificationReadOrDismissed(applicationContext, readNotifId)
        }
        incoming.getStringExtra(PrayerNotificationHelper.EXTRA_OPEN_EVENT_ID)?.let {
            if (it.isNotBlank()) pendingEventId = it
        }
        incoming.getStringExtra(PrayerNotificationHelper.EXTRA_OPEN_DEST)?.let {
            if (it.isNotBlank()) pendingOpenDest = it
        }
        val wisdomNum = incoming.getIntExtra(PrayerNotificationHelper.EXTRA_OPEN_WISDOM_NUMBER, -1)
        if (wisdomNum > 0) {
            pendingWisdomNumber = wisdomNum
        }
        incoming.getStringExtra(PrayerNotificationHelper.EXTRA_OPEN_SEARCH_QUERY)?.let { q ->
            if (q.isNotBlank()) {
                pendingSearchQuery = q
                pendingSearchRefineMode = incoming.getBooleanExtra(
                    PrayerNotificationHelper.EXTRA_SEARCH_REFINE_MODE,
                    false
                )
                pendingOpenDest = "universal_search"
            }
        }
    }

    private var displayManager: DisplayManager? = null
    private val highRefreshRateDisplayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) applyHighestRefreshRate()
        }

        override fun onDisplayRemoved(displayId: Int) = Unit

        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) applyHighestRefreshRate()
        }
    }

    private fun applyHighestRefreshRate() {
        runCatching {
            val dm = displayManager ?: getSystemService(DisplayManager::class.java).also {
                displayManager = it
            }
            val currentDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
            val currentMode = currentDisplay.mode ?: return
            val supportedModes = currentDisplay.supportedModes ?: return
            val matchingResolutionModes = supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            val bestMode = (if (matchingResolutionModes.isNotEmpty()) matchingResolutionModes else supportedModes.toList())
                .maxByOrNull { it.refreshRate } ?: return

            val params = window.attributes
            if (params.preferredDisplayModeId != bestMode.modeId) {
                params.preferredDisplayModeId = bestMode.modeId
                window.attributes = params
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.setFrameRatePowerSavingsBalanced(false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.WHITE))
        applyHighestRefreshRate()
        PrayerNotificationHelper.createNotificationChannel(this)
        handleIncomingNotificationIntent(intent)
        enableEdgeToEdge()
        setContent {

            val viewModel = mainViewModel
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NoorAlHudaTheme(
                themeMode = uiState.preferences.themeMode,
                isAutoDark = uiState.prayerSummary.isAutoDarkPeriod,
                accentColorKey = uiState.preferences.accentColorKey,
                interfaceFontScale = uiState.preferences.interfaceFontScale
            ) {
                NoorAlHudaApp(
                    viewModel = viewModel,
                    uiState = uiState,
                    initialEventId = pendingEventId,
                    initialOpenDest = pendingOpenDest,
                    initialSearchQuery = pendingSearchQuery,
                    initialSearchRefineMode = pendingSearchRefineMode,
                    onConsumeInitialNavigation = {
                        pendingEventId = null
                        pendingOpenDest = null
                        pendingSearchQuery = null
                        pendingSearchRefineMode = false
                    }
                )

                val firstLaunchPrefs = remember {
                    applicationContext.getSharedPreferences(
                        "shia_app_first_launch_prefs",
                        android.content.Context.MODE_PRIVATE
                    )
                }
                var showFirstInstallAboutDialog by remember {
                    mutableStateOf(!firstLaunchPrefs.getBoolean("has_seen_initial_about_popup", false))
                }
                val dismissFirstInstallAboutDialog = {
                    firstLaunchPrefs.edit().putBoolean("has_seen_initial_about_popup", true).apply()
                    showFirstInstallAboutDialog = false
                }

                if (showFirstInstallAboutDialog) {
                    Dialog(onDismissRequest = dismissFirstInstallAboutDialog) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .widthIn(max = 285.dp)
                                .fillMaxWidth()
                                .testTag("first_install_about_dialog")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "About Shia",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = """
                                        Shia is your Islamic companion, bringing you closer to Allah and the teachings of Ahlul Bayt (ع). Explore the Holy Quran, Duas, Ziyarat, Islamic Calendar, and more — all in one place.

                                        Our mission is to make Islamic knowledge and spirituality accessible to everyone.

                                        For reporting errors or requesting new features, contact us at:

                                        sagheersangi@gmail.com

                                        © 2026 Shia. All Rights Reserved.
                                    """.trimIndent(),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = dismissFirstInstallAboutDialog,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("first_install_about_close_button")
                                    ) {
                                        Text("Close", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                val activeWisdom = pendingWisdomNumber?.let { DailyWisdomRepository.getWisdomByNumber(it) }
                if (activeWisdom != null) {
                    AlertDialog(
                        onDismissRequest = { pendingWisdomNumber = null },
                        text = {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = activeWisdom.text,
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 22.sp,
                                    lineHeight = 40.sp,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { pendingWisdomNumber = null }) {
                                Text(
                                    text = "بند کریں",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingNotificationIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        val dm = displayManager ?: getSystemService(DisplayManager::class.java).also {
            displayManager = it
        }
        dm?.registerDisplayListener(highRefreshRateDisplayListener, null)
        applyHighestRefreshRate()
    }

    override fun onResume() {
        super.onResume()
        applyHighestRefreshRate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyHighestRefreshRate()
        }
    }

    override fun onStop() {
        displayManager?.unregisterDisplayListener(highRefreshRateDisplayListener)
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        mainViewModel.onTrimMemory(level)
    }
}

@Composable
fun NoorAlHudaApp(
    viewModel: MainViewModel,
    uiState: com.example.ui.viewmodel.AppUiState,
    initialEventId: String? = null,
    initialOpenDest: String? = null,
    initialSearchQuery: String? = null,
    initialSearchRefineMode: Boolean = false,
    onConsumeInitialNavigation: () -> Unit = {}
) {
    val context = LocalContext.current
    val appScope = rememberCoroutineScope()
    var askedStartupPermissions by remember { mutableStateOf(false) }
    val startupPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val locationGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locationGranted) {
            DeviceLocationHelper.fetchAndResolveLocation(
                context = context,
                scope = appScope,
                onLocationResolved = { loc ->
                    viewModel.setGpsLocation(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        cityName = loc.cityName,
                        countryName = loc.countryName,
                        timeZoneId = loc.timeZoneId,
                        elevationMeters = loc.elevationMeters
                    )
                }
            )
        }
        val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            results[Manifest.permission.POST_NOTIFICATIONS] == true
        if (notifGranted) {
            viewModel.onNotificationPermissionGranted()
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLiveClockNow()
                NotificationDeliveryGate.deliverNextIfTrayClear(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var duaInitialTab by remember { mutableStateOf("DUA") }
    var amalInitialTab by remember { mutableStateOf(AmalHubTab.NAMAZ) }

    val topDestinations = listOf(
        TopNavDestination.Home,
        TopNavDestination.Quran,
        TopNavDestination.DuaZiarat,
        TopNavDestination.AmalNamaz,
        TopNavDestination.IslamicCalendar,
        TopNavDestination.Settings
    )

    val showChrome = false

    fun navigateTop(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val isNotOnHome = currentDestination?.route != null &&
        currentDestination.route != TopNavDestination.Home.route

    BackHandler(enabled = isNotOnHome) {
        navController.popBackStack()
    }

    val transitionStyle = uiState.preferences.pageTransitionStyle
    val transitionDurationMs = uiState.preferences.pageTransitionDurationMs

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                when (val content = uiState.contentState) {
                    ContentState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    is ContentState.Error -> {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = content.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    is ContentState.Ready -> {
                        LaunchedEffect(Unit) {
                            if (askedStartupPermissions) return@LaunchedEffect
                            askedStartupPermissions = true
                            kotlinx.coroutines.delay(650L)

                            val ps = uiState.preferences.prayerSettings
                            val hasLocPerm = DeviceLocationHelper.hasLocationPermission(context)
                            if (hasLocPerm && (ps.useGpsLocation || ps.gpsLatitude == null)) {
                                DeviceLocationHelper.fetchAndResolveLocation(
                                    context = context,
                                    scope = appScope,
                                    onLocationResolved = { loc ->
                                        viewModel.setGpsLocation(
                                            latitude = loc.latitude,
                                            longitude = loc.longitude,
                                            cityName = loc.cityName,
                                            countryName = loc.countryName,
                                            timeZoneId = loc.timeZoneId,
                                            elevationMeters = loc.elevationMeters
                                        )
                                    }
                                )
                            }

                            val permsToRequest = mutableListOf<String>()
                            if (!hasLocPerm) {
                                permsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
                                permsToRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                            val anyNotificationFeatureEnabled =
                                ps.masterEnabled ||
                                    ps.islamicEventsNotificationEnabled ||
                                    ps.dailyQuranReminderEnabled ||
                                    ps.dailyDuaReminderEnabled
                            if (anyNotificationFeatureEnabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !PrayerNotificationHelper.hasNotificationPermission(context)
                            ) {
                                permsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (permsToRequest.isNotEmpty()) {
                                runCatching {
                                    startupPermissionsLauncher.launch(permsToRequest.toTypedArray())
                                }
                            }
                        }

                        LaunchedEffect(initialEventId, initialOpenDest, initialSearchQuery) {
                            if (!initialSearchQuery.isNullOrBlank()) {
                                viewModel.openSearchFromNotification(initialSearchQuery, initialSearchRefineMode)
                                navController.navigate("universal_search") {
                                    launchSingleTop = true
                                }
                                onConsumeInitialNavigation()
                            } else if (!initialEventId.isNullOrBlank()) {
                                navController.navigate("islamic_event/$initialEventId") {
                                    launchSingleTop = true
                                }
                                onConsumeInitialNavigation()
                            } else if (!initialOpenDest.isNullOrBlank()) {
                                navController.navigate(initialOpenDest) {
                                    launchSingleTop = true
                                }
                                onConsumeInitialNavigation()
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = TopNavDestination.Home.route,
                            enterTransition = {
                                buildNavEnterTransition(
                                    style = transitionStyle,
                                    durationMs = transitionDurationMs,
                                    forward = true
                                )
                            },
                            exitTransition = {
                                buildNavExitTransition(
                                    style = transitionStyle,
                                    durationMs = transitionDurationMs,
                                    forward = true
                                )
                            },
                            popEnterTransition = {
                                buildNavEnterTransition(
                                    style = transitionStyle,
                                    durationMs = transitionDurationMs,
                                    forward = false
                                )
                            },
                            popExitTransition = {
                                buildNavExitTransition(
                                    style = transitionStyle,
                                    durationMs = transitionDurationMs,
                                    forward = false
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(TopNavDestination.Home.route) {
                                HomeScreen(
                                    uiState = uiState,
                                    onOpenQuran = { navigateTop(TopNavDestination.Quran.route) },
                                    onOpenDuas = {
                                        duaInitialTab = "DUA"
                                        navigateTop(TopNavDestination.DuaZiarat.route)
                                    },
                                    onOpenZiarat = {
                                        duaInitialTab = "ZIARAT"
                                        navigateTop(TopNavDestination.DuaZiarat.route)
                                    },
                                    onOpenNamaz = {
                                        amalInitialTab = AmalHubTab.NAMAZ
                                        navigateTop(TopNavDestination.AmalNamaz.route)
                                    },
                                    onOpenAmal = {
                                        amalInitialTab = AmalHubTab.AMAL
                                        navigateTop(TopNavDestination.AmalNamaz.route)
                                    },
                                    onOpenTasbih = {
                                        amalInitialTab = AmalHubTab.TASBIH
                                        navigateTop(TopNavDestination.AmalNamaz.route)
                                    },
                                    onOpenMasumeen = {
                                        amalInitialTab = AmalHubTab.MASUMEEN
                                        navigateTop(TopNavDestination.AmalNamaz.route)
                                    },
                                    onOpenIslamicCalendar = {
                                        navigateTop(TopNavDestination.IslamicCalendar.route)
                                    },
                                    onOpenSpiritualJournal = {
                                        navigateTop("spiritual_journal")
                                    },
                                    onOpenPrayerSettings = { navigateTop(TopNavDestination.Settings.route) },
                                    onOpenSearch = { navigateTop("universal_search") },
                                    onSyncAstronomyNow = { viewModel.syncAstronomyNow() },
                                    onSelectCity = { viewModel.setSelectedCity(it) },
                                    onUpdateGpsLocation = { loc ->
                                        viewModel.setGpsLocation(
                                            latitude = loc.latitude,
                                            longitude = loc.longitude,
                                            cityName = loc.cityName,
                                            countryName = loc.countryName,
                                            timeZoneId = loc.timeZoneId,
                                            elevationMeters = loc.elevationMeters
                                        )
                                    },
                                    onShouldCheckInitialLocation = { viewModel.markInitialHomeLocationChecked() },
                                    onToggleDarkMode = { viewModel.toggleDarkLightQuick() }
                                )
                            }

                            composable("universal_search") {
                                val searchUiState by viewModel.searchUiState.collectAsStateWithLifecycle()
                                UniversalSearchScreen(
                                    uiState = searchUiState,
                                    onBack = { navController.popBackStack() },
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onSubmitQuery = { viewModel.submitSearchQuery(it) },
                                    onSelectFilter = { viewModel.selectSearchFilter(it) },
                                    onToggleFavorite = { viewModel.toggleFavoriteSearch(it) },
                                    onDeleteHistoryItem = { viewModel.deleteSearchHistoryItem(it) },
                                    onClearHistory = { viewModel.clearSearchHistory() },
                                    onTriggerOnlineSearch = { viewModel.triggerOnlineSearchForCurrentQuery() },
                                    onSyncPendingNow = { viewModel.syncPendingSearchesNow() },
                                    onDismissPendingSearch = { viewModel.dismissPendingSearch(it) },
                                    onConfirmTopicReview = { viewModel.confirmUnreviewedTopic(it) },
                                    onRejectTopicReview = { norm, orig ->
                                        viewModel.rejectUnreviewedTopicForRefinement(norm, orig)
                                    },
                                    onConsumeRefineRequest = { viewModel.clearRefineRequest() },
                                    onPrewarmSearch = { viewModel.prewarmSearchEngine() },
                                    onRecordHistory = { viewModel.recordSearchQueryOnly(it) },
                                    onOpenDirectQuranTarget = { surahNum, ayahNum ->
                                        navController.navigate("surah/$surahNum?ayah=$ayahNum")
                                    },
                                    onSelectResult = { result ->
                                        when (val target = result.target) {
                                            is SearchNavigationTarget.QuranAyat -> {
                                                navController.navigate("surah/${target.surahNumber}?ayah=${target.ayahNumber}")
                                            }
                                            is SearchNavigationTarget.DuaZiarat -> {
                                                navController.navigate(
                                                    "dua_ziarat/${Uri.encode(target.entryId)}?verseIndex=${target.verseIndex}&tab=${Uri.encode(target.preferredTab)}"
                                                )
                                            }
                                            is SearchNavigationTarget.Namaz -> {
                                                navController.navigate(
                                                    "namaz/${Uri.encode(target.namazId)}?stepIndex=${target.stepIndex}"
                                                )
                                            }
                                            is SearchNavigationTarget.Amal -> {
                                                navController.navigate(
                                                    "amal/${Uri.encode(target.amalId)}?itemIndex=${target.itemIndex}"
                                                )
                                            }
                                            is SearchNavigationTarget.AmalPdfPage -> {
                                                navController.navigate(
                                                    "amal_pdf/${target.pdfPageNumber}?title=${Uri.encode(target.titleUr)}&question=${Uri.encode(target.questionUr)}"
                                                )
                                            }
                                            is SearchNavigationTarget.MasumBiography -> {
                                                navController.navigate(
                                                    "masum_bio/${target.masumOrder}?section=${Uri.encode(target.sectionKey)}"
                                                )
                                            }
                                            is SearchNavigationTarget.IslamicEvent -> {
                                                navController.navigate("islamic_event/${Uri.encode(target.eventId)}")
                                            }
                                        }
                                    }
                                )
                            }

                            composable(TopNavDestination.Quran.route) {
                                if (content.surahs.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureQuranLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                } else {
                                    LaunchedEffect(Unit) { viewModel.ensureDuaZiaratLoaded() }
                                    SacredLibraryPagerScreen(
                                        surahs = content.surahs,
                                        duas = content.duas,
                                        ziarat = content.ziarat,
                                        initialPage = 0,
                                        preferences = uiState.preferences,
                                        transitionStyle = transitionStyle,
                                        onBack = { navController.popBackStack() },
                                        onSelectSurah = { surahNum ->
                                            navController.navigate("surah/$surahNum")
                                        },
                                        onSelectDuaZiarat = { id ->
                                            navController.navigate("dua_ziarat/$id")
                                        },
                                        onOpenSearch = { navigateTop("universal_search") },
                                        onSelectSurahAyah = { surahNum, ayahNum ->
                                            navController.navigate("surah/$surahNum?ayah=$ayahNum")
                                        }
                                    )
                                }
                            }

                            composable(
                                route = "surah/{surahNumber}?ayah={ayah}",
                                arguments = listOf(
                                    navArgument("surahNumber") { type = NavType.IntType },
                                    navArgument("ayah") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    }
                                )
                            ) { backStackEntry ->
                                val num = backStackEntry.arguments?.getInt("surahNumber") ?: 1
                                val initialAyah = backStackEntry.arguments?.getInt("ayah") ?: -1
                                val surah = content.surahs.firstOrNull { it.number == num }
                                if (surah != null) {
                                    val nextSurah = remember(surah.number, content.surahs) {
                                        if (surah.number < 114) {
                                            content.surahs.firstOrNull { it.number == surah.number + 1 }
                                        } else {
                                            null
                                        }
                                    }
                                    val nextSurahLabel = remember(nextSurah) {
                                        nextSurah?.arabicName
                                    }
                                    SurahDetailScreen(
                                        surah = surah,
                                        preferences = uiState.preferences,
                                        initialAyahNumber = initialAyah,
                                        onBack = { navController.popBackStack() },
                                        onAdjustFont = { viewModel.adjustArabicFontSize(it) },
                                        onSetArabicFontSize = { viewModel.setArabicFontSize(it) },
                                        onSetUrduFontSize = { viewModel.setUrduFontSize(it) },
                                        onSetEnglishFontSize = { viewModel.setEnglishFontSize(it) },
                                        onSetThemeMode = { viewModel.setThemeMode(it) },
                                        onToggleUrdu = { viewModel.setShowUrdu(it) },
                                        onToggleTransliteration = { viewModel.setShowTransliteration(it) },
                                        onToggleTranslation = { viewModel.setShowTranslation(it) },
                                        onSelectQuranTafsir = { viewModel.setSelectedQuranTafsir(it) },
                                        onToggleBookmark = { sNum, aNum -> viewModel.toggleQuranBookmark(sNum, aNum) },
                                        onSaveLastRead = { sNum, aNum -> viewModel.saveLastReadQuran(sNum, aNum) },
                                        onSaveSurahProgress = { sNum, prog -> viewModel.saveSurahReadProgress(sNum, prog) },
                                        onNavigateToSurah = { targetSurah ->
                                            val currentDestId = navController.currentDestination?.id
                                            navController.navigate("surah/$targetSurah") {
                                                if (currentDestId != null) {
                                                    popUpTo(currentDestId) { inclusive = true }
                                                }
                                            }
                                        },
                                        nextSurahTitle = nextSurahLabel
                                    )
                                } else if (content.surahs.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureQuranLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            composable(TopNavDestination.DuaZiarat.route) {
                                if (content.duas.isEmpty() && content.ziarat.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureDuaZiaratLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                } else {
                                    LaunchedEffect(Unit) { viewModel.ensureQuranLoaded() }
                                    SacredLibraryPagerScreen(
                                        surahs = content.surahs,
                                        duas = content.duas,
                                        ziarat = content.ziarat,
                                        initialPage = if (duaInitialTab == "ZIARAT") 2 else 1,
                                        preferences = uiState.preferences,
                                        transitionStyle = transitionStyle,
                                        onBack = { navController.popBackStack() },
                                        onSelectSurah = { surahNum ->
                                            navController.navigate("surah/$surahNum")
                                        },
                                        onSelectDuaZiarat = { id ->
                                            navController.navigate("dua_ziarat/$id")
                                        },
                                        onOpenSearch = { navigateTop("universal_search") }
                                    )
                                }
                            }

                            composable(
                                route = "dua_ziarat/{entryId}?verseIndex={verseIndex}&tab={tab}",
                                arguments = listOf(
                                    navArgument("entryId") { type = NavType.StringType },
                                    navArgument("verseIndex") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    },
                                    navArgument("tab") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("entryId").orEmpty()
                                val verseIndex = backStackEntry.arguments?.getInt("verseIndex") ?: -1
                                val tab = backStackEntry.arguments?.getString("tab").orEmpty()
                                val entry = content.duas.firstOrNull { it.id == id }
                                    ?: content.ziarat.firstOrNull { it.id == id }
                                if (entry != null) {
                                    val nextEntry = remember(entry.id, entry.type, content.duas, content.ziarat) {
                                        val orderedList = if (entry.type.equals("ZIARAT", ignoreCase = true)) {
                                            sortZiaratByPriority(content.ziarat)
                                        } else {
                                            sortDuasByPriority(content.duas)
                                        }
                                        val currentIdx = orderedList.indexOfFirst { it.id == entry.id }
                                        if (currentIdx >= 0 && currentIdx + 1 < orderedList.size) {
                                            orderedList[currentIdx + 1]
                                        } else {
                                            null
                                        }
                                    }
                                    val nextEntryTitle = remember(nextEntry) {
                                        nextEntry?.let { duaZiaratNextDisplayTitle(it) }
                                    }
                                    DuaZiaratDetailScreen(
                                        entry = entry,
                                        preferences = uiState.preferences,
                                        initialVerseIndex = verseIndex,
                                        initialLanguageTab = tab,
                                        onBack = { navController.popBackStack() },
                                        onAdjustFont = { viewModel.adjustArabicFontSize(it) },
                                        onSetArabicFontSize = { viewModel.setArabicFontSize(it) },
                                        onSetUrduFontSize = { viewModel.setUrduFontSize(it) },
                                        onSetThemeMode = { viewModel.setThemeMode(it) },
                                        onToggleUrdu = { viewModel.setShowUrdu(it) },
                                        onToggleTransliteration = { viewModel.setShowTransliteration(it) },
                                        onToggleTranslation = { viewModel.setShowTranslation(it) },
                                        onSaveLastReadDua = { eId, eTitle -> viewModel.saveLastReadDua(eId, eTitle) },
                                        nextEntryTitle = nextEntryTitle,
                                        onNavigateToNextEntry = nextEntry?.let { next ->
                                            { activeTab ->
                                                val currentDestId = navController.currentDestination?.id
                                                val safeTab = Uri.encode(activeTab)
                                                navController.navigate("dua_ziarat/${Uri.encode(next.id)}?verseIndex=-1&tab=$safeTab") {
                                                    if (currentDestId != null) {
                                                        popUpTo(currentDestId) { inclusive = true }
                                                    }
                                                }
                                            }
                                        }
                                    )
                                } else if (content.duas.isEmpty() && content.ziarat.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureDuaZiaratLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            composable(TopNavDestination.AmalNamaz.route) {
                                if (content.namazGuides.isEmpty() && content.amalList.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureAmalNamazLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                } else {
                                    LaunchedEffect(content.urduResearchBiographies.isEmpty()) {
                                        if (content.urduResearchBiographies.isEmpty()) {
                                            viewModel.ensureAmalNamazLoaded()
                                        }
                                    }
                                    AmalNamazHubScreen(
                                        namazGuides = content.namazGuides,
                                        amalList = content.amalList,
                                        masumeen = content.masumeen,
                                        occasions = content.occasions,
                                        preferences = uiState.preferences,
                                        urduResearchBiographies = content.urduResearchBiographies,
                                        urduResearchMetadata = content.urduResearchMetadata,
                                        initialTab = amalInitialTab,
                                        onBack = { navController.popBackStack() },
                                        onSelectNamaz = { id -> navController.navigate("namaz/$id") },
                                        onSelectAmal = { id -> navController.navigate("amal/$id") },
                                        onOpenAmalPdf = { pageNum, titleUr, questionUr ->
                                            navController.navigate(
                                                "amal_pdf/$pageNum?title=${Uri.encode(titleUr)}&question=${Uri.encode(questionUr)}"
                                            )
                                        },
                                        onSelectMasum = { order -> navController.navigate("masum_bio/$order") },
                                        onIncrementTasbih = { viewModel.incrementTasbih() },
                                        onResetTasbih = { viewModel.resetTasbih() },
                                        onSelectTasbihPhase = { viewModel.selectTasbihPhase(it) },
                                        onOpenSearch = { navigateTop("universal_search") }
                                    )
                                }
                            }

                            composable(
                                route = "amal_pdf/{pageNumber}?title={title}&question={question}",
                                arguments = listOf(
                                    navArgument("pageNumber") {
                                        type = NavType.IntType
                                        defaultValue = 16
                                    },
                                    navArgument("title") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("question") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val pageNumber = backStackEntry.arguments?.getInt("pageNumber") ?: 16
                                val title = backStackEntry.arguments?.getString("title").orEmpty()
                                val question = backStackEntry.arguments?.getString("question").orEmpty()
                                com.example.ui.screens.AmalPdfViewerScreen(
                                    initialPageNumber = pageNumber,
                                    selectedTitle = title,
                                    selectedQuestion = question,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = "masum_bio/{masumOrder}?section={section}",
                                arguments = listOf(
                                    navArgument("masumOrder") { type = NavType.IntType },
                                    navArgument("section") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val order = backStackEntry.arguments?.getInt("masumOrder") ?: 1
                                val section = backStackEntry.arguments?.getString("section").orEmpty()
                                val bio = content.masumeenBiographies.firstOrNull { it.order == order }
                                val urduResearchBio = remember(bio, content.urduResearchBiographies) {
                                    if (bio != null) {
                                        viewModel.matchUrduResearchForBiography(bio, content.urduResearchBiographies)
                                    } else {
                                        null
                                    }
                                }
                                if (bio != null) {
                                    LaunchedEffect(content.urduResearchBiographies.isEmpty()) {
                                        if (content.urduResearchBiographies.isEmpty()) {
                                            viewModel.ensureAmalNamazLoaded()
                                        }
                                    }
                                    MasumBiographyDetailScreen(
                                        biography = bio,
                                        preferences = uiState.preferences,
                                        urduResearchBiography = urduResearchBio,
                                        initialSectionKey = section,
                                        onBack = { navController.popBackStack() },
                                        onAdjustFont = { viewModel.adjustArabicFontSize(it) }
                                    )
                                } else if (content.masumeenBiographies.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureAmalNamazLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            composable(
                                route = "namaz/{namazId}?stepIndex={stepIndex}",
                                arguments = listOf(
                                    navArgument("namazId") { type = NavType.StringType },
                                    navArgument("stepIndex") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    }
                                )
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("namazId").orEmpty()
                                val stepIndex = backStackEntry.arguments?.getInt("stepIndex") ?: -1
                                val guide = content.namazGuides.firstOrNull { it.id == id }
                                if (guide != null) {
                                    NamazDetailScreen(
                                        guide = guide,
                                        preferences = uiState.preferences,
                                        initialStepIndex = stepIndex,
                                        onBack = { navController.popBackStack() },
                                        onAdjustFont = { viewModel.adjustArabicFontSize(it) },
                                        onToggleTransliteration = { viewModel.setShowTransliteration(it) },
                                        onToggleTranslation = { viewModel.setShowTranslation(it) }
                                    )
                                } else if (content.namazGuides.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureAmalNamazLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            composable(
                                route = "amal/{amalId}?itemIndex={itemIndex}",
                                arguments = listOf(
                                    navArgument("amalId") { type = NavType.StringType },
                                    navArgument("itemIndex") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    }
                                )
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("amalId").orEmpty()
                                val itemIndex = backStackEntry.arguments?.getInt("itemIndex") ?: -1
                                val amal = content.amalList.firstOrNull { it.id == id }
                                if (amal != null) {
                                    AmalDetailScreen(
                                        amal = amal,
                                        preferences = uiState.preferences,
                                        initialItemIndex = itemIndex,
                                        onBack = { navController.popBackStack() },
                                        onAdjustFont = { viewModel.adjustArabicFontSize(it) },
                                        onToggleTransliteration = { viewModel.setShowTransliteration(it) },
                                        onToggleTranslation = { viewModel.setShowTranslation(it) }
                                    )
                                } else if (content.amalList.isEmpty()) {
                                    LaunchedEffect(Unit) { viewModel.ensureAmalNamazLoaded() }
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }


                            composable(TopNavDestination.IslamicCalendar.route) {
                                IslamicCalendarScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onSelectEvent = { eventId ->
                                        navController.navigate("islamic_event/$eventId")
                                    },
                                    onOpenDuaZiarat = { duaId ->
                                        navController.navigate("dua_ziarat/$duaId")
                                    },
                                    onAdjustHijriDays = { viewModel.setHijriDateAdjustmentDays(it) },
                                    onSetIslamicEventsEnabled = { viewModel.setIslamicEventsNotificationEnabled(it) },
                                    onSetWiladatEnabled = { viewModel.setWiladatNotificationsEnabled(it) },
                                    onSetShahadatEnabled = { viewModel.setShahadatNotificationsEnabled(it) },
                                    onSetShuhadaKarbalaEnabled = { viewModel.setShuhadaKarbalaNotificationsEnabled(it) },
                                    onSetEventNotifyOnDay = { viewModel.setEventNotifyOnDay(it) },
                                    onSetEventNotify1Day = { viewModel.setEventNotify1DayBefore(it) },
                                    onSetEventNotify3Days = { viewModel.setEventNotify3DaysBefore(it) },
                                    onSetEventNotify7Days = { viewModel.setEventNotify7DaysBefore(it) },
                                    onSetEventLanguage = { viewModel.setEventNotificationLanguage(it) }
                                )
                            }

                            composable("spiritual_journal") {
                                val journalSnap by viewModel.journalSnapshot.collectAsStateWithLifecycle()
                                LaunchedEffect(content.surahs.isEmpty()) {
                                    if (content.surahs.isEmpty()) {
                                        viewModel.ensureQuranLoaded()
                                    }
                                }
                                SpiritualJournalScreen(
                                    snapshot = journalSnap,
                                    surahs = content.surahs,
                                    onBack = { navController.popBackStack() },
                                    onSaveDiaryEntry = { id, title, body, mood, dateIso, createdAt ->
                                        viewModel.saveDiaryEntry(id, title, body, mood, dateIso, createdAt)
                                    },
                                    onDeleteDiaryEntry = { viewModel.deleteDiaryEntry(it) },
                                    onSavePersonalDua = { id, title, arabic, personal, cat, fav, createdAt ->
                                        viewModel.savePersonalDua(id, title, arabic, personal, cat, fav, createdAt)
                                    },
                                    onTogglePersonalDuaFavorite = { viewModel.togglePersonalDuaFavorite(it) },
                                    onDeletePersonalDua = { viewModel.deletePersonalDua(it) },
                                    onSetPrayerCompleted = { dateIso, prayer, done ->
                                        viewModel.setPrayerCompleted(dateIso, prayer, done)
                                    },
                                    onSaveQuranLog = { id, dateIso, sNum, sName, sAyah, eAyah, cnt, notes, createdAt ->
                                        viewModel.saveQuranReadingLog(id, dateIso, sNum, sName, sAyah, eAyah, cnt, notes, createdAt)
                                    },
                                    onDeleteQuranLog = { viewModel.deleteQuranReadingLog(it) },
                                    onSaveDailyMood = { dateIso, mood, note ->
                                        viewModel.saveDailyMood(dateIso, mood, note)
                                    },
                                    onSaveGoodDeed = { id, dateIso, title, details, createdAt ->
                                        viewModel.saveGoodDeed(id, dateIso, title, details, createdAt)
                                    },
                                    onDeleteGoodDeed = { viewModel.deleteGoodDeed(it) },
                                    onSetJournalLock = { enabled, pin ->
                                        viewModel.setJournalLock(enabled, pin)
                                    },
                                    onVerifyPin = { viewModel.verifyJournalPin(it) },
                                    onExportJournalBackup = { viewModel.exportJournalBackupSync() }
                                )
                            }

                            composable(
                                route = "islamic_event/{eventId}",
                                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val eventId = backStackEntry.arguments?.getString("eventId").orEmpty()
                                val event = ShiaIslamicEventsRepository.getEventById(eventId)
                                if (event != null) {
                                    IslamicEventDetailScreen(
                                        event = event,
                                        uiState = uiState,
                                        onBack = { navController.popBackStack() },
                                        onOpenDuaZiarat = { duaId ->
                                            navController.navigate("dua_ziarat/$duaId")
                                        }
                                    )
                                }
                            }

                            composable(TopNavDestination.Settings.route) {
                                SettingsScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    // A. Appearance, Homepage Layout & Page Transition Animation
                                    onSetThemeMode = { viewModel.setThemeMode(it) },
                                    onSetAccentColorKey = { viewModel.setAccentColorKey(it) },
                                    onSetInterfaceFontScale = { viewModel.setInterfaceFontScale(it) },
                                    onSetHomepageLayoutStyle = { viewModel.setHomepageLayoutStyle(it) },
                                    onSetPageTransitionStyle = { viewModel.setPageTransitionStyle(it) },
                                    onSetPageTransitionDurationMs = { viewModel.setPageTransitionDurationMs(it) },
                                    // B. Language & Typography
                                    onSetAppLanguage = { viewModel.setAppLanguage(it) },
                                    onSetArabicFontSize = { viewModel.setArabicFontSize(it) },
                                    onSetUrduFontSize = { viewModel.setUrduFontSize(it) },
                                    onSetEnglishFontSize = { viewModel.setEnglishFontSize(it) },
                                    // C. Quran Preferences
                                    onSetShowUrdu = { viewModel.setShowUrdu(it) },
                                    onSetShowTransliteration = { viewModel.setShowTransliteration(it) },
                                    onSetShowTranslation = { viewModel.setShowTranslation(it) },
                                    onSetShowQuranTranslation = { viewModel.setShowQuranTranslation(it) },
                                    onSetDefaultTranslationLanguage = { viewModel.setDefaultTranslationLanguage(it) },
                                    onSetSelectedQuranTafsir = { viewModel.setSelectedQuranTafsir(it) },
                                    onSetRememberLastReadQuran = { viewModel.setRememberLastReadQuran(it) },
                                    onRemoveQuranBookmark = { viewModel.removeQuranBookmark(it) },
                                    onClearAllQuranBookmarks = { viewModel.clearAllQuranBookmarks() },
                                    onOpenSurah = { surahNum -> navController.navigate("surah/$surahNum") },
                                    // D. Dua & Ziyarat Preferences
                                    onSetDefaultDuaLanguage = { viewModel.setDefaultDuaLanguage(it) },
                                    onSetLineSpacingMultiplier = { viewModel.setLineSpacingMultiplier(it) },
                                    onSetTextAlignmentPref = { viewModel.setTextAlignmentPref(it) },
                                    onSetRememberLastReadDua = { viewModel.setRememberLastReadDua(it) },
                                    onOpenDuaZiarat = { id -> navController.navigate("dua_ziarat/$id") },
                                    // E. Location, Prayer Calculation, Solar Arc & Calendar
                                    onSetUseGpsLocation = { viewModel.setUseGpsLocation(it) },
                                    onUpdateGpsLocation = { loc ->
                                        viewModel.setGpsLocation(
                                            latitude = loc.latitude,
                                            longitude = loc.longitude,
                                            cityName = loc.cityName,
                                            countryName = loc.countryName,
                                            timeZoneId = loc.timeZoneId,
                                            elevationMeters = loc.elevationMeters
                                        )
                                    },
                                    onSelectCity = { viewModel.setSelectedCity(it) },
                                    onSetJafariMethod = { viewModel.setJafariMethod(it) },
                                    onSetSolarArcAnimationEnabled = { viewModel.setSolarArcAnimationEnabled(it) },
                                    onSetShowSunriseSunset = { viewModel.setShowSunriseSunset(it) },
                                    onSetShowLiveSunPosition = { viewModel.setShowLiveSunPosition(it) },
                                    onSetShowMoonTracking = { viewModel.setShowMoonTracking(it) },
                                    onSetShowMoonRiseSet = { viewModel.setShowMoonRiseSet(it) },
                                    onSetShowMoonPhaseDetails = { viewModel.setShowMoonPhaseDetails(it) },
                                    onSetAutoAstronomicalSyncEnabled = { viewModel.setAutoAstronomicalSyncEnabled(it) },
                                    onSyncAstronomyNow = { viewModel.syncAstronomyNow() },
                                    onSetHijriDateAdjustmentDays = { viewModel.setHijriDateAdjustmentDays(it) },
                                    onSetUse24HourFormat = { viewModel.setUse24HourFormat(it) },
                                    onOpenIslamicCalendar = { navigateTop(TopNavDestination.IslamicCalendar.route) },
                                    // F. Notifications & Smart Alarms
                                    onSetMasterAlerts = { viewModel.setMasterAlertsEnabled(it) },
                                    onSetReminderMinutes = { viewModel.setReminderMinutesBefore(it) },
                                    onSetAlarmMode = { viewModel.setAlarmMode(it) },
                                    onSetCustomAdhanUri = { uri, title -> viewModel.setCustomAdhanUri(uri, title) },
                                    onSetSoundEnabled = { viewModel.setSoundEnabled(it) },
                                    onSetVibrateEnabled = { viewModel.setVibrateEnabled(it) },
                                    onSetPrayerEnabled = { key, enabled -> viewModel.setPrayerEnabled(key, enabled) },
                                    onAdjustPrayerOffset = { key, delta -> viewModel.adjustPrayerOffset(key, delta) },
                                    onSetDailyQuranReminder = { viewModel.setDailyQuranReminderEnabled(it) },
                                    onSetDailyDuaReminder = { viewModel.setDailyDuaReminderEnabled(it) },
                                    onSetIslamicEventsNotification = { viewModel.setIslamicEventsNotificationEnabled(it) },
                                    onSetWiladatNotifications = { viewModel.setWiladatNotificationsEnabled(it) },
                                    onSetShahadatNotifications = { viewModel.setShahadatNotificationsEnabled(it) },
                                    onSetShuhadaKarbalaNotifications = { viewModel.setShuhadaKarbalaNotificationsEnabled(it) },
                                    onSetEventNotifyOnDay = { viewModel.setEventNotifyOnDay(it) },
                                    onSetEventNotify1DayBefore = { viewModel.setEventNotify1DayBefore(it) },
                                    onSetEventNotify3DaysBefore = { viewModel.setEventNotify3DaysBefore(it) },
                                    onSetEventNotify7DaysBefore = { viewModel.setEventNotify7DaysBefore(it) },
                                    onSetEventNotificationLanguage = { viewModel.setEventNotificationLanguage(it) },
                                    onSetCustomNotificationTime = { h, m -> viewModel.setCustomNotificationTime(h, m) },
                                    onResetNotificationSettings = { viewModel.resetNotificationSettings() },
                                    onSendDemoTestAlert = { viewModel.sendDemoTestNotification() },
                                    onSendTestAlert = { viewModel.sendTestPrayerNotification() },
                                    onSendTestWiladatAlert = { viewModel.sendTestWiladatNotification() },
                                    onSendTestShahadatAlert = { viewModel.sendTestShahadatNotification() },
                                    // G. Backup Export & Import
                                    onExportBackupJson = { viewModel.exportBackupJson() },
                                    onImportBackupJson = { viewModel.importBackupJson(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
