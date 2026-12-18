package com.plainsuite.plaintimer.timer

import android.content.Context
import com.plainsuite.plaintimer.audio.DualTrackAudioController
import com.plainsuite.plaintimer.audio.StartFeedbackPlayer
import com.plainsuite.plaintimer.data.PreferencesRepository
import com.plainsuite.plaintimer.sensor.FaceDownSensorEngine
import com.plainsuite.plaintimer.sensor.FaceDownState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class TimerCoordinator(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val sensorEngine: FaceDownSensorEngine,
    private val audioController: DualTrackAudioController,
    private val startFeedbackPlayer: StartFeedbackPlayer,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val timerState: StateFlow<TimerSnapshot> = TimerServiceBridge.state
    val orientationState: StateFlow<FaceDownState> = sensorEngine.orientationState

    @Volatile
    var isManualMode: Boolean = false
        private set

    @Volatile
    private var startFeedbackEnabled: Boolean = true

    init {
        scope.launch {
            var initializedDuration = false
            preferencesRepository.settings.collect { settings ->
                if (!initializedDuration) {
                    initializedDuration = true
                    TimerServiceBridge.setIdleDuration(settings.durationSeconds)
                }
                isManualMode = settings.manualMode
                startFeedbackEnabled = settings.startFeedbackEnabled
                if (settings.manualMode && timerState.value.status == TimerStatus.PausedByFlipUp) {
                    TimerServiceBridge.convertFlipUpPauseToManualPause()
                }
            }
        }

        scope.launch {
            sensorEngine.orientationState.collect { orientation ->
                handleOrientationChange(orientation)
            }
        }

        scope.launch {
            TimerServiceBridge.state
                .map { it.status }
                .distinctUntilChanged()
                .collect { status ->
                    audioController.onTimerStatusChanged(status)
                }
        }
    }

    private fun handleOrientationChange(orientation: FaceDownState) {
        if (isManualMode) return

        val snapshot = timerState.value
        when (orientation) {
            FaceDownState.FaceDown -> {
                when (snapshot.status) {
                    TimerStatus.Idle, TimerStatus.Completed -> {
                        TimerForegroundService.sendAction(
                            context = context,
                            action = TimerForegroundService.ACTION_START,
                            durationSeconds = snapshot.totalDurationSeconds,
                        )
                        if (startFeedbackEnabled) {
                            startFeedbackPlayer.playFlipStartConfirmation()
                        }
                    }

                    TimerStatus.PausedByFlipUp, TimerStatus.Paused -> {
                        TimerForegroundService.sendAction(
                            context = context,
                            action = TimerForegroundService.ACTION_RESUME,
                        )
                        if (startFeedbackEnabled) {
                            startFeedbackPlayer.playFlipStartConfirmation()
                        }
                    }

                    TimerStatus.Running -> Unit
                }
            }

            FaceDownState.FaceUp -> {
                if (snapshot.status == TimerStatus.Running) {
                    TimerForegroundService.sendAction(
                        context = context,
                        action = TimerForegroundService.ACTION_PAUSE,
                        pauseByFlipUp = true,
                    )
                }
            }

            FaceDownState.Unknown -> Unit
        }
    }

    fun toggleManualPlayPause() {
        val snapshot = timerState.value
        when (snapshot.status) {
            TimerStatus.Idle, TimerStatus.Completed -> {
                TimerForegroundService.sendAction(
                    context = context,
                    action = TimerForegroundService.ACTION_START,
                    durationSeconds = snapshot.totalDurationSeconds,
                )
            }

            TimerStatus.Running -> {
                TimerForegroundService.sendAction(
                    context = context,
                    action = TimerForegroundService.ACTION_PAUSE,
                    pauseByFlipUp = false,
                )
            }

            TimerStatus.Paused, TimerStatus.PausedByFlipUp -> {
                TimerForegroundService.sendAction(
                    context = context,
                    action = TimerForegroundService.ACTION_RESUME,
                )
            }
        }
    }

    fun resumeFromOverlay() {
        val status = timerState.value.status
        if (status == TimerStatus.PausedByFlipUp || status == TimerStatus.Paused) {
            TimerForegroundService.sendAction(
                context = context,
                action = TimerForegroundService.ACTION_RESUME,
            )
        }
    }

    fun endSession() {
        TimerForegroundService.sendAction(
            context = context,
            action = TimerForegroundService.ACTION_RESET,
        )
    }

    fun updateDuration(seconds: Int) {
        val safe = seconds.coerceAtLeast(1)
        scope.launch {
            preferencesRepository.setDurationSeconds(safe)
        }
        TimerServiceBridge.setIdleDuration(safe)
    }
}
