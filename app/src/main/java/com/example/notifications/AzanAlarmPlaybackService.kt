package com.example.notifications

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline Foreground Service that reliably plays the built-in full 1m 48s Azan alarm
 * (`R.raw.azan_alarm`) or a user-selected custom audio URI even when the app is closed
 * or the screen is off.
 */
class AzanAlarmPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentNotificationId: Int = 101
    private var currentPrayerName: String = "Salah"
    private var currentPrayerArabic: String = "صلاة"
    private var currentReminderMin: Int = 0
    private var currentVibrateEnabled: Boolean = true

    private val safetyStopRunnable = Runnable {
        stopPlaybackAndFinish(cancelNotification = false, updateToStopped = true)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action.orEmpty()
        val notifId = intent?.getIntExtra(
            PrayerNotificationHelper.EXTRA_NOTIFICATION_ID,
            currentNotificationId
        ) ?: currentNotificationId

        when (action) {
            ACTION_STOP -> {
                val targetId = if (notifId > 0) notifId else currentNotificationId
                currentNotificationId = targetId
                stopPlaybackAndFinish(cancelNotification = false, updateToStopped = true)
                return START_NOT_STICKY
            }

            ACTION_DISMISS -> {
                val targetId = if (notifId > 0) notifId else currentNotificationId
                currentNotificationId = targetId
                stopPlaybackAndFinish(cancelNotification = true, updateToStopped = false)
                return START_NOT_STICKY
            }

            ACTION_START, "" -> {
                currentNotificationId = notifId
                currentPrayerName = intent?.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_NAME) ?: "Salah"
                currentPrayerArabic = intent?.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_ARABIC) ?: "صلاة"
                currentReminderMin = intent?.getIntExtra(PrayerNotificationHelper.EXTRA_REMINDER_MIN, 0) ?: 0
                currentVibrateEnabled = intent?.getBooleanExtra(PrayerNotificationHelper.EXTRA_VIBRATE_ENABLED, true) ?: true
                val customUriStr = intent?.getStringExtra(PrayerNotificationHelper.EXTRA_CUSTOM_ADHAN_URI).orEmpty()

                val notification = PrayerNotificationHelper.buildPrayerNotification(
                    context = this,
                    prayerName = currentPrayerName,
                    prayerArabic = currentPrayerArabic,
                    reminderMin = currentReminderMin,
                    notificationId = currentNotificationId,
                    vibrateEnabled = currentVibrateEnabled,
                    isPlayingAzan = true,
                    silentChannelSound = true
                )

                startForegroundCompat(currentNotificationId, notification)
                startAzanPlayback(customUriStr)
            }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notificationId: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notificationId, notification)
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = runCatching {
            pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "noor:azan_alarm_playback_wakelock"
            ).apply {
                setReferenceCounted(false)
                acquire(MAX_PLAYBACK_MS + 10_000L)
            }
        }.getOrNull()
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun requestAlarmAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = am
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .build()
            audioFocusRequest = req
            runCatching { am.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonAlarmAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(null) }
        }
    }

    private fun startAzanPlayback(customUriStr: String) {
        releasePlayerOnly()
        acquireWakeLock()
        requestAlarmAudioFocus()
        mainHandler.removeCallbacks(safetyStopRunnable)
        mainHandler.postDelayed(safetyStopRunnable, MAX_PLAYBACK_MS)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        var started = false

        // 1. Try persisted custom audio URI first (if selected & still readable)
        if (customUriStr.isNotBlank()) {
            started = tryStartMediaPlayer(audioAttrs) { mp ->
                mp.setDataSource(this, Uri.parse(customUriStr))
            }
        }

        // 2. Always fall back to built-in full 1m 48s Azan clip (res/raw/azan_alarm.mp3)
        if (!started) {
            started = tryStartMediaPlayer(audioAttrs) { mp ->
                resources.openRawResourceFd(R.raw.azan_alarm).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }
        }

        if (started) {
            _isPlayingState.value = true
            _activeNotificationIdState.value = currentNotificationId
        } else {
            stopPlaybackAndFinish(cancelNotification = false, updateToStopped = true)
        }
    }

    private fun tryStartMediaPlayer(
        audioAttrs: AudioAttributes,
        configureSource: (MediaPlayer) -> Unit
    ): Boolean {
        var player: MediaPlayer? = null
        return try {
            player = MediaPlayer().apply {
                setAudioAttributes(audioAttrs)
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                isLooping = false
                configureSource(this)
                setOnCompletionListener {
                    stopPlaybackAndFinish(cancelNotification = false, updateToStopped = true)
                }
                setOnErrorListener { _, _, _ ->
                    stopPlaybackAndFinish(cancelNotification = false, updateToStopped = true)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            true
        } catch (_: Exception) {
            runCatching {
                player?.release()
            }
            false
        }
    }

    private fun releasePlayerOnly() {
        runCatching {
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.setOnErrorListener(null)
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun stopPlaybackAndFinish(cancelNotification: Boolean, updateToStopped: Boolean) {
        mainHandler.removeCallbacks(safetyStopRunnable)
        releasePlayerOnly()
        abandonAlarmAudioFocus()
        releaseWakeLock()
        _isPlayingState.value = false
        _activeNotificationIdState.value = -1

        if (cancelNotification) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            runCatching {
                NotificationManagerCompat.from(this).cancel(currentNotificationId)
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_DETACH)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(false)
            }
            if (updateToStopped) {
                runCatching {
                    val stoppedNotif = PrayerNotificationHelper.buildPrayerNotification(
                        context = this,
                        prayerName = currentPrayerName,
                        prayerArabic = currentPrayerArabic,
                        reminderMin = currentReminderMin,
                        notificationId = currentNotificationId,
                        vibrateEnabled = false,
                        isPlayingAzan = false,
                        silentChannelSound = true
                    )
                    NotificationManagerCompat.from(this).notify(currentNotificationId, stoppedNotif)
                }
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(safetyStopRunnable)
        releasePlayerOnly()
        abandonAlarmAudioFocus()
        releaseWakeLock()
        _isPlayingState.value = false
        _activeNotificationIdState.value = -1
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.AZAN_SERVICE_START"
        const val ACTION_STOP = "com.example.action.AZAN_SERVICE_STOP"
        const val ACTION_DISMISS = "com.example.action.AZAN_SERVICE_DISMISS"
        private const val MAX_PLAYBACK_MS = 180_000L

        private val _isPlayingState = MutableStateFlow(false)
        val isPlayingState: StateFlow<Boolean> = _isPlayingState.asStateFlow()

        private val _activeNotificationIdState = MutableStateFlow(-1)
        val activeNotificationIdState: StateFlow<Int> = _activeNotificationIdState.asStateFlow()

        fun startIntent(
            context: Context,
            prayerName: String,
            prayerArabic: String,
            reminderMin: Int,
            notificationId: Int,
            vibrateEnabled: Boolean,
            customAdhanUri: String
        ): Intent = Intent(context, AzanAlarmPlaybackService::class.java).apply {
            action = ACTION_START
            putExtra(PrayerNotificationHelper.EXTRA_PRAYER_NAME, prayerName)
            putExtra(PrayerNotificationHelper.EXTRA_PRAYER_ARABIC, prayerArabic)
            putExtra(PrayerNotificationHelper.EXTRA_REMINDER_MIN, reminderMin)
            putExtra(PrayerNotificationHelper.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(PrayerNotificationHelper.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(PrayerNotificationHelper.EXTRA_CUSTOM_ADHAN_URI, customAdhanUri)
        }

        fun stopPlayback(context: Context, notificationId: Int, cancelNotification: Boolean) {
            if (_isPlayingState.value) {
                val intent = Intent(context, AzanAlarmPlaybackService::class.java).apply {
                    action = if (cancelNotification) ACTION_DISMISS else ACTION_STOP
                    putExtra(PrayerNotificationHelper.EXTRA_NOTIFICATION_ID, notificationId)
                }
                runCatching { context.startService(intent) }
            }
            if (cancelNotification && notificationId > 0) {
                runCatching {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.cancel(notificationId)
                }
            }
        }
    }
}
