package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PrayerAlarmMode
import com.example.data.model.PrayerKey
import com.example.data.model.PrayerNotificationSettings
import com.example.data.repository.ShiaEventCategory
import com.example.data.repository.ShiaEventType
import com.example.data.repository.ShiaIslamicEvent
import com.example.data.repository.ShiaIslamicEventsRepository
import com.example.data.repository.UserPreferencesRepository
import java.util.Calendar
import java.util.TimeZone

object PrayerNotificationHelper {

    const val CHANNEL_ID = "noor_prayer_alerts_v1"
    const val EVENTS_CHANNEL_ID = "shia_islamic_events_v1"
    const val DAILY_WISDOM_CHANNEL_ID = "shia_daily_urdu_wisdom_v1"
    const val SEARCH_SYNC_CHANNEL_ID = "shia_smart_search_sync_v1"

    const val ACTION_PRAYER_ALARM = "com.example.action.PRAYER_ALARM"
    const val ACTION_DAILY_REMINDER = "com.example.action.DAILY_REMINDER"
    const val ACTION_DAILY_WISDOM = "com.example.action.DAILY_WISDOM"
    const val ACTION_ISLAMIC_EVENT_CHECK = "com.example.action.ISLAMIC_EVENT_CHECK"
    const val ACTION_STOP_ALARM = "com.example.action.STOP_ALARM"
    const val ACTION_DISMISS_ALARM = "com.example.action.DISMISS_ALARM"
    const val ACTION_NOTIFICATION_DISMISSED = "com.example.action.NOTIFICATION_DISMISSED"
    const val ACTION_SEARCH_NOT_WANTED = "com.example.action.SEARCH_NOT_WANTED"

    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_ARABIC = "extra_prayer_arabic"
    const val EXTRA_REMINDER_MIN = "extra_reminder_min"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_READ_NOTIFICATION_ID = "extra_read_notification_id"
    const val EXTRA_OPEN_EVENT_ID = "extra_open_event_id"
    const val EXTRA_OPEN_DEST = "extra_open_dest"
    const val EXTRA_OPEN_WISDOM_NUMBER = "extra_open_wisdom_number"
    const val EXTRA_OPEN_SEARCH_QUERY = "extra_open_search_query"
    const val EXTRA_SEARCH_NORMALIZED_QUERY = "extra_search_normalized_query"
    const val EXTRA_SEARCH_REFINE_MODE = "extra_search_refine_mode"
    const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
    const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
    const val EXTRA_ALARM_MODE = "extra_alarm_mode"
    const val EXTRA_CUSTOM_ADHAN_URI = "extra_custom_adhan_uri"
    const val EXTRA_DELIVERY_KEY = "extra_delivery_key"
    const val EXTRA_WISDOM_SLOT = "extra_wisdom_slot"

    const val NOTIFICATION_ID_QURAN_REMINDER = 201
    const val NOTIFICATION_ID_DUA_REMINDER = 202
    const val NOTIFICATION_ID_DAILY_WISDOM = 203
    const val NOTIFICATION_ID_DAILY_WISDOM_EVENING = 204
    const val NOTIFICATION_ID_SEARCH_SYNC = 240
    const val NOTIFICATION_ID_DEMO_TEST = 999
    private const val NOTIFICATION_ID_EVENT_CHECK = 300
    private const val NOTIFICATION_ID_EVENT_CHECK_EVENING = 301
    private const val EVENT_MORNING_HOUR = 6
    private const val EVENT_MORNING_MINUTE = 0
    private const val DEDUP_PREFS_NAME = "noor_prayer_alarm_dedup_prefs"
    private const val RLM = "\u200F"

