package com.plainsuite.plaintimer.audio

import androidx.annotation.RawRes
import com.plainsuite.plaintimer.R

enum class AmbientChannel(
    val key: String,
    val label: String,
    @RawRes val rawResId: Int,
) {
    RAIN("rain", "Rain", R.raw.ambient_rain),
    BROWN_NOISE("brown_noise", "Brown Noise", R.raw.ambient_brown_noise),
    CAFE("cafe", "Cafe", R.raw.ambient_cafe),
    WIND("wind", "Wind", R.raw.ambient_wind),
}
