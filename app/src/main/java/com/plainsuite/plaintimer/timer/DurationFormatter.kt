package com.plainsuite.plaintimer.timer

import kotlin.math.ceil

object DurationFormatter {

    fun formatClock(remainingMillis: Long): String {
        val safeMs = remainingMillis.coerceAtLeast(0L)
        val totalSeconds = ceil(safeMs / 1000.0).toLong().coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return "%02d:%02d:%02d".format(hours, minutes, seconds)
    }

    fun formatPillLabel(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(1)
        if (safe < 60) {
            return "$safe sec"
        }
        if (safe % 60 == 0) {
            return "${safe / 60} min"
        }
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            "${hours}h ${minutes}m ${seconds}s"
        } else {
            "${minutes}m ${seconds}s"
        }
    }

    fun formatTrackTime(positionMs: Long): String {
        val totalSec = (positionMs.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