    private var activeRingtone: Ringtone? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private val deliveredPrayerKeysMemory = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val prayerChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 350L, 200L, 350L)
                enableLights(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                if (defaultSoundUri != null) {
                    setSound(defaultSoundUri, audioAttributes)
                }
            }
            manager.createNotificationChannel(prayerChannel)

            val eventsChannel = NotificationChannel(
                EVENTS_CHANNEL_ID,
                "Shia Islamic Events (Wiladat & Shahadat)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Automatic notifications for 14 Masumeen (ع) and Shuhada-e-Karbala occasions"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 300L, 150L, 300L)
                enableLights(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                if (defaultSoundUri != null) {
                    setSound(defaultSoundUri, audioAttributes)
                }
            }
            manager.createNotificationChannel(eventsChannel)

            val wisdomChannel = NotificationChannel(
                DAILY_WISDOM_CHANNEL_ID,
                "Daily Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily Islamic reminders"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
                enableLights(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                if (defaultSoundUri != null) {
                    setSound(defaultSoundUri, audioAttributes)
                }
            }
            manager.createNotificationChannel(wisdomChannel)

            val searchSyncChannel = NotificationChannel(
                SEARCH_SYNC_CHANNEL_ID,
                "Offline Search Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when searched Quranic topics have been verified and saved offline"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 240L, 120L, 240L)
                enableLights(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                if (defaultSoundUri != null) {
                    setSound(defaultSoundUri, audioAttributes)
                }
            }
            manager.createNotificationChannel(searchSyncChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areSystemNotificationsEnabled(context: Context): Boolean {
        return hasNotificationPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun scheduleExactOrAllowWhileIdle(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        operation: PendingIntent,
        useAlarmClock: Boolean = false
    ) {
        if (useAlarmClock && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(true)
            } else {
                true
            }
            if (canUseExact) {
                val showIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showPendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val scheduledViaAlarmClock = runCatching {
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent),
                        operation
                    )
                    true
                }.getOrDefault(false)
                if (scheduledViaAlarmClock) return
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        operation
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        operation
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        } catch (_: SecurityException) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        }
    }

    /**
     * Atomically marks a prayer delivery key as delivered for the current day-minute so that
     * concurrent triggers (AlarmClock broadcast + live minute monitor) never duplicate or miss an alert.
     */
    @Synchronized
    fun markPrayerDeliveredIfNew(context: Context, deliveryKey: String): Boolean {
        if (deliveryKey.isBlank()) return true
        val datePrefix = deliveryKey.substringBefore('_')
        if (deliveredPrayerKeysMemory.size > 24 && datePrefix.isNotBlank()) {
            deliveredPrayerKeysMemory.removeAll { !it.startsWith("${datePrefix}_") }
        }
        if (!deliveredPrayerKeysMemory.add(deliveryKey)) return false
        val prefs = context.applicationContext.getSharedPreferences(DEDUP_PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(deliveryKey, false)) return false
        val editor = prefs.edit().putBoolean(deliveryKey, true)
        val allEntries = prefs.all
        if (allEntries.size > 24 && datePrefix.isNotBlank()) {
            for (existingKey in allEntries.keys) {
                if (!existingKey.startsWith("${datePrefix}_")) {
                    editor.remove(existingKey)
                }
            }
        }
        editor.apply()
        return true
    }

    /**
     * Checks if any enabled prayer time matches the current minute in the active city's timezone
     * and fires the notification immediately with zero delay if not yet delivered for this minute.
     */
    fun checkAndDeliverDuePrayerForCurrentMinute(
        context: Context,
        settings: PrayerNotificationSettings,
        summary: ShiaPrayerTimeCalculator.DailyPrayerSummary? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!settings.masterEnabled) return
        val currentSummary = summary ?: ShiaPrayerTimeCalculator.calculateForToday(
            settings = settings,
            nowMillis = nowMillis
        )
        val tz = TimeZone.getTimeZone(currentSummary.city.timeZoneId)
        val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowMonth = nowCal.get(Calendar.MONTH) + 1
        val nowDay = nowCal.get(Calendar.DAY_OF_MONTH)
        val nowHour = nowCal.get(Calendar.HOUR_OF_DAY)
        val nowMinute = nowCal.get(Calendar.MINUTE)

        val scheduleItems = currentSummary.allScheduleItems.ifEmpty { currentSummary.prayers }
        for (prayer in scheduleItems) {
            if (!settings.isPrayerEnabled(prayer.key)) continue
            val triggerCal = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, prayer.hour)
                set(Calendar.MINUTE, prayer.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -settings.reminderMinutesBefore)
            }
            val trigHour = triggerCal.get(Calendar.HOUR_OF_DAY)
            val trigMin = triggerCal.get(Calendar.MINUTE)
            if (trigHour == nowHour && trigMin == nowMinute) {
                val deliveryKey = "${nowYear}-${nowMonth}-${nowDay}_${prayer.key.name}_${trigHour}_${trigMin}"
                if (markPrayerDeliveredIfNew(context, deliveryKey)) {
                    showPrayerNotification(
                        context = context,
                        prayerName = prayer.key.displayName,
                        prayerArabic = prayer.key.arabicName,
                        reminderMin = settings.reminderMinutesBefore,
                        notificationId = prayer.key.notificationId,
                        soundEnabled = settings.soundEnabled,
                        vibrateEnabled = settings.vibrateEnabled,
                        alarmMode = settings.alarmMode,
                        customAdhanUri = settings.customAdhanUri
                    )
                }
            }
        }
    }

    fun stopActiveAlarmSound(
        context: Context,
        notificationId: Int = -1,
        cancelNotification: Boolean = true
    ) {
        AzanAlarmPlaybackService.stopPlayback(
            context = context.applicationContext,
            notificationId = notificationId,
            cancelNotification = cancelNotification
        )
        runCatching {
            activeMediaPlayer?.setOnCompletionListener(null)
            activeMediaPlayer?.setOnErrorListener(null)
            if (activeMediaPlayer?.isPlaying == true) activeMediaPlayer?.stop()
            activeMediaPlayer?.release()
        }
        activeMediaPlayer = null
        runCatching {
            activeRingtone?.let {
                if (it.isPlaying) it.stop()
            }
            activeRingtone = null
        }
        if (cancelNotification && notificationId > 0) {
            runCatching {
                NotificationManagerCompat.from(context).cancel(notificationId)
            }
        }
    }

    fun scheduleAllPrayerAlerts(
        context: Context,
        settings: PrayerNotificationSettings,
        cachedToday: com.example.astronomy.DailyAstronomicalData? = null
    ) {
        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val summary = ShiaPrayerTimeCalculator.calculateForToday(
            settings = settings,
            nowMillis = nowMillis,
            cachedToday = cachedToday
        )
        val tomorrowSummary = ShiaPrayerTimeCalculator.calculateForToday(
            settings = settings,
            nowMillis = nowMillis + 86_400_000L
        )
        val tz = TimeZone.getTimeZone(summary.city.timeZoneId)

        // If a prayer time is due at this exact minute, deliver it immediately before scheduling the next occurrence
        checkAndDeliverDuePrayerForCurrentMinute(
            context = context,
            settings = settings,
            summary = summary,
            nowMillis = nowMillis
        )

        // Schedule all 6 items (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) using exact AlarmClock (zero Doze delay)
        val scheduleItems = summary.allScheduleItems.ifEmpty { summary.prayers }
        val tomorrowItems = tomorrowSummary.allScheduleItems.ifEmpty { tomorrowSummary.prayers }

        scheduleItems.forEach { prayer ->
            // Cancel any legacy action-less PendingIntent first
            cancelLegacyAlarmPendingIntent(context, alarmManager, prayer.key.notificationId)

            val triggerCal = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, prayer.hour)
                set(Calendar.MINUTE, prayer.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -settings.reminderMinutesBefore)
                if (timeInMillis <= nowMillis) {
                    val tomorrowPrayer = tomorrowItems.firstOrNull { it.key == prayer.key } ?: prayer
                    add(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, tomorrowPrayer.hour)
                    set(Calendar.MINUTE, tomorrowPrayer.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.MINUTE, -settings.reminderMinutesBefore)
                }
            }

            val trigY = triggerCal.get(Calendar.YEAR)
            val trigM = triggerCal.get(Calendar.MONTH) + 1
            val trigD = triggerCal.get(Calendar.DAY_OF_MONTH)
            val trigH = triggerCal.get(Calendar.HOUR_OF_DAY)
            val trigMin = triggerCal.get(Calendar.MINUTE)
            val deliveryKey = "${trigY}-${trigM}-${trigD}_${prayer.key.name}_${trigH}_${trigMin}"

            val pendingIntent = buildAlarmPendingIntent(
                context = context,
                key = prayer.key,
                reminderMin = settings.reminderMinutesBefore,
                soundEnabled = settings.soundEnabled,
                vibrateEnabled = settings.vibrateEnabled,
                alarmMode = settings.alarmMode,
                customAdhanUri = settings.customAdhanUri,
                deliveryKey = deliveryKey
            )
            alarmManager.cancel(pendingIntent)

            if (settings.masterEnabled && settings.isPrayerEnabled(prayer.key)) {
                scheduleExactOrAllowWhileIdle(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMillis = triggerCal.timeInMillis,
                    operation = pendingIntent,
                    useAlarmClock = true
                )
            }
        }

        // Daily Quran Reminder (Notification ID 201)
        cancelLegacyAlarmPendingIntent(context, alarmManager, NOTIFICATION_ID_QURAN_REMINDER)
        val quranIntent = buildCustomReminderPendingIntent(
            context = context,
            title = "Daily Quran Recitation",
            arabic = "تلاوتِ قرآنِ مجید",
            notificationId = NOTIFICATION_ID_QURAN_REMINDER
        )
        alarmManager.cancel(quranIntent)
        if (settings.dailyQuranReminderEnabled) {
            val quranCal = Calendar.getInstance(tz).apply {
                set(Calendar.HOUR_OF_DAY, settings.customNotificationHour)
                set(Calendar.MINUTE, settings.customNotificationMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis + 2_000L) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            scheduleExactOrAllowWhileIdle(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = quranCal.timeInMillis,
                operation = quranIntent
            )
        }

        // Daily Dua & Ziyarat Reminder (Notification ID 202)
        cancelLegacyAlarmPendingIntent(context, alarmManager, NOTIFICATION_ID_DUA_REMINDER)
        val duaIntent = buildCustomReminderPendingIntent(
            context = context,
            title = "Daily Dua & Ziyarat",
            arabic = "دُعاء و زیارت",
            notificationId = NOTIFICATION_ID_DUA_REMINDER
        )
        alarmManager.cancel(duaIntent)
        if (settings.dailyDuaReminderEnabled) {
            val duaCal = Calendar.getInstance(tz).apply {
                set(Calendar.HOUR_OF_DAY, settings.customNotificationHour)
                set(Calendar.MINUTE, settings.customNotificationMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, 5)
                if (timeInMillis <= nowMillis + 2_000L) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            scheduleExactOrAllowWhileIdle(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = duaCal.timeInMillis,
                operation = duaIntent
            )
        }

        // Double Reminder Shia Islamic Events Check Alarms (Morning 6:00 AM & Evening 7:00 PM)
        val eventCheckMorningIntent = buildEventCheckPendingIntent(context, NOTIFICATION_ID_EVENT_CHECK)
        val eventCheckEveningIntent = buildEventCheckPendingIntent(context, NOTIFICATION_ID_EVENT_CHECK_EVENING)
        alarmManager.cancel(eventCheckMorningIntent)
        alarmManager.cancel(eventCheckEveningIntent)
        if (settings.islamicEventsNotificationEnabled) {
            val morningEventCal = Calendar.getInstance(tz).apply {
                set(Calendar.HOUR_OF_DAY, EVENT_MORNING_HOUR)
                set(Calendar.MINUTE, EVENT_MORNING_MINUTE)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis + 2_000L) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            scheduleExactOrAllowWhileIdle(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = morningEventCal.timeInMillis,
                operation = eventCheckMorningIntent
            )

            val eveningEventCal = Calendar.getInstance(tz).apply {
                set(Calendar.HOUR_OF_DAY, 19)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis + 2_000L) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            scheduleExactOrAllowWhileIdle(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = eveningEventCal.timeInMillis,
                operation = eventCheckEveningIntent
            )
        }

        // Twice-Daily Pure-Urdu Wisdom Reminders (125 non-repeating Islamic messages):
        // 1) Morning slot: random non-fixed time after Subah / Sunrise
        // 2) Evening slot: random non-fixed time after Sham / Isha
        val todayIso = DailyWisdomRepository.todayDateIso(summary.city.timeZoneId, nowMillis)
        val tomorrowIso = DailyWisdomRepository.todayDateIso(summary.city.timeZoneId, nowMillis + 86_400_000L)

        val sunriseItem = scheduleItems.firstOrNull { it.key == PrayerKey.SUNRISE }
        val morningEarliestMin = sunriseItem?.let { (it.hour * 60 + it.minute + 15).coerceIn(6 * 60 + 20, 9 * 60 + 30) }
            ?: (6 * 60 + 40)

        val ishaItem = scheduleItems.firstOrNull { it.key == PrayerKey.ISHA }
        val maghribItem = scheduleItems.firstOrNull { it.key == PrayerKey.MAGHRIB }
        val eveningEarliestMin = ishaItem?.let { (it.hour * 60 + it.minute + 10).coerceIn(18 * 60 + 30, 21 * 60 + 30) }
            ?: maghribItem?.let { (it.hour * 60 + it.minute + 20).coerceIn(18 * 60 + 30, 21 * 60 + 30) }
            ?: (18 * 60 + 45)

        // Schedule Morning random alarm (after Subah)
        val morningWisdomIntent = buildDailyWisdomPendingIntent(
            context = context,
            slot = DailyWisdomRepository.DailyWisdomSlot.MORNING,
            requestCode = NOTIFICATION_ID_DAILY_WISDOM
        )
        alarmManager.cancel(morningWisdomIntent)
        val todayMorningMin = DailyWisdomRepository.getOrAssignRandomSlotMinuteOfDay(
            context = context,
            dateIso = todayIso,
            slot = DailyWisdomRepository.DailyWisdomSlot.MORNING,
            earliestMinuteOfDay = morningEarliestMin
        )
        val morningAlreadyDelivered = DailyWisdomRepository.wasSlotDeliveredForDate(
            context = context,
            dateIso = todayIso,
            slot = DailyWisdomRepository.DailyWisdomSlot.MORNING
        )
        val morningCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, todayMorningMin / 60)
            set(Calendar.MINUTE, todayMorningMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (morningAlreadyDelivered || timeInMillis <= nowMillis + 2_000L) {
                val tomorrowMorningMin = DailyWisdomRepository.getOrAssignRandomSlotMinuteOfDay(
                    context = context,
                    dateIso = tomorrowIso,
                    slot = DailyWisdomRepository.DailyWisdomSlot.MORNING,
                    earliestMinuteOfDay = morningEarliestMin
                )
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, tomorrowMorningMin / 60)
                set(Calendar.MINUTE, tomorrowMorningMin % 60)
            }
        }
        scheduleExactOrAllowWhileIdle(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = morningCal.timeInMillis,
            operation = morningWisdomIntent
        )

        // Schedule Evening / After-Isha random alarm (after Sham / Isha)
        val eveningWisdomIntent = buildDailyWisdomPendingIntent(
            context = context,
            slot = DailyWisdomRepository.DailyWisdomSlot.EVENING,
            requestCode = NOTIFICATION_ID_DAILY_WISDOM_EVENING
        )
        alarmManager.cancel(eveningWisdomIntent)
        val todayEveningMin = DailyWisdomRepository.getOrAssignRandomSlotMinuteOfDay(
            context = context,
            dateIso = todayIso,
            slot = DailyWisdomRepository.DailyWisdomSlot.EVENING,
            earliestMinuteOfDay = eveningEarliestMin
        )
        val eveningAlreadyDelivered = DailyWisdomRepository.wasSlotDeliveredForDate(
            context = context,
            dateIso = todayIso,
            slot = DailyWisdomRepository.DailyWisdomSlot.EVENING
        )
        val eveningCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, todayEveningMin / 60)
            set(Calendar.MINUTE, todayEveningMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (eveningAlreadyDelivered || timeInMillis <= nowMillis + 2_000L) {
                val tomorrowEveningMin = DailyWisdomRepository.getOrAssignRandomSlotMinuteOfDay(
                    context = context,
                    dateIso = tomorrowIso,
                    slot = DailyWisdomRepository.DailyWisdomSlot.EVENING,
                    earliestMinuteOfDay = eveningEarliestMin
                )
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, tomorrowEveningMin / 60)
                set(Calendar.MINUTE, tomorrowEveningMin % 60)
            }
        }
        scheduleExactOrAllowWhileIdle(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = eveningCal.timeInMillis,
            operation = eveningWisdomIntent
        )

        // 100% offline WorkManager safety net so daily messages never miss even after Doze/reboot
        DailyWisdomWorkScheduler.ensureScheduled(context)
    }

    /**
     * Checks whether today's Morning (random time after Subah) or Evening (random time after Sham/Isha)
     * Urdu Islamic reminder is due and delivers any due slot that has not yet fired today.
     */
    fun deliverDailyWisdomIfDueToday(
        context: Context,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        timeZoneId: String? = null
    ): Boolean {
        if (!areSystemNotificationsEnabled(context)) return false
        val tz = if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        val nowCal = Calendar.getInstance(tz)
        val nowMinuteOfDay = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val todayIso = DailyWisdomRepository.todayDateIso(timeZoneId)

        var deliveredAny = false

        val morningRandomMin = DailyWisdomRepository.getOrAssignRandomSlotMinuteOfDay(
            context = context,
            dateIso = todayIso,
            slot = DailyWisdomRepository.DailyWisdomSlot.MORNING
        )
        if (nowMinuteOfDay >= morningRandomMin &&
            !DailyWisdomRepository.wasSlotDeliveredForDate(context, todayIso, DailyWisdomRepository.DailyWisdomSlot.MORNING)
        ) {
            if (deliverDailyWisdomForSlot(
                    context = context,
                    slot = DailyWisdomRepository.DailyWisdomSlot.MORNING,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled,
                    timeZoneId = timeZoneId
                )
            ) {
                deliveredAny = true
            }
        }

        val eveningRandomMin = DailyWisdomRepository.getOrAssignRandomSlotMinuteOfDay(
            context = context,
            dateIso = todayIso,
            slot = DailyWisdomRepository.DailyWisdomSlot.EVENING
        )
        if (nowMinuteOfDay >= eveningRandomMin &&
            !DailyWisdomRepository.wasSlotDeliveredForDate(context, todayIso, DailyWisdomRepository.DailyWisdomSlot.EVENING)
        ) {
            if (deliverDailyWisdomForSlot(
                    context = context,
                    slot = DailyWisdomRepository.DailyWisdomSlot.EVENING,
                    soundEnabled = soundEnabled,
                    vibrateEnabled = vibrateEnabled,
                    timeZoneId = timeZoneId
                )
            ) {
                deliveredAny = true
            }
        }

        return deliveredAny
    }

    /**
     * Delivers the non-repeating Urdu Islamic reminder (1..125) for a specific daily [slot] (MORNING or EVENING).
     */
    fun deliverDailyWisdomForSlot(
        context: Context,
        slot: DailyWisdomRepository.DailyWisdomSlot,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        timeZoneId: String? = null
    ): Boolean {
        if (!areSystemNotificationsEnabled(context)) return false
        val todayIso = DailyWisdomRepository.todayDateIso(timeZoneId)
        val item = DailyWisdomRepository.claimNextDailyWisdomForSlot(context, todayIso, slot) ?: return false
        return showDailyWisdomNotification(
            context = context,
            item = item,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled
        )
    }

    /**
     * Delivers the next due daily Urdu Islamic reminder (1..125) for today.
     */
    fun deliverDailyWisdomForToday(
        context: Context,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        timeZoneId: String? = null
    ): Boolean {
        if (!areSystemNotificationsEnabled(context)) return false
        val todayIso = DailyWisdomRepository.todayDateIso(timeZoneId)
        val item = DailyWisdomRepository.claimNextDailyWisdomForDate(context, todayIso) ?: return false
        return showDailyWisdomNotification(
            context = context,
            item = item,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled
        )
    }

    /**
     * Enqueues or immediately shows today's pure-Urdu Daily Wisdom notification via the
     * sequential NotificationDeliveryGate so two notifications never stack at the same time.
     */
    fun showDailyWisdomNotification(
        context: Context,
        item: DailyWisdomItem,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false
        return NotificationDeliveryGate.postOrEnqueue(
            context = context,
            item = NotificationDeliveryGate.QueuedNotification(
                dedupKey = "daily_wisdom_${item.number}",
                type = NotificationDeliveryGate.QueuedType.DAILY_WISDOM,
                notificationId = NOTIFICATION_ID_DAILY_WISDOM,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled,
                wisdomNumber = item.number
            )
        )
    }

    internal fun postDailyWisdomNotificationNow(
        context: Context,
        item: DailyWisdomItem,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false

        val openWisdomIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_WISDOM_NUMBER, item.number)
            putExtra(EXTRA_READ_NOTIFICATION_ID, NOTIFICATION_ID_DAILY_WISDOM)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_DAILY_WISDOM + item.number,
            openWisdomIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyUrdu = "${RLM}${item.text}"

        val builder = NotificationCompat.Builder(context, DAILY_WISDOM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentText(bodyUrdu)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setDeleteIntent(buildDismissNotificationPendingIntent(context, NOTIFICATION_ID_DAILY_WISDOM))

        val appliedNastaliq = NastaliqNotificationRenderer.applyNastaliqStyle(
            context = context,
            builder = builder,
            title = null,
            body = item.text
        )
        if (!appliedNastaliq) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bodyUrdu))
        }

        if (!soundEnabled) {
            builder.setSilent(true)
        }
        if (!vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        } else {
            builder.setVibrate(longArrayOf(0L, 280L, 140L, 280L))
        }

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY_WISDOM, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Evaluates today's and upcoming Hijri dates against the Shia Islamic Events database
     * and fires Double Reminder notifications (1 Day Before "کل" + On the Day "آج") once per event-offset-year.
     */
    suspend fun checkAndDeliverIslamicEventNotifications(
        context: Context,
        prefsRepo: UserPreferencesRepository,
        settings: PrayerNotificationSettings
    ) {
        if (!settings.islamicEventsNotificationEnabled) return
        if (!areSystemNotificationsEnabled(context)) return

        val summary = ShiaPrayerTimeCalculator.calculateForToday(settings)
        val upcomingList = ShiaIslamicEventsRepository.getUpcomingEvents(
            hijriAdjustmentDays = settings.hijriDateAdjustmentDays,
            timeZoneId = summary.city.timeZoneId
        )

        // Double Reminder: Always include 0 (On Event Day - آج) and 1 (1 Day Before - کل)
        val enabledOffsets = buildSet {
            add(0)
            add(1)
            if (settings.eventNotifyOnDay) add(0)
            if (settings.eventNotify1DayBefore) add(1)
            if (settings.eventNotify3DaysBefore) add(3)
            if (settings.eventNotify7DaysBefore) add(7)
        }

        var deliveredKeys = settings.deliveredEventNotificationKeys
        val eventTz = TimeZone.getTimeZone(summary.city.timeZoneId)
        val nowCal = Calendar.getInstance(eventTz)
        val morningWindowCal = Calendar.getInstance(eventTz).apply {
            set(Calendar.HOUR_OF_DAY, EVENT_MORNING_HOUR)
            set(Calendar.MINUTE, EVENT_MORNING_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val isBeforeMorningEventWindow = nowCal.timeInMillis < (morningWindowCal.timeInMillis - 5_000L)

        for (item in upcomingList) {
            if (item.daysUntil !in enabledOffsets) continue
            val ev = item.event

            // Keep birthday (Wiladat) & death day (Shahadat/Wafat) notifications at or after 6:00 AM
            if ((ev.eventType == ShiaEventType.WILADAT || ev.eventType == ShiaEventType.SHAHADAT) &&
                isBeforeMorningEventWindow
            ) {
                continue
            }

            // Respect category & type toggles
            if (ev.eventType == ShiaEventType.WILADAT && !settings.wiladatNotificationsEnabled) continue
            if (ev.eventType == ShiaEventType.SHAHADAT && !settings.shahadatNotificationsEnabled) continue
            if (ev.category == ShiaEventCategory.SHUHADA_KARBALA && !settings.shuhadaKarbalaNotificationsEnabled) continue

            val deliveryKey = "${summary.hijriYear}_${ev.id}_d${item.daysUntil}"
            if (deliveredKeys.contains(deliveryKey)) continue

            val posted = showIslamicEventNotification(
                context = context,
                event = ev,
                daysBefore = item.daysUntil,
                language = settings.eventNotificationLanguage,
                soundEnabled = settings.soundEnabled,
                vibrateEnabled = settings.vibrateEnabled,
                notificationId = 500 + (ev.id.hashCode() and 0x7FFF) + item.daysUntil
            )
            if (posted) {
                deliveredKeys = deliveredKeys + deliveryKey
                prefsRepo.markEventNotificationDelivered(deliveryKey)
            }
        }
    }

    /**
     * Fires both the 1-Day-Before ("کل ...") reminder and the On-Day ("آج ...") reminder
     * for an Islamic event so both notifications of the Double Reminder are posted.
     */
    fun showDoubleEventReminderNotifications(
        context: Context,
        event: ShiaIslamicEvent,
        language: String = "URDU",
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        baseNotificationId: Int = 850
    ): Boolean {
        val posted1DayBefore = showIslamicEventNotification(
            context = context,
            event = event,
            daysBefore = 1,
            language = language,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
            notificationId = baseNotificationId + 1
        )
        val postedOnDay = showIslamicEventNotification(
            context = context,
            event = event,
            daysBefore = 0,
            language = language,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
            notificationId = baseNotificationId
        )
        return posted1DayBefore && postedOnDay
    }

    fun showIslamicEventNotification(
        context: Context,
        event: ShiaIslamicEvent,
        daysBefore: Int = 0,
        language: String = "URDU",
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        notificationId: Int = 501
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false
        return NotificationDeliveryGate.postOrEnqueue(
            context = context,
            item = NotificationDeliveryGate.QueuedNotification(
                dedupKey = "event_${event.id}_d$daysBefore",
                type = NotificationDeliveryGate.QueuedType.ISLAMIC_EVENT,
                notificationId = notificationId,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled,
                eventId = event.id,
                daysBefore = daysBefore,
                language = language
            )
        )
    }

    internal fun postIslamicEventNotificationNow(
        context: Context,
        event: ShiaIslamicEvent,
        daysBefore: Int = 0,
        language: String = "URDU",
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        notificationId: Int = 501
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false

        val openEventIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EVENT_ID, event.id)
            putExtra(EXTRA_READ_NOTIFICATION_ID, notificationId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openEventIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = event.buildNotificationTitle(language, daysBefore)
        val body = event.buildNotificationBody(language, daysBefore)

        val builder = NotificationCompat.Builder(context, EVENTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setDeleteIntent(buildDismissNotificationPendingIntent(context, notificationId))

        val useNastaliq = language.equals("URDU", ignoreCase = true) ||
            NastaliqNotificationRenderer.containsUrduOrArabic(title) ||
            NastaliqNotificationRenderer.containsUrduOrArabic(body)
        val appliedNastaliq = if (useNastaliq) {
            NastaliqNotificationRenderer.applyNastaliqStyle(
                context = context,
                builder = builder,
                title = title.replace(RLM, "").trim(),
                body = body.replace(RLM, "").trim()
            )
        } else {
            false
        }
        if (!appliedNastaliq) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        if (!soundEnabled) {
            builder.setSilent(true)
        }
        if (!vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        } else {
            builder.setVibrate(longArrayOf(0L, 300L, 150L, 300L))
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    internal fun buildPrayerNotification(
        context: Context,
        prayerName: String,
        prayerArabic: String,
        reminderMin: Int,
        notificationId: Int,
        vibrateEnabled: Boolean,
        isPlayingAzan: Boolean,
        silentChannelSound: Boolean
    ): android.app.Notification {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DEST, "amal_namaz")
            putExtra(EXTRA_READ_NOTIFICATION_ID, notificationId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
            setPackage(context.packageName)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_PRAYER_ARABIC, prayerArabic)
            putExtra(EXTRA_REMINDER_MIN, reminderMin)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_DISMISS_ALARM
            setPackage(context.packageName)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cleanUrduPrayer = prayerArabic.ifBlank { prayerName }
        val title = if (reminderMin > 0) {
            "${RLM}نمازِ $cleanUrduPrayer میں $reminderMin منٹ باقی ہیں"
        } else {
            "${RLM}وقتِ نمازِ $cleanUrduPrayer ہو گیا ہے"
        }
        val body = "${RLM}حَیَّ عَلٰی خَیْرِ الْعَمَل — آؤ بہترین عمل کی طرف"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(!isPlayingAzan)
            .setOngoing(isPlayingAzan)
            .setContentIntent(contentIntent)
            .setDeleteIntent(dismissPendingIntent)

        if (isPlayingAzan) {
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "Stop",
                stopPendingIntent
            )
        }
        builder.addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Dismiss",
            dismissPendingIntent
        )

        val appliedNastaliq = NastaliqNotificationRenderer.applyNastaliqStyle(
            context = context,
            builder = builder,
            title = title.replace(RLM, "").trim(),
            body = body.replace(RLM, "").trim()
        )
        if (!appliedNastaliq) {
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
        }

        if (silentChannelSound) {
            builder.setSilent(true)
        }
        if (!vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        } else {
            builder.setVibrate(longArrayOf(0L, 400L, 200L, 400L))
        }

        return builder.build()
    }

    private fun playAzanFallbackInProcess(
        context: Context,
        customAdhanUri: String,
        notificationId: Int,
        prayerName: String,
        prayerArabic: String,
        reminderMin: Int
    ): Boolean {
        val appCtx = context.applicationContext
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        fun startWith(configure: (MediaPlayer) -> Unit): Boolean {
            var player: MediaPlayer? = null
            return try {
                player = MediaPlayer().apply {
                    setAudioAttributes(audioAttrs)
                    setWakeMode(appCtx, PowerManager.PARTIAL_WAKE_LOCK)
                    isLooping = false
                    configure(this)
                    setOnCompletionListener {
                        stopActiveAlarmSound(appCtx, notificationId, cancelNotification = false)
                        runCatching {
                            val stopped = buildPrayerNotification(
                                context = appCtx,
                                prayerName = prayerName,
                                prayerArabic = prayerArabic,
                                reminderMin = reminderMin,
                                notificationId = notificationId,
                                vibrateEnabled = false,
                                isPlayingAzan = false,
                                silentChannelSound = true
                            )
                            NotificationManagerCompat.from(appCtx).notify(notificationId, stopped)
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        stopActiveAlarmSound(appCtx, notificationId, cancelNotification = false)
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = player
                true
            } catch (_: Exception) {
                runCatching { player?.release() }
                false
            }
        }

        if (customAdhanUri.isNotBlank()) {
            if (startWith { mp -> mp.setDataSource(appCtx, Uri.parse(customAdhanUri)) }) {
                return true
            }
        }
        return startWith { mp ->
            appCtx.resources.openRawResourceFd(R.raw.azan_alarm).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
        }
    }

    fun showPrayerNotification(
        context: Context,
        prayerName: String,
        prayerArabic: String,
        reminderMin: Int,
        notificationId: Int,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        alarmMode: PrayerAlarmMode = PrayerAlarmMode.ADHAN_ALARM,
        customAdhanUri: String = ""
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false

        val isSilentMode = !soundEnabled || alarmMode == PrayerAlarmMode.SILENT
        val shouldPlayAzan = !isSilentMode && (
            alarmMode == PrayerAlarmMode.ADHAN_ALARM ||
                alarmMode == PrayerAlarmMode.CUSTOM_SOUND ||
                customAdhanUri.isNotBlank()
            )

        if (shouldPlayAzan) {
            stopActiveAlarmSound(context, notificationId, cancelNotification = false)
            val serviceIntent = AzanAlarmPlaybackService.startIntent(
                context = context.applicationContext,
                prayerName = prayerName,
                prayerArabic = prayerArabic,
                reminderMin = reminderMin,
                notificationId = notificationId,
                vibrateEnabled = vibrateEnabled,
                customAdhanUri = customAdhanUri
            )
            val serviceStarted = runCatching {
                ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
                true
            }.getOrDefault(false)

            if (serviceStarted) {
                return true
            }

            // Fallback if OS restricts foreground service start: play via in-process MediaPlayer
            val startedFallback = playAzanFallbackInProcess(
                context = context,
                customAdhanUri = customAdhanUri,
                notificationId = notificationId,
                prayerName = prayerName,
                prayerArabic = prayerArabic,
                reminderMin = reminderMin
            )
            val notification = buildPrayerNotification(
                context = context,
                prayerName = prayerName,
                prayerArabic = prayerArabic,
                reminderMin = reminderMin,
                notificationId = notificationId,
                vibrateEnabled = vibrateEnabled,
                isPlayingAzan = startedFallback,
                silentChannelSound = startedFallback
            )
            return try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }

        val notification = buildPrayerNotification(
            context = context,
            prayerName = prayerName,
            prayerArabic = prayerArabic,
            reminderMin = reminderMin,
            notificationId = notificationId,
            vibrateEnabled = vibrateEnabled,
            isPlayingAzan = false,
            silentChannelSound = isSilentMode
        )

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showDailyReminderNotification(
        context: Context,
        title: String,
        arabic: String,
        notificationId: Int,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false
        return NotificationDeliveryGate.postOrEnqueue(
            context = context,
            item = NotificationDeliveryGate.QueuedNotification(
                dedupKey = "daily_reminder_$notificationId",
                type = NotificationDeliveryGate.QueuedType.DAILY_REMINDER,
                notificationId = notificationId,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled,
                title = title,
                arabic = arabic
            )
        )
    }

    internal fun postDailyReminderNotificationNow(
        context: Context,
        title: String,
        arabic: String,
        notificationId: Int,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false

        val targetDest = if (notificationId == NOTIFICATION_ID_QURAN_REMINDER) "quran" else "dua_ziarat"
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DEST, targetDest)
            putExtra(EXTRA_READ_NOTIFICATION_ID, notificationId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayTitle = if (notificationId == NOTIFICATION_ID_QURAN_REMINDER) {
            "${RLM}روزانہ تلاوتِ قرآنِ مجید"
        } else {
            "${RLM}روزانہ دُعا اور زیارت"
        }
        val displayBody = if (notificationId == NOTIFICATION_ID_QURAN_REMINDER) {
            "${RLM}تلاوتِ قرآنِ مجید کا وقت ہو گیا ہے۔ قرآنِ کریم اور اردو ترجمہ پڑھنے کے لیے یہاں ٹیپ کریں۔"
        } else {
            "${RLM}دُعا اور زیارت پڑھنے کا وقت ہو گیا ہے۔ دعائیں اور زیارات پڑھنے کے لیے یہاں ٹیپ کریں۔"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setDeleteIntent(buildDismissNotificationPendingIntent(context, notificationId))

        val appliedNastaliq = NastaliqNotificationRenderer.applyNastaliqStyle(
            context = context,
            builder = builder,
            title = displayTitle.replace(RLM, "").trim(),
            body = displayBody.replace(RLM, "").trim()
        )
        if (!appliedNastaliq) {
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(displayTitle)
                    .bigText(displayBody)
            )
        }

        if (!soundEnabled) {
            builder.setSilent(true)
        }
        if (!vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Notifies the user when a pending offline search has been verified and saved offline.
     * Routes through NotificationDeliveryGate so two notifications never stack at once.
     */
    fun showSearchSyncCompletedNotification(
        context: Context,
        originalQuery: String,
        normalizedQuery: String,
        verseCount: Int,
        sourcesUsed: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false
        val notifId = NOTIFICATION_ID_SEARCH_SYNC + (normalizedQuery.hashCode() and 0x3F)
        return NotificationDeliveryGate.postOrEnqueue(
            context = context,
            item = NotificationDeliveryGate.QueuedNotification(
                dedupKey = "search_sync_$normalizedQuery",
                type = NotificationDeliveryGate.QueuedType.SEARCH_SYNC,
                notificationId = notifId,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled,
                originalQuery = originalQuery,
                normalizedQuery = normalizedQuery,
                verseCount = verseCount,
                sourcesUsed = sourcesUsed
            )
        )
    }

    internal fun postSearchSyncCompletedNotificationNow(
        context: Context,
        originalQuery: String,
        normalizedQuery: String,
        verseCount: Int,
        sourcesUsed: String,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        createNotificationChannel(context)
        if (!areSystemNotificationsEnabled(context)) return false

        val notifId = NOTIFICATION_ID_SEARCH_SYNC + (normalizedQuery.hashCode() and 0x3F)

        val viewResultsIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DEST, "universal_search")
            putExtra(EXTRA_OPEN_SEARCH_QUERY, originalQuery)
            putExtra(EXTRA_SEARCH_NORMALIZED_QUERY, normalizedQuery)
            putExtra(EXTRA_SEARCH_REFINE_MODE, false)
            putExtra(EXTRA_READ_NOTIFICATION_ID, notifId)
        }
        val viewResultsPendingIntent = PendingIntent.getActivity(
            context,
            notifId + 3000,
            viewResultsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notWantedIntent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_SEARCH_NOT_WANTED
            setPackage(context.packageName)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
            putExtra(EXTRA_OPEN_SEARCH_QUERY, originalQuery)
            putExtra(EXTRA_SEARCH_NORMALIZED_QUERY, normalizedQuery)
        }
        val notWantedPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 4000,
            notWantedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val urduHeadline = "آپ کی تلاش کردہ معلومات اب Offline استعمال کے لیے شامل کر دی گئی ہیں۔"
        val bodySummary = "تلاش: $originalQuery • $verseCount قرآنی حوالہ جات محفوظ ہو گئے ہیں — اب آپ Offline مطالعہ کر سکتے ہیں۔"

        val builder = NotificationCompat.Builder(context, SEARCH_SYNC_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle("${RLM}$urduHeadline")
            .setContentText("${RLM}$bodySummary")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(viewResultsPendingIntent)
            .setDeleteIntent(buildDismissNotificationPendingIntent(context, notifId))
            .addAction(
                android.R.drawable.ic_menu_view,
                "View Results",
                viewResultsPendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Not What I Wanted",
                notWantedPendingIntent
            )

        val appliedNastaliq = NastaliqNotificationRenderer.applyNastaliqStyle(
            context = context,
            builder = builder,
            title = urduHeadline,
            body = bodySummary
        )
        if (!appliedNastaliq) {
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("${RLM}$urduHeadline")
                    .bigText("${RLM}$bodySummary\nYou searched for: $originalQuery ($verseCount references • $sourcesUsed)")
            )
        }

        if (!soundEnabled) {
            builder.setSilent(true)
        }
        if (!vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        }

        return try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun buildDismissNotificationPendingIntent(
        context: Context,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_NOTIFICATION_DISMISSED
            setPackage(context.packageName)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId + 7000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Immediately sends a clean pure-Urdu Daily Wisdom preview notification so the user can see
     * how clearly the daily reminder renders on screen.
     */
    fun sendDemoTestNotification(
        context: Context,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ): Boolean {
        val sampleItem = DailyWisdomRepository.previewNextWisdom(context)
        return showDailyWisdomNotification(
            context = context,
            item = sampleItem,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled
        )
    }

    private fun cancelLegacyAlarmPendingIntent(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int
    ) {
        val legacyIntent = Intent(context, PrayerNotificationReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            legacyIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        key: PrayerKey,
        reminderMin: Int,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        alarmMode: PrayerAlarmMode = PrayerAlarmMode.ADHAN_ALARM,
        customAdhanUri: String = "",
        deliveryKey: String = ""
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            setPackage(context.packageName)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra(EXTRA_PRAYER_NAME, key.displayName)
            putExtra(EXTRA_PRAYER_ARABIC, key.arabicName)
            putExtra(EXTRA_REMINDER_MIN, reminderMin)
            putExtra(EXTRA_NOTIFICATION_ID, key.notificationId)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(EXTRA_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(EXTRA_ALARM_MODE, alarmMode.name)
            putExtra(EXTRA_CUSTOM_ADHAN_URI, customAdhanUri)
            putExtra(EXTRA_DELIVERY_KEY, deliveryKey)
        }
        return PendingIntent.getBroadcast(
            context,
            key.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildCustomReminderPendingIntent(
        context: Context,
        title: String,
        arabic: String,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
            setPackage(context.packageName)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra(EXTRA_PRAYER_NAME, title)
            putExtra(EXTRA_PRAYER_ARABIC, arabic)
            putExtra(EXTRA_REMINDER_MIN, 0)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildEventCheckPendingIntent(
        context: Context,
        requestCode: Int = NOTIFICATION_ID_EVENT_CHECK
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_ISLAMIC_EVENT_CHECK
            setPackage(context.packageName)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildDailyWisdomPendingIntent(
        context: Context,
        slot: DailyWisdomRepository.DailyWisdomSlot = DailyWisdomRepository.DailyWisdomSlot.MORNING,
        requestCode: Int = NOTIFICATION_ID_DAILY_WISDOM
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_DAILY_WISDOM
            setPackage(context.packageName)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_WISDOM_SLOT, slot.key)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
