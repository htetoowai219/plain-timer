package com.plainsuite.plaintimer.audio

import android.content.Context
import com.plainsuite.plaintimer.data.PreferencesRepository
import com.plainsuite.plaintimer.timer.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DualTrackAudioController(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val ambientMixer = AmbientMixerEngine(context)
    val youtubeEngine = YouTubeAudioEngine(context)

    val youtubeState: StateFlow<YouTubePlayerState> = youtubeEngine.state

    @Volatile
    private var syncWithTimer: Boolean = true

    @Volatile
    private var latestTimerStatus: TimerStatus = TimerStatus.Idle

    init {
        scope.launch {
            val initial = preferencesRepository.settings.first()
            syncWithTimer = initial.syncWithTimer
            ambientMixer.applyConfig(initial.ambientEnabled, initial.ambientVolumes)
            youtubeEngine.setVolume(initial.youtubeVolume)
            if (initial.youtubeUrl.isNotBlank()) {
                youtubeEngine.updateUrlInput(initial.youtubeUrl)
            }
            applySyncGate(latestTimerStatus)
        }
    }

    fun setSyncWithTimer(enabled: Boolean) {
        syncWithTimer = enabled
        scope.launch {
            preferencesRepository.setSyncWithTimer(enabled)
        }
        applySyncGate(latestTimerStatus)
    }

    fun setAmbientEnabled(channel: AmbientChannel, enabled: Boolean) {
        ambientMixer.setChannelEnabled(channel, enabled)
        scope.launch {
            preferencesRepository.setAmbientEnabled(channel, enabled)
        }
    }

    fun setAmbientVolume(channel: AmbientChannel, volume: Float) {
        ambientMixer.setChannelVolume(channel, volume)
        scope.launch {
            preferencesRepository.setAmbientVolume(channel, volume)
        }
    }

    fun updateYoutubeUrlInput(url: String) {
        youtubeEngine.updateUrlInput(url)
    }

    fun loadYoutubeUrl(url: String) {
        scope.launch {
            preferencesRepository.setYoutubeUrl(url.trim())
        }
        youtubeEngine.loadUrl(url)
    }

    fun toggleYoutubePlayPause() {
        youtubeEngine.togglePlayPause()
    }

    fun nextYoutubeTrack() {
        youtubeEngine.nextTrack()
    }

    fun previousYoutubeTrack() {
        youtubeEngine.previousTrack()
    }

    fun setYoutubeVolume(volume: Float) {
        youtubeEngine.setVolume(volume)
        scope.launch {
            preferencesRepository.setYoutubeVolume(volume)
        }
    }

    fun onTimerStatusChanged(status: TimerStatus) {
        latestTimerStatus = status
        applySyncGate(status)
    }

    private fun applySyncGate(status: TimerStatus) {
        val shouldPlay = !syncWithTimer || status == TimerStatus.Running
        ambientMixer.setPlaybackActive(shouldPlay)
        youtubeEngine.setPlaybackAllowedBySync(shouldPlay)
    }

    fun release() {
        ambientMixer.release()
        youtubeEngine.release()
    }
}
