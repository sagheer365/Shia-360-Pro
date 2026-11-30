package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AiCompletedContentEntity
import com.example.data.local.AiContentCategory
import com.example.data.local.AiContentQueueEntity
import com.example.data.local.AiQueueStatus
import com.example.data.local.AiUsageMetricEntity
import com.example.data.local.ShiaAppDatabase
import com.example.data.repository.OfflineContentRepository
import com.example.notifications.PrayerNotificationHelper
import com.example.search.UniversalSearchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val TAG = "AiContentSyncWorker"

data class AiBatchResult(
    val processedCount: Int,
    val syncedFromCentralCount: Int,
    val failedCount: Int,
    val stoppedReason: String,
    val deferredDueToRouteUnavailable: Boolean = false
)

private enum class SingleItemOutcome {
    SUCCESS,
    ITEM_FAILED,
    ROUTES_UNAVAILABLE
}

/**
 * Autonomous Background Content Completion Processor.
 *
 * Workflow (100% Zero User Configuration):
 *   1. Recovers any interrupted in-flight jobs & auto-heals eligible past failures.
 *   2. Performs incremental delta sync with the Centralized AI Gateway (if configured),
 *      pulling only newly completed/validated records into Room and uploading pending
 *      missing catalog IDs so the backend keeps processing even after the app closes.
 *   3. Processes remaining priority items sequentially via the Autonomous Multi-Route
 *      AIProviderManager (Central Gateway -> Keyless Firebase AI Primary -> Backup),
 *      validating religious Urdu quality, persisting permanently offline, and updating
 *      offline repositories + universal search index.
 */
class AiContentProcessor(private val context: Context) {

    private val appContext = context.applicationContext
    private val db = ShiaAppDatabase.getInstance(appContext)
    private val aiDao = db.aiContentDao()
    private val centralSyncClient = CentralContentSyncClient(appContext)
    private val providerManager = AIProviderManager(appContext)
    private val translationEngine = TranslationEngine(providerManager)
    private val tafseerEngine = TafseerEngine(providerManager)
    private val contentRepo = OfflineContentRepository(appContext)

