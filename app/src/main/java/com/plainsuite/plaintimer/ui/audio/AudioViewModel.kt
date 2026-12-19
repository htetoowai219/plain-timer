package com.plainsuite.plaintimer.ui.audio

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plaintimer.audio.AmbientTrack
import com.plainsuite.plaintimer.audio.DualTrackAudioController
import com.plainsuite.plaintimer.audio.YouTubePlayerState
import com.plainsuite.plaintimer.data.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AudioUiState(
    val syncWithTimer: Boolean = true,
    val ambientTracks: List<AmbientTrack> = listOf(AmbientTrack.builtInRain()),
    val ambientError: String? = null,
    val youtube: YouTubePlayerState = YouTubePlayerState(),
)

class AudioViewModel(
    preferencesRepository: PreferencesRepository,
    private val audioController: DualTrackAudioController,
) : ViewModel() {

    val uiState: StateFlow<AudioUiState> = combine(
        preferencesRepository.settings,
        audioController.youtubeState,
        audioController.ambientError,
    ) { settings, yt, ambientErr ->
        val tracks = settings.ambientTracks.map { track ->
            track.copy(isMissing = !audioController.isTrackFileAvailable(track))
        }
        AudioUiState(
            syncWithTimer = settings.syncWithTimer,
            ambientTracks = tracks,
            ambientError = ambientErr,
            youtube = yt,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AudioUiState(),
    )

    fun toggleSyncWithTimer(enabled: Boolean) {
        audioController.setSyncWithTimer(enabled)
    }

    fun toggleAmbientTrack(trackId: String) {
        val current = uiState.value.ambientTracks.firstOrNull { it.id == trackId }?.enabled ?: false
        audioController.setAmbientEnabled(trackId, !current)
    }

    fun setAmbientVolume(trackId: String, volume: Float) {
        audioController.setAmbientVolume(trackId, volume)
    }

    fun importAmbientTrack(uri: Uri) {
        audioController.importAmbientTrack(uri)
    }

    fun renameAmbientTrack(trackId: String, newTitle: String) {
        audioController.renameAmbientTrack(trackId, newTitle)
    }

    fun deleteAmbientTrack(trackId: String) {
        audioController.deleteAmbientTrack(trackId)
    }

    fun clearAmbientError() {
        audioController.clearAmbientError()
    }

    fun updateYoutubeUrl(url: String) {
        audioController.updateYoutubeUrlInput(url)
    }

    fun loadYoutubeUrl() {
        audioController.loadYoutubeUrl(uiState.value.youtube.urlInput)
    }

    fun toggleYoutubePlayPause() {
        audioController.toggleYoutubePlayPause()
    }

    fun nextYoutubeTrack() {
        audioController.nextYoutubeTrack()
    }

    fun previousYoutubeTrack() {
        audioController.previousYoutubeTrack()
    }

    fun setYoutubeVolume(volume: Float) {
        audioController.setYoutubeVolume(volume)
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val audioController: DualTrackAudioController,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AudioViewModel(preferencesRepository, audioController) as T
        }
    }
}
