package com.example.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AiNotificationFrequency(val label: String, val minIntervalHours: Int) {
    EVERY_ITEM("Every Completed Item", 0),
    HOURLY_DIGEST("Max Once Per Hour", 1),
    DAILY_DIGEST("Daily Summary Only", 24),
    OFF("Notifications Off", Int.MAX_VALUE)
}

/**
 * Zero-configuration autonomous settings & telemetry snapshot.
 *
 * End users NEVER configure API keys, select AI models, or enter backend URLs.
 * All AI routing, failover, and retries operate autonomously in the background.
 */
data class AiContentSettings(
    val autoTranslationEnabled: Boolean = true,
    val autoTafseerEnabled: Boolean = true,
    val backgroundProcessingEnabled: Boolean = true,
    val wifiOnly: Boolean = false,
    val dailyBudget: Int = 40,
    val monthlyBudget: Int = 800,
    val notificationFrequency: AiNotificationFrequency = AiNotificationFrequency.HOURLY_DIGEST,
    val isPaused: Boolean = false,
    val lastSuccessfulSyncMillis: Long = 0L,
    val lastCentralDeltaCursorMillis: Long = 0L,
    val lastActiveRouteLabel: String = "Autonomous Multi-Model Router",
    val centralGatewayHealthy: Boolean = false,
    val lastNotificationMillis: Long = 0L,
    val developerMonitorUnlocked: Boolean = false
)

/**
 * Process-wide reactive preferences store for the Zero-Configuration Autonomous AI System.
 */
object AiSettingsStore {

    private const val PREFS_NAME = "shia360_ai_content_settings_v1"

    private const val KEY_AUTO_TRANSLATION = "auto_translation_enabled"
    private const val KEY_AUTO_TAFSEER = "auto_tafseer_enabled"
    private const val KEY_BG_PROCESSING = "bg_processing_enabled"
    private const val KEY_WIFI_ONLY = "wifi_only"
    private const val KEY_DAILY_BUDGET = "daily_budget"
    private const val KEY_MONTHLY_BUDGET = "monthly_budget"
    private const val KEY_NOTIF_FREQ = "notif_frequency"
    private const val KEY_PAUSED = "is_paused"
    private const val KEY_LAST_SYNC = "last_sync_ms"
    private const val KEY_CENTRAL_DELTA_CURSOR = "central_delta_cursor_ms"
    private const val KEY_LAST_ACTIVE_ROUTE = "last_active_route"
    private const val KEY_GATEWAY_HEALTHY = "central_gateway_healthy"
    private const val KEY_LAST_NOTIF = "last_notif_ms"
    private const val KEY_DEV_MONITOR_UNLOCKED = "dev_monitor_unlocked"

    @Volatile
    private var initialized = false
    private val _settings = MutableStateFlow(AiContentSettings())

    fun observe(context: Context): StateFlow<AiContentSettings> {
        ensureLoaded(context)
        return _settings.asStateFlow()
    }

    fun get(context: Context): AiContentSettings {
        ensureLoaded(context)
        return _settings.value
    }

    @Synchronized
    private fun ensureLoaded(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val notifFreq = runCatching {
            AiNotificationFrequency.valueOf(
                prefs.getString(KEY_NOTIF_FREQ, AiNotificationFrequency.HOURLY_DIGEST.name)!!
            )
        }.getOrDefault(AiNotificationFrequency.HOURLY_DIGEST)

        _settings.value = AiContentSettings(
            autoTranslationEnabled = prefs.getBoolean(KEY_AUTO_TRANSLATION, true),
            autoTafseerEnabled = prefs.getBoolean(KEY_AUTO_TAFSEER, true),
            backgroundProcessingEnabled = prefs.getBoolean(KEY_BG_PROCESSING, true),
            wifiOnly = prefs.getBoolean(KEY_WIFI_ONLY, false),
            dailyBudget = prefs.getInt(KEY_DAILY_BUDGET, 40).coerceIn(10, 500),
            monthlyBudget = prefs.getInt(KEY_MONTHLY_BUDGET, 800).coerceIn(50, 10_000),
            notificationFrequency = notifFreq,
            isPaused = prefs.getBoolean(KEY_PAUSED, false),
            lastSuccessfulSyncMillis = prefs.getLong(KEY_LAST_SYNC, 0L),
            lastCentralDeltaCursorMillis = prefs.getLong(KEY_CENTRAL_DELTA_CURSOR, 0L),
            lastActiveRouteLabel = prefs.getString(KEY_LAST_ACTIVE_ROUTE, "Autonomous Multi-Model Router")
                .orEmpty()
                .ifBlank { "Autonomous Multi-Model Router" },
            centralGatewayHealthy = prefs.getBoolean(KEY_GATEWAY_HEALTHY, false),
            lastNotificationMillis = prefs.getLong(KEY_LAST_NOTIF, 0L),
            developerMonitorUnlocked = prefs.getBoolean(KEY_DEV_MONITOR_UNLOCKED, false)
        )
        initialized = true
    }

    @Synchronized
    fun update(context: Context, transform: (AiContentSettings) -> AiContentSettings): AiContentSettings {
        ensureLoaded(context)
        val updated = transform(_settings.value)
        _settings.value = updated
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_AUTO_TRANSLATION, updated.autoTranslationEnabled)
            .putBoolean(KEY_AUTO_TAFSEER, updated.autoTafseerEnabled)
            .putBoolean(KEY_BG_PROCESSING, updated.backgroundProcessingEnabled)
            .putBoolean(KEY_WIFI_ONLY, updated.wifiOnly)
            .putInt(KEY_DAILY_BUDGET, updated.dailyBudget)
            .putInt(KEY_MONTHLY_BUDGET, updated.monthlyBudget)
            .putString(KEY_NOTIF_FREQ, updated.notificationFrequency.name)
            .putBoolean(KEY_PAUSED, updated.isPaused)
            .putLong(KEY_LAST_SYNC, updated.lastSuccessfulSyncMillis)
            .putLong(KEY_CENTRAL_DELTA_CURSOR, updated.lastCentralDeltaCursorMillis)
            .putString(KEY_LAST_ACTIVE_ROUTE, updated.lastActiveRouteLabel)
            .putBoolean(KEY_GATEWAY_HEALTHY, updated.centralGatewayHealthy)
            .putLong(KEY_LAST_NOTIF, updated.lastNotificationMillis)
            .putBoolean(KEY_DEV_MONITOR_UNLOCKED, updated.developerMonitorUnlocked)
            .apply()
        return updated
    }
}
