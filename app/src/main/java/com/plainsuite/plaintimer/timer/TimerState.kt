package com.plainsuite.plaintimer.timer

enum class TimerPhase {
    Focus,
    Break,
}

enum class TimerStatus {
    Idle,
    Running,
    Paused,
    PausedByFlipUp,
    Completed,
}

data class TimerSnapshot(
    val totalDurationSeconds: Int = 25 * 60,
    val remainingMillis: Long = 25 * 60 * 1000L,
    val status: TimerStatus = TimerStatus.Idle,
    val phase: TimerPhase = TimerPhase.Focus,
    val hasStartedOnce: Boolean = false,
) {
    val progress: Float
        get() {
            val totalMs = totalDurationSeconds.coerceAtLeast(1) * 1000L
            return (remainingMillis.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        }
}
