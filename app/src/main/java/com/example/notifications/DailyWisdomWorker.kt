package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * 100% Offline WorkManager backup for the 50-day sequential Urdu daily notification cycle.
 * Requires NO internet connection. If Android Doze or an OEM battery optimizer ever delays
 * or drops the 8:00 AM AlarmManager alarm, this worker delivers today's exact 1-of-50 message
 * once local time reaches 8:00 AM and never sends more than once per calendar date.
 */
class DailyWisdomWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val prefsRepo = UserPreferencesRepository(applicationContext)
            val ps = prefsRepo.userPreferencesFlow.first().prayerSettings
            val city = ShiaPrayerTimeCalculator.resolveActiveCity(ps)

            PrayerNotificationHelper.deliverDailyWisdomIfDueToday(
                context = applicationContext,
                soundEnabled = ps.soundEnabled,
                vibrateEnabled = ps.vibrateEnabled,
                timeZoneId = city.timeZoneId
            )

            // Keep the exact 8:00 AM alarm armed for the next day as well
            PrayerNotificationHelper.scheduleAllPrayerAlerts(
                context = applicationContext,
                settings = ps
            )
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}

object DailyWisdomWorkScheduler {

    private const val PERIODIC_WORK_NAME = "shia_offline_daily_wisdom_worker"

    fun ensureScheduled(context: Context) {
        val offlineConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val request = PeriodicWorkRequestBuilder<DailyWisdomWorker>(
            repeatInterval = 6,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setConstraints(offlineConstraints)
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
