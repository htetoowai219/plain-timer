package com.plainsuite.plaintimer.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class StartFeedbackPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playFlipStartConfirmation() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        triggerHapticPulse()

        if (ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            playSoftChime()
        }
    }

    private fun triggerHapticPulse() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            }
        }
    }

    private fun playSoftChime() {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val durationMs = 110
                val sampleCount = (sampleRate * durationMs) / 1000
                val pcmData = ShortArray(sampleCount)
                val frequencyHz = 740.0
                val peakAmplitude = 0.22 * Short.MAX_VALUE

                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sampleRate
                    val envelope = 0.5 * (1.0 - cos((2.0 * PI * i) / (sampleCount - 1)))
                    val sample = sin(2.0 * PI * frequencyHz * t) * envelope * peakAmplitude
                    pcmData[i] = sample.roundToInt().toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcmData.size * 2)
                    .build()

                try {
                    track.write(pcmData, 0, pcmData.size)
                    track.play()
                    delay(160L)
                    track.stop()
                } finally {
                    track.release()
                }
            }
        }
    }
}
