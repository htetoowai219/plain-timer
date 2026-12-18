package com.plainsuite.plaintimer.ui.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plaintimer.audio.AmbientChannel
import com.plainsuite.plaintimer.audio.DualTrackAudioController
import com.plainsuite.plaintimer.audio.YouTubePlayerState
import com.plainsuite.plaintimer.data.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AmbientCardUi(
    val channel: AmbientChannel,
    val enabled: Boolean,
    val volume: Float,
)

data class AudioUiState(
    val syncWithTimer: Boolean = true,
    val ambientCards: List<AmbientCardUi> = AmbientChannel.entries.map { ch ->
        AmbientCardUi(
            channel = ch,
            enabled = ch == AmbientChannel.RAIN,
            volume = when (ch) {
                AmbientChannel.RAIN -> 0.65f
                AmbientChannel.BROWN_NOISE -> 0.40f
                AmbientChannel.CAFE -> 0.30f
                AmbientChannel.WIND -> 0.50f
            },
        )
    },
    val youtube: YouTubePlayerState = YouTubePlayerState(),
)

class AudioViewModel(
    preferencesRepository: PreferencesRepository,
    private val audioController: DualTrackAudioController,
) : ViewModel() {

    val uiState: StateFlow<AudioUiState> = combine(
        preferencesRepository.settings,
        audioController.youtubeState,
    ) { settings, yt ->
        AudioUiState(
            syncWithTimer = settings.syncWithTimer,
            ambientCards = AmbientChannel.entries.map { ch ->
                AmbientCardUi(
                    channel = ch,
                    enabled = settings.ambientEnabled[ch] ?: false,
                    volume = settings.ambientVolumes[ch] ?: 0.5f,
                )
            },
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

    fun toggleAmbientChannel(channel: AmbientChannel) {
        val current = uiState.value.ambientCards.firstOrNull { it.channel == channel }?.enabled ?: false
        audioController.setAmbientEnabled(channel, !current)
    }

    fun setAmbientVolume(channel: AmbientChannel, volume: Float) {
        audioController.setAmbientVolume(channel, volume)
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
