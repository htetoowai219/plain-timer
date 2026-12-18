package com.plainsuite.plaintimer.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object PlainIcons {
    private val StrokeBrush = SolidColor(Color.Black)
    private const val STROKE_WIDTH = 1.5f

    private fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        pathData: PathBuilder.() -> Unit,
    ) {
        path(
            fill = null,
            fillAlpha = 1.0f,
            stroke = StrokeBrush,
            strokeAlpha = 1.0f,
            strokeLineWidth = STROKE_WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            strokeLineMiter = 4.0f,
            pathFillType = PathFillType.NonZero,
            pathBuilder = pathData,
        )
    }

    private fun PathBuilder.circlePath(cx: Float, cy: Float, r: Float) {
        moveTo(cx, cy - r)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx, cy + r)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx, cy - r)
        close()
    }

    val Sun: ImageVector by lazy {
        strokeIcon("PlainSun") {
            strokePath {
                circlePath(12f, 12f, 4f)
                moveTo(12f, 2f); verticalLineTo(4f)
                moveTo(12f, 20f); verticalLineTo(22f)
                moveTo(4.93f, 4.93f); lineToRelative(1.41f, 1.41f)
                moveTo(17.66f, 17.66f); lineToRelative(1.41f, 1.41f)
                moveTo(2f, 12f); horizontalLineTo(4f)
                moveTo(20f, 12f); horizontalLineTo(22f)
                moveTo(6.34f, 17.66f); lineToRelative(-1.41f, 1.41f)
                moveTo(19.07f, 4.93f); lineToRelative(-1.41f, 1.41f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("PlainMoon") {
            strokePath {
                moveTo(12f, 3f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 3f)
                close()
            }
        }
    }

    val FocusTab: ImageVector by lazy {
        strokeIcon("PlainFocusTab") {
            strokePath {
                circlePath(12f, 12f, 9f)
                circlePath(12f, 12f, 3f)
            }
        }
    }

    val AudioTab: ImageVector by lazy {
        strokeIcon("PlainAudioTab") {
            strokePath {
                moveTo(4f, 10f); verticalLineTo(14f)
                moveTo(8f, 7f); verticalLineTo(17f)
                moveTo(12f, 4f); verticalLineTo(20f)
                moveTo(16f, 7f); verticalLineTo(17f)
                moveTo(20f, 10f); verticalLineTo(14f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("PlainClose") {
            strokePath {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        strokeIcon("PlainAlertTriangle") {
            strokePath {
                moveTo(10.29f, 3.86f)
                lineTo(1.82f, 18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.53f, 21f)
                horizontalLineTo(20.47f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 22.18f, 18f)
                lineTo(13.71f, 3.86f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.29f, 3.86f)
                close()
                moveTo(12f, 9f); verticalLineTo(13f)
                moveTo(12f, 17f); horizontalLineToRelative(0.01f)
            }
        }
    }

    val Rain: ImageVector by lazy {
        strokeIcon("PlainRain") {
            strokePath {
                moveTo(16f, 13f); verticalLineTo(17f)
                moveTo(8f, 13f); verticalLineTo(17f)
                moveTo(12f, 15f); verticalLineTo(19f)
                moveTo(20f, 16.58f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18f, 7f)
                horizontalLineToRelative(-1.26f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 4f, 15.25f)
            }
        }
    }

    val BrownNoise: ImageVector by lazy {
        strokeIcon("PlainBrownNoise") {
            strokePath {
                moveTo(2f, 12f); horizontalLineTo(4f)
                moveTo(7f, 8f); verticalLineTo(16f)
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(17f, 9f); verticalLineTo(15f)
                moveTo(20f, 12f); horizontalLineTo(22f)
            }
        }
    }

    val Cafe: ImageVector by lazy {
        strokeIcon("PlainCafe") {
            strokePath {
                moveTo(17f, 8f)
                horizontalLineToRelative(1f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 16f)
                horizontalLineToRelative(-1f)
                moveTo(3f, 8f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13f, 21f)
                horizontalLineTo(7f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 17f)
                close()
                moveTo(6f, 2f); verticalLineTo(4f)
                moveTo(10f, 2f); verticalLineTo(4f)
                moveTo(14f, 2f); verticalLineTo(4f)
            }
        }
    }

    val Wind: ImageVector by lazy {
        strokeIcon("PlainWind") {
            strokePath {
                moveTo(17.7f, 7.7f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19.5f, 12f)
                horizontalLineTo(2f)
                moveTo(9.6f, 4.6f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11f, 8f)
                horizontalLineTo(2f)
                moveTo(12.6f, 19.4f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 14f, 16f)
                horizontalLineTo(2f)
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        strokeIcon("PlainSkipPrevious") {
            strokePath {
                moveTo(19f, 20f); lineTo(9f, 12f); lineTo(19f, 4f); close()
                moveTo(5f, 19f); verticalLineTo(5f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        strokeIcon("PlainPause") {
            strokePath {
                moveTo(6f, 4f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(6f); close()
                moveTo(14f, 4f); horizontalLineTo(18f); verticalLineTo(20f); horizontalLineTo(14f); close()
            }
        }
    }

    val Play: ImageVector by lazy {
        strokeIcon("PlainPlay") {
            strokePath {
                moveTo(6f, 4f); lineTo(20f, 12f); lineTo(6f, 20f); close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        strokeIcon("PlainSkipNext") {
            strokePath {
                moveTo(5f, 4f); lineTo(15f, 12f); lineTo(5f, 20f); close()
                moveTo(19f, 5f); verticalLineTo(19f)
            }
        }
    }

    val Volume: ImageVector by lazy {
        strokeIcon("PlainVolume") {
            strokePath {
                moveTo(11f, 5f); lineTo(6f, 9f); lineTo(2f, 9f); verticalLineTo(15f); lineTo(6f, 15f); lineTo(11f, 19f); close()
                moveTo(15.54f, 8.46f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.54f, 15.53f)
            }
        }
    }
}
