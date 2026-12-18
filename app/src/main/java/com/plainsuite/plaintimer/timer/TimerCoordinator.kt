package com.plainsuite.plaintimer.timer

import android.content.Context
import com.plainsuite.plaintimer.audio.DualTrackAudioController
import com.plainsuite.plaintimer.data.PreferencesRepository
import com.plainsuite.plaintimer.sensor.FaceDownSensorEngine
import com.plainsuite.plaintimer.sensor.FaceDownState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class TimerCoordinator(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val sensorEngine: FaceDownSensorEngine,
    private val audioController: DualTrackAudioController,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val timerState: StateFlow<TimerSnapshot> = TimerServiceBridge.state
    val orientationState: StateFlow<FaceDownState> = sensorEngine.orientationState

    init {
        scope.launch {
            val initial = preferencesRepository.settings.first()
            TimerServiceBridge.setIdleDuration(initial.durationSeconds)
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
                    }
                    TimerStatus.PausedByFlipUp -> {
                        TimerForegroundService.sendAction(
                            context = context,
                            action = TimerForegroundService.ACTION_RESUME,
                        )
                    }
                    TimerStatus.Running -> Unit
                }
            }

            FaceDownState.FaceUp -> {
                if (snapshot.status == TimerStatus.Running) {
                    TimerForegroundService.sendAction(
                        context = context,
                        action = TimerForegroundService.ACTION_PAUSE,
                    )
                }
            }

            FaceDownState.Unknown -> Unit
        }
    }

    fun resumeFromOverlay() {
        if (timerState.value.status == TimerStatus.PausedByFlipUp) {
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