    suspend fun processSequentialBatch(
        maxItems: Int = 8,
        ignorePause: Boolean = false
    ): AiBatchResult = processingMutex.withLock {
        withContext(Dispatchers.IO) {
            val settings = AiSettingsStore.get(appContext)
            if (settings.isPaused && !ignorePause) {
                return@withContext AiBatchResult(0, 0, 0, "Paused")
            }

            if (!AiBackgroundSyncManager.hasNetworkForPolicy(appContext, settings.wifiOnly)) {
                val reason = if (settings.wifiOnly) "Waiting for Wi-Fi" else "Waiting for internet"
                return@withContext AiBatchResult(0, 0, 0, reason)
            }

            // 1. Autonomous crash recovery: reset interrupted jobs and heal transient/App-Check failures
            aiDao.recoverInFlightItems()
            autoRecoverTransientFailures()

            // 2. Incremental Central DB Sync (pulls only new/updated records since last cursor)
            val centralSync = centralSyncClient.syncWithCentralDatabase(aiDao)
            val syncedFromCentral = centralSync.downloadedCount

            val allowedCategories = buildList {
                if (settings.autoTranslationEnabled) {
                    add(AiContentCategory.DUA)
                    add(AiContentCategory.ZIARAT)
                    add(AiContentCategory.QURAN_TRANSLATION)
                    add(AiContentCategory.ISLAMIC_EVENT)
                    add(AiContentCategory.MASUM_BIO)
                }
                if (settings.autoTafseerEnabled) {
                    add(AiContentCategory.QURAN_TAFSEER)
                    add(AiContentCategory.QURAN_EXPLANATION)
                }
            }
            if (allowedCategories.isEmpty()) {
                return@withContext AiBatchResult(0, syncedFromCentral, 0, "Autonomous updates disabled")
            }

            var processed = 0
            var failed = 0
            var stoppedReason = "Library up to date"
            var deferredDueToRoute = false

            while (processed < maxItems) {
                val latestSettings = AiSettingsStore.get(appContext)
                if (latestSettings.isPaused && !ignorePause) {
                    stoppedReason = "Paused"
                    break
                }

                if (!AiBackgroundSyncManager.hasNetworkForPolicy(appContext, latestSettings.wifiOnly)) {
                    stoppedReason = if (latestSettings.wifiOnly) "Waiting for Wi-Fi" else "Waiting for internet"
                    break
                }

                // Exit cleanly BEFORE touching the next queue item if all routes are cooling down
                if (!providerManager.hasAnyAvailableRoute()) {
                    stoppedReason = "Autonomous AI routes temporarily unavailable; will resume automatically"
                    deferredDueToRoute = true
                    break
                }

                // Respect autonomous daily & monthly usage budgets
                val dayKey = TranslationProgressManager.currentDayPeriodKey()
                val monthKey = TranslationProgressManager.currentMonthPeriodKey()
                val dailyUsed = aiDao.getUsageForPeriod(dayKey).sumOf { it.requestCount }
                val monthlyUsed = aiDao.getUsageForPeriod(monthKey).sumOf { it.requestCount }
                if (dailyUsed >= latestSettings.dailyBudget || monthlyUsed >= latestSettings.monthlyBudget) {
                    stoppedReason = "Daily/monthly processing budget reached; resumes automatically next cycle"
                    break
                }

                val nextItem = aiDao.getNextPendingItemInCategories(allowedCategories)
                if (nextItem == null) {
                    stoppedReason = "All pending items completed"
                    break
                }

                when (processSingleItem(nextItem, latestSettings)) {
                    SingleItemOutcome.SUCCESS -> {
                        processed++
                        delay(450L)
                    }

                    SingleItemOutcome.ROUTES_UNAVAILABLE -> {
                        stoppedReason = "Autonomous AI routes temporarily deferred; will resume automatically"
                        deferredDueToRoute = true
                        break
                    }

                    SingleItemOutcome.ITEM_FAILED -> {
                        failed++
                        if (failed >= 2) {
                            stoppedReason = "Stopped after consecutive errors; will retry automatically"
                            break
                        }
                        delay(1_200L)
                    }
                }
            }

            if (processed > 0 || syncedFromCentral > 0) {
                OfflineContentRepository.invalidateCachesForAiUpdate()
                UniversalSearchRepository.invalidateMemoryIndex()
                AiSettingsStore.update(appContext) {
                    it.copy(lastSuccessfulSyncMillis = System.currentTimeMillis())
                }
            }

            AiBatchResult(
                processedCount = processed,
                syncedFromCentralCount = syncedFromCentral,
                failedCount = failed,
                stoppedReason = stoppedReason,
                deferredDueToRouteUnavailable = deferredDueToRoute
            )
        }
    }

