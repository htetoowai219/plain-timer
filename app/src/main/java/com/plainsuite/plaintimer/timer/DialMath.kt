package com.plainsuite.plaintimer.timer

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class DialArcState(
    val totalDegrees: Float,
    val baseFullLap: Boolean,
    val activeSweepDegrees: Float,
    val handleClockDegrees: Float,
    val overflowHours: Int,
)

object DialMath {
    const val SECONDS_PER_TURN = 3600f
    const val MINUTES_PER_TURN = 60f
    const val DEGREES_PER_TURN = 360f

    const val MIN_DRAG_MINUTES = 5
    const val MAX_DRAG_MINUTES = 180
    const val SNAP_STEP_MINUTES = 5

    const val MIN_DRAG_SECONDS = MIN_DRAG_MINUTES * 60
    const val MAX_DURATION_SECONDS = MAX_DRAG_MINUTES * 60

    const val MIN_DRAG_DEGREES = (MIN_DRAG_MINUTES / MINUTES_PER_TURN) * DEGREES_PER_TURN // 30f
    const val MAX_DRAG_DEGREES = (MAX_DRAG_MINUTES / MINUTES_PER_TURN) * DEGREES_PER_TURN // 1080f

    /**
     * Converts touch coordinates relative to ring center into clockwise degrees from 12 o'clock
     * in range [0f, 360f).
     */
    fun pointToClockDegrees(dx: Float, dy: Float): Float {
        val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val shifted = rawDeg + 90f
        return ((shifted % DEGREES_PER_TURN) + DEGREES_PER_TURN) % DEGREES_PER_TURN
    }

    /**
     * Computes shortest signed delta from [previousDegrees] to [currentDegrees] in (-180f, 180f].
     * Handles crossing the 12 o'clock (0° / 360°) seam smoothly in both directions.
     */
    fun shortestSignedDeltaDegrees(previousDegrees: Float, currentDegrees: Float): Float {
        var delta = currentDegrees - previousDegrees
        while (delta > 180f) delta -= DEGREES_PER_TURN
        while (delta <= -180f) delta += DEGREES_PER_TURN
        return delta
    }

    /**
     * Accumulates a drag delta onto [currentTotalDegrees], clamped cleanly to [5 min .. 180 min].
     */
    fun accumulateDegrees(currentTotalDegrees: Float, deltaDegrees: Float): Float {
        return (currentTotalDegrees + deltaDegrees).coerceIn(MIN_DRAG_DEGREES, MAX_DRAG_DEGREES)
    }

    /**
     * Converts continuous cumulative degrees (1 turn = 60 min) to seconds.
     */
    fun secondsFromDegrees(totalDegrees: Float): Float {
        return (totalDegrees / DEGREES_PER_TURN) * SECONDS_PER_TURN
    }

    /**
     * Converts duration seconds to continuous cumulative degrees (1 turn = 60 min).
     */
    fun degreesFromSeconds(seconds: Float): Float {
        return (seconds.coerceAtLeast(0f) / SECONDS_PER_TURN) * DEGREES_PER_TURN
    }

    /**
     * Snaps continuous cumulative degrees to the nearest 5-minute increment within [5..180] min.
     */
    fun snapDegreesToMinutes(totalDegrees: Float): Int {
        val rawMinutes = (totalDegrees.coerceIn(MIN_DRAG_DEGREES, MAX_DRAG_DEGREES) / DEGREES_PER_TURN) * MINUTES_PER_TURN
        val snapped = (rawMinutes / SNAP_STEP_MINUTES).roundToInt() * SNAP_STEP_MINUTES
        return snapped.coerceIn(MIN_DRAG_MINUTES, MAX_DRAG_MINUTES)
    }

    /**
     * Computes visual arc & handle state for any remaining duration in seconds.
     *
     * Examples:
     * - 0s       -> no arc, dot at 0° (12 o'clock), overflowHours = 0
     * - 1500s    -> 150° arc, dot at 150°, overflowHours = 0 (25m)
     * - 1650s    -> 165° arc, dot at 165°, overflowHours = 0 (27m30s)
     * - 3600s    -> full 360° arc, dot at 0° (12 o'clock), overflowHours = 0 (1h)
     * - 4500s    -> base full lap + 90° overflow arc, dot at 90°, overflowHours = 1 (1h15m)
     * - 7200s    -> base full lap + 360° overflow arc, dot at 0°, overflowHours = 1 (2h)
     * - 8100s    -> base full lap + 90° overflow arc, dot at 90°, overflowHours = 2 (2h15m)
     * - 10800s   -> base full lap + 360° overflow arc, dot at 0°, overflowHours = 2 (3h)
     */
    fun computeArcState(displaySeconds: Float): DialArcState {
        val clampedSeconds = displaySeconds.coerceIn(0f, MAX_DURATION_SECONDS.toFloat())
        val totalDegrees = degreesFromSeconds(clampedSeconds)

        if (clampedSeconds <= 0f) {
            return DialArcState(
                totalDegrees = 0f,
                baseFullLap = false,
                activeSweepDegrees = 0f,
                handleClockDegrees = 0f,
                overflowHours = 0,
            )
        }

        if (clampedSeconds <= SECONDS_PER_TURN) {
            val sweep = totalDegrees.coerceIn(0f, DEGREES_PER_TURN)
            val handleDeg = if (sweep >= DEGREES_PER_TURN) 0f else sweep
            return DialArcState(
                totalDegrees = totalDegrees,
                baseFullLap = false,
                activeSweepDegrees = sweep,
                handleClockDegrees = handleDeg,
                overflowHours = 0,
            )
        }

        val completedFullHours = ((clampedSeconds - 0.001f) / SECONDS_PER_TURN).toInt().coerceAtLeast(1)
        val remainderDegrees = totalDegrees - (completedFullHours * DEGREES_PER_TURN)
        val overflowSweep = remainderDegrees.coerceIn(0f, DEGREES_PER_TURN)
        val handleDeg = if (overflowSweep >= DEGREES_PER_TURN) 0f else overflowSweep

        return DialArcState(
            totalDegrees = totalDegrees,
            baseFullLap = true,
            activeSweepDegrees = overflowSweep,
            handleClockDegrees = handleDeg,
            overflowHours = completedFullHours,
        )
    }

    /**
     * Converts clockwise degrees from 12 o'clock to Cartesian unit coordinates (x, y)
     * where (0, -1) is 12 o'clock and (1, 0) is 3 o'clock.
     */
    fun clockDegreesToUnitOffset(clockDegrees: Float): Pair<Float, Float> {
        val radians = Math.toRadians((clockDegrees - 90f).toDouble())
        return cos(radians).toFloat() to sin(radians).toFloat()
    }
}
