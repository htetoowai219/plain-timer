package com.plainsuite.plaintimer.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.plainsuite.plaintimer.MainActivity
import com.plainsuite.plaintimer.R
import com.plainsuite.plaintimer.audio.StartFeedbackPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object TimerServiceBridge {
    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    @Volatile
    var isServiceRunning: Boolean = false
        internal set

    internal fun update(transform: (TimerSnapshot) -> TimerSnapshot) {
        _state.value = transform(_state.value)
    }

    fun setIdleDuration(seconds: Int) {
        val safe = seconds.coerceAtLeast(1)
        val current = _state.value
        if (current.status == TimerStatus.Idle || current.status == TimerStatus.Completed) {
            _state.value = current.copy(
                totalDurationSeconds = safe,
                remainingMillis = safe * 1000L,
                status = TimerStatus.Idle,
            )
        }
    }

    fun convertFlipUpPauseToManualPause() {
        update {
            if (it.status == TimerStatus.PausedByFlipUp) {
                it.copy(status = TimerStatus.Paused)
            } else {
                it
            }
        }
    }
}

class TimerForegroundService : LifecycleService() {

    private var tickerJob: Job? = null
    private var endElapsedRealtimeMs: Long = 0L
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotifiedSecond: Long = -1L

    override fun onCreate() {
        super.onCreate()
        TimerServiceBridge.isServiceRunning = true
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> {
                val durationSec = intent.getIntExtra(
                    EXTRA_DURATION_SECONDS,
                    TimerServiceBridge.state.value.totalDurationSeconds,
                ).coerceAtLeast(1)
                val triggerHaptic = intent.getBooleanExtra(EXTRA_TRIGGER_FLIP_HAPTIC, false)
                startCountdown(durationSec * 1000L, durationSec, triggerHaptic)
            }

            ACTION_PAUSE -> {
                val byFlipUp = intent.getBooleanExtra(EXTRA_PAUSE_BY_FLIP_UP, true)
                pauseCountdown(byFlipUp)
            }

            ACTION_RESUME -> {
                val current = TimerServiceBridge.state.value
                val remaining = current.remainingMillis.coerceAtLeast(1000L)
                val triggerHaptic = intent.getBooleanExtra(EXTRA_TRIGGER_FLIP_HAPTIC, false)
                startCountdown(remaining, current.totalDurationSeconds, triggerHaptic)
            }

            ACTION_RESET -> resetCountdown()
        }
        return START_NOT_STICKY
    }

    private fun startCountdown(
        durationMillis: Long,
        totalDurationSeconds: Int,
        triggerFlipHaptic: Boolean = false,
    ) {
        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + durationMillis
        lastNotifiedSecond = -1L

        TimerServiceBridge.update {
            it.copy(
                totalDurationSeconds = totalDurationSeconds,
                remainingMillis = durationMillis,
                status = TimerStatus.Running,
                hasStartedOnce = true,
            )
        }

        acquireWakeLock(durationMillis + 60_000L)
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(DurationFormatter.formatClock(durationMillis)),
            foregroundServiceType,
        )

        // Trigger hardware haptic after entering foreground-service state so Android never
        // suppresses the motor pulse when the display turns off on flip.
        if (triggerFlipHaptic) {
            StartFeedbackPlayer(this).playFlipStartConfirmation()
        }

        tickerJob?.cancel()
        tickerJob = lifecycleScope.launch {
            while (isActive) {
                val remaining = (endElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    TimerServiceBridge.update {
                        it.copy(
                            remainingMillis = 0L,
                            status = TimerStatus.Completed,
                        )
                    }
                    releaseWakeLock()
                    updateNotification("Session complete")
                    stopForeground(STOP_FOREGROUND_DETACH)
                    stopSelf()
                    break
                }

                TimerServiceBridge.update {
                    it.copy(remainingMillis = remaining)
                }

                val currentSecond = (remaining + 999L) / 1000L
                if (currentSecond != lastNotifiedSecond) {
                    lastNotifiedSecond = currentSecond
                    updateNotification(DurationFormatter.formatClock(remaining))
                }

                delay(TICK_INTERVAL_MS)
            }
        }
    }

    private fun pauseCountdown(byFlipUp: Boolean) {
        tickerJob?.cancel()
        tickerJob = null
        releaseWakeLock()

        val remaining = if (endElapsedRealtimeMs > 0L) {
            (endElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        } else {
            TimerServiceBridge.state.value.remainingMillis
        }

        val pausedStatus = if (byFlipUp) TimerStatus.PausedByFlipUp else TimerStatus.Paused
        TimerServiceBridge.update {
            if (it.status == TimerStatus.Running) {
                it.copy(
                    remainingMillis = remaining,
                    status = pausedStatus,
                )
            } else {
                it
            }
        }
        updateNotification("Session paused")
    }

    private fun resetCountdown() {
        tickerJob?.cancel()
        tickerJob = null
        endElapsedRealtimeMs = 0L
        releaseWakeLock()

        TimerServiceBridge.update {
            it.copy(
                remainingMillis = it.totalDurationSeconds * 1000L,
                status = TimerStatus.Idle,
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        if (wakeLock == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PlainTimer:FocusSession").apply {
                setReferenceCounted(false)
            }
        }
        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire(timeoutMs)
        }
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.timer_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.timer_notification_channel_description)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_plain_timer_logo)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    override fun onDestroy() {
        TimerServiceBridge.isServiceRunning = false
        tickerJob?.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "plain_timer_session"
        private const val NOTIFICATION_ID = 1001
        private const val TICK_INTERVAL_MS = 200L

        const val ACTION_START = "com.plainsuite.plaintimer.action.START"
        const val ACTION_PAUSE = "com.plainsuite.plaintimer.action.PAUSE"
        const val ACTION_RESUME = "com.plainsuite.plaintimer.action.RESUME"
        const val ACTION_RESET = "com.plainsuite.plaintimer.action.RESET"
        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_PAUSE_BY_FLIP_UP = "extra_pause_by_flip_up"
        const val EXTRA_TRIGGER_FLIP_HAPTIC = "extra_trigger_flip_haptic"

        fun sendAction(
            context: Context,
            action: String,
            durationSeconds: Int? = null,
            pauseByFlipUp: Boolean = true,
            triggerFlipHaptic: Boolean = false,
        ) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                this.action = action
                if (durationSeconds != null) {
                    putExtra(EXTRA_DURATION_SECONDS, durationSeconds)
                }
                if (action == ACTION_PAUSE) {
                    putExtra(EXTRA_PAUSE_BY_FLIP_UP, pauseByFlipUp)
                }
                if (triggerFlipHaptic) {
                    putExtra(EXTRA_TRIGGER_FLIP_HAPTIC, true)
                }
            }
            if (action == ACTION_START || action == ACTION_RESUME) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                }
            } else {
                if (TimerServiceBridge.isServiceRunning) {
                    val sent = runCatching { context.startService(intent) }.isSuccess
                    if (!sent) {
                        applyDirectFallback(action, pauseByFlipUp)
                    }
                } else {
                    applyDirectFallback(action, pauseByFlipUp)
                }
            }
        }

        private fun applyDirectFallback(action: String, pauseByFlipUp: Boolean) {
            when (action) {
                ACTION_PAUSE -> {
                    val pausedStatus = if (pauseByFlipUp) TimerStatus.PausedByFlipUp else TimerStatus.Paused
                    TimerServiceBridge.update {
                        if (it.status == TimerStatus.Running) it.copy(status = pausedStatus) else it
                    }
                }
                ACTION_RESET -> {
                    TimerServiceBridge.update {
                        it.copy(
                            remainingMillis = it.totalDurationSeconds * 1000L,
                            status = TimerStatus.Idle,
                        )
                    }
                }
            }
        }
    }
}
