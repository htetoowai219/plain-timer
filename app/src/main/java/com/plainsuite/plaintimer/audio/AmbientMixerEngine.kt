package com.plainsuite.plaintimer.audio

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.util.Log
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class AmbientMixerEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val players = mutableMapOf<String, ExoPlayer>()
    private val tracksById = mutableMapOf<String, AmbientTrack>()

    private var masterGain: Float = 1f
    private var isAllowedToPlay: Boolean = true
    private var fadeJob: Job? = null

    @SuppressLint("DiscouragedApi")
    fun resolveBuiltInRainResId(): Int {
        return context.resources.getIdentifier(
            AmbientTrack.BUILTIN_RAIN_RAW_NAME,
            "raw",
            context.packageName,
        )
    }

    fun hasBuiltInRain(): Boolean = resolveBuiltInRainResId() != 0

    fun applyTracks(tracks: List<AmbientTrack>) {
        val incomingIds = tracks.mapTo(mutableSetOf()) { it.id }

        // Release players for removed tracks
        val removedIds = tracksById.keys.filterNot { it in incomingIds }
        removedIds.forEach { removeTrack(it) }

        tracks.forEach { track ->
            tracksById[track.id] = track.copy(volume = track.volume.coerceIn(0f, 1f))
            syncTrackPlayback(track.id)
        }
    }

    fun setTrackEnabled(trackId: String, enabled: Boolean) {
        val current = tracksById[trackId] ?: return
        tracksById[trackId] = current.copy(enabled = enabled)
        syncTrackPlayback(trackId)
    }

    fun setTrackVolume(trackId: String, volume: Float) {
        val current = tracksById[trackId] ?: return
        val clamped = volume.coerceIn(0f, 1f)
        tracksById[trackId] = current.copy(volume = clamped)
        players[trackId]?.volume = effectiveVolume(trackId)
    }

    fun removeTrack(trackId: String) {
        tracksById.remove(trackId)
        players.remove(trackId)?.let { player ->
            runCatching {
                player.stop()
                player.release()
            }
        }
    }

    fun setPlaybackActive(active: Boolean, fadeDurationMs: Long = 280L) {
        fadeJob?.cancel()
        if (active) {
            isAllowedToPlay = true
            tracksById.keys.forEach { syncTrackPlayback(it) }
            fadeMasterGain(from = masterGain, to = 1f, durationMs = fadeDurationMs)
        } else {
            fadeJob = scope.launch {
                val startGain = masterGain
                val steps = 10
                val stepDelay = (fadeDurationMs / steps).coerceAtLeast(10L)
                for (i in 1..steps) {
                    if (!isActive) return@launch
                    masterGain = startGain * (1f - i / steps.toFloat())
                    applyMasterGainToPlayers()
                    delay(stepDelay)
                }
                isAllowedToPlay = false
                masterGain = 0f
                players.values.forEach { it.pause() }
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
                applyMasterGainToPlayers()
                delay(stepDelay)
            }
            masterGain = to
            applyMasterGainToPlayers()
        }
    }

    private fun syncTrackPlayback(trackId: String) {
        val track = tracksById[trackId] ?: return
        val shouldPlay = track.enabled && isAllowedToPlay
        if (shouldPlay) {
            val player = players[trackId] ?: createPlayer(track)?.also { created ->
                players[trackId] = created
            } ?: return
            player.volume = effectiveVolume(trackId)
            if (!player.isPlaying) {
                player.prepare()
                player.play()
            }
        } else {
            players[trackId]?.pause()
        }
    }

    private fun applyMasterGainToPlayers() {
        players.forEach { (trackId, player) ->
            player.volume = effectiveVolume(trackId)
        }
    }

    private fun effectiveVolume(trackId: String): Float {
        val vol = tracksById[trackId]?.volume ?: AmbientTrack.DEFAULT_VOLUME
        return (vol * masterGain).coerceIn(0f, 1f)
    }

    private fun resolveTrackUri(track: AmbientTrack): Uri? {
        return if (track.isBuiltIn) {
            val resId = resolveBuiltInRainResId()
            if (resId == 0) {
                Log.w(TAG, "Built-in raw resource '${AmbientTrack.BUILTIN_RAIN_RAW_NAME}' not found in res/raw/")
                null
            } else {
                Uri.Builder()
                    .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                    .authority(context.packageName)
                    .appendPath(resId.toString())
                    .build()
            }
        } else {
            val path = track.filePath ?: return null
            val file = File(path)
            if (!file.exists() || !file.isFile) {
                Log.w(TAG, "Custom ambient audio file missing: $path")
                null
            } else {
                Uri.fromFile(file)
            }
        }
    }

    private fun createPlayer(track: AmbientTrack): ExoPlayer? {
        val uri = resolveTrackUri(track) ?: return null
        return runCatching {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            ExoPlayer.Builder(context)
                .setAudioAttributes(audioAttributes, false)
                .build()
                .apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            Log.w(TAG, "Ambient playback error for '${track.title}': ${error.message}")
                        }
                    })
                    setMediaItem(MediaItem.fromUri(uri))
                    volume = effectiveVolume(track.id)
                }
        }.onFailure { err ->
            Log.w(TAG, "Failed to create ExoPlayer for '${track.title}'", err)
        }.getOrNull()
    }

    fun release() {
        fadeJob?.cancel()
        players.values.forEach {
            runCatching { it.release() }
        }
        players.clear()
        tracksById.clear()
    }

    private companion object {
        const val TAG = "AmbientMixerEngine"
    }
}
