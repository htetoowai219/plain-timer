package com.plainsuite.plaintimer.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object PlainRadius {
    val sm = RoundedCornerShape(8.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(16.dp)
    val full = CircleShape
}

object PlainSpacing {
    val gutterXs = 4.dp
    val gutterSm = 8.dp
    val gutterMd = 16.dp
    val gutterLg = 24.dp
    val gutterXl = 32.dp
    val section = 48.dp
    val pageMargin = 24.dp
    val hairline = 1.dp
}

object PlainMotion {
    const val StateChangeMs = 120
    const val SurfaceEnterMs = 180
    const val SurfaceExitMs = 140

    val EaseOut = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    val SurfaceEnterEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val SurfaceExitEasing = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)
}
