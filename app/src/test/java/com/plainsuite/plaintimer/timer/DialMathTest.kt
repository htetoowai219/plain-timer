package com.plainsuite.plaintimer.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialMathTest {

    @Test
    fun `pointToClockDegrees maps cardinal points clockwise from 12 o'clock`() {
        assertEquals(0f, DialMath.pointToClockDegrees(0f, -100f), 0.01f)   // 12 o'clock
        assertEquals(90f, DialMath.pointToClockDegrees(100f, 0f), 0.01f)   // 3 o'clock
        assertEquals(180f, DialMath.pointToClockDegrees(0f, 100f), 0.01f)  // 6 o'clock
        assertEquals(270f, DialMath.pointToClockDegrees(-100f, 0f), 0.01f) // 9 o'clock
    }

    @Test
    fun `shortestSignedDeltaDegrees crosses 12 o'clock seam smoothly`() {
        // Clockwise across 12 o'clock: 350 -> 10 = +20
        assertEquals(20f, DialMath.shortestSignedDeltaDegrees(350f, 10f), 0.01f)
        // Counter-clockwise across 12 o'clock: 10 -> 350 = -20
        assertEquals(-20f, DialMath.shortestSignedDeltaDegrees(10f, 350f), 0.01f)
        // Normal clockwise: 90 -> 120 = +30
        assertEquals(30f, DialMath.shortestSignedDeltaDegrees(90f, 120f), 0.01f)
        // Normal counter-clockwise: 120 -> 90 = -30
        assertEquals(-30f, DialMath.shortestSignedDeltaDegrees(120f, 90f), 0.01f)
    }

    @Test
    fun `multi-turn drag across 12 o'clock increments above 1 hour and clamps at 5m and 180m`() {
        // Start at 55 minutes (330 degrees), drag clockwise 350 -> 10 -> 30
        var total = DialMath.degreesFromSeconds(55 * 60f) // 330f
        total = DialMath.accumulateDegrees(total, DialMath.shortestSignedDeltaDegrees(330f, 350f)) // 350f
        total = DialMath.accumulateDegrees(total, DialMath.shortestSignedDeltaDegrees(350f, 10f))  // 370f
        total = DialMath.accumulateDegrees(total, DialMath.shortestSignedDeltaDegrees(10f, 30f))   // 390f
        assertEquals(65, DialMath.snapDegreesToMinutes(total))

        // Drag counter-clockwise back across 12 o'clock: 30 -> 10 -> 350 -> 330
        total = DialMath.accumulateDegrees(total, DialMath.shortestSignedDeltaDegrees(30f, 10f))
        total = DialMath.accumulateDegrees(total, DialMath.shortestSignedDeltaDegrees(10f, 350f))
        total = DialMath.accumulateDegrees(total, DialMath.shortestSignedDeltaDegrees(350f, 330f))
        assertEquals(55, DialMath.snapDegreesToMinutes(total))

        // Clamp minimum to 5 minutes (30 degrees)
        val clampedMin = DialMath.accumulateDegrees(40f, -90f)
        assertEquals(30f, clampedMin, 0.01f)
        assertEquals(5, DialMath.snapDegreesToMinutes(clampedMin))

        // Clamp maximum to 180 minutes (1080 degrees)
        val clampedMax = DialMath.accumulateDegrees(1050f, 90f)
        assertEquals(1080f, clampedMax, 0.01f)
        assertEquals(180, DialMath.snapDegreesToMinutes(clampedMax))
    }

    @Test
    fun `snapDegreesToMinutes snaps to nearest 5 minute step`() {
        assertEquals(20, DialMath.snapDegreesToMinutes(DialMath.degreesFromSeconds(22 * 60f)))
        assertEquals(25, DialMath.snapDegreesToMinutes(DialMath.degreesFromSeconds(23 * 60f)))
        assertEquals(60, DialMath.snapDegreesToMinutes(360f))
        assertEquals(65, DialMath.snapDegreesToMinutes(DialMath.degreesFromSeconds(63 * 60f)))
        assertEquals(120, DialMath.snapDegreesToMinutes(720f))
        assertEquals(180, DialMath.snapDegreesToMinutes(1080f))
    }

    @Test
    fun `computeArcState handles zero, exact modal time, full hour, and multi-hour overflow`() {
        val zero = DialMath.computeArcState(0f)
        assertFalse(zero.baseFullLap)
        assertEquals(0f, zero.activeSweepDegrees, 0.01f)
        assertEquals(0f, zero.handleClockDegrees, 0.01f)
        assertEquals(0, zero.overflowHours)

        // 00:27:30 = 1650s -> 165 degrees clockwise from 12 o'clock
        val exact = DialMath.computeArcState(27 * 60f + 30f)
        assertFalse(exact.baseFullLap)
        assertEquals(165f, exact.activeSweepDegrees, 0.01f)
        assertEquals(165f, exact.handleClockDegrees, 0.01f)
        assertEquals(0, exact.overflowHours)

        // 01:00:00 = full ring, dot at 12 o'clock, no overflow badge yet
        val oneHour = DialMath.computeArcState(3600f)
        assertFalse(oneHour.baseFullLap)
        assertEquals(360f, oneHour.activeSweepDegrees, 0.01f)
        assertEquals(0f, oneHour.handleClockDegrees, 0.01f)
        assertEquals(0, oneHour.overflowHours)

        // 01:15:00 = base full lap + 90 deg overflow + +1h badge
        val oneHourFifteen = DialMath.computeArcState(4500f)
        assertTrue(oneHourFifteen.baseFullLap)
        assertEquals(90f, oneHourFifteen.activeSweepDegrees, 0.01f)
        assertEquals(90f, oneHourFifteen.handleClockDegrees, 0.01f)
        assertEquals(1, oneHourFifteen.overflowHours)

        // 02:15:00 = base full lap + 90 deg overflow + +2h badge
        val twoHourFifteen = DialMath.computeArcState(8100f)
        assertTrue(twoHourFifteen.baseFullLap)
        assertEquals(90f, twoHourFifteen.activeSweepDegrees, 0.01f)
        assertEquals(90f, twoHourFifteen.handleClockDegrees, 0.01f)
        assertEquals(2, twoHourFifteen.overflowHours)

        // 03:00:00 = base full lap + 360 deg overflow + +2h badge, dot at 12 o'clock
        val threeHours = DialMath.computeArcState(10800f)
        assertTrue(threeHours.baseFullLap)
        assertEquals(360f, threeHours.activeSweepDegrees, 0.01f)
        assertEquals(0f, threeHours.handleClockDegrees, 0.01f)
        assertEquals(2, threeHours.overflowHours)
    }

    @Test
    fun `clockDegreesToUnitOffset positions 12 and 3 o'clock accurately`() {
        val (x12, y12) = DialMath.clockDegreesToUnitOffset(0f)
        assertEquals(0f, x12, 0.001f)
        assertEquals(-1f, y12, 0.001f)

        val (x3, y3) = DialMath.clockDegreesToUnitOffset(90f)
        assertEquals(1f, x3, 0.001f)
        assertEquals(0f, y3, 0.001f)
    }
}