    /**
     * Automatically heals items that previously failed due to transient network/route outages
     * or App Check cooldown so valid items never remain stuck in FAILED state.
     */
    private suspend fun autoRecoverTransientFailures() {
        val now = System.currentTimeMillis()
        val failedItems = aiDao.getAllQueueItems().filter { item ->
            if (item.status != AiQueueStatus.FAILED) return@filter false
            val isRouteOrAppCheckError = item.lastError.contains("App Check", ignoreCase = true) ||
                item.lastError.contains("autonomous AI routes", ignoreCase = true)
            isRouteOrAppCheckError || (item.retryCount < 5 && (now - item.updatedAtMillis) >= 10 * 60_000L)
        }
        for (item in failedItems) {
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.PENDING,
                error = "",
                retryCount = 0,
                nowMillis = now
            )
        }
    }

    private suspend fun processSingleItem(
        item: AiContentQueueEntity,
        settings: AiContentSettings
    ): SingleItemOutcome {
        return try {
            // Skip duplicate work if already saved offline
            val existingCompleted = aiDao.getAllCompletedIds()
            if (item.contentId in existingCompleted) {
                aiDao.updateQueueItemStatus(
                    contentId = item.contentId,
                    status = AiQueueStatus.COMPLETED,
                    error = "",
                    retryCount = item.retryCount
                )
                return SingleItemOutcome.SUCCESS
            }

            // Stage 1: Translating / Generating
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.TRANSLATING,
                error = "",
                retryCount = item.retryCount
            )

            val aiResponse = if (
                item.category == AiContentCategory.QURAN_TAFSEER ||
                item.category == AiContentCategory.QURAN_EXPLANATION
            ) {
                val existingUrdu = if (item.surahNumber > 0 && item.ayahNumber > 0) {
                    runCatching {
                        contentRepo.getSurahByNumber(item.surahNumber)
                            ?.ayahs?.firstOrNull { it.number == item.ayahNumber }
                            ?.urduTranslation.orEmpty()
                    }.getOrDefault("")
                } else {
                    ""
                }
                tafseerEngine.generateUrduTafseer(
                    item = item,
                    existingUrduTranslation = existingUrdu,
                    settings = settings
                )
            } else {
                translationEngine.translateItem(item = item, settings = settings)
            }

            incrementUsageCounters(
                providerId = aiResponse.providerId,
                estimatedChars = (item.originalArabic.length + aiResponse.urduText.length).toLong()
            )

            // Stage 2: Validating religious Urdu quality
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.VALIDATING,
                error = "",
                retryCount = item.retryCount
            )

            val validation = ContentValidator.validate(
                category = item.category,
                originalArabic = item.originalArabic,
                response = aiResponse
            )

            if (!validation.isValid) {
                aiDao.updateQueueItemStatus(
                    contentId = item.contentId,
                    status = AiQueueStatus.FAILED,
                    error = validation.failureReason,
                    retryCount = item.retryCount + 1
                )
                return SingleItemOutcome.ITEM_FAILED
            }

            // Stage 3: Saving Offline permanently
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.SAVING_OFFLINE,
                error = "",
                retryCount = item.retryCount
            )

            val isTafseer = item.category == AiContentCategory.QURAN_TAFSEER ||
                item.category == AiContentCategory.QURAN_EXPLANATION

            val completedEntity = AiCompletedContentEntity(
                contentId = item.contentId,
                parentId = item.parentId,
                itemIndex = item.itemIndex,
                category = item.category,
                titleEn = item.titleEn,
                titleUr = item.titleUr,
                surahNumber = item.surahNumber,
                ayahNumber = item.ayahNumber,
                originalArabic = item.originalArabic,
                urduTranslation = if (isTafseer) "" else validation.sanitizedUrdu,
                englishTranslation = item.existingEnglish,
                urduTafseer = if (isTafseer) validation.sanitizedUrdu else "",
                aiProvider = aiResponse.providerId,
                modelName = aiResponse.modelName,
                sourceReferences = aiResponse.sourceReferences.ifBlank {
                    if (isTafseer) "Classical Shia Tafseer (AI-Generated — Pending Human Review)"
                    else "Mafatih al-Jinan / Offline Library (AI Urdu Translation)"
                },
                verificationStatus = validation.verificationStatus,
                processedAtMillis = System.currentTimeMillis(),
                reviewNotes = validation.reviewNotes
            )

            aiDao.upsertCompletedContent(completedEntity)
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.COMPLETED,
                error = "",
                retryCount = item.retryCount
            )

            maybeNotifyUser(item = item, isTafseer = isTafseer)
            SingleItemOutcome.SUCCESS
        } catch (ce: CancellationException) {
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.PENDING,
                error = "",
                retryCount = item.retryCount
            )
            throw ce
        } catch (unavailable: AiRoutesTemporarilyUnavailableException) {
            // Keep the item PENDING (do not mark valid content as FAILED) and pause the batch cleanly
            Log.w(TAG, "Deferred ${item.contentId}: ${unavailable.message}")
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.PENDING,
                error = "",
                retryCount = item.retryCount
            )
            SingleItemOutcome.ROUTES_UNAVAILABLE
        } catch (e: Exception) {
            Log.w(TAG, "Autonomous processing deferred for ${item.contentId}: ${e.localizedMessage}")
            aiDao.updateQueueItemStatus(
                contentId = item.contentId,
                status = AiQueueStatus.FAILED,
                error = e.localizedMessage ?: "Transient AI processing error",
                retryCount = item.retryCount + 1
            )
            SingleItemOutcome.ITEM_FAILED
        }
    }

    private suspend fun incrementUsageCounters(providerId: String, estimatedChars: Long) {
        val now = System.currentTimeMillis()
        for (periodKey in listOf(
            TranslationProgressManager.currentDayPeriodKey(),
            TranslationProgressManager.currentMonthPeriodKey()
        )) {
            val current = aiDao.getUsage(periodKey, providerId)
            aiDao.upsertUsageMetric(
                AiUsageMetricEntity(
                    periodKey = periodKey,
                    providerId = providerId,
                    requestCount = (current?.requestCount ?: 0) + 1,
                    estimatedChars = (current?.estimatedChars ?: 0L) + estimatedChars,
                    updatedAtMillis = now
                )
            )
        }
    }

    private suspend fun maybeNotifyUser(item: AiContentQueueEntity, isTafseer: Boolean) {
        val settings = AiSettingsStore.get(appContext)
        if (settings.notificationFrequency == AiNotificationFrequency.OFF) return
        val minIntervalMs = settings.notificationFrequency.minIntervalHours * 3_600_000L
        val now = System.currentTimeMillis()
        if (minIntervalMs > 0 && now - settings.lastNotificationMillis < minIntervalMs) {
            return
        }

        val totalAdded = runCatching { aiDao.getAllCompletedIds().size }.getOrDefault(0)
        val cleanTitleUr = item.titleUr.substringBefore(" (حصہ").ifBlank { item.titleEn }
        val posted = PrayerNotificationHelper.showAiContentCompletedNotification(
            context = appContext,
            titleUr = cleanTitleUr,
            titleEn = item.titleEn,
            isTafseer = isTafseer,
            totalAddedCount = totalAdded
        )
        if (posted) {
            AiSettingsStore.update(appContext) { it.copy(lastNotificationMillis = now) }
        }
    }

    companion object {
        private val processingMutex = Mutex()
    }
}

