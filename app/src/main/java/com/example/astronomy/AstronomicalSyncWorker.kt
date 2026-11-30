package com.example.astronomy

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
import androidx.work.workDataOf
import com.example.data.repository.AstronomicalRepository
import com.example.data.repository.AstronomicalSyncOutcome
import com.example.data.repository.UserPreferencesRepository
import com.example.notifications.PrayerNotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class AstronomicalSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val force = inputData.getBoolean(KEY_FORCE_SYNC, false)
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val astroRepo = AstronomicalRepository(applicationContext, prefsRepo = prefsRepo)

        val report = astroRepo.syncSevenDayForecast(force = force)
        val latestPrefs = prefsRepo.userPreferencesFlow.first()
        val cachedToday = astroRepo.getTodayCachedOrCalculated(
            city = com.example.notifications.ShiaPrayerTimeCalculator.resolveActiveCity(latestPrefs.prayerSettings),
            hijriAdjustmentDays = latestPrefs.prayerSettings.hijriDateAdjustmentDays
        )
        PrayerNotificationHelper.scheduleAllPrayerAlerts(
            context = applicationContext,
            settings = latestPrefs.prayerSettings,
            cachedToday = cachedToday
        )

        return when (report.outcome) {
            AstronomicalSyncOutcome.FAILED_REMOTE_USING_FALLBACK ->
                if (runAttemptCount < 2) Result.retry() else Result.success()
            else -> Result.success()
        }
    }

    companion object {
        const val KEY_FORCE_SYNC = "force_sync"
    }
}

object AstronomicalSyncScheduler {

    private const val PERIODIC_WORK_NAME = "shia_astronomical_daily_sync"
    private const val ONE_TIME_WORK_NAME = "shia_astronomical_immediate_sync"

    fun scheduleDailyPeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<AstronomicalSyncWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()

        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    fun triggerSyncWhenConnected(context: Context, force: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<AstronomicalSyncWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(AstronomicalSyncWorker.KEY_FORCE_SYNC to force))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()

        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                if (force) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                request
            )
        }
    }

    fun cancelDailySync(context: Context) {
        runCatching {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            wm.cancelUniqueWork(ONE_TIME_WORK_NAME)
        }
    }
}
