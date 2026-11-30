package com.example.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class SurahAudioDownloadStatus(
    val surahNumber: Int,
    val totalAyahs: Int,
    val cachedAyahs: Int = 0,
    val isDownloading: Boolean = false,
    val errorMessage: String? = null
) {
    val isCompleted: Boolean
        get() = totalAyahs > 0 && cachedAyahs >= totalAyahs

    val progress: Float
        get() = if (totalAyahs <= 0) 0f else (cachedAyahs.toFloat() / totalAyahs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Downloads and manages per-Surah Sheikh Mishary Rashid Alafasy offline MP3 packages in
 * `filesDir/mishary_alafasy_cache/{sss}{aaa}.mp3` so both per-Ayah playback
 * ([VerseAudioPlaybackManager]) and word-tap recitation ([OfflineMisharyReciter]) work 100% offline.
 */
object SurahOfflineAudioDownloader {

    private const val CACHE_DIR_NAME = "mishary_alafasy_cache"
    private const val MIN_VALID_AUDIO_BYTES = 1500L
    private const val MAX_CONCURRENT_DOWNLOADS = 4

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Int, Job>()

    private val _downloads = MutableStateFlow<Map<Int, SurahAudioDownloadStatus>>(emptyMap())
    val downloads: StateFlow<Map<Int, SurahAudioDownloadStatus>> = _downloads.asStateFlow()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun cacheDir(context: Context): File =
        File(context.applicationContext.filesDir, CACHE_DIR_NAME)

    fun ayahAudioFile(context: Context, surahNumber: Int, ayahNumber: Int): File {
        val code = QuranGlobalAyahMapper.paddedSurahAyahCode(surahNumber, ayahNumber)
        return File(cacheDir(context), "$code.mp3")
    }

    fun isAyahAudioCached(context: Context, surahNumber: Int, ayahNumber: Int): Boolean {
        val file = ayahAudioFile(context, surahNumber, ayahNumber)
        return file.exists() && file.length() > MIN_VALID_AUDIO_BYTES
    }

    fun countCachedAyahs(context: Context, surahNumber: Int, totalAyahs: Int): Int {
        if (totalAyahs <= 0) return 0
        val dir = cacheDir(context)
        if (!dir.exists()) return 0
        var count = 0
        for (ayah in 1..totalAyahs) {
            val code = QuranGlobalAyahMapper.paddedSurahAyahCode(surahNumber, ayah)
            val file = File(dir, "$code.mp3")
            if (file.exists() && file.length() > MIN_VALID_AUDIO_BYTES) {
                count++
            }
        }
        return count
    }

    fun refreshSurahCacheStatus(
        context: Context,
        surahNumber: Int,
        totalAyahs: Int = QuranGlobalAyahMapper.ayahCountInSurah(surahNumber)
    ) {
        val app = context.applicationContext
        val safeTotal = totalAyahs.coerceAtLeast(1)
        if (activeJobs[surahNumber]?.isActive == true) return
        scope.launch {
            if (activeJobs[surahNumber]?.isActive == true) return@launch
            val cached = countCachedAyahs(app, surahNumber, safeTotal)
            _downloads.update { current ->
                val prevError = current[surahNumber]?.errorMessage
                current + (surahNumber to SurahAudioDownloadStatus(
                    surahNumber = surahNumber,
                    totalAyahs = safeTotal,
                    cachedAyahs = cached,
                    isDownloading = false,
                    errorMessage = if (cached >= safeTotal) null else prevError
                ))
            }
        }
    }

    fun downloadSurahPackage(
        context: Context,
        surahNumber: Int,
        totalAyahs: Int = QuranGlobalAyahMapper.ayahCountInSurah(surahNumber)
    ) {
        if (surahNumber !in 1..114) return
        val safeTotal = totalAyahs.coerceAtLeast(1)
        if (activeJobs[surahNumber]?.isActive == true) return

        val app = context.applicationContext
        val job = scope.launch {
            try {
                val dir = cacheDir(app).apply { if (!exists()) mkdirs() }
                val missingAyahs = ArrayList<Int>()
                var initialCached = 0

                for (ayah in 1..safeTotal) {
                    val file = ayahAudioFile(app, surahNumber, ayah)
                    if (file.exists() && file.length() > MIN_VALID_AUDIO_BYTES) {
                        initialCached++
                    } else {
                        missingAyahs.add(ayah)
                    }
                }

                if (missingAyahs.isEmpty()) {
                    updateStatus(
                        SurahAudioDownloadStatus(
                            surahNumber = surahNumber,
                            totalAyahs = safeTotal,
                            cachedAyahs = safeTotal,
                            isDownloading = false,
                            errorMessage = null
                        )
                    )
                    return@launch
                }

                if (!isNetworkAvailable(app)) {
                    updateStatus(
                        SurahAudioDownloadStatus(
                            surahNumber = surahNumber,
                            totalAyahs = safeTotal,
                            cachedAyahs = initialCached,
                            isDownloading = false,
                            errorMessage = "Offline — connect to download"
                        )
                    )
                    return@launch
                }

                updateStatus(
                    SurahAudioDownloadStatus(
                        surahNumber = surahNumber,
                        totalAyahs = safeTotal,
                        cachedAyahs = initialCached,
                        isDownloading = true,
                        errorMessage = null
                    )
                )

                val completedCount = AtomicInteger(initialCached)
                val failedCount = AtomicInteger(0)
                val semaphore = Semaphore(MAX_CONCURRENT_DOWNLOADS)

                coroutineScope {
                    missingAyahs.map { ayah ->
                        async {
                            semaphore.withPermit {
                                val target = File(
                                    dir,
                                    "${QuranGlobalAyahMapper.paddedSurahAyahCode(surahNumber, ayah)}.mp3"
                                )
                                val ok = downloadSingleAyah(surahNumber, ayah, target)
                                if (ok) {
                                    val done = completedCount.incrementAndGet()
                                    updateStatus(
                                        SurahAudioDownloadStatus(
                                            surahNumber = surahNumber,
                                            totalAyahs = safeTotal,
                                            cachedAyahs = done.coerceAtMost(safeTotal),
                                            isDownloading = true,
                                            errorMessage = null
                                        )
                                    )
                                } else {
                                    failedCount.incrementAndGet()
                                }
                            }
                        }
                    }.awaitAll()
                }

                val finalCached = countCachedAyahs(app, surahNumber, safeTotal)
                val finalError = when {
                    finalCached >= safeTotal -> null
                    !isNetworkAvailable(app) -> "Connection lost ($finalCached/$safeTotal) — tap to resume"
                    failedCount.get() > 0 -> "Incomplete ($finalCached/$safeTotal) — tap to retry"
                    else -> null
                }

                updateStatus(
                    SurahAudioDownloadStatus(
                        surahNumber = surahNumber,
                        totalAyahs = safeTotal,
                        cachedAyahs = finalCached,
                        isDownloading = false,
                        errorMessage = finalError
                    )
                )
            } catch (ce: CancellationException) {
                val cached = countCachedAyahs(app, surahNumber, safeTotal)
                updateStatus(
                    SurahAudioDownloadStatus(
                        surahNumber = surahNumber,
                        totalAyahs = safeTotal,
                        cachedAyahs = cached,
                        isDownloading = false,
                        errorMessage = null
                    )
                )
                throw ce
            } catch (_: Throwable) {
                val cached = countCachedAyahs(app, surahNumber, safeTotal)
                updateStatus(
                    SurahAudioDownloadStatus(
                        surahNumber = surahNumber,
                        totalAyahs = safeTotal,
                        cachedAyahs = cached,
                        isDownloading = false,
                        errorMessage = if (isNetworkAvailable(app)) {
                            "Download failed — tap to retry"
                        } else {
                            "Offline — connect to download"
                        }
                    )
                )
            } finally {
                activeJobs.remove(surahNumber)
            }
        }
        activeJobs[surahNumber] = job
    }

    fun cancelDownload(
        context: Context,
        surahNumber: Int,
        totalAyahs: Int = QuranGlobalAyahMapper.ayahCountInSurah(surahNumber)
    ) {
        activeJobs.remove(surahNumber)?.cancel()
        refreshSurahCacheStatus(context, surahNumber, totalAyahs)
    }

    fun deleteSurahOfflineAudio(
        context: Context,
        surahNumber: Int,
        totalAyahs: Int = QuranGlobalAyahMapper.ayahCountInSurah(surahNumber)
    ) {
        val app = context.applicationContext
        val safeTotal = totalAyahs.coerceAtLeast(1)
        activeJobs.remove(surahNumber)?.cancel()
        scope.launch {
            val dir = cacheDir(app)
            if (dir.exists()) {
                for (ayah in 1..safeTotal) {
                    val code = QuranGlobalAyahMapper.paddedSurahAyahCode(surahNumber, ayah)
                    runCatching { File(dir, "$code.mp3").delete() }
                    runCatching { File(dir, "$code.mp3.tmp").delete() }
                }
            }
            updateStatus(
                SurahAudioDownloadStatus(
                    surahNumber = surahNumber,
                    totalAyahs = safeTotal,
                    cachedAyahs = 0,
                    isDownloading = false,
                    errorMessage = null
                )
            )
        }
    }

    private fun downloadSingleAyah(surahNumber: Int, ayahNumber: Int, target: File): Boolean {
        val urls = QuranGlobalAyahMapper.candidateUrlsForAyah(surahNumber, ayahNumber)
        for (url in urls) {
            if (downloadUrlAtomically(url, target)) {
                return true
            }
        }
        return false
    }

    private fun downloadUrlAtomically(url: String, target: File): Boolean {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        return try {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val contentType = resp.header("Content-Type").orEmpty()
                if (contentType.contains("text/html", ignoreCase = true)) return false
                val body = resp.body ?: return false
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                    }
                }
                if (tmp.length() <= MIN_VALID_AUDIO_BYTES) {
                    runCatching { tmp.delete() }
                    return false
                }
                if (target.exists()) runCatching { target.delete() }
                if (tmp.renameTo(target)) {
                    true
                } else {
                    runCatching { tmp.delete() }
                    false
                }
            }
        } catch (ce: CancellationException) {
            runCatching { tmp.delete() }
            throw ce
        } catch (_: Throwable) {
            runCatching { tmp.delete() }
            false
        }
    }

    private fun updateStatus(status: SurahAudioDownloadStatus) {
        _downloads.update { it + (status.surahNumber to status) }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }
}
