package com.greeac.remote.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object FluentAcIcons {

    private fun buildIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private fun ImageVector.Builder.fluentStroke(
        strokeWidth: Float = 1.75f,
        pathBuilder: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = pathBuilder
        )
    }

    val Power: ImageVector by lazy {
        buildIcon("Power") {
            fluentStroke {
                moveTo(12f, 3f)
                lineTo(12f, 11f)
            }
            fluentStroke {
                moveTo(6.35f, 6.65f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17.65f, 6.65f)
            }
        }
    }

    val Snowflake: ImageVector by lazy {
        buildIcon("Snowflake") {
            fluentStroke {
                moveTo(12f, 3f); lineTo(12f, 21f)
                moveTo(4.2f, 7.5f); lineTo(19.8f, 16.5f)
                moveTo(19.8f, 7.5f); lineTo(4.2f, 16.5f)
                moveTo(9.5f, 5f); lineTo(12f, 7.2f); lineTo(14.5f, 5f)
                moveTo(9.5f, 19f); lineTo(12f, 16.8f); lineTo(14.5f, 19f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        buildIcon("Sun") {
            fluentStroke {
                moveTo(16f, 12f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8f, 12f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16f, 12f)
            }
            fluentStroke {
                moveTo(12f, 3f); lineTo(12f, 5.2f)
                moveTo(12f, 18.8f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5.2f, 12f)
                moveTo(18.8f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Drop: ImageVector by lazy {
        buildIcon("Drop") {
            fluentStroke {
                moveTo(12f, 3.2f)
                curveTo(12f, 3.2f, 6f, 10.2f, 6f, 14.5f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18f, 14.5f)
                curveTo(18f, 10.2f, 12f, 3.2f, 12f, 3.2f)
                close()
            }
        }
    }

    val Fan: ImageVector by lazy {
        buildIcon("Fan") {
            fluentStroke {
                moveTo(12f, 12f)
                curveTo(12f, 7.5f, 15.8f, 4f, 16.5f, 7.5f)
                curveTo(17f, 10f, 14.5f, 12f, 12f, 12f)
                curveTo(16.5f, 12f, 20f, 15.8f, 16.5f, 16.5f)
                curveTo(14f, 17f, 12f, 14.5f, 12f, 12f)
                curveTo(12f, 16.5f, 8.2f, 20f, 7.5f, 16.5f)
                curveTo(7f, 14f, 9.5f, 12f, 12f, 12f)
                curveTo(7.5f, 12f, 4f, 8.2f, 7.5f, 7.5f)
                curveTo(10f, 7f, 12f, 9.5f, 12f, 12f)
            }
        }
    }

    val AutoSpark: ImageVector by lazy {
        buildIcon("AutoSpark") {
            fluentStroke {
                moveTo(4.5f, 11.5f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 6.8f)
                moveTo(15f, 4.8f); lineTo(18f, 6.8f); lineTo(15.6f, 9.2f)
                moveTo(19.5f, 12.5f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.5f, 17.2f)
                moveTo(9f, 19.2f); lineTo(6f, 17.2f); lineTo(8.4f, 14.8f)
            }
        }
    }

    val SwingVertical: ImageVector by lazy {
        buildIcon("SwingVertical") {
            fluentStroke {
                moveTo(4f, 6f); lineTo(20f, 6f)
                moveTo(12f, 9f); lineTo(12f, 19f)
                moveTo(8.5f, 15.5f); lineTo(12f, 19f); lineTo(15.5f, 15.5f)
                moveTo(6f, 10f); lineTo(8f, 13.5f)
                moveTo(18f, 10f); lineTo(16f, 13.5f)
            }
        }
    }

    val TurboBolt: ImageVector by lazy {
        buildIcon("TurboBolt") {
            fluentStroke {
                moveTo(13.5f, 2.8f)
                lineTo(5.8f, 13f)
                lineTo(12f, 13f)
                lineTo(10.5f, 21.2f)
                lineTo(18.2f, 11f)
                lineTo(12f, 11f)
                close()
            }
        }
    }

    val MoonSleep: ImageVector by lazy {
        buildIcon("MoonSleep") {
            fluentStroke {
                moveTo(19f, 14.8f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10.2f, 5f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 19f, 14.8f)
                close()
            }
        }
    }

    val LightBulb: ImageVector by lazy {
        buildIcon("LightBulb") {
            fluentStroke {
                moveTo(9f, 18f); lineTo(15f, 18f)
                moveTo(10f, 21f); lineTo(14f, 21f)
                moveTo(8.5f, 14.8f)
                curveTo(7f, 13.5f, 6f, 11.7f, 6f, 9.6f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 9.6f)
                curveTo(18f, 11.7f, 17f, 13.5f, 15.5f, 14.8f)
                lineTo(15f, 16f)
                lineTo(9f, 16f)
                close()
            }
        }
    }

    val XFanWind: ImageVector by lazy {
        buildIcon("XFanWind") {
            fluentStroke {
                moveTo(3f, 8.5f); lineTo(15.5f, 8.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 13.8f, 4.2f)
                moveTo(3f, 12.5f); lineTo(18.5f, 12.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16.8f, 16.8f)
                moveTo(3f, 16.5f); lineTo(11f, 16.5f)
            }
        }
    }

    val LeafEcono: ImageVector by lazy {
        buildIcon("LeafEcono") {
            fluentStroke {
                moveTo(5f, 19f)
                curveTo(5f, 11f, 10f, 5f, 19.5f, 4.5f)
                curveTo(19.5f, 14f, 14f, 19f, 5f, 19f)
                close()
                moveTo(5f, 19f)
                lineTo(13.5f, 10.5f)
            }
        }
    }

    val IrWave: ImageVector by lazy {
        buildIcon("IrWave") {
            fluentStroke {
                moveTo(12f, 17f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 17f)
                moveTo(8.5f, 13.2f)
                curveTo(10.5f, 11.2f, 13.5f, 11.2f, 15.5f, 13.2f)
                moveTo(5.5f, 10f)
                curveTo(9.1f, 6.4f, 14.9f, 6.4f, 18.5f, 10f)
                moveTo(3f, 7f)
                curveTo(8f, 2.2f, 16f, 2.2f, 21f, 7f)
            }
        }
    }

    val TargetAim: ImageVector by lazy {
        buildIcon("TargetAim") {
            fluentStroke {
                moveTo(19f, 12f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5f, 12f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19f, 12f)
                moveTo(14.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 14.5f, 12f)
                moveTo(12f, 2.5f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(21.5f, 12f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        buildIcon("ChevronDown") {
            fluentStroke {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        buildIcon("Minus") {
            fluentStroke(strokeWidth = 2.0f) {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        buildIcon("Plus") {
            fluentStroke(strokeWidth = 2.0f) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Vibrate: ImageVector by lazy {
        buildIcon("Vibrate") {
            fluentStroke {
                moveTo(8.5f, 5f)
                lineTo(15.5f, 5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 6.5f)
                lineTo(17f, 17.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.5f, 19f)
                lineTo(8.5f, 19f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 17.5f)
                lineTo(7f, 6.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.5f, 5f)
                close()
                moveTo(4f, 8.5f); lineTo(4f, 15.5f)
                moveTo(20f, 8.5f); lineTo(20f, 15.5f)
            }
        }
    }

    val Warning: ImageVector by lazy {
        buildIcon("Warning") {
            fluentStroke {
                moveTo(12f, 3.5f)
                lineTo(21f, 19.5f)
                lineTo(3f, 19.5f)
                close()
                moveTo(12f, 9.5f); lineTo(12f, 14f)
                moveTo(12f, 16.8f); lineTo(12f, 17f)
            }
        }
    }

    val CodeTerminal: ImageVector by lazy {
        buildIcon("CodeTerminal") {
            fluentStroke {
                moveTo(4f, 6f)
                lineTo(20f, 6f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 21.5f, 7.5f)
                lineTo(21.5f, 16.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20f, 18f)
                lineTo(4f, 18f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2.5f, 16.5f)
                lineTo(2.5f, 7.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4f, 6f)
                close()
                moveTo(6.5f, 10f); lineTo(9.5f, 12f); lineTo(6.5f, 14f)
                moveTo(11.5f, 14f); lineTo(16.5f, 14f)
            }
        }
    }

    val TimerCycle: ImageVector by lazy {
        buildIcon("TimerCycle") {
            fluentStroke {
                moveTo(12f, 4f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4.4f, 14.5f)
                moveTo(4.2f, 11.2f); lineTo(4.4f, 14.5f); lineTo(7.5f, 13.6f)
                moveTo(12f, 8f); lineTo(12f, 12f); lineTo(15f, 13.8f)
            }
        }
    }

    val Play: ImageVector by lazy {
        buildIcon("Play") {
            fluentStroke {
                moveTo(7f, 5.2f)
                lineTo(19f, 12f)
                lineTo(7f, 18.8f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        buildIcon("Pause") {
            fluentStroke {
                moveTo(7f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(7f, 19f); close()
                moveTo(14f, 5f); lineTo(17f, 5f); lineTo(17f, 19f); lineTo(14f, 19f); close()
            }
        }
    }

    val StopSquare: ImageVector by lazy {
        buildIcon("StopSquare") {
            fluentStroke {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                lineTo(6.5f, 17.5f)
                close()
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        buildIcon("ShieldCheck") {
            fluentStroke {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 11.5f)
                curveTo(19f, 16f, 15.8f, 19.6f, 12f, 21f)
                curveTo(8.2f, 19.6f, 5f, 16f, 5f, 11.5f)
                lineTo(5f, 6f)
                close()
                moveTo(8.8f, 12.2f); lineTo(11f, 14.4f); lineTo(15.4f, 9.8f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        buildIcon("Trash") {
            fluentStroke {
                moveTo(4f, 6.5f); lineTo(20f, 6.5f)
                moveTo(9f, 6.5f); lineTo(9.8f, 4f); lineTo(14.2f, 4f); lineTo(15f, 6.5f)
                moveTo(6.5f, 6.5f); lineTo(7.4f, 19.2f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 8.9f, 20.5f)
                lineTo(15.1f, 20.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.6f, 19.2f)
                lineTo(17.5f, 6.5f)
                moveTo(10.2f, 10.5f); lineTo(10.2f, 16.5f)
                moveTo(13.8f, 10.5f); lineTo(13.8f, 16.5f)
            }
        }
    }

    val BookmarkPlus: ImageVector by lazy {
        buildIcon("BookmarkPlus") {
            fluentStroke {
                moveTo(6.5f, 4.5f)
                lineTo(17.5f, 4.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 6f)
                lineTo(19f, 20f)
                lineTo(12f, 16f)
                lineTo(5f, 20f)
                lineTo(5f, 6f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.5f, 4.5f)
                close()
                moveTo(12f, 8f); lineTo(12f, 12.6f)
                moveTo(9.7f, 10.3f); lineTo(14.3f, 10.3f)
            }
        }
    }

    val Thermometer: ImageVector by lazy {
        buildIcon("Thermometer") {
            fluentStroke {
                moveTo(10f, 5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14f, 5f)
                lineTo(14f, 13.3f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10f, 13.3f)
                close()
                moveTo(12f, 10.5f); lineTo(12f, 16.2f)
            }
        }
    }
}
