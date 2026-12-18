package com.plainsuite.plaintimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun PlainSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PlainTheme.colors
    val clamped = value.coerceIn(0f, 1f)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var widthPx by remember { mutableFloatStateOf(1f) }

    val trackColor = colors.border
    val activeColor = if (enabled) colors.primary else colors.mutedText

    fun updateFromX(x: Float) {
        if (!enabled || widthPx <= 0f) return
        val thumbRadius = 6.dp.value
        val usable = (widthPx - thumbRadius * 2f).coerceAtLeast(1f)
        val fraction = ((x - thumbRadius) / usable).coerceIn(0f, 1f)
        currentOnValueChange(fraction)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(enabled) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val trackHeight = 4.dp.toPx()
            val thumbRadius = 6.dp.toPx()
            val centerY = size.height / 2f
            val trackLeft = thumbRadius
            val trackWidth = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
            val thumbX = trackLeft + trackWidth * clamped
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            // Inactive track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(trackLeft, centerY - trackHeight / 2f),
                size = Size(trackWidth, trackHeight),
                cornerRadius = corner,
            )

            // Active track
            if (clamped > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(trackLeft, centerY - trackHeight / 2f),
                    size = Size(trackWidth * clamped, trackHeight),
                    cornerRadius = corner,
                )
            }

            // Flat circular thumb (zero shadow)
            drawCircle(
                color = activeColor,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
            )
        }
    }
}
