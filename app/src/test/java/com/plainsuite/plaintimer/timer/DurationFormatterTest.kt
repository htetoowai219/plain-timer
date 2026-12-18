package com.plainsuite.plaintimer.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {

    @Test
    fun `formatClock formats hours minutes seconds with zero padding`() {
        assertEquals("00:25:00", DurationFormatter.formatClock(25 * 60 * 1000L))
        assertEquals("01:05:09", DurationFormatter.formatClock((3600 + 5 * 60 + 9) * 1000L))
        assertEquals("00:00:45", DurationFormatter.formatClock(45 * 1000L))
        assertEquals("00:00:00", DurationFormatter.formatClock(0L))
    }

    @Test
    fun `formatClock ceils partial seconds to prevent premature zero`() {
        assertEquals("00:00:01", DurationFormatter.formatClock(1L))
        assertEquals("00:00:01", DurationFormatter.formatClock(999L))
        assertEquals("00:25:00", DurationFormatter.formatClock(25 * 60 * 1000L - 100L))
    }

    @Test
    fun `formatPillLabel formats seconds under one minute and minutes cleanly`() {
        assertEquals("45 sec", DurationFormatter.formatPillLabel(45))
        assertEquals("25 min", DurationFormatter.formatPillLabel(25 * 60))
        assertEquals("90 min", DurationFormatter.formatPillLabel(90 * 60))
        assertEquals("1m 30s", DurationFormatter.formatPillLabel(90))
        assertEquals("1h 2m 5s", DurationFormatter.formatPillLabel(3600 + 120 + 5))
    }

    @Test
    fun `formatTrackTime formats compact mm ss and h mm ss`() {
        assertEquals("02:14", DurationFormatter.formatTrackTime(134_000L))
        assertEquals("04:38", DurationFormatter.formatTrackTime(278_000L))
        assertEquals("1:05:02", DurationFormatter.formatTrackTime((3600 + 300 + 2) * 1000L))
    }
}
