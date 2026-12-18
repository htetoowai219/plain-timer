package com.plainsuite.plaintimer.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerProgressTest {

    @Test
    fun `progress is clamped cleanly between zero and one`() {
        val full = TimerSnapshot(totalDurationSeconds = 1500, remainingMillis = 1_500_000L)
        assertEquals(1f, full.progress, 0.0001f)

        val half = TimerSnapshot(totalDurationSeconds = 1500, remainingMillis = 750_000L)
        assertEquals(0.5f, half.progress, 0.0001f)

        val empty = TimerSnapshot(totalDurationSeconds = 1500, remainingMillis = 0L)
        assertEquals(0f, empty.progress, 0.0001f)

        val over = TimerSnapshot(totalDurationSeconds = 10, remainingMillis = 20_000L)
        assertEquals(1f, over.progress, 0.0001f)

        val under = TimerSnapshot(totalDurationSeconds = 10, remainingMillis = -500L)
        assertEquals(0f, under.progress, 0.0001f)
    }
}
