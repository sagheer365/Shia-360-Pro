package com.example.search

import android.content.Context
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
import com.example.data.local.PendingSearchStatus
import com.example.data.local.ShiaAppDatabase
import com.example.data.repository.UserPreferencesRepository
import com.example.notifications.PrayerNotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager synchronization worker for Pending Offline Searches.
 *
 * Automatically wakes up when internet connectivity becomes available (surviving app restarts
 * and device reboots), processes queued missing searches, verifies every Quranic reference
 * against the local authentic Mushaf, saves verified data to Room, and notifies the user via
 * the sequential NotificationDeliveryGate.
 */
class PendingSearchSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = ShiaAppDatabase.getInstance(applicationContext)
        val smartDao = db.smartDiscoveryDao()
        val actionable = smartDao.getActionablePendingSearches()
        if (actionable.isEmpty()) {
            return Result.success()
        }

        val engine = OnlineQuranDiscoveryEngine(applicationContext)
        val prefs = runCatching {
            UserPreferencesRepository(applicationContext).userPreferencesFlow.first().prayerSettings
        }.getOrNull()
        val soundEnabled = prefs?.soundEnabled ?: true
        val vibrateEnabled = prefs?.vibrateEnabled ?: true

        var anyTransientFailure = false

        for (item in actionable) {
            if (item.retryCount >= 4 && item.status == PendingSearchStatus.FAILED) {
                continue
            }
            val now = System.currentTimeMillis()
            smartDao.updatePendingStatus(
                normalizedQuery = item.normalizedQuery,
                status = PendingSearchStatus.SEARCHING_ONLINE,
                attemptMillis = now,
                retryCount = item.retryCount
            )

            smartDao.updatePendingStatus(
                normalizedQuery = item.normalizedQuery,
                status = PendingSearchStatus.DOWNLOADING,
                attemptMillis = System.currentTimeMillis(),
                retryCount = item.retryCount
            )

            val outcome = runCatching {
                engine.discoverVerifyAndSave(
                    originalQuery = item.originalQuery,
                    normalizedQuery = item.normalizedQuery,
                    preferredLanguage = item.preferredLanguage
                )
            }.getOrElse { err ->
                OnlineDiscoveryOutcome(
                    success = false,
                    errorMessage = err.localizedMessage ?: "Network synchronization error"
                )
            }

            if (outcome.success) {
                PrayerNotificationHelper.showSearchSyncCompletedNotification(
                    context = applicationContext,
                    originalQuery = item.originalQuery,
                    normalizedQuery = item.normalizedQuery,
                    verseCount = outcome.verifiedVerseCount,
                    sourcesUsed = outcome.sourcesUsed,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled
                )
            } else {
                val nextRetries = item.retryCount + 1
                smartDao.updatePendingStatus(
                    normalizedQuery = item.normalizedQuery,
                    status = PendingSearchStatus.FAILED,
                    attemptMillis = System.currentTimeMillis(),
                    retryCount = nextRetries,
                    errorMessage = outcome.errorMessage
                )
                if (nextRetries < 4) {
                    anyTransientFailure = true
                }
            }
        }

        return if (anyTransientFailure) Result.retry() else Result.success()
    }
}

object PendingSearchSyncScheduler {

    private const val ONE_TIME_WORK_NAME = "shia_pending_quran_search_sync_once"
    private const val PERIODIC_WORK_NAME = "shia_pending_quran_search_sync_periodic"

    fun enqueueWhenConnected(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<PendingSearchSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()

        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun schedulePeriodicSafetySync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<PendingSearchSyncWorker>(
            repeatInterval = 6,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
