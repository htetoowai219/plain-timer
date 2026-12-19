package com.plainsuite.plaintimer.audio

import android.content.Context
import android.net.Uri
import com.plainsuite.plaintimer.data.PreferencesRepository
import com.plainsuite.plaintimer.timer.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DualTrackAudioController(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val ambientStorage = AmbientStorage(context)
    val ambientMixer = AmbientMixerEngine(context)
    val youtubeEngine = YouTubeAudioEngine(context)

    val youtubeState: StateFlow<YouTubePlayerState> = youtubeEngine.state

    private val _ambientError = MutableStateFlow<String?>(null)
    val ambientError: StateFlow<String?> = _ambientError.asStateFlow()

    @Volatile
    private var syncWithTimer: Boolean = true

    @Volatile
    private var latestTimerStatus: TimerStatus = TimerStatus.Idle

    init {
        scope.launch {
            val initial = preferencesRepository.settings.first()
            syncWithTimer = initial.syncWithTimer
            ambientMixer.applyTracks(initial.ambientTracks)
            youtubeEngine.setVolume(initial.youtubeVolume)
            if (initial.youtubeUrl.isNotBlank()) {
                youtubeEngine.updateUrlInput(initial.youtubeUrl)
            }
            applySyncGate(latestTimerStatus)
        }
    }

    fun isBuiltInRainAvailable(): Boolean = ambientMixer.hasBuiltInRain()

    fun isTrackFileAvailable(track: AmbientTrack): Boolean {
        return if (track.isBuiltIn) {
            ambientMixer.hasBuiltInRain()
        } else {
            ambientStorage.fileExists(track.filePath)
        }
    }

    fun clearAmbientError() {
        _ambientError.value = null
    }

    fun setSyncWithTimer(enabled: Boolean) {
        syncWithTimer = enabled
        scope.launch {
            preferencesRepository.setSyncWithTimer(enabled)
        }
        applySyncGate(latestTimerStatus)
    }

    fun setAmbientEnabled(trackId: String, enabled: Boolean) {
        ambientMixer.setTrackEnabled(trackId, enabled)
        scope.launch {
            preferencesRepository.setAmbientEnabled(trackId, enabled)
        }
    }

    fun setAmbientVolume(trackId: String, volume: Float) {
        ambientMixer.setTrackVolume(trackId, volume)
        scope.launch {
            preferencesRepository.setAmbientVolume(trackId, volume)
        }
    }

    fun importAmbientTrack(uri: Uri) {
        _ambientError.value = null
        scope.launch {
            val result = ambientStorage.importAudio(uri)
            result.onSuccess { track ->
                preferencesRepository.addCustomAmbientTrack(track)
                val updatedTracks = preferencesRepository.settings.first().ambientTracks
                ambientMixer.applyTracks(updatedTracks)
                applySyncGate(latestTimerStatus)
            }.onFailure { err ->
                _ambientError.value = err.message ?: "Could not import audio file"
            }
        }
    }

    fun renameAmbientTrack(trackId: String, newTitle: String) {
        if (trackId == AmbientTrack.BUILTIN_RAIN_ID) return
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        scope.launch {
            preferencesRepository.renameCustomAmbientTrack(trackId, clean)
            val updatedTracks = preferencesRepository.settings.first().ambientTracks
            ambientMixer.applyTracks(updatedTracks)
        }
    }

    fun deleteAmbientTrack(trackId: String) {
        if (trackId == AmbientTrack.BUILTIN_RAIN_ID) return
        ambientMixer.removeTrack(trackId)
        scope.launch {
            val removed = preferencesRepository.removeCustomAmbientTrack(trackId)
            ambientStorage.deleteFile(removed?.filePath)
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
