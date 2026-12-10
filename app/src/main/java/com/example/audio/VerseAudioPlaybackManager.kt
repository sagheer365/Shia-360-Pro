package com.example.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

enum class VersePlayStatus {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    ERROR
}

data class VerseAudioState(
    val activeKey: String? = null,
    val status: VersePlayStatus = VersePlayStatus.IDLE,
    val reciterLabel: String = "",
    val isDownloading: Boolean = false,
    val isCachedOffline: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Centralized AndroidX Media3 [ExoPlayer] + [SimpleCache] audio manager for Verse-by-Verse
 * Quran recitation (Sheikh Mishary Rashid Alafasy) and Dua/Ziyarat playback.
 *
 * Guarantees:
 * - Single active [ExoPlayer] instance at any time; no duplicate players or overlapping tracks.
 * - Instant Play/Pause/Resume from paused position without popups, previews, or external links.
 * - Persistent offline disk caching (`SimpleCache`) + single-next-Ayah progressive prefetch.
 * - Built-in Media3 audio focus handling (calls/interruptions) & headphone disconnect pause.
 * - Automatic retry + fallback CDN/URL failover before reporting an understandable error.
 */
@OptIn(UnstableApi::class)
object VerseAudioPlaybackManager {

    private data class PlaybackAttempt(
        val mediaItems: List<MediaItem>,
        val cacheKeyUrls: List<String>,
        val isLocalFile: Boolean
    )

    private const val MAX_CACHE_BYTES = 180L * 1024L * 1024L

    private val _state = MutableStateFlow(VerseAudioState())
    val state: StateFlow<VerseAudioState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val requestCounter = AtomicInteger(0)
    private val cacheLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var simpleCache: SimpleCache? = null

    @Volatile
    private var cacheDataSourceFactory: CacheDataSource.Factory? = null

    @Volatile
    private var exoPlayer: ExoPlayer? = null

    private var prepareJob: Job? = null
    private var prefetchJob: Job? = null

    // Retry queue for current active selection
    private var currentAttempts: List<PlaybackAttempt> = emptyList()
    private var currentAttemptIndex: Int = 0
    private var retriesOnCurrentAttempt: Int = 0
    private var activeReciterLabel: String = ""
    private var activeNextPrefetchAyah: Pair<Int, Int>? = null

    init {
        OfflineMisharyReciter.registerExternalAudioStopper {
            stopAndRelease(clearError = true)
        }
    }

    /**
     * Direct Play / Pause / Resume toggle for a single Quran Ayah (Surahs 1–114, including Juz 30).
     * Plays Sheikh Mishary Rashid Alafasy recitation with Media3 disk caching.
     */
    fun toggleQuranAyah(
        context: Context,
        surahNumber: Int,
        ayahNumber: Int,
        totalAyahsInSurah: Int = QuranGlobalAyahMapper.ayahCountInSurah(surahNumber)
    ) {
        val app = context.applicationContext
        appContext = app
        val key = QuranGlobalAyahMapper.ayahKey(surahNumber, ayahNumber)
        if (handleSameKeyToggle(key)) return

        val nextAyah = if (ayahNumber < totalAyahsInSurah) surahNumber to (ayahNumber + 1) else null

        startNewPlayback(
            app = app,
            key = key,
            reciterLabel = "Mishary Rashid Alafasy",
            nextPrefetchAyah = nextAyah
        ) {
            buildQuranAyahAttempts(app, surahNumber, ayahNumber)
        }
    }

    fun surahFullKey(surahNumber: Int): String = "quran_surah_full:$surahNumber"

    /**
     * Direct Play / Pause / Resume toggle for the Bismillah Play button in Quran Reading Mode.
     * Sequentially plays all Ayahs (1..totalAyahsInSurah) of the Surah, using offline downloaded
     * Mishary Alafasy audio files when available or streaming/cached URLs seamlessly.
     */
    fun toggleQuranFullSurah(
        context: Context,
        surahNumber: Int,
        totalAyahsInSurah: Int = QuranGlobalAyahMapper.ayahCountInSurah(surahNumber)
    ) {
        val app = context.applicationContext
        appContext = app
        val key = surahFullKey(surahNumber)
        if (handleSameKeyToggle(key)) return

        val count = totalAyahsInSurah.coerceAtLeast(1)
        startNewPlayback(
            app = app,
            key = key,
            reciterLabel = "Mishary Rashid Alafasy",
            nextPrefetchAyah = null
        ) {
            buildQuranFullSurahAttempts(app, surahNumber, count)
        }
    }

    /**
     * Direct Play / Pause / Resume toggle for an Arabic Dua or Ziyarat paragraph section.
     */
    fun toggleDuaParagraph(
        context: Context,
        entryId: String,
        paragraphIdx: Int,
        verseRange: IntRange,
        totalParagraphsInEntry: Int,
        arabicParagraphText: String
    ) {
        val app = context.applicationContext
        appContext = app
        val key = DuaAudioCatalog.duaParagraphKey(entryId, paragraphIdx)
        if (handleSameKeyToggle(key)) return

        val plan = DuaAudioCatalog.resolvePlan(
            context = app,
            entryId = entryId,
            verseRange = verseRange,
            totalParagraphsInEntry = totalParagraphsInEntry,
            arabicParagraphText = arabicParagraphText
        )

        val label = when (plan) {
            is DuaAudioPlan.QuranAyahPlaylist -> plan.reciterName
            is DuaAudioPlan.ClippedMp3 -> plan.reciterName
            is DuaAudioPlan.WholeMp3 -> plan.reciterName
            is DuaAudioPlan.ExactParagraphTajweed,
            is DuaAudioPlan.ExactMultiParagraphTajweed -> "Arabic Recitation"
        }

        startNewPlayback(
            app = app,
            key = key,
            reciterLabel = label,
            nextPrefetchAyah = null
        ) {
            buildDuaAttempts(app, entryId, paragraphIdx, plan)
        }
    }

    /**
     * Direct Play / Pause / Resume toggle for the single top Play button alongside Bismillah
     * in Dua & Ziyarat detail screens (plays the entire Dua/Ziyarat).
     */
    fun toggleDuaFullEntry(
        context: Context,
        entryId: String,
        arabicParagraphs: List<String>
    ) {
        val app = context.applicationContext
        appContext = app
        val key = DuaAudioCatalog.duaFullKey(entryId)
        if (handleSameKeyToggle(key)) return

        val plan = DuaAudioCatalog.resolveFullPlan(
            context = app,
            entryId = entryId,
            arabicParagraphs = arabicParagraphs
        )

        val label = when (plan) {
            is DuaAudioPlan.QuranAyahPlaylist -> plan.reciterName
            is DuaAudioPlan.ClippedMp3 -> plan.reciterName
            is DuaAudioPlan.WholeMp3 -> plan.reciterName
            is DuaAudioPlan.ExactParagraphTajweed,
            is DuaAudioPlan.ExactMultiParagraphTajweed -> "Arabic Recitation"
        }

        startNewPlayback(
            app = app,
            key = key,
            reciterLabel = label,
            nextPrefetchAyah = null
        ) {
            buildDuaAttempts(app, entryId, 0, plan)
        }
    }

    /**
     * Stops playback immediately and releases [ExoPlayer] hardware resources (while keeping disk
     * cache intact for instant offline replay later). Call when leaving Quran/Dua screens.
     */
    fun stopAndRelease(clearError: Boolean = true) {
        requestCounter.incrementAndGet()
        prepareJob?.cancel()
        prepareJob = null
        prefetchJob?.cancel()
        prefetchJob = null
        currentAttempts = emptyList()
        currentAttemptIndex = 0
        retriesOnCurrentAttempt = 0
        activeNextPrefetchAyah = null

        val player = exoPlayer
        exoPlayer = null
        if (player != null) {
            runCatching { player.stop() }
            runCatching { player.clearMediaItems() }
            runCatching { player.release() }
        }
        if (clearError || _state.value.status != VersePlayStatus.ERROR) {
            _state.value = VerseAudioState()
        }
    }

    internal fun stopFromExternalPlayer() {
        stopAndRelease(clearError = true)
    }

    /**
     * Returns true if the tap toggled an existing active selection (Pause / Resume / Cancel Loading).
     * If status is ERROR, returns false so tapping retries cleanly.
     */
    private fun handleSameKeyToggle(key: String): Boolean {
        val cur = _state.value
        if (cur.activeKey != key) return false
        return when (cur.status) {
            VersePlayStatus.PLAYING -> {
                exoPlayer?.pause()
                _state.value = cur.copy(status = VersePlayStatus.PAUSED, isDownloading = false, errorMessage = null)
                true
            }
            VersePlayStatus.PAUSED -> {
                val player = exoPlayer
                if (player != null && player.mediaItemCount > 0) {
                    if (player.playbackState == Player.STATE_ENDED) {
                        player.seekToDefaultPosition(0)
                    }
                    player.play()
                    _state.value = cur.copy(status = VersePlayStatus.PLAYING, errorMessage = null)
                } else {
                    return false
                }
                true
            }
            VersePlayStatus.LOADING -> {
                stopAndRelease(clearError = true)
                true
            }
            VersePlayStatus.ERROR, VersePlayStatus.IDLE -> false
        }
    }

    private fun startNewPlayback(
        app: Context,
        key: String,
        reciterLabel: String,
        nextPrefetchAyah: Pair<Int, Int>?,
        buildAttempts: suspend () -> List<PlaybackAttempt>
    ) {
        // Ensure zero overlap with word-tap recitation or previous ExoPlayer track
        OfflineMisharyReciter.stopAndDismiss()
        prepareJob?.cancel()
        prefetchJob?.cancel()

        val reqId = requestCounter.incrementAndGet()
        activeReciterLabel = reciterLabel
        activeNextPrefetchAyah = nextPrefetchAyah
        currentAttempts = emptyList()
        currentAttemptIndex = 0
        retriesOnCurrentAttempt = 0

        runCatching {
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
        }

        _state.value = VerseAudioState(
            activeKey = key,
            status = VersePlayStatus.LOADING,
            reciterLabel = reciterLabel,
            isDownloading = false,
            isCachedOffline = false,
            errorMessage = null
        )

        prepareJob = scope.launch {
            val attempts = withContext(Dispatchers.IO) {
                buildAttempts()
            }
            if (requestCounter.get() != reqId) return@launch

            if (attempts.isEmpty()) {
                val msg = if (!isNetworkAvailable(app)) {
                    "Offline — connect once to stream audio"
                } else {
                    "Audio unavailable — tap ▶ to retry"
                }
                _state.value = VerseAudioState(
                    activeKey = key,
                    status = VersePlayStatus.ERROR,
                    reciterLabel = reciterLabel,
                    errorMessage = msg
                )
                return@launch
            }

            currentAttempts = attempts
            currentAttemptIndex = 0
            retriesOnCurrentAttempt = 0
            playCurrentAttempt(app, reqId, key)
        }
    }

    private fun playCurrentAttempt(app: Context, reqId: Int, expectedKey: String) {
        if (requestCounter.get() != reqId) return
        val attempt = currentAttempts.getOrNull(currentAttemptIndex) ?: return

        val cachedNow = attempt.isLocalFile || attempt.cacheKeyUrls.all { url ->
            isUrlCachedInMedia3(app, url)
        }
        val online = isNetworkAvailable(app)

        if (!cachedNow && !online) {
            // Fast-fail cleanly to next attempt (or offline message) without stalling player
            advanceOrFailPlayback(app, reqId, expectedKey, isOfflineUncached = true)
            return
        }

        _state.value = VerseAudioState(
            activeKey = expectedKey,
            status = VersePlayStatus.LOADING,
            reciterLabel = activeReciterLabel,
            isDownloading = !cachedNow,
            isCachedOffline = cachedNow,
            errorMessage = null
        )

        val player = getOrCreatePlayer(app)
        player.stop()
        player.clearMediaItems()
        player.playbackParameters = androidx.media3.common.PlaybackParameters(1.0f, 1.0f)
        player.setMediaItems(attempt.mediaItems, /* resetPosition = */ true)
        player.prepare()
        player.playWhenReady = true
    }

    private fun advanceOrFailPlayback(
        app: Context,
        reqId: Int,
        expectedKey: String,
        isOfflineUncached: Boolean = false
    ) {
        if (requestCounter.get() != reqId) return
        val online = isNetworkAvailable(app)

        // 1. Retry current attempt once if online (transient CDN hiccup)
        if (online && retriesOnCurrentAttempt < 1 && currentAttempts.getOrNull(currentAttemptIndex)?.isLocalFile == false) {
            retriesOnCurrentAttempt++
            playCurrentAttempt(app, reqId, expectedKey)
            return
        }

        // 2. Move to next mirror / fallback attempt
        if (currentAttemptIndex + 1 < currentAttempts.size) {
            currentAttemptIndex++
            retriesOnCurrentAttempt = 0
            playCurrentAttempt(app, reqId, expectedKey)
            return
        }

        // 3. Exhausted all attempts -> release playback state cleanly and surface concise error
        runCatching {
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
        }
        val errorMsg = if (isOfflineUncached || !online) {
            "Offline — connect once to cache this audio"
        } else {
            "Audio unavailable — tap ▶ to retry"
        }
        _state.value = VerseAudioState(
            activeKey = expectedKey,
            status = VersePlayStatus.ERROR,
            reciterLabel = activeReciterLabel,
            isDownloading = false,
            isCachedOffline = false,
            errorMessage = errorMsg
        )
    }

    private fun getOrCreatePlayer(app: Context): ExoPlayer {
        exoPlayer?.let { return it }

        val dataSourceFactory = getOrCreateCacheDataSourceFactory(app)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        return ExoPlayer.Builder(app)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val cur = _state.value
                        val curKey = cur.activeKey ?: return
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                if (cur.status != VersePlayStatus.PAUSED && cur.status != VersePlayStatus.ERROR) {
                                    _state.value = cur.copy(status = VersePlayStatus.LOADING)
                                }
                            }
                            Player.STATE_READY -> {
                                if (playWhenReady) {
                                    _state.value = cur.copy(
                                        status = VersePlayStatus.PLAYING,
                                        isDownloading = false,
                                        isCachedOffline = true,
                                        errorMessage = null
                                    )
                                    triggerNextAyahPrefetchIfNeeded(app)
                                } else if (cur.status == VersePlayStatus.LOADING) {
                                    _state.value = cur.copy(
                                        status = VersePlayStatus.PAUSED,
                                        isDownloading = false
                                    )
                                }
                            }
                            Player.STATE_ENDED -> {
                                _state.value = VerseAudioState()
                            }
                            Player.STATE_IDLE -> Unit
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        val cur = _state.value
                        if (cur.activeKey == null || cur.status == VersePlayStatus.ERROR) return
                        if (isPlaying) {
                            _state.value = cur.copy(
                                status = VersePlayStatus.PLAYING,
                                isDownloading = false,
                                isCachedOffline = true,
                                errorMessage = null
                            )
                        } else if (playbackState == Player.STATE_READY && !playWhenReady) {
                            // Covers both user pause, incoming call focus loss, and headphone disconnect
                            _state.value = cur.copy(
                                status = VersePlayStatus.PAUSED,
                                isDownloading = false
                            )
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        val curKey = _state.value.activeKey ?: return
                        val reqId = requestCounter.get()
                        advanceOrFailPlayback(app, reqId, curKey)
                    }
                })
                exoPlayer = this
            }
    }

    private fun triggerNextAyahPrefetchIfNeeded(app: Context) {
        val next = activeNextPrefetchAyah ?: return
        activeNextPrefetchAyah = null
        val (surah, ayah) = next
        if (!isNetworkAvailable(app)) return

        val urls = QuranGlobalAyahMapper.candidateUrlsForAyah(surah, ayah)
        val primaryUrl = urls.firstOrNull() ?: return
        if (isLegacyMisharyFileCached(app, surah, ayah) || isUrlCachedInMedia3(app, primaryUrl)) return

        prefetchJob?.cancel()
        prefetchJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val factory = getOrCreateCacheDataSourceFactory(app)
                val cacheDataSource = factory.createDataSource()
                val writer = CacheWriter(
                    cacheDataSource,
                    DataSpec(Uri.parse(primaryUrl)),
                    null,
                    null
                )
                writer.cache()
            }
        }
    }

    private fun buildQuranAyahAttempts(
        app: Context,
        surahNumber: Int,
        ayahNumber: Int
    ): List<PlaybackAttempt> {
        val legacyFile = legacyMisharyCacheFile(app, surahNumber, ayahNumber)
        val list = mutableListOf<PlaybackAttempt>()

        if (legacyFile.exists() && legacyFile.length() > 1500L) {
            list.add(
                PlaybackAttempt(
                    mediaItems = listOf(MediaItem.fromUri(Uri.fromFile(legacyFile))),
                    cacheKeyUrls = emptyList(),
                    isLocalFile = true
                )
            )
        }

        QuranGlobalAyahMapper.candidateUrlsForAyah(surahNumber, ayahNumber).forEach { url ->
            list.add(
                PlaybackAttempt(
                    mediaItems = listOf(MediaItem.fromUri(url)),
                    cacheKeyUrls = listOf(url),
                    isLocalFile = false
                )
            )
        }
        return list
    }

    private fun buildQuranFullSurahAttempts(
        app: Context,
        surahNumber: Int,
        totalAyahsInSurah: Int
    ): List<PlaybackAttempt> {
        val attempts = mutableListOf<PlaybackAttempt>()
        for (mirrorIdx in listOf(0, 1, 2)) {
            val items = mutableListOf<MediaItem>()
            val cacheUrls = mutableListOf<String>()
            for (ayah in 1..totalAyahsInSurah) {
                val legacyFile = legacyMisharyCacheFile(app, surahNumber, ayah)
                if (legacyFile.exists() && legacyFile.length() > 1500L) {
                    items.add(MediaItem.fromUri(Uri.fromFile(legacyFile)))
                } else {
                    val candidateUrl = QuranGlobalAyahMapper
                        .candidateUrlsForAyah(surahNumber, ayah)
                        .getOrNull(mirrorIdx) ?: continue
                    items.add(MediaItem.fromUri(candidateUrl))
                    cacheUrls.add(candidateUrl)
                }
            }
            if (items.isNotEmpty()) {
                val allLocal = cacheUrls.isEmpty()
                attempts.add(
                    PlaybackAttempt(
                        mediaItems = items,
                        cacheKeyUrls = cacheUrls,
                        isLocalFile = allLocal
                    )
                )
                if (allLocal) break
            }
        }
        return attempts
    }

    private suspend fun buildDuaAttempts(
        app: Context,
        entryId: String,
        paragraphIdx: Int,
        plan: DuaAudioPlan
    ): List<PlaybackAttempt> {
        return when (plan) {
            is DuaAudioPlan.QuranAyahPlaylist -> {
                val urlsPerAttempt = listOf(0, 1, 2).mapNotNull { mirrorIdx ->
                    val items = mutableListOf<MediaItem>()
                    val cacheUrls = mutableListOf<String>()
                    plan.ayahs.forEach { (s, a) ->
                        val legacy = legacyMisharyCacheFile(app, s, a)
                        if (mirrorIdx == 0 && legacy.exists() && legacy.length() > 1500L) {
                            items.add(MediaItem.fromUri(Uri.fromFile(legacy)))
                        } else {
                            val candidate = QuranGlobalAyahMapper.candidateUrlsForAyah(s, a).getOrNull(mirrorIdx)
                                ?: return@mapNotNull null
                            items.add(MediaItem.fromUri(candidate))
                            cacheUrls.add(candidate)
                        }
                    }
                    if (items.isNotEmpty()) {
                        PlaybackAttempt(
                            mediaItems = items,
                            cacheKeyUrls = cacheUrls,
                            isLocalFile = cacheUrls.isEmpty()
                        )
                    } else null
                }
                urlsPerAttempt
            }

            is DuaAudioPlan.ClippedMp3 -> {
                val clipping = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(plan.startMs.coerceAtLeast(0L))
                    .apply {
                        if (plan.endMs > plan.startMs) {
                            setEndPositionMs(plan.endMs)
                        } else {
                            setEndPositionMs(C.TIME_END_OF_SOURCE)
                        }
                    }
                    .build()
                val item = MediaItem.Builder()
                    .setUri(plan.url)
                    .setClippingConfiguration(clipping)
                    .build()
                listOf(
                    PlaybackAttempt(
                        mediaItems = listOf(item),
                        cacheKeyUrls = listOf(plan.url),
                        isLocalFile = false
                    )
                )
            }

            is DuaAudioPlan.WholeMp3 -> {
                listOf(
                    PlaybackAttempt(
                        mediaItems = listOf(MediaItem.fromUri(plan.url)),
                        cacheKeyUrls = listOf(plan.url),
                        isLocalFile = false
                    )
                )
            }

            is DuaAudioPlan.ExactParagraphTajweed -> {
                val wavCacheDir = File(app.filesDir, "dua_paragraph_wav_cache").apply {
                    if (!exists()) mkdirs()
                    listFiles()?.forEach { f ->
                        if (!f.name.startsWith("p_v18_") && !f.name.startsWith("p_v7_")) {
                            runCatching { f.delete() }
                        }
                    }
                }
                val genderTag = OfflineMisharyReciter.voiceGenderState.value.name
                val hash = sha256Short("${genderTag}_${entryId}_${paragraphIdx}_${plan.arabicText}")
                val cachedWav = File(wavCacheDir, "p_v18_${genderTag}_$hash.wav")
                if (!cachedWav.exists() || cachedWav.length() < 1500L) {
                    val tmp = File(wavCacheDir, "p_v18_${genderTag}_${hash}.tmp.wav")
                    val ok = OfflineMisharyReciter.synthesizeParagraphMaleBaritoneWav(
                        context = app,
                        arabicParagraph = plan.arabicText,
                        targetWavFile = tmp
                    )
                    if (ok && tmp.exists() && tmp.length() >= 1500L) {
                        if (cachedWav.exists()) cachedWav.delete()
                        tmp.renameTo(cachedWav)
                    } else {
                        runCatching { tmp.delete() }
                    }
                }
                if (cachedWav.exists() && cachedWav.length() >= 1500L) {
                    listOf(
                        PlaybackAttempt(
                            mediaItems = listOf(MediaItem.fromUri(Uri.fromFile(cachedWav))),
                            cacheKeyUrls = emptyList(),
                            isLocalFile = true
                        )
                    )
                } else {
                    emptyList()
                }
            }

            is DuaAudioPlan.ExactMultiParagraphTajweed -> {
                val wavCacheDir = File(app.filesDir, "dua_paragraph_wav_cache").apply {
                    if (!exists()) mkdirs()
                    listFiles()?.forEach { f ->
                        if (!f.name.startsWith("p_v18_") && !f.name.startsWith("p_v7_")) {
                            runCatching { f.delete() }
                        }
                    }
                }
                val items = mutableListOf<MediaItem>()
                plan.paragraphs.forEachIndexed { idx, paraText ->
                    val hash = sha256Short("${entryId}_${idx}_$paraText")
                    val cachedWav = File(wavCacheDir, "p_v7_$hash.wav")
                    if (!cachedWav.exists() || cachedWav.length() < 1500L) {
                        val tmp = File(wavCacheDir, "p_v7_${hash}.tmp.wav")
                        val ok = OfflineMisharyReciter.synthesizeParagraphMaleBaritoneWav(
                            context = app,
                            arabicParagraph = paraText,
                            targetWavFile = tmp
                        )
                        if (ok && tmp.exists() && tmp.length() >= 1500L) {
                            if (cachedWav.exists()) cachedWav.delete()
                            tmp.renameTo(cachedWav)
                        } else {
                            runCatching { tmp.delete() }
                        }
                    }
                    if (cachedWav.exists() && cachedWav.length() >= 1500L) {
                        items.add(MediaItem.fromUri(Uri.fromFile(cachedWav)))
                    }
                }
                if (items.isNotEmpty()) {
                    listOf(
                        PlaybackAttempt(
                            mediaItems = items,
                            cacheKeyUrls = emptyList(),
                            isLocalFile = true
                        )
                    )
                } else {
                    emptyList()
                }
            }
        }
    }

    private fun getOrCreateSimpleCache(app: Context): SimpleCache {
        simpleCache?.let { return it }
        synchronized(cacheLock) {
            simpleCache?.let { return it }
            val cacheDir = File(app.filesDir, "media3_audio_cache").apply {
                if (!exists()) mkdirs()
            }
            val created = runCatching {
                SimpleCache(
                    cacheDir,
                    LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                    StandaloneDatabaseProvider(app)
                )
            }.getOrElse {
                runCatching { cacheDir.deleteRecursively() }
                runCatching { cacheDir.mkdirs() }
                SimpleCache(
                    cacheDir,
                    LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                    StandaloneDatabaseProvider(app)
                )
            }
            simpleCache = created
            return created
        }
    }

    private fun getOrCreateCacheDataSourceFactory(app: Context): CacheDataSource.Factory {
        cacheDataSourceFactory?.let { return it }
        synchronized(cacheLock) {
            cacheDataSourceFactory?.let { return it }
            val cache = getOrCreateSimpleCache(app)
            val httpFactory = DefaultHttpDataSource.Factory()
                .setConnectTimeoutMs(8_000)
                .setReadTimeoutMs(12_000)
                .setAllowCrossProtocolRedirects(true)
            val upstreamFactory = DefaultDataSource.Factory(app, httpFactory)
            val factory = CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            cacheDataSourceFactory = factory
            return factory
        }
    }

    private fun isUrlCachedInMedia3(app: Context, url: String): Boolean {
        if (url.isBlank()) return false
        return runCatching {
            val cache = getOrCreateSimpleCache(app)
            cache.getCachedBytes(url, 0L, 1024L) > 0L
        }.getOrDefault(false)
    }

    private fun legacyMisharyCacheFile(app: Context, surah: Int, ayah: Int): File =
        SurahOfflineAudioDownloader.ayahAudioFile(app, surah, ayah)

    private fun isLegacyMisharyFileCached(app: Context, surah: Int, ayah: Int): Boolean =
        SurahOfflineAudioDownloader.isAyahAudioCached(app, surah, ayah)

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.take(10).joinToString("") { "%02x".format(it) }
    }
}
