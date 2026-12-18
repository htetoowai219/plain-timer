package com.plainsuite.plaintimer.audio

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class YouTubePlayerState(
    val urlInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val tracks: List<ResolvedAudioTrack> = emptyList(),
    val currentIndex: Int = 0,
    val currentTitle: String = "No playlist loaded",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val volume: Float = 0.45f,
) {
    val hasTracks: Boolean get() = tracks.isNotEmpty()
}

class YouTubeAudioEngine(
    context: Context,
    private val resolver: YouTubeStreamResolver = NewPipeYouTubeStreamResolver(),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    private val player = ExoPlayer.Builder(context)
        .setAudioAttributes(audioAttributes, false)
        .build()

    private val _state = MutableStateFlow(YouTubePlayerState())
    val state: StateFlow<YouTubePlayerState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var fadeJob: Job? = null
    private var masterGain: Float = 1f
    private var userWantsPlayback: Boolean = false
    private var allowSyncPlayback: Boolean = true

    init {
        player.volume = _state.value.volume
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                if (isPlaying) startPositionTicker() else stopPositionTicker()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.value = _state.value.copy(durationMs = dur)
                } else if (playbackState == Player.STATE_ENDED) {
                    val current = _state.value
                    if (current.tracks.size > 1 && current.currentIndex < current.tracks.lastIndex) {
                        selectTrack(current.currentIndex + 1, autoPlay = true)
                    } else {
                        userWantsPlayback = false
                        _state.value = current.copy(isPlaying = false, positionMs = current.durationMs)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                userWantsPlayback = false
                _state.value = _state.value.copy(
                    isLoading = false,
                    isPlaying = false,
                    errorMessage = error.message ?: "Playback error",
                )
            }
        })
    }

    fun updateUrlInput(url: String) {
        _state.value = _state.value.copy(urlInput = url, errorMessage = null)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = clamped)
        player.volume = (clamped * masterGain).coerceIn(0f, 1f)
    }

    fun loadUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Enter a YouTube or audio URL")
            return
        }
        _state.value = _state.value.copy(
            urlInput = trimmed,
            isLoading = true,
            errorMessage = null,
        )
        scope.launch {
            val result = resolver.loadPlaylistOrVideo(trimmed)
            result.onSuccess { playlist ->
                _state.value = _state.value.copy(
                    tracks = playlist.tracks,
                    currentIndex = 0,
                    currentTitle = playlist.tracks.first().title,
                    durationMs = playlist.tracks.first().durationMs,
                    positionMs = 0L,
                    isLoading = false,
                    errorMessage = null,
                )
                prepareTrack(0, autoPlay = allowSyncPlayback)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Unable to load playlist",
                )
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (!current.hasTracks) return
        if (player.isPlaying) {
            userWantsPlayback = false
            player.pause()
        } else {
            userWantsPlayback = true
            if (player.playbackState == Player.STATE_IDLE || player.currentMediaItem == null) {
                prepareTrack(current.currentIndex, autoPlay = true)
            } else {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.play()
            }
        }
    }

    fun nextTrack() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val nextIndex = (current.currentIndex + 1) % current.tracks.size
        selectTrack(nextIndex, autoPlay = true)
    }

    fun previousTrack() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val prevIndex = if (current.currentIndex - 1 < 0) current.tracks.lastIndex else current.currentIndex - 1
        selectTrack(prevIndex, autoPlay = true)
    }

    fun setPlaybackAllowedBySync(active: Boolean, fadeDurationMs: Long = 280L) {
        fadeJob?.cancel()
        allowSyncPlayback = active
        val current = _state.value
        if (!current.hasTracks) return

        if (active) {
            if (userWantsPlayback && !player.isPlaying) {
                player.volume = 0f
                if (player.playbackState == Player.STATE_IDLE || player.currentMediaItem == null) {
                    prepareTrack(current.currentIndex, autoPlay = true)
                } else {
                    player.play()
                }
            }
            fadeMasterGain(from = masterGain, to = 1f, durationMs = fadeDurationMs)
        } else {
            fadeJob = scope.launch {
                val startGain = masterGain
                val steps = 10
                val stepDelay = (fadeDurationMs / steps).coerceAtLeast(10L)
                for (i in 1..steps) {
                    if (!isActive) return@launch
                    masterGain = startGain * (1f - i / steps.toFloat())
                    player.volume = (_state.value.volume * masterGain).coerceIn(0f, 1f)
                    delay(stepDelay)
                }
                masterGain = 0f
                if (player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun selectTrack(index: Int, autoPlay: Boolean) {
        val tracks = _state.value.tracks
        if (index !in tracks.indices) return
        val track = tracks[index]
        _state.value = _state.value.copy(
            currentIndex = index,
            currentTitle = track.title,
            positionMs = 0L,
            durationMs = track.durationMs,
            errorMessage = null,
        )
        prepareTrack(index, autoPlay = autoPlay)
    }

    private fun prepareTrack(index: Int, autoPlay: Boolean) {
        val tracks = _state.value.tracks
        if (index !in tracks.indices) return
        val track = tracks[index]
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)

        scope.launch {
            val resolved = resolver.resolvePlayableStreamUrl(track)
            resolved.onSuccess { streamUrl ->
                val updatedTracks = _state.value.tracks.toMutableList()
                if (index in updatedTracks.indices) {
                    updatedTracks[index] = updatedTracks[index].copy(streamUrl = streamUrl)
                }
                _state.value = _state.value.copy(
                    tracks = updatedTracks,
                    isLoading = false,
                )
                player.setMediaItem(MediaItem.fromUri(streamUrl))
                player.prepare()
                player.volume = (_state.value.volume * masterGain).coerceIn(0f, 1f)
                if (autoPlay && allowSyncPlayback) {
                    userWantsPlayback = true
                    player.play()
                }
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    isPlaying = false,
                    errorMessage = err.message ?: "Failed to resolve audio stream",
                )
            }
        }
    }

    private fun fadeMasterGain(from: Float, to: Float, durationMs: Long) {
        fadeJob = scope.launch {
            val steps = 10
            val stepDelay = (durationMs / steps).coerceAtLeast(10L)
            for (i in 1..steps) {
                if (!isActive) return@launch
                masterGain = from + (to - from) * (i / steps.toFloat())
                player.volume = (_state.value.volume * masterGain).coerceIn(0f, 1f)
                delay(stepDelay)
            }
            masterGain = to
            player.volume = (_state.value.volume * masterGain).coerceIn(0f, 1f)
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                _state.value = _state.value.copy(positionMs = pos, durationMs = dur)
                delay(500L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    fun release() {
        fadeJob?.cancel()
        stopPositionTicker()
        player.release()
    }
}
