package com.example.notifications

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.data.repository.ShiaIslamicEventsRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * Ensures only ONE notification is visible to the user at a time for all non-prayer notifications
 * (Daily Wisdom, Islamic Events, Daily Quran/Dua Reminders, Smart Search Offline Sync).
 *
 * Prayer (Namaz) notifications ALWAYS bypass this gate and fire immediately on their exact time
 * with ZERO delay. Whenever the user reads (taps) or dismisses ANY active notification (including
 * a Prayer notification), this gate checks if the notification tray is clear and immediately posts
 * the single next queued notification.
 */
object NotificationDeliveryGate {

    private const val PREFS_NAME = "shia360_notification_queue_prefs"
    private const val KEY_QUEUE_JSON = "pending_notifications_fifo_v1"
    private const val MAX_QUEUE_SIZE = 30

    enum class QueuedType {
        DAILY_WISDOM,
        ISLAMIC_EVENT,
        DAILY_REMINDER,
        SEARCH_SYNC,
        AI_CONTENT_COMPLETED
    }

    data class QueuedNotification(
        val dedupKey: String,
        val type: QueuedType,
        val notificationId: Int,
        val soundEnabled: Boolean = true,
        val vibrateEnabled: Boolean = true,
        // Type-specific fields
        val wisdomNumber: Int = 0,
        val eventId: String = "",
        val daysBefore: Int = 0,
        val language: String = "URDU",
        val title: String = "",
        val arabic: String = "",
        val originalQuery: String = "",
        val normalizedQuery: String = "",
        val verseCount: Int = 0,
        val sourcesUsed: String = "",
        val queuedAtMillis: Long = System.currentTimeMillis()
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("dedupKey", dedupKey)
            put("type", type.name)
            put("notificationId", notificationId)
            put("soundEnabled", soundEnabled)
            put("vibrateEnabled", vibrateEnabled)
            put("wisdomNumber", wisdomNumber)
            put("eventId", eventId)
            put("daysBefore", daysBefore)
            put("language", language)
            put("title", title)
            put("arabic", arabic)
            put("originalQuery", originalQuery)
            put("normalizedQuery", normalizedQuery)
            put("verseCount", verseCount)
            put("sourcesUsed", sourcesUsed)
            put("queuedAtMillis", queuedAtMillis)
        }

