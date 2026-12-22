package com.example.ui.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.astronomy.AstronomicalCacheStatus
import com.example.astronomy.AstronomicalCalculator
import com.example.astronomy.AstronomicalSyncScheduler
import com.example.astronomy.DailyAstronomicalData
import com.example.data.model.AmalEntry
import com.example.data.model.DuaZiaratEntry
import com.example.data.model.HomepageLayoutStyle
import com.example.data.model.IslamicOccasion
import com.example.data.model.JafariCalculationMethod
import com.example.data.model.MasumBiography
import com.example.data.model.MasumInfo
import com.example.data.model.NamazGuide
import com.example.data.model.PageTransitionStyle
import com.example.data.model.PrayerAlarmMode
import com.example.data.model.PrayerKey
import com.example.data.model.QuranTafsirSelection
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.model.UrduMasumResearchBiography
import com.example.data.model.UrduResearchProjectMetadata
import com.example.data.model.UserPreferences
import com.example.data.local.PersonalDuaEntity
import com.example.data.repository.AstronomicalRepository
import com.example.data.repository.OfflineContentRepository
import com.example.data.repository.ShiaIslamicEventsRepository
import com.example.data.repository.SpiritualJournalRepository
import com.example.data.repository.SpiritualJournalSnapshot
import com.example.data.repository.UserPreferencesRepository
import android.net.NetworkCapabilities
import com.example.data.local.ShiaAppDatabase
import com.example.notifications.PrayerNotificationHelper
import com.example.notifications.ShiaPrayerTimeCalculator
import com.example.search.PendingSearchRecord
import com.example.search.PendingSearchSyncScheduler
import com.example.search.SearchFilterGroup
import com.example.search.SearchHistoryRecord
import com.example.search.SearchSuggestionItem
import com.example.search.SearchSyncStatus
import com.example.search.UniversalSearchRepository
import com.example.search.UniversalSearchResponse
import com.example.search.UnreviewedTopicReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.util.TimeZone
import kotlin.math.abs

sealed interface ContentState {
    data object Loading : ContentState
    data class Ready(
        val surahs: List<Surah> = emptyList(),
        val duas: List<DuaZiaratEntry> = emptyList(),
        val ziarat: List<DuaZiaratEntry> = emptyList(),
        val namazGuides: List<NamazGuide> = emptyList(),
        val amalList: List<AmalEntry> = emptyList(),
        val masumeen: List<MasumInfo> = emptyList(),
        val masumeenBiographies: List<MasumBiography> = emptyList(),
        val urduResearchBiographies: List<UrduMasumResearchBiography> = emptyList(),
        val urduResearchMetadata: UrduResearchProjectMetadata? = null,
        val occasions: List<IslamicOccasion> = emptyList()
    ) : ContentState

    data class Error(val message: String) : ContentState
}

private data class AstroSyncUiMeta(
    val isSyncingAstronomy: Boolean = false,
    val lastSyncMessage: String? = null,
    val cacheStatus: AstronomicalCacheStatus? = null
)

data class AppUiState(
    val contentState: ContentState = ContentState.Ready(),
    val preferences: UserPreferences = UserPreferences(),
    val prayerSummary: ShiaPrayerTimeCalculator.DailyPrayerSummary =
        ShiaPrayerTimeCalculator.calculateForToday(UserPreferences().prayerSettings),
    val sevenDayForecast: List<DailyAstronomicalData> = emptyList(),
    val cacheStatus: AstronomicalCacheStatus? = null,
    val isSyncingAstronomy: Boolean = false,
    val lastSyncMessage: String? = null
)

