package com.plainsuite.plaintimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun PlainLogoMark(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val foregroundColor = PlainTheme.colors.onBackground
    val primaryColor = PlainTheme.colors.primary

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Plain Timer" },
    ) {
        val unitScale = (this.size.minDimension / 100f) * 0.851f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = 34f * unitScale
        val strokeWidth = 4.5f * unitScale
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // Left/bottom neutral arc
        drawArc(
            color = foregroundColor,
            startAngle = 76f,
            sweepAngle = 178f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Top-right matcha arc
        drawArc(
            color = primaryColor,
            startAngle = -90f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Center pivot dot
        drawCircle(
            color = primaryColor,
            radius = 4.27f * unitScale,
            center = center,
        )
    }
}