/**
 * WorkManager worker that runs completely autonomously in the background whenever
 * internet becomes available, syncing incrementally with the centralized library
 * and completing pending Urdu translations & Tafseer with zero user interaction.
 */
class AiContentSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = AiSettingsStore.get(applicationContext)
        if (settings.isPaused || !settings.backgroundProcessingEnabled) {
            return Result.success()
        }
        return try {
            val queueManager = PendingContentQueueManager(applicationContext)
            val dao = ShiaAppDatabase.getInstance(applicationContext).aiContentDao()
            if (dao.getAllQueueItems().isEmpty()) {
                queueManager.scanAppAndEnqueueMissing()
            }

            val processor = AiContentProcessor(applicationContext)
            val outcome = processor.processSequentialBatch(maxItems = 8)

            // Chain smoothly ONLY if we made progress and routes are not cooling down
            val nextPending = dao.getNextPendingItem()
            if (
                nextPending != null &&
                !outcome.deferredDueToRouteUnavailable &&
                (outcome.processedCount > 0 || outcome.syncedFromCentralCount > 0) &&
                !outcome.stoppedReason.contains("budget", true)
            ) {
                AiBackgroundSyncManager.enqueueWhenConnected(applicationContext)
            }
            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "AiContentSyncWorker deferred: ${e.localizedMessage}")
            if (runAttemptCount < 2) Result.retry() else Result.success()
        }
    }
}

/**
 * Coordinates WorkManager constraints, ConnectivityManager checks, periodic sync, and pause/resume.
 */
object AiBackgroundSyncManager {

    private const val UNIQUE_ONESHOT_WORK = "shia360_ai_content_sync_oneshot"
    private const val UNIQUE_PERIODIC_WORK = "shia360_ai_content_sync_periodic"

    fun enqueueWhenConnected(context: Context, wifiOnlyOverride: Boolean? = null) {
        val settings = AiSettingsStore.get(context)
        if (settings.isPaused || !settings.backgroundProcessingEnabled) return
        val wifiOnly = wifiOnlyOverride ?: settings.wifiOnly

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<AiContentSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 60, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(UNIQUE_ONESHOT_WORK, ExistingWorkPolicy.KEEP, request)
    }

    fun schedulePeriodicSync(context: Context) {
        val settings = AiSettingsStore.get(context)
        if (!settings.backgroundProcessingEnabled) {
            cancelWork(context)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (settings.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val periodic = PeriodicWorkRequestBuilder<AiContentSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 60, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(UNIQUE_PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
    }

    fun cancelWork(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(UNIQUE_ONESHOT_WORK)
        wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
    }

    fun hasNetworkForPolicy(context: Context, wifiOnly: Boolean): Boolean {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        if (!hasInternet) return false
        return if (wifiOnly) {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else {
            true
        }
    }
}
