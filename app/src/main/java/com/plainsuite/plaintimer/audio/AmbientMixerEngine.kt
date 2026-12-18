package com.plainsuite.plaintimer.audio

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AmbientMixerEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val players = mutableMapOf<AmbientChannel, ExoPlayer>()
    private val enabledState = AmbientChannel.entries.associateWith { it == AmbientChannel.RAIN }.toMutableMap()
    private val channelVolumes = AmbientChannel.entries.associateWith {
        when (it) {
            AmbientChannel.RAIN -> 0.65f
            AmbientChannel.BROWN_NOISE -> 0.40f
            AmbientChannel.CAFE -> 0.30f
            AmbientChannel.WIND -> 0.50f
        }
    }.toMutableMap()

    private var masterGain: Float = 1f
    private var isAllowedToPlay: Boolean = true
    private var fadeJob: Job? = null

    fun applyConfig(
        enabled: Map<AmbientChannel, Boolean>,
        volumes: Map<AmbientChannel, Float>,
    ) {
        AmbientChannel.entries.forEach { channel ->
            enabledState[channel] = enabled[channel] ?: false
            channelVolumes[channel] = (volumes[channel] ?: 0.5f).coerceIn(0f, 1f)
            syncChannelPlayback(channel)
        }
    }

    fun setChannelEnabled(channel: AmbientChannel, enabled: Boolean) {
        enabledState[channel] = enabled
        syncChannelPlayback(channel)
    }

    fun setChannelVolume(channel: AmbientChannel, volume: Float) {
        channelVolumes[channel] = volume.coerceIn(0f, 1f)
        players[channel]?.volume = effectiveVolume(channel)
    }

    fun setPlaybackActive(active: Boolean, fadeDurationMs: Long = 280L) {
        fadeJob?.cancel()
        if (active) {
            isAllowedToPlay = true
            AmbientChannel.entries.forEach { syncChannelPlayback(it) }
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

    private fun syncChannelPlayback(channel: AmbientChannel) {
        val shouldPlay = (enabledState[channel] == true) && isAllowedToPlay
        if (shouldPlay) {
            val player = players.getOrPut(channel) { createPlayer(channel) }
            player.volume = effectiveVolume(channel)
            if (!player.isPlaying) {
                player.prepare()
                player.play()
            }
        } else {
            players[channel]?.pause()
        }
    }

    private fun applyMasterGainToPlayers() {
        players.forEach { (channel, player) ->
            player.volume = effectiveVolume(channel)
        }
    }

    private fun effectiveVolume(channel: AmbientChannel): Float {
        return ((channelVolumes[channel] ?: 0.5f) * masterGain).coerceIn(0f, 1f)
    }

    private fun createPlayer(channel: AmbientChannel): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val uri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(channel.rawResId.toString())
            .build()

        return ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, false)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(uri))
                volume = effectiveVolume(channel)
            }
    }

    fun release() {
        fadeJob?.cancel()
        players.values.forEach { it.release() }
        players.clear()
    }
}
