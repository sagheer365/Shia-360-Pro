package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.astronomy.AstronomicalSyncScheduler
import com.example.data.repository.AstronomicalRepository
import com.example.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.TimeZone

class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent.action in validActions) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val appContext = context.applicationContext
                    val repo = UserPreferencesRepository(appContext)
                    var prefs = repo.userPreferencesFlow.first()

                    // When timezone changes and GPS location is active, sync saved GPS timezone to current system timezone
                    if (intent.action == Intent.ACTION_TIMEZONE_CHANGED &&
                        prefs.prayerSettings.useGpsLocation &&
                        prefs.prayerSettings.gpsLatitude != null &&
                        prefs.prayerSettings.gpsLongitude != null
                    ) {
                        val currentTz = TimeZone.getDefault().id
                        if (prefs.prayerSettings.gpsTimeZoneId != currentTz) {
                            repo.setGpsLocation(
                                latitude = prefs.prayerSettings.gpsLatitude!!,
                                longitude = prefs.prayerSettings.gpsLongitude!!,
                                cityName = prefs.prayerSettings.gpsCityName,
                                countryName = prefs.prayerSettings.gpsCountryName,
                                timeZoneId = currentTz,
                                elevationMeters = prefs.prayerSettings.gpsElevationMeters
                            )
                            prefs = repo.userPreferencesFlow.first()
                        }
                    }

                    val astroRepo = AstronomicalRepository(appContext, prefsRepo = repo)
                    val city = ShiaPrayerTimeCalculator.resolveActiveCity(prefs.prayerSettings)
                    val cachedToday = astroRepo.getTodayCachedOrCalculated(
                        city = city,
                        hijriAdjustmentDays = prefs.prayerSettings.hijriDateAdjustmentDays
                    )

                    PrayerNotificationHelper.scheduleAllPrayerAlerts(
                        context = appContext,
                        settings = prefs.prayerSettings,
                        cachedToday = cachedToday
                    )
                    PrayerNotificationHelper.deliverDailyWisdomIfDueToday(
                        context = appContext,
                        soundEnabled = prefs.prayerSettings.soundEnabled,
                        vibrateEnabled = prefs.prayerSettings.vibrateEnabled,
                        timeZoneId = city.timeZoneId
                    )
                    PrayerNotificationHelper.checkAndDeliverIslamicEventNotifications(
                        context = appContext,
                        prefsRepo = repo,
                        settings = prefs.prayerSettings
                    )

                    if (prefs.prayerSettings.autoAstronomicalSyncEnabled) {
                        AstronomicalSyncScheduler.scheduleDailyPeriodicSync(appContext)
                        val shouldForce = intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
                            intent.action == Intent.ACTION_DATE_CHANGED
                        AstronomicalSyncScheduler.triggerSyncWhenConnected(appContext, force = shouldForce)
                    }

                    // Ensure pending offline searches & periodic AI content sync survive device reboot.
                    // Avoid starting Firebase AI immediately on MY_PACKAGE_REPLACED before MainActivity
                    // receives the App Check debug token via its launch Intent.
                    com.example.search.PendingSearchSyncScheduler.schedulePeriodicSafetySync(appContext)
                    com.example.search.PendingSearchSyncScheduler.enqueueWhenConnected(appContext)
                    com.example.ai.AiBackgroundSyncManager.schedulePeriodicSync(appContext)
                    if (
                        intent.action != Intent.ACTION_MY_PACKAGE_REPLACED &&
                        com.example.ai.ensureAppCheckReadyForBackgroundWorker(appContext)
                    ) {
                        com.example.ai.AiBackgroundSyncManager.enqueueWhenConnected(appContext)
                    }
                    NotificationDeliveryGate.deliverNextIfTrayClear(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
