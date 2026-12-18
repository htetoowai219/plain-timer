package com.plainsuite.plaintimer.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class StartFeedbackPlayer(private val context: Context) {

    fun playFlipStartConfirmation() {
        runCatching {
            val vibrator = resolveVibrator() ?: return
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()) {
                VibrationEffect.createOneShot(140L, 255)
            } else {
                VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, attrs)
            }
        }
    }

    private fun resolveVibrator(): Vibrator? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            if (manager != null) {
                val defaultVibrator = manager.defaultVibrator
                if (defaultVibrator.hasVibrator()) return defaultVibrator
                for (id in manager.vibratorIds) {
                    val candidate = manager.getVibrator(id)
                    if (candidate.hasVibrator()) return candidate
                }
            }
        }
        @Suppress("DEPRECATION")
        return (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
            ?.takeIf { it.hasVibrator() }
    }
}
