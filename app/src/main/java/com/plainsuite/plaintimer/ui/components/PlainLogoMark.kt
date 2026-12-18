package com.plainsuite.plaintimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.theme.PlainTheme

private val CardinalTickColor = Color(0xFF949C98)

@Composable
fun PlainLogoMark(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val trackColor = PlainTheme.colors.border
    val primaryColor = PlainTheme.colors.primary

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Plain Timer" },
    ) {
        val scale = this.size.minDimension / 120f
        fun px(v: Float): Float = v * scale

        val radius = px(34f)
        val center = Offset(px(60f), px(60f))
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // Track ring
        drawCircle(
            color = trackColor,
            radius = radius,
            center = center,
            style = Stroke(width = px(7f)),
        )

        // 270-degree matcha arc from 12 o'clock clockwise to 9 o'clock
        drawArc(
            color = primaryColor,
            startAngle = -90f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = px(7f), cap = StrokeCap.Round),
        )

        // Cardinal ticks
        val tickStroke = px(2f)
        drawLine(CardinalTickColor, Offset(px(60f), px(33.5f)), Offset(px(60f), px(37.5f)), tickStroke, StrokeCap.Round)
        drawLine(CardinalTickColor, Offset(px(86.5f), px(60f)), Offset(px(82.5f), px(60f)), tickStroke, StrokeCap.Round)
        drawLine(CardinalTickColor, Offset(px(60f), px(86.5f)), Offset(px(60f), px(82.5f)), tickStroke, StrokeCap.Round)
        drawLine(CardinalTickColor, Offset(px(33.5f), px(60f)), Offset(px(37.5f), px(60f)), tickStroke, StrokeCap.Round)

        // Hands
        val handStroke = px(2.8f)
        drawLine(primaryColor, center, Offset(px(60f), px(52.135f)), handStroke, StrokeCap.Round)
        drawLine(primaryColor, center, Offset(px(47.9f), px(60f)), handStroke, StrokeCap.Round)

        // Center pivot
        drawCircle(
            color = primaryColor,
            radius = px(2.1f),
            center = center,
        )
    }
}