        companion object {
            fun fromJson(obj: JSONObject): QueuedNotification? {
                val typeStr = obj.optString("type")
                val parsedType = runCatching { QueuedType.valueOf(typeStr) }.getOrNull() ?: return null
                return QueuedNotification(
                    dedupKey = obj.optString("dedupKey"),
                    type = parsedType,
                    notificationId = obj.optInt("notificationId", 200),
                    soundEnabled = obj.optBoolean("soundEnabled", true),
                    vibrateEnabled = obj.optBoolean("vibrateEnabled", true),
                    wisdomNumber = obj.optInt("wisdomNumber", 0),
                    eventId = obj.optString("eventId"),
                    daysBefore = obj.optInt("daysBefore", 0),
                    language = obj.optString("language", "URDU"),
                    title = obj.optString("title"),
                    arabic = obj.optString("arabic"),
                    originalQuery = obj.optString("originalQuery"),
                    normalizedQuery = obj.optString("normalizedQuery"),
                    verseCount = obj.optInt("verseCount", 0),
                    sourcesUsed = obj.optString("sourcesUsed"),
                    queuedAtMillis = obj.optLong("queuedAtMillis", System.currentTimeMillis())
                )
            }
        }
    }

    /**
     * Checks whether our app currently has any active (unread/undismissed) notification in the
     * Android status bar, optionally ignoring [excludingId] which is currently being cancelled.
     */
    fun hasActiveAppNotification(context: Context, excludingId: Int = -1): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        return runCatching {
            val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            nm.activeNotifications.any { sbn ->
                sbn.id != excludingId
            }
        }.getOrDefault(false)
    }

    /**
     * Posts [item] immediately ONLY if no other notification from this app is currently active.
     * Otherwise saves it into the persistent FIFO queue so it will automatically appear once the
     * user reads or dismisses the active notification.
     *
     * Returns true if delivered immediately OR safely queued for later delivery.
     */
    @Synchronized
    fun postOrEnqueue(context: Context, item: QueuedNotification): Boolean {
        val appContext = context.applicationContext
        if (!PrayerNotificationHelper.areSystemNotificationsEnabled(appContext)) {
            return false
        }

        val queue = readQueue(appContext)
        // If tray is empty AND no older queued item is ahead, deliver right now
        if (!hasActiveAppNotification(appContext) && queue.isEmpty()) {
            return deliverItemNow(appContext, item)
        }

        // Otherwise enqueue (deduplicating by dedupKey) so two notifications never stack at once
        if (queue.none { it.dedupKey == item.dedupKey }) {
            queue.add(item)
            while (queue.size > MAX_QUEUE_SIZE) {
                queue.removeAt(0)
            }
            writeQueue(appContext, queue)
        }
        return true
    }

    /**
     * Called whenever the user reads (taps) or swipes away / dismisses ANY notification
     * (including Prayer, Daily Wisdom, Islamic Event, Daily Reminder, or Search Sync).
     * Cancels [dismissedNotificationId] if still present, and if no other notification remains
     * active in the tray, immediately pops and displays the single next queued notification.
     */
    @Synchronized
    fun onNotificationReadOrDismissed(context: Context, dismissedNotificationId: Int) {
        val appContext = context.applicationContext
        if (dismissedNotificationId > 0) {
            runCatching {
                NotificationManagerCompat.from(appContext).cancel(dismissedNotificationId)
            }
        }
        deliverNextIfTrayClearInternal(appContext, excludingId = dismissedNotificationId)
    }

    /**
     * Safe reconciliation check (called on app resume, boot, or background wakeup):
     * if the notification tray is completely empty and there are queued notifications waiting,
     * posts the single next waiting notification.
     */
    @Synchronized
    fun deliverNextIfTrayClear(context: Context) {
        deliverNextIfTrayClearInternal(context.applicationContext, excludingId = -1)
    }

    private fun deliverNextIfTrayClearInternal(appContext: Context, excludingId: Int) {
        if (!PrayerNotificationHelper.areSystemNotificationsEnabled(appContext)) return
        if (hasActiveAppNotification(appContext, excludingId = excludingId)) return

        val queue = readQueue(appContext)
        while (queue.isNotEmpty()) {
            val next = queue.removeAt(0)
            writeQueue(appContext, queue)
            val delivered = deliverItemNow(appContext, next)
            if (delivered) {
                // Stop after posting ONE notification so we never show two at once
                return
            }
        }
    }

    private fun deliverItemNow(appContext: Context, item: QueuedNotification): Boolean {
        return when (item.type) {
            QueuedType.DAILY_WISDOM -> {
                val wisdom = DailyWisdomRepository.getWisdomByNumber(item.wisdomNumber) ?: return false
                PrayerNotificationHelper.postDailyWisdomNotificationNow(
                    context = appContext,
                    item = wisdom,
                    soundEnabled = item.soundEnabled,
                    vibrateEnabled = item.vibrateEnabled
                )
            }

            QueuedType.ISLAMIC_EVENT -> {
                val event = ShiaIslamicEventsRepository.allEvents.firstOrNull { it.id == item.eventId }
                    ?: return false
                PrayerNotificationHelper.postIslamicEventNotificationNow(
                    context = appContext,
                    event = event,
                    daysBefore = item.daysBefore,
                    language = item.language,
                    soundEnabled = item.soundEnabled,
                    vibrateEnabled = item.vibrateEnabled,
                    notificationId = item.notificationId
                )
            }

            QueuedType.DAILY_REMINDER -> {
                PrayerNotificationHelper.postDailyReminderNotificationNow(
                    context = appContext,
                    title = item.title,
                    arabic = item.arabic,
                    notificationId = item.notificationId,
                    soundEnabled = item.soundEnabled,
                    vibrateEnabled = item.vibrateEnabled
                )
            }

            QueuedType.SEARCH_SYNC -> {
                PrayerNotificationHelper.postSearchSyncCompletedNotificationNow(
                    context = appContext,
                    originalQuery = item.originalQuery,
                    normalizedQuery = item.normalizedQuery,
                    verseCount = item.verseCount,
                    sourcesUsed = item.sourcesUsed,
                    soundEnabled = item.soundEnabled,
                    vibrateEnabled = item.vibrateEnabled
                )
            }

            QueuedType.AI_CONTENT_COMPLETED -> {
                PrayerNotificationHelper.postAiContentCompletedNotificationNow(
                    context = appContext,
                    titleUr = item.title,
                    titleEn = item.originalQuery,
                    isTafseer = item.daysBefore == 1,
                    soundEnabled = item.soundEnabled,
                    vibrateEnabled = item.vibrateEnabled,
                    totalAddedCount = item.wisdomNumber
                )
            }
        }
    }

    private fun readQueue(appContext: Context): MutableList<QueuedNotification> {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_QUEUE_JSON, null) ?: return mutableListOf()
        val list = mutableListOf<QueuedNotification>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                QueuedNotification.fromJson(obj)?.let { list.add(it) }
            }
        }
        return list
    }

    private fun writeQueue(appContext: Context, queue: List<QueuedNotification>) {
        val arr = JSONArray()
        queue.forEach { arr.put(it.toJson()) }
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_QUEUE_JSON, arr.toString()).apply()
    }
}
