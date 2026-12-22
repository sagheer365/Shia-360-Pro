package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.data.model.PrayerAlarmMode
import com.example.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val notificationId = intent.getIntExtra(PrayerNotificationHelper.EXTRA_NOTIFICATION_ID, 100)

        if (action == PrayerNotificationHelper.ACTION_STOP_ALARM) {
            val prayerName = intent.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_NAME) ?: "Salah"
            val prayerArabic = intent.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_ARABIC) ?: "صلاة"
            val reminderMin = intent.getIntExtra(PrayerNotificationHelper.EXTRA_REMINDER_MIN, 0)
            val wasServicePlaying = AzanAlarmPlaybackService.isPlayingState.value
            PrayerNotificationHelper.stopActiveAlarmSound(
                context = context,
                notificationId = notificationId,
                cancelNotification = false
            )
            if (!wasServicePlaying && notificationId > 0) {
                runCatching {
                    val stoppedNotif = PrayerNotificationHelper.buildPrayerNotification(
                        context = context.applicationContext,
                        prayerName = prayerName,
                        prayerArabic = prayerArabic,
                        reminderMin = reminderMin,
                        notificationId = notificationId,
                        vibrateEnabled = false,
                        isPlayingAzan = false,
                        silentChannelSound = true
                    )
                    androidx.core.app.NotificationManagerCompat.from(context.applicationContext)
                        .notify(notificationId, stoppedNotif)
                }
            }
            return
        }

        if (action == PrayerNotificationHelper.ACTION_DISMISS_ALARM) {
            PrayerNotificationHelper.stopActiveAlarmSound(
                context = context,
                notificationId = notificationId,
                cancelNotification = true
            )
            NotificationDeliveryGate.onNotificationReadOrDismissed(context.applicationContext, notificationId)
            return
        }

        if (action == PrayerNotificationHelper.ACTION_NOTIFICATION_DISMISSED) {
            NotificationDeliveryGate.onNotificationReadOrDismissed(context.applicationContext, notificationId)
            return
        }

        if (action == PrayerNotificationHelper.ACTION_SEARCH_NOT_WANTED) {
            val appCtx = context.applicationContext
            val origQuery = intent.getStringExtra(PrayerNotificationHelper.EXTRA_OPEN_SEARCH_QUERY).orEmpty()
            val normQuery = intent.getStringExtra(PrayerNotificationHelper.EXTRA_SEARCH_NORMALIZED_QUERY).orEmpty()
            NotificationDeliveryGate.onNotificationReadOrDismissed(appCtx, notificationId)

            val refinePending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    if (normQuery.isNotBlank()) {
                        val dao = com.example.data.local.ShiaAppDatabase.getInstance(appCtx).smartDiscoveryDao()
                        dao.updateTopicReview(normQuery, confirmed = false)
                        dao.updatePendingUserFeedback(
                            normalizedQuery = normQuery,
                            status = com.example.data.local.PendingSearchStatus.NEEDS_REFINEMENT,
                            confirmed = false,
                            dismissed = true
                        )
                    }
                    val openRefine = Intent(appCtx, com.example.MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(PrayerNotificationHelper.EXTRA_OPEN_DEST, "universal_search")
                        putExtra(PrayerNotificationHelper.EXTRA_OPEN_SEARCH_QUERY, origQuery)
                        putExtra(PrayerNotificationHelper.EXTRA_SEARCH_NORMALIZED_QUERY, normQuery)
                        putExtra(PrayerNotificationHelper.EXTRA_SEARCH_REFINE_MODE, true)
                        putExtra(PrayerNotificationHelper.EXTRA_READ_NOTIFICATION_ID, notificationId)
                    }
                    runCatching { appCtx.startActivity(openRefine) }
                } finally {
                    refinePending.finish()
                }
            }
            return
        }

        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "noor:prayer_alarm_wakelock"
            )?.apply {
                setReferenceCounted(false)
                acquire(15_000L)
            }
        }.getOrNull()

        val prayerName = intent.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_NAME) ?: "Salah"
        val prayerArabic = intent.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_ARABIC) ?: "صلاة"
        val reminderMin = intent.getIntExtra(PrayerNotificationHelper.EXTRA_REMINDER_MIN, 0)
        val deliveryKey = intent.getStringExtra(PrayerNotificationHelper.EXTRA_DELIVERY_KEY).orEmpty()

        // Fast-path synchronous delivery for Prayer Alarms so there is ZERO delay from DataStore or Doze sleep
        var deliveredSynchronously = false
        val isPrayerAlarmAction = action == null || action == PrayerNotificationHelper.ACTION_PRAYER_ALARM
        if (isPrayerAlarmAction &&
            notificationId != PrayerNotificationHelper.NOTIFICATION_ID_QURAN_REMINDER &&
            notificationId != PrayerNotificationHelper.NOTIFICATION_ID_DUA_REMINDER &&
            intent.hasExtra(PrayerNotificationHelper.EXTRA_SOUND_ENABLED)
        ) {
            val soundEnabled = intent.getBooleanExtra(PrayerNotificationHelper.EXTRA_SOUND_ENABLED, true)
            val vibrateEnabled = intent.getBooleanExtra(PrayerNotificationHelper.EXTRA_VIBRATE_ENABLED, true)
            val alarmModeName = intent.getStringExtra(PrayerNotificationHelper.EXTRA_ALARM_MODE).orEmpty()
            val alarmMode = runCatching { PrayerAlarmMode.valueOf(alarmModeName) }
                .getOrDefault(PrayerAlarmMode.ADHAN_ALARM)
            val customAdhanUri = intent.getStringExtra(PrayerNotificationHelper.EXTRA_CUSTOM_ADHAN_URI).orEmpty()

            if (PrayerNotificationHelper.markPrayerDeliveredIfNew(appContext, deliveryKey)) {
                PrayerNotificationHelper.showPrayerNotification(
                    context = appContext,
                    prayerName = prayerName,
                    prayerArabic = prayerArabic,
                    reminderMin = reminderMin,
                    notificationId = notificationId,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled,
                    alarmMode = alarmMode,
                    customAdhanUri = customAdhanUri
                )
            }
            deliveredSynchronously = true
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = UserPreferencesRepository(appContext)
                val prefs = repo.userPreferencesFlow.first()
                val ps = prefs.prayerSettings

                when {
                    action == PrayerNotificationHelper.ACTION_DAILY_WISDOM -> {
                        val city = ShiaPrayerTimeCalculator.resolveActiveCity(ps)
                        val slotKey = intent.getStringExtra(PrayerNotificationHelper.EXTRA_WISDOM_SLOT)
                        val slot = DailyWisdomRepository.DailyWisdomSlot.fromKey(slotKey)
                        if (slot != null) {
                            PrayerNotificationHelper.deliverDailyWisdomForSlot(
                                context = appContext,
                                slot = slot,
                                soundEnabled = ps.soundEnabled,
                                vibrateEnabled = ps.vibrateEnabled,
                                timeZoneId = city.timeZoneId
                            )
                        } else {
                            PrayerNotificationHelper.deliverDailyWisdomIfDueToday(
                                context = appContext,
                                soundEnabled = ps.soundEnabled,
                                vibrateEnabled = ps.vibrateEnabled,
                                timeZoneId = city.timeZoneId
                            )
                        }
                        PrayerNotificationHelper.scheduleAllPrayerAlerts(appContext, ps)
                    }

                    action == PrayerNotificationHelper.ACTION_ISLAMIC_EVENT_CHECK -> {
                        PrayerNotificationHelper.checkAndDeliverIslamicEventNotifications(
                            context = appContext,
                            prefsRepo = repo,
                            settings = ps
                        )
                        PrayerNotificationHelper.scheduleAllPrayerAlerts(appContext, ps)
                    }

                    action == PrayerNotificationHelper.ACTION_DAILY_REMINDER ||
                        notificationId == PrayerNotificationHelper.NOTIFICATION_ID_QURAN_REMINDER ||
                        notificationId == PrayerNotificationHelper.NOTIFICATION_ID_DUA_REMINDER -> {
                        val shouldDeliver =
                            (notificationId == PrayerNotificationHelper.NOTIFICATION_ID_QURAN_REMINDER && ps.dailyQuranReminderEnabled) ||
                                (notificationId == PrayerNotificationHelper.NOTIFICATION_ID_DUA_REMINDER && ps.dailyDuaReminderEnabled)

                        if (shouldDeliver) {
                            PrayerNotificationHelper.showDailyReminderNotification(
                                context = appContext,
                                title = prayerName,
                                arabic = prayerArabic,
                                notificationId = notificationId,
                                soundEnabled = ps.soundEnabled,
                                vibrateEnabled = ps.vibrateEnabled
                            )
                        }
                        PrayerNotificationHelper.scheduleAllPrayerAlerts(appContext, ps)
                    }

                    else -> {
                        if (!deliveredSynchronously && ps.masterEnabled) {
                            if (PrayerNotificationHelper.markPrayerDeliveredIfNew(appContext, deliveryKey)) {
                                PrayerNotificationHelper.showPrayerNotification(
                                    context = appContext,
                                    prayerName = prayerName,
                                    prayerArabic = prayerArabic,
                                    reminderMin = reminderMin,
                                    notificationId = notificationId,
                                    soundEnabled = ps.soundEnabled,
                                    vibrateEnabled = ps.vibrateEnabled,
                                    alarmMode = ps.alarmMode,
                                    customAdhanUri = ps.customAdhanUri
                                )
                            }
                        }
                        PrayerNotificationHelper.checkAndDeliverIslamicEventNotifications(
                            context = appContext,
                            prefsRepo = repo,
                            settings = ps
                        )
                        PrayerNotificationHelper.scheduleAllPrayerAlerts(appContext, ps)
                    }
                }
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                pendingResult.finish()
            }
        }
    }
}

