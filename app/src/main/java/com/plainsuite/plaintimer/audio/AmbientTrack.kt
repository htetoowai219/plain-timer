package com.plainsuite.plaintimer.audio

data class AmbientTrack(
    val id: String,
    val title: String,
    val isBuiltIn: Boolean = false,
    val filePath: String? = null,
    val enabled: Boolean = false,
    val volume: Float = DEFAULT_VOLUME,
    val isMissing: Boolean = false,
) {
    companion object {
        const val BUILTIN_RAIN_ID = "builtin_rain"
        const val BUILTIN_RAIN_RAW_NAME = "ambient_rain"
        const val DEFAULT_RAIN_VOLUME = 0.65f
        const val DEFAULT_VOLUME = 0.50f

        fun builtInRain(
            enabled: Boolean = true,
            volume: Float = DEFAULT_RAIN_VOLUME,
            isMissing: Boolean = false,
        ) = AmbientTrack(
            id = BUILTIN_RAIN_ID,
            title = "Rain",
            isBuiltIn = true,
            filePath = null,
            enabled = enabled,
            volume = volume.coerceIn(0f, 1f),
            isMissing = isMissing,
        )
    }
}