data class UniversalSearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilterGroup = SearchFilterGroup.ALL,
    val isIndexing: Boolean = false,
    val indexedDocCount: Int = 0,
    val isSearching: Boolean = false,
    val syncStatus: SearchSyncStatus = SearchSyncStatus.AVAILABLE_OFFLINE,
    val isOnline: Boolean = false,
    val pendingQueue: List<PendingSearchRecord> = emptyList(),
    val unreviewedTopic: UnreviewedTopicReview? = null,
    val savedOfflineTopicsCount: Int = 0,
    val refineRequested: Boolean = false,
    val response: UniversalSearchResponse = UniversalSearchResponse(query = ""),
    val suggestions: List<SearchSuggestionItem> = emptyList(),
    val history: List<SearchHistoryRecord> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val contentRepo = OfflineContentRepository(application)
    private val prefsRepo = UserPreferencesRepository(application)
    private val astroRepo by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AstronomicalRepository(application, prefsRepo = prefsRepo)
    }
    private val searchRepo by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        UniversalSearchRepository(application, contentRepo = contentRepo)
    }
    private val journalRepo by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SpiritualJournalRepository(application)
    }

    val journalSnapshot: StateFlow<SpiritualJournalSnapshot> = flow {
        emitAll(journalRepo.journalSnapshotFlow)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SpiritualJournalSnapshot()
        )

    private val _contentState = MutableStateFlow<ContentState>(ContentState.Ready())
    private val _liveNowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _syncMeta = MutableStateFlow(AstroSyncUiMeta())

    private val _searchQuery = MutableStateFlow("")
    private val _searchFilter = MutableStateFlow(SearchFilterGroup.ALL)
    private val _searchMeta = MutableStateFlow(
        Triple(false, 0, UniversalSearchResponse(query = ""))
    )
    private val _isSearching = MutableStateFlow(false)
    private val _searchSyncStatus = MutableStateFlow(SearchSyncStatus.AVAILABLE_OFFLINE)
    private val _isOnline = MutableStateFlow(false)
    private val _refineRequested = MutableStateFlow(false)
    private val _cachedHistory = MutableStateFlow<List<SearchHistoryRecord>>(emptyList())
    private val _searchSuggestions = MutableStateFlow(UniversalSearchRepository.POPULAR_QUERIES)

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var timeChangeReceiver: BroadcastReceiver? = null
    private val contentLoadMutex = Mutex()
    @Volatile
    private var hasPerformedInitialHomeLocationCheck = false

    fun markInitialHomeLocationChecked(): Boolean {
        if (hasPerformedInitialHomeLocationCheck) return false
        hasPerformedInitialHomeLocationCheck = true
        return true
    }

    private fun buildInitialContentState(): ContentState.Ready {
        val amalCatalog = contentRepo.peekCachedAmalNamaz()
        return ContentState.Ready(
            surahs = contentRepo.peekCachedQuran().orEmpty(),
            duas = contentRepo.peekCachedDuas().orEmpty(),
            ziarat = contentRepo.peekCachedZiarat().orEmpty(),
            namazGuides = amalCatalog?.namazGuides.orEmpty(),
            amalList = amalCatalog?.amalList.orEmpty(),
            masumeen = amalCatalog?.masumeen.orEmpty(),
            masumeenBiographies = contentRepo.peekCachedMasumeenBiographies().orEmpty(),
            urduResearchBiographies = contentRepo.peekCachedUrduResearchBiographies().orEmpty(),
            urduResearchMetadata = contentRepo.peekCachedUrduResearchMetadata(),
            occasions = amalCatalog?.occasions.orEmpty()
        )
    }

    private val sevenDayForecastFlow = combine(
        prefsRepo.userPreferencesFlow,
        _liveNowMillis
    ) { prefs, nowMs ->
        val city = ShiaPrayerTimeCalculator.resolveActiveCity(prefs.prayerSettings)
        val localDateIso = AstronomicalCalculator.localDateIso(nowMs, city.timeZoneId)
        Triple(city, prefs.prayerSettings.hijriDateAdjustmentDays, localDateIso)
    }
        .distinctUntilChanged()
        .flatMapLatest { (city, adj, _) ->
            astroRepo.observeSevenDayForecast(city, adj)
        }
        .flowOn(Dispatchers.Default)

    private val smartSearchExtrasFlow = flow {
        emitAll(
            combine(
                _searchSyncStatus,
                _isOnline,
                searchRepo.observePendingQueue(),
                searchRepo.observeNextUnreviewedTopic(),
                combine(searchRepo.observeDiscoveredTopicsCount(), _refineRequested) { cnt, ref -> cnt to ref }
            ) { syncStatus, online, pending, review, cntAndRef ->
                SmartSearchExtras(
                    syncStatus = syncStatus,
                    isOnline = online,
                    pendingQueue = pending,
                    unreviewedTopic = review,
                    savedOfflineTopicsCount = cntAndRef.first,
                    refineRequested = cntAndRef.second
                )
            }
        )
    }.flowOn(Dispatchers.IO)

    val searchUiState: StateFlow<UniversalSearchUiState> = combine(
        _searchQuery,
        _searchFilter,
        _isSearching,
        _searchMeta,
        combine(
            combine(_searchSuggestions, _cachedHistory) { suggs, hist -> suggs to hist },
            smartSearchExtrasFlow
        ) { suggAndHist, extras -> suggAndHist to extras }
    ) { query, filter, isSearching, meta, tail ->
        val (isIndexing, docCount, response) = meta
        val (suggAndHist, extras) = tail
        val (suggs, hist) = suggAndHist
        val derivedStatus = when {
            extras.syncStatus == SearchSyncStatus.SEARCHING_ONLINE ||
                extras.syncStatus == SearchSyncStatus.DOWNLOADING -> extras.syncStatus
            response.hasSavedOnlineTopic -> SearchSyncStatus.SAVED_OFFLINE
            extras.pendingQueue.any {
                it.originalQuery.equals(query.trim(), ignoreCase = true) &&
                    it.status != com.example.data.local.PendingSearchStatus.SAVED_OFFLINE
            } -> SearchSyncStatus.WAITING_FOR_INTERNET
            else -> extras.syncStatus
        }
        UniversalSearchUiState(
            query = query,
            selectedFilter = filter,
            isIndexing = isIndexing,
            indexedDocCount = docCount,
            isSearching = isSearching,
            syncStatus = derivedStatus,
            isOnline = extras.isOnline,
            pendingQueue = extras.pendingQueue,
            unreviewedTopic = extras.unreviewedTopic,
            savedOfflineTopicsCount = extras.savedOfflineTopicsCount,
            refineRequested = extras.refineRequested,
            response = response,
            suggestions = suggs,
            history = hist
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UniversalSearchUiState(suggestions = UniversalSearchRepository.POPULAR_QUERIES)
    )

    val uiState: StateFlow<AppUiState> = combine(
        _contentState,
        prefsRepo.userPreferencesFlow,
        sevenDayForecastFlow,
        _liveNowMillis,
        _syncMeta
    ) { content, prefs, forecast, nowMs, syncMeta ->
        val activeCity = ShiaPrayerTimeCalculator.resolveActiveCity(prefs.prayerSettings)
        val zone = AstronomicalCalculator.zoneIdOrDefault(activeCity.timeZoneId)
        val localDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val todayIso = localDate.toString()
        val tomorrowIso = localDate.plusDays(1).toString()
        val todayCached = forecast.firstOrNull { it.dateIso == todayIso && it.isExternallyRetrieved }
            ?: forecast.firstOrNull { it.dateIso == todayIso }
        val tomorrowCached = forecast.firstOrNull { it.dateIso == tomorrowIso && it.isExternallyRetrieved }
            ?: forecast.firstOrNull { it.dateIso == tomorrowIso }
        val summary = ShiaPrayerTimeCalculator.calculateForToday(
            settings = prefs.prayerSettings,
            nowMillis = nowMs,
            cachedToday = todayCached,
            cachedTomorrow = tomorrowCached
        )
        AppUiState(
            contentState = content,
            preferences = prefs,
            prayerSummary = summary,
            sevenDayForecast = forecast,
            cacheStatus = syncMeta.cacheStatus,
            isSyncingAstronomy = syncMeta.isSyncingAstronomy,
            lastSyncMessage = syncMeta.lastSyncMessage
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppUiState(contentState = ContentState.Ready())
        )

    init {
        // Lightweight cold start: Home renders immediately on Frame 1 with zero heavy I/O or Room construction.
        // Heavy catalogs (Quran, Duas/Ziyarat, Amal/Namaz) load strictly on-demand per feature screen.
        viewModelScope.launch {
            delay(300L)
            _isOnline.value = withContext(Dispatchers.IO) { checkIsOnlineNow() }
            registerTimeAndTimezoneReceiver()
            registerConnectivitySyncObserver()
        }
        initializeUniversalSearchEngine()
        startClockAndTimezoneMonitor()
        syncSchedulesAndAstronomyOnLaunch()
    }

    fun ensureQuranLoaded() {
        val current = _contentState.value as? ContentState.Ready
        if (current != null && current.surahs.isNotEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            contentLoadMutex.withLock {
                try {
                    contentRepo.getQuranSurahs()
                    _contentState.value = buildInitialContentState()
                } catch (e: Exception) {
                    _contentState.value = ContentState.Error(
                        e.localizedMessage ?: "Failed to load Holy Quran."
                    )
                }
            }
        }
    }

    fun ensureDuaZiaratLoaded() {
        val current = _contentState.value as? ContentState.Ready
        if (current != null && (current.duas.isNotEmpty() || current.ziarat.isNotEmpty())) return
        viewModelScope.launch(Dispatchers.IO) {
            contentLoadMutex.withLock {
                try {
                    contentRepo.getDuaZiaratEntries()
                    _contentState.value = buildInitialContentState()
                } catch (e: Exception) {
                    _contentState.value = ContentState.Error(
                        e.localizedMessage ?: "Failed to load Duas & Ziyarat."
                    )
                }
            }
        }
    }

    fun ensureAmalNamazLoaded() {
        val current = _contentState.value as? ContentState.Ready
        if (current != null &&
            current.namazGuides.isNotEmpty() &&
            current.masumeenBiographies.isNotEmpty() &&
            current.urduResearchBiographies.isNotEmpty()
        ) return
        viewModelScope.launch(Dispatchers.IO) {
            contentLoadMutex.withLock {
                try {
                    contentRepo.getAmalNamazCatalog()
                    contentRepo.getMasumeenBiographies()
                    contentRepo.getUrduMasumeenResearchBiographies()
                    contentRepo.getUrduResearchProjectMetadata()
                    _contentState.value = buildInitialContentState()
                } catch (e: Exception) {
                    _contentState.value = ContentState.Error(
                        e.localizedMessage ?: "Failed to load Amal & Namaz guides."
                    )
                }
            }
        }
    }

    fun ensureAllCatalogsLoaded() {
        loadOfflineContent()
    }

    private fun loadOfflineContent() {
        if (contentRepo.isAllContentCachedInMemory() && _contentState.value is ContentState.Ready) {
            _contentState.value = buildInitialContentState()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            contentLoadMutex.withLock {
                if (contentRepo.isAllContentCachedInMemory() && _contentState.value is ContentState.Ready) {
                    _contentState.value = buildInitialContentState()
                    return@withLock
                }
                try {
                    contentRepo.getAmalNamazCatalog()
                    contentRepo.getMasumeenBiographies()
                    contentRepo.getUrduMasumeenResearchBiographies()
                    contentRepo.getUrduResearchProjectMetadata()
                    contentRepo.getDuaZiaratEntries()
                    contentRepo.getQuranSurahs()
                    _contentState.value = buildInitialContentState()
                } catch (e: Exception) {
                    _contentState.value = ContentState.Error(
                        e.localizedMessage ?: "Failed to load offline Islamic library."
                    )
                }
            }
        }
    }

    private var activeSearchJob: kotlinx.coroutines.Job? = null
    private val searchPrewarmStarted = java.util.concurrent.atomic.AtomicBoolean(false)
    @Volatile
    private var lastSubmittedSearchQuery: String = ""

    fun prewarmSearchEngine() {
        if (searchRepo.isMemoryIndexWarm()) {
            if (_searchMeta.value.first) {
                _searchMeta.value = _searchMeta.value.copy(first = false)
            }
            return
        }
        if (!searchPrewarmStarted.compareAndSet(false, true)) return
        viewModelScope.launch(Dispatchers.IO) {
            _searchMeta.value = _searchMeta.value.copy(first = true)
            try {
                val docCount = searchRepo.prewarmSearchIndex()
                _searchMeta.value = _searchMeta.value.copy(first = false, second = docCount)
                val q = _searchQuery.value
                _searchSuggestions.value = runCatching {
                    searchRepo.buildSuggestions(q, _cachedHistory.value)
                }.getOrDefault(_searchSuggestions.value)
            } catch (_: Throwable) {
                _searchMeta.value = _searchMeta.value.copy(first = false)
                searchPrewarmStarted.set(false)
            }
        }
    }

    fun recordSearchQueryOnly(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { searchRepo.recordSearchQuery(clean) }
        }
    }

    private fun initializeUniversalSearchEngine() {
        // Keep history cached in memory so keystrokes never hit SQLite; delay slightly so Frame 1 finishes first
        viewModelScope.launch(Dispatchers.IO) {
            delay(350L)
            searchRepo.observeHistory().collect { hist ->
                _cachedHistory.value = hist
            }
        }

        // Load the in-memory search index lazily when the user opens Search
        // (UniversalSearchScreen calls onPrewarmSearch on open) to save startup RAM & CPU.
        _searchMeta.value = _searchMeta.value.copy(first = false)

        // Ultra-responsive debounced offline search — zero SQLite reads on keystrokes, instant cancellation
        viewModelScope.launch {
            _searchQuery
                .debounce(35L)
                .distinctUntilChanged()
                .collectLatest { q ->
                    val suggs = runCatching {
                        searchRepo.buildSuggestions(q, _cachedHistory.value)
                    }.getOrDefault(emptyList())
                    _searchSuggestions.value = suggs

                    val trimmed = q.trim()
                    if (trimmed.isBlank() || trimmed.length < 2) {
                        if (trimmed.isBlank()) lastSubmittedSearchQuery = ""
                        _isSearching.value = false
                        _searchMeta.value = _searchMeta.value.copy(third = UniversalSearchResponse(query = ""))
                    } else if (trimmed.equals(lastSubmittedSearchQuery, ignoreCase = true) &&
                        _searchMeta.value.third.query.trim().equals(trimmed, ignoreCase = true) &&
                        _searchMeta.value.third.errorMessage == null
                    ) {
                        // Already executed via explicit submitSearchQuery; avoid duplicate search request
                        _isSearching.value = false
                    } else {
                        _isSearching.value = true
                        try {
                            val resp = searchRepo.search(trimmed)
                            _searchMeta.value = _searchMeta.value.copy(third = resp)
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            throw ce
                        } catch (e: Throwable) {
                            _searchMeta.value = _searchMeta.value.copy(
                                third = UniversalSearchResponse(
                                    query = trimmed,
                                    errorMessage = e.localizedMessage ?: "An unexpected search error occurred."
                                )
                            )
                        } finally {
                            _isSearching.value = false
                        }
                    }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        if (!query.trim().equals(lastSubmittedSearchQuery, ignoreCase = true)) {
            lastSubmittedSearchQuery = ""
            activeSearchJob?.cancel()
        }
        _searchQuery.value = query
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _isSearching.value = false
        } else if (!trimmed.equals(_searchMeta.value.third.query.trim(), ignoreCase = true)) {
            _isSearching.value = true
        }
    }

    fun submitSearchQuery(query: String = _searchQuery.value) {
        val clean = query.trim()
        lastSubmittedSearchQuery = clean
        _searchQuery.value = query
        if (clean.isBlank()) {
            _isSearching.value = false
            return
        }
        activeSearchJob?.cancel()
        activeSearchJob = viewModelScope.launch(Dispatchers.Default) {
            _isSearching.value = true
            try {
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching { searchRepo.recordSearchQuery(clean) }
                }
                val resp = searchRepo.search(clean)
                _searchMeta.value = _searchMeta.value.copy(third = resp)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Throwable) {
                _searchMeta.value = _searchMeta.value.copy(
                    third = UniversalSearchResponse(
                        query = clean,
                        errorMessage = e.localizedMessage ?: "An unexpected search error occurred."
                    )
                )
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun selectSearchFilter(filter: SearchFilterGroup) {
        _searchFilter.value = filter
    }

    fun toggleFavoriteSearch(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepo.toggleFavoriteHistory(query)
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepo.deleteHistoryItem(query)
        }
    }

    fun clearSearchHistory(keepFavorites: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepo.clearSearchHistory(keepFavorites)
        }
    }

    fun triggerOnlineSearchForCurrentQuery(forceOnline: Boolean = true) {
        val clean = _searchQuery.value.trim()
        if (clean.length < 2) return
        viewModelScope.launch(Dispatchers.IO) {
            val onlineNow = checkIsOnlineNow()
            _isOnline.value = onlineNow
            _searchSyncStatus.value = if (onlineNow) {
                SearchSyncStatus.SEARCHING_ONLINE
            } else {
                SearchSyncStatus.WAITING_FOR_INTERNET
            }
            val prefLang = runCatching { prefsRepo.userPreferencesFlow.first().appLanguage }.getOrDefault("URDU")
            val finalStatus = searchRepo.enqueueOrDiscoverOnline(
                rawQuery = clean,
                preferredLanguage = prefLang,
                isOnline = onlineNow,
                forceOnline = forceOnline
            )
            _searchSyncStatus.value = finalStatus
            if (finalStatus == SearchSyncStatus.SAVED_OFFLINE) {
                val refreshed = runCatching { searchRepo.search(clean) }.getOrNull()
                if (refreshed != null) {
                    _searchMeta.value = _searchMeta.value.copy(third = refreshed)
                }
            }
        }
    }

    fun syncPendingSearchesNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val onlineNow = checkIsOnlineNow()
            _isOnline.value = onlineNow
            if (onlineNow) {
                PendingSearchSyncScheduler.enqueueWhenConnected(getApplication())
                _searchSyncStatus.value = SearchSyncStatus.DOWNLOADING
                delay(1_200L)
                val q = _searchQuery.value.trim()
                if (q.isNotBlank()) {
                    runCatching { searchRepo.search(q) }.getOrNull()?.let {
                        _searchMeta.value = _searchMeta.value.copy(third = it)
                    }
                }
                _searchSyncStatus.value = SearchSyncStatus.AVAILABLE_OFFLINE
            } else {
                PendingSearchSyncScheduler.enqueueWhenConnected(getApplication())
                _searchSyncStatus.value = SearchSyncStatus.WAITING_FOR_INTERNET
            }
        }
    }

    fun dismissPendingSearch(normalizedQuery: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepo.dismissPendingSearch(normalizedQuery)
        }
    }

    fun confirmUnreviewedTopic(normalizedQuery: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepo.confirmDiscoveredTopic(normalizedQuery)
        }
    }

    fun rejectUnreviewedTopicForRefinement(normalizedQuery: String, originalQuery: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepo.rejectDiscoveredTopicForRefinement(normalizedQuery)
            _searchQuery.value = originalQuery
            _refineRequested.value = true
        }
    }

    fun openSearchFromNotification(query: String, refineMode: Boolean) {
        _searchQuery.value = query
        _refineRequested.value = refineMode
        submitSearchQuery(query)
    }

    fun clearRefineRequest() {
        _refineRequested.value = false
    }

    private fun checkIsOnlineNow(): Boolean {
        return runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    fun refreshLiveClockNow() {
        val prevMs = _liveNowMillis.value
        val nowMs = System.currentTimeMillis()
        if (nowMs / 60_000L != prevMs / 60_000L) {
            _liveNowMillis.value = nowMs
        }
        if (_contentState.value is ContentState.Error) {
            _contentState.value = buildInitialContentState()
            loadOfflineContent()
        }
        if (nowMs - prevMs > 15 * 60_000L) {
            viewModelScope.launch(Dispatchers.IO) {
                runPeriodicStorageMaintenance()
                syncAstronomyInternal(force = false)
                refreshCacheStatus()
                rescheduleAndCheckNotificationsInternal()
            }
        }
    }

    private fun registerTimeAndTimezoneReceiver() {
        runCatching {
            val app = getApplication<Application>()
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val action = intent?.action
                    if (action == Intent.ACTION_TIMEZONE_CHANGED ||
                        action == Intent.ACTION_DATE_CHANGED ||
                        action == Intent.ACTION_TIME_CHANGED
                    ) {
                        _liveNowMillis.value = System.currentTimeMillis()
                    } else {
                        refreshLiveClockNow()
                    }
                    val currentState = uiState.value
                    PrayerNotificationHelper.checkAndDeliverDuePrayerForCurrentMinute(
                        context = app,
                        settings = currentState.preferences.prayerSettings,
                        summary = currentState.prayerSummary,
                        nowMillis = System.currentTimeMillis()
                    )
                    if (action == Intent.ACTION_TIMEZONE_CHANGED ||
                        action == Intent.ACTION_DATE_CHANGED ||
                        action == Intent.ACTION_TIME_CHANGED
                    ) {
                        viewModelScope.launch(Dispatchers.IO) {
                            syncAstronomyInternal(force = false)
                            refreshCacheStatus()
                            rescheduleAndCheckNotificationsInternal()
                        }
                    }
                }
            }
            timeChangeReceiver = receiver
            ContextCompat.registerReceiver(app, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }

    private fun startClockAndTimezoneMonitor() {
        viewModelScope.launch(Dispatchers.Default) {
            delay(350L)
            var lastDateIso: String? = null
            var lastTimeZoneId: String = TimeZone.getDefault().id
            while (true) {
                val nowMs = System.currentTimeMillis()
                if (nowMs / 60_000L != _liveNowMillis.value / 60_000L) {
                    _liveNowMillis.value = nowMs
                }
                val prefs = runCatching { prefsRepo.userPreferencesFlow.first() }.getOrNull()
                var nextBoundaryMs = Long.MAX_VALUE
                if (prefs != null) {
                    val activeCity = ShiaPrayerTimeCalculator.resolveActiveCity(prefs.prayerSettings)
                    val zone = AstronomicalCalculator.zoneIdOrDefault(activeCity.timeZoneId)
                    val zdtNow = Instant.ofEpochMilli(nowMs).atZone(zone)
                    val dateIso = zdtNow.toLocalDate().toString()
                    val systemTz = TimeZone.getDefault().id
                    if ((lastDateIso != null && dateIso != lastDateIso) || systemTz != lastTimeZoneId) {
                        lastTimeZoneId = systemTz
                        _liveNowMillis.value = nowMs
                        runPeriodicStorageMaintenance()
                        syncAstronomyInternal(force = false)
                        refreshCacheStatus()
                        rescheduleAndCheckNotificationsInternal()
                    }
                    lastDateIso = dateIso

                    val summary = uiState.value.prayerSummary
                    PrayerNotificationHelper.checkAndDeliverDuePrayerForCurrentMinute(
                        context = getApplication(),
                        settings = prefs.prayerSettings,
                        summary = summary,
                        nowMillis = nowMs
                    )
                    val nextMidnightMs = zdtNow.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    val candidates = listOf(
                        summary.fajrEpochMillis,
                        summary.sunriseEpochMillis,
                        summary.maghribEpochMillis,
                        summary.sunsetEpochMillis,
                        nextMidnightMs
                    ).filter { it > nowMs }
                    nextBoundaryMs = candidates.minOrNull() ?: Long.MAX_VALUE
                }

                // Wake precisely at top of next minute OR immediately after Sunrise/Sunset/Midnight
                val delayToNextMinute = (60_000L - (nowMs % 60_000L) + 50L).coerceIn(1_000L, 60_050L)
                val delayToBoundary = if (nextBoundaryMs < Long.MAX_VALUE) {
                    (nextBoundaryMs - nowMs + 100L).coerceAtLeast(1_000L)
                } else {
                    Long.MAX_VALUE
                }
                delay(minOf(delayToNextMinute, delayToBoundary))
            }
        }
    }

    private fun registerConnectivitySyncObserver() {
        runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            connectivityManager = cm
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnline.value = true
                    viewModelScope.launch(Dispatchers.IO) {
                        val prefs = prefsRepo.userPreferencesFlow.first().prayerSettings
                        if (prefs.autoAstronomicalSyncEnabled) {
                            syncAstronomyInternal(force = false)
                            _liveNowMillis.value = System.currentTimeMillis()
                            val latest = prefsRepo.userPreferencesFlow.first().prayerSettings
                            val activeCity = ShiaPrayerTimeCalculator.resolveActiveCity(latest)
                            val todayData = runCatching {
                                astroRepo.getTodayCachedOrCalculated(
                                    city = activeCity,
                                    hijriAdjustmentDays = latest.hijriDateAdjustmentDays
                                )
                            }.getOrNull()
                            PrayerNotificationHelper.scheduleAllPrayerAlerts(
                                context = getApplication(),
                                settings = latest,
                                cachedToday = todayData
                            )
                        }
                        // Trigger automatic online discovery for pending offline searches
                        PendingSearchSyncScheduler.enqueueWhenConnected(getApplication())
                    }
                }

                override fun onLost(network: Network) {
                    _isOnline.value = checkIsOnlineNow()
                }
            }
            networkCallback = callback
            cm.registerDefaultNetworkCallback(callback)
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        }
        runCatching {
            timeChangeReceiver?.let { getApplication<Application>().unregisterReceiver(it) }
        }
    }

    private fun syncSchedulesAndAstronomyOnLaunch() {
        viewModelScope.launch(Dispatchers.IO) {
            // Yield briefly so Frame-1 UI render and touch responsiveness have 100% CPU priority
            delay(550L)
            runPeriodicStorageMaintenance()
            prefsRepo.ensureMasumeenEventsAutoEnabled()
            prefsRepo.ensureDefaultAzanAlarmEnabled()
            val prefs = prefsRepo.userPreferencesFlow.first()
            if (prefs.prayerSettings.autoAstronomicalSyncEnabled) {
                AstronomicalSyncScheduler.scheduleDailyPeriodicSync(getApplication())
            } else {
                AstronomicalSyncScheduler.cancelDailySync(getApplication())
            }
            syncAstronomyInternal(force = false)
            refreshCacheStatus()
            val latest = prefsRepo.userPreferencesFlow.first()
            val activeCity = ShiaPrayerTimeCalculator.resolveActiveCity(latest.prayerSettings)
            val todayData = astroRepo.getTodayCachedOrCalculated(
                city = activeCity,
                hijriAdjustmentDays = latest.prayerSettings.hijriDateAdjustmentDays
            )
            PrayerNotificationHelper.scheduleAllPrayerAlerts(
                context = getApplication(),
                settings = latest.prayerSettings,
                cachedToday = todayData
            )
            PrayerNotificationHelper.deliverDailyWisdomIfDueToday(
                context = getApplication(),
                soundEnabled = latest.prayerSettings.soundEnabled,
                vibrateEnabled = latest.prayerSettings.vibrateEnabled,
                timeZoneId = activeCity.timeZoneId
            )
            PrayerNotificationHelper.checkAndDeliverIslamicEventNotifications(
                getApplication(),
                prefsRepo,
                latest.prayerSettings
            )
        }
    }

    /**
     * Cleans up transient synthesized TTS WAV files and trims oversized paragraph caches
     * so long-term installations never accumulate disk bloat over weeks of use.
     */
    private fun runPeriodicStorageMaintenance() {
        runCatching {
            val app = getApplication<Application>()
            val nowMs = System.currentTimeMillis()
            val fourteenDaysMs = 14L * 24L * 60L * 60_000L
            val sevenDaysMs = 7L * 24L * 60L * 60_000L
            // 1. Clean temporary DSP-synthesized TTS WAV files older than 30 minutes
            val ttsTempDir = java.io.File(app.cacheDir, "mishary_tts_dsp")
            if (ttsTempDir.exists()) {
                ttsTempDir.listFiles()?.forEach { file ->
                    if (nowMs - file.lastModified() > 30L * 60_000L) {
                        runCatching { file.delete() }
                    }
                }
            }
            // 2. Cap temporary Dua/Ziarat paragraph WAV cache at 20 MB and prune files unused > 14 days
            val duaWavDir = java.io.File(app.filesDir, "dua_paragraph_wav_cache")
            if (duaWavDir.exists()) {
                duaWavDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        val isCurrentCache = file.name.startsWith("p_v18_") || file.name.startsWith("p_v7_")
                        val ageMs = nowMs - file.lastModified()
                        val isStaleTmp = file.name.endsWith(".tmp.wav") && ageMs > 30L * 60_000L
                        val isOldUnused = ageMs > fourteenDaysMs
                        if (!isCurrentCache || isStaleTmp || isOldUnused) {
                            runCatching { file.delete() }
                        }
                    }
                }
                val files = duaWavDir.listFiles()?.filter { it.isFile } ?: emptyList()
                var totalBytes = files.sumOf { it.length() }
                val maxBytes = 20L * 1024L * 1024L
                if (totalBytes > maxBytes) {
                    files.sortedBy { it.lastModified() }.forEach { file ->
                        if (totalBytes > maxBytes) {
                            val len = file.length()
                            if (runCatching { file.delete() }.getOrDefault(false)) {
                                totalBytes -= len
                            }
                        }
                    }
                }
            }
            // 3. Prune expired astronomical forecasts & stale search rows via writableDatabase (no DAO schema changes)
            runCatching {
                val db = ShiaAppDatabase.getInstance(app).openHelper.writableDatabase
                val todayIso = java.time.LocalDate.now().toString()
                db.execSQL(
                    "DELETE FROM astronomical_forecasts WHERE dateIso < ? OR expiresAtMillis <= ?",
                    arrayOf<Any>(todayIso, nowMs)
                )
                db.execSQL(
                    "DELETE FROM search_history WHERE isFavorite = 0 AND query NOT IN " +
                        "(SELECT query FROM search_history WHERE isFavorite = 0 ORDER BY lastSearchedAt DESC LIMIT 50)"
                )
                val queueCutoff = nowMs - sevenDaysMs
                db.execSQL(
                    "DELETE FROM pending_search_queue WHERE (userDismissed = 1 OR status IN ('SAVED_OFFLINE', 'CONFIRMED')) AND lastAttemptMillis > 0 AND lastAttemptMillis < ?",
                    arrayOf<Any>(queueCutoff)
                )
            }
        }
    }

    fun onTrimMemory(level: Int) {
        val isUiHidden = level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        val isLowMemory = level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        if (isUiHidden || isLowMemory) {
            AstronomicalCalculator.clearCaches()
            com.example.audio.OfflineMisharyReciter.trimMemoryCache()
            val searchIdle = activeSearchJob?.isActive != true && !_isSearching.value
            UniversalSearchRepository.trimMemoryCaches(dropIndex = searchIdle && isLowMemory)
        }
    }

    fun syncAstronomyNow() {
        viewModelScope.launch(Dispatchers.IO) {
            syncAstronomyInternal(force = true)
        }
    }

    private suspend fun syncAstronomyInternal(force: Boolean) {
        _syncMeta.value = _syncMeta.value.copy(isSyncingAstronomy = true)
        val report = runCatching { astroRepo.syncSevenDayForecast(force = force) }.getOrNull()
        val activeCity = ShiaPrayerTimeCalculator.resolveActiveCity(
            prefsRepo.userPreferencesFlow.first().prayerSettings
        )
        val status = runCatching { astroRepo.getCacheStatus(activeCity) }.getOrNull()
        _syncMeta.value = AstroSyncUiMeta(
            isSyncingAstronomy = false,
            lastSyncMessage = report?.message,
            cacheStatus = status
        )
    }

    private suspend fun refreshCacheStatus() {
        val activeCity = ShiaPrayerTimeCalculator.resolveActiveCity(
            prefsRepo.userPreferencesFlow.first().prayerSettings
        )
        val status = runCatching { astroRepo.getCacheStatus(activeCity) }.getOrNull()
        _syncMeta.value = _syncMeta.value.copy(cacheStatus = status)
    }

    // A. Appearance & Page Transition Animation
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun toggleDarkLightQuick() {
        val currentState = uiState.value
        val isCurrentlyDark = when (currentState.preferences.themeMode) {
            ThemeMode.AUTO -> currentState.prayerSummary.isAutoDarkPeriod
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> false
        }
        val next = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setAccentColorKey(key: String) {
        viewModelScope.launch { prefsRepo.setAccentColorKey(key) }
    }

    fun setInterfaceFontScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setInterfaceFontScale(scale) }
    }

    fun setHomepageLayoutStyle(layout: HomepageLayoutStyle) {
        viewModelScope.launch { prefsRepo.setHomepageLayoutStyle(layout) }
    }

    fun setPageTransitionStyle(style: PageTransitionStyle) {
        viewModelScope.launch { prefsRepo.setPageTransitionStyle(style) }
    }

    fun setPageTransitionDurationMs(durationMs: Int) {
        viewModelScope.launch { prefsRepo.setPageTransitionDurationMs(durationMs) }
    }

    // B. Language & Typography
    fun setAppLanguage(lang: String) {
        viewModelScope.launch { prefsRepo.setAppLanguage(lang) }
    }

    fun adjustArabicFontSize(delta: Float) {
        val current = uiState.value.preferences.arabicFontSizeSp
        viewModelScope.launch { prefsRepo.setArabicFontSize(current + delta) }
    }

    fun setArabicFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setArabicFontSize(sizeSp) }
    }

    fun setUrduFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setUrduFontSize(sizeSp) }
    }

    fun setEnglishFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setEnglishFontSize(sizeSp) }
    }

    // C. Quran Preferences
    fun setShowUrdu(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowUrdu(show) }
    }

    fun setShowTransliteration(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowTransliteration(show) }
    }

    fun setShowTranslation(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowTranslation(show) }
    }

    fun setShowQuranTranslation(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowQuranTranslation(show) }
    }

    fun setDefaultTranslationLanguage(lang: String) {
        viewModelScope.launch { prefsRepo.setDefaultTranslationLanguage(lang) }
    }

    fun setSelectedQuranTafsir(tafsir: QuranTafsirSelection) {
        viewModelScope.launch { prefsRepo.setSelectedQuranTafsir(tafsir) }
    }

    fun setRememberLastReadQuran(remember: Boolean) {
        viewModelScope.launch { prefsRepo.setRememberLastReadQuran(remember) }
    }

    fun saveLastReadQuran(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch { prefsRepo.saveLastReadQuran(surahNumber, ayahNumber) }
    }

    fun saveSurahReadProgress(surahNumber: Int, progress: Float) {
        viewModelScope.launch { prefsRepo.saveSurahReadProgress(surahNumber, progress) }
    }

    fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch { prefsRepo.toggleQuranBookmark(surahNumber, ayahNumber) }
    }

    fun removeQuranBookmark(bookmarkKey: String) {
        viewModelScope.launch { prefsRepo.removeQuranBookmark(bookmarkKey) }
    }

    fun clearAllQuranBookmarks() {
        viewModelScope.launch { prefsRepo.clearAllQuranBookmarks() }
    }

    // D. Dua & Ziyarat Preferences
    fun setDefaultDuaLanguage(lang: String) {
        viewModelScope.launch { prefsRepo.setDefaultDuaLanguage(lang) }
    }

    fun setLineSpacingMultiplier(multiplier: Float) {
        viewModelScope.launch { prefsRepo.setLineSpacingMultiplier(multiplier) }
    }

    fun setTextAlignmentPref(alignment: String) {
        viewModelScope.launch { prefsRepo.setTextAlignmentPref(alignment) }
    }

    fun setRememberLastReadDua(remember: Boolean) {
        viewModelScope.launch { prefsRepo.setRememberLastReadDua(remember) }
    }

    fun saveLastReadDua(entryId: String, entryTitle: String) {
        viewModelScope.launch { prefsRepo.saveLastReadDua(entryId, entryTitle) }
    }

    // Tasbih-e-Fatimah (SA): Phase 0 = 34 Allahu Akbar, Phase 1 = 33 Alhamdulillah, Phase 2 = 33 Subhanallah
    fun incrementTasbih() {
        val prefs = uiState.value.preferences
        val phaseLimit = if (prefs.tasbihPhase == 0) 34 else 33
        var nextCount = prefs.tasbihCount + 1
        var nextPhase = prefs.tasbihPhase

        if (nextCount >= phaseLimit) {
            if (nextPhase < 2) {
                nextPhase += 1
                nextCount = 0
            } else {
                nextPhase = 0
                nextCount = 0
            }
        }

        viewModelScope.launch { prefsRepo.saveTasbihState(nextCount, nextPhase) }
    }

    fun resetTasbih() {
        viewModelScope.launch { prefsRepo.saveTasbihState(0, 0) }
    }

    fun selectTasbihPhase(phase: Int) {
        viewModelScope.launch { prefsRepo.saveTasbihState(0, phase.coerceIn(0, 2)) }
    }

    // E & F. Location, Prayer Calculation, Solar Arc, Alarms & Islamic Events
    fun setMasterAlertsEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setMasterAlertsEnabled(enabled) }
    }

    fun setSelectedCity(cityId: String) {
        updateAndReschedule(resyncAstronomy = true) { prefsRepo.setSelectedCity(cityId) }
    }

    fun setUseGpsLocation(enabled: Boolean) {
        updateAndReschedule(resyncAstronomy = true) { prefsRepo.setUseGpsLocation(enabled) }
    }

    fun setGpsLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        countryName: String,
        timeZoneId: String,
        elevationMeters: Double = 0.0
    ) {
        val currentPs = uiState.value.preferences.prayerSettings
        val oldLat = currentPs.gpsLatitude
        val oldLon = currentPs.gpsLongitude
        if (currentPs.useGpsLocation &&
            oldLat != null &&
            oldLon != null &&
            abs(oldLat - latitude) < 0.005 &&
            abs(oldLon - longitude) < 0.005 &&
            currentPs.gpsCityName == cityName &&
            currentPs.gpsTimeZoneId == timeZoneId
        ) {
            return
        }
        updateAndReschedule(resyncAstronomy = true) {
            prefsRepo.setGpsLocation(
                latitude = latitude,
                longitude = longitude,
                cityName = cityName,
                countryName = countryName,
                timeZoneId = timeZoneId,
                elevationMeters = elevationMeters
            )
        }
    }


    fun setJafariMethod(method: JafariCalculationMethod) {
        updateAndReschedule { prefsRepo.setJafariMethod(method) }
    }

    fun setAsrShadowFactor(factor: Int) {
        updateAndReschedule { prefsRepo.setAsrShadowFactor(factor) }
    }

    fun setSolarArcAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSolarArcAnimationEnabled(enabled) }
    }

    fun setShowSunriseSunset(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowSunriseSunset(show) }
    }

    fun setShowLiveSunPosition(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowLiveSunPosition(show) }
    }

    fun setShowMoonTracking(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowMoonTracking(show) }
    }

    fun setShowMoonRiseSet(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowMoonRiseSet(show) }
    }

    fun setShowMoonPhaseDetails(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowMoonPhaseDetails(show) }
    }

    fun setAutoAstronomicalSyncEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setAutoAstronomicalSyncEnabled(enabled)
            if (enabled) {
                AstronomicalSyncScheduler.scheduleDailyPeriodicSync(getApplication())
                syncAstronomyInternal(force = false)
            } else {
                AstronomicalSyncScheduler.cancelDailySync(getApplication())
            }
            refreshCacheStatus()
        }
    }

    fun setHijriDateAdjustmentDays(days: Int) {
        updateAndReschedule { prefsRepo.setHijriDateAdjustmentDays(days) }
    }

    fun setUse24HourFormat(use24Hour: Boolean) {
        updateAndReschedule { prefsRepo.setUse24HourFormat(use24Hour) }
    }

    fun setReminderMinutesBefore(minutes: Int) {
        updateAndReschedule { prefsRepo.setReminderMinutesBefore(minutes) }
    }

    fun setAlarmMode(mode: PrayerAlarmMode) {
        updateAndReschedule { prefsRepo.setAlarmMode(mode) }
    }

    fun setCustomAdhanUri(uri: String, title: String = "") {
        updateAndReschedule { prefsRepo.setCustomAdhanUri(uri, title) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setVibrateEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setVibrateEnabled(enabled) }
    }

    fun setPrayerEnabled(key: PrayerKey, enabled: Boolean) {
        updateAndReschedule { prefsRepo.setPrayerEnabled(key, enabled) }
    }

    fun adjustPrayerOffset(key: PrayerKey, deltaMinutes: Int) {
        val current = uiState.value.preferences.prayerSettings.offsetFor(key)
        updateAndReschedule { prefsRepo.setPrayerOffset(key, current + deltaMinutes) }
    }

    fun setDailyQuranReminderEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setDailyQuranReminderEnabled(enabled) }
    }

    fun setDailyDuaReminderEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setDailyDuaReminderEnabled(enabled) }
    }

    fun setIslamicEventsNotificationEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setIslamicEventsNotificationEnabled(enabled) }
    }

    fun setWiladatNotificationsEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setWiladatNotificationsEnabled(enabled) }
    }

    fun setShahadatNotificationsEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setShahadatNotificationsEnabled(enabled) }
    }

    fun setShuhadaKarbalaNotificationsEnabled(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setShuhadaKarbalaNotificationsEnabled(enabled) }
    }

    fun setEventNotifyOnDay(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setEventNotifyOnDay(enabled) }
    }

    fun setEventNotify1DayBefore(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setEventNotify1DayBefore(enabled) }
    }

    fun setEventNotify3DaysBefore(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setEventNotify3DaysBefore(enabled) }
    }

    fun setEventNotify7DaysBefore(enabled: Boolean) {
        updateAndReschedule { prefsRepo.setEventNotify7DaysBefore(enabled) }
    }

    fun setEventNotificationLanguage(language: String) {
        updateAndReschedule { prefsRepo.setEventNotificationLanguage(language) }
    }

    fun setCustomNotificationTime(hour: Int, minute: Int) {
        updateAndReschedule { prefsRepo.setCustomNotificationTime(hour, minute) }
    }

    fun resetNotificationSettings() {
        updateAndReschedule { prefsRepo.resetNotificationSettings() }
    }

    fun onNotificationPermissionGranted() {
        viewModelScope.launch(Dispatchers.IO) {
            rescheduleAndCheckNotificationsInternal()
        }
    }

    fun sendDemoTestNotification(): Boolean {
        val settings = uiState.value.preferences.prayerSettings
        return PrayerNotificationHelper.sendDemoTestNotification(
            context = getApplication(),
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled
        )
    }

    fun sendTestPrayerNotification(): Boolean {
        val settings = uiState.value.preferences.prayerSettings
        val nextPrayer = uiState.value.prayerSummary.nextPrayer
        return PrayerNotificationHelper.showPrayerNotification(
            context = getApplication(),
            prayerName = nextPrayer.key.displayName,
            prayerArabic = nextPrayer.key.arabicName,
            reminderMin = settings.reminderMinutesBefore,
            notificationId = 996,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled,
            alarmMode = settings.alarmMode,
            customAdhanUri = settings.customAdhanUri
        )
    }

    fun sendTestWiladatNotification(): Boolean {
        val settings = uiState.value.preferences.prayerSettings
        val sample = ShiaIslamicEventsRepository.allEvents.firstOrNull { it.id == "imam_ali_wiladat" }
            ?: ShiaIslamicEventsRepository.allEvents.first()
        return PrayerNotificationHelper.showDoubleEventReminderNotifications(
            context = getApplication(),
            event = sample,
            language = settings.eventNotificationLanguage,
            baseNotificationId = 997,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled
        )
    }

    fun sendTestShahadatNotification(): Boolean {
        val settings = uiState.value.preferences.prayerSettings
        val sample = ShiaIslamicEventsRepository.allEvents.firstOrNull { it.id == "imam_hussain_shahadat" }
            ?: ShiaIslamicEventsRepository.allEvents.last()
        return PrayerNotificationHelper.showDoubleEventReminderNotifications(
            context = getApplication(),
            event = sample,
            language = settings.eventNotificationLanguage,
            baseNotificationId = 998,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled
        )
    }

    fun matchUrduResearchForBiography(
        biography: MasumBiography,
        urduResearchList: List<UrduMasumResearchBiography>
    ): UrduMasumResearchBiography? =
        contentRepo.matchUrduResearchForBiography(biography, urduResearchList)

    // H. Spiritual Journal Offline Actions
    fun saveDiaryEntry(
        id: Long = 0L,
        title: String,
        content: String,
        moodKey: String = "",
        dateIso: String = SpiritualJournalRepository.todayIso(),
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.saveDiaryEntry(
                id = id,
                title = title,
                content = content,
                moodKey = moodKey,
                dateIso = dateIso,
                createdAtMillis = createdAtMillis
            )
        }
    }

    fun deleteDiaryEntry(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.deleteDiaryEntry(id)
        }
    }

    fun savePersonalDua(
        id: Long = 0L,
        title: String,
        arabicText: String,
        personalText: String,
        category: String = "Personal",
        isFavorite: Boolean = false,
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.savePersonalDua(
                id = id,
                title = title,
                arabicText = arabicText,
                personalText = personalText,
                category = category,
                isFavorite = isFavorite,
                createdAtMillis = createdAtMillis
            )
        }
    }

    fun togglePersonalDuaFavorite(dua: PersonalDuaEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.togglePersonalDuaFavorite(dua)
        }
    }

    fun deletePersonalDua(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.deletePersonalDua(id)
        }
    }

    fun setPrayerCompleted(dateIso: String, prayerName: String, completed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.setPrayerCompleted(dateIso, prayerName, completed)
        }
    }

    fun saveQuranReadingLog(
        id: Long = 0L,
        dateIso: String = SpiritualJournalRepository.todayIso(),
        surahNumber: Int,
        surahName: String,
        startAyah: Int,
        endAyah: Int,
        versesReadCount: Int,
        notes: String = "",
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.saveQuranReadingLog(
                id = id,
                dateIso = dateIso,
                surahNumber = surahNumber,
                surahName = surahName,
                startAyah = startAyah,
                endAyah = endAyah,
                versesReadCount = versesReadCount,
                notes = notes,
                createdAtMillis = createdAtMillis
            )
        }
    }

    fun deleteQuranReadingLog(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.deleteQuranReadingLog(id)
        }
    }

    fun saveDailyMood(dateIso: String, moodKey: String, note: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.saveDailyMood(dateIso, moodKey, note)
        }
    }

    fun saveGoodDeed(
        id: Long = 0L,
        dateIso: String = SpiritualJournalRepository.todayIso(),
        title: String,
        details: String = "",
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.saveGoodDeed(
                id = id,
                dateIso = dateIso,
                title = title,
                details = details,
                createdAtMillis = createdAtMillis
            )
        }
    }

    fun deleteGoodDeed(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            journalRepo.deleteGoodDeed(id)
        }
    }

    fun setJournalLock(enabled: Boolean, pinCode: String) {
        journalRepo.setJournalLock(enabled, pinCode)
    }

    fun verifyJournalPin(pinInput: String): Boolean =
        journalRepo.verifyPin(pinInput)

    fun exportJournalBackupSync(): String {
        val snap = journalSnapshot.value
        val root = JSONObject()
        root.put("backupType", "spiritual_journal_offline_backup")
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("diaryCount", snap.diaryEntries.size)
        root.put("personalDuasCount", snap.personalDuas.size)
        root.put("prayerDaysCount", snap.prayerTracks.size)
        root.put("quranLogsCount", snap.quranLogs.size)
        root.put("goodDeedsCount", snap.goodDeeds.size)
        return root.toString(2)
    }

    // G. Backup Export & Import (includes Spiritual Journal offline data)
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val baseJson = prefsRepo.exportBackupJson()
        runCatching {
            val root = JSONObject(baseJson)
            root.put("spiritual_journal", journalRepo.exportJournalJsonObject())
            root.toString(2)
        }.getOrDefault(baseJson)
    }

    suspend fun importBackupJson(json: String): Boolean = withContext(Dispatchers.IO) {
        val prefsOk = prefsRepo.importBackupJson(json)
        runCatching {
            val root = JSONObject(json)
            root.optJSONObject("spiritual_journal")?.let { journalObj ->
                journalRepo.importJournalJsonObject(journalObj)
            }
        }
        prefsOk
    }

    private suspend fun rescheduleAndCheckNotificationsInternal() {
        val latest = prefsRepo.userPreferencesFlow.first()
        val todayData = astroRepo.getTodayCachedOrCalculated(
            city = ShiaPrayerTimeCalculator.resolveActiveCity(latest.prayerSettings),
            hijriAdjustmentDays = latest.prayerSettings.hijriDateAdjustmentDays
        )
        PrayerNotificationHelper.scheduleAllPrayerAlerts(
            context = getApplication(),
            settings = latest.prayerSettings,
            cachedToday = todayData
        )
        PrayerNotificationHelper.checkAndDeliverIslamicEventNotifications(
            context = getApplication(),
            prefsRepo = prefsRepo,
            settings = latest.prayerSettings
        )
    }

    private fun updateAndReschedule(
        resyncAstronomy: Boolean = false,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            block()
            val latest = prefsRepo.userPreferencesFlow.first()
            if (resyncAstronomy) {
                if (latest.prayerSettings.autoAstronomicalSyncEnabled) {
                    AstronomicalSyncScheduler.triggerSyncWhenConnected(getApplication(), force = true)
                    syncAstronomyInternal(force = true)
                } else {
                    refreshCacheStatus()
                }
            }
            rescheduleAndCheckNotificationsInternal()
        }
    }

    private data class SmartSearchExtras(
        val syncStatus: SearchSyncStatus,
        val isOnline: Boolean,
        val pendingQueue: List<PendingSearchRecord>,
        val unreviewedTopic: UnreviewedTopicReview?,
        val savedOfflineTopicsCount: Int,
        val refineRequested: Boolean
    )
}
