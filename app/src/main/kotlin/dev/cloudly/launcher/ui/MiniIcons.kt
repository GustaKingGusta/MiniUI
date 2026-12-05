package dev.cloudly.launcher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.unit.dp

object MiniIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx, cy - r)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        arcTo(r, r, 0f, false, true, cx, cy + r)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        arcTo(r, r, 0f, false, true, cx, cy - r)
        close()
    }

    private fun PathBuilder.ring(cx: Float, cy: Float, outer: Float, inner: Float) {
        circle(cx, cy, outer)
        circle(cx, cy, inner)
    }

    val Clock: ImageVector by lazy {
        icon("Clock") {
            addPath(
                pathData = PathData {
                    ring(12f, 12f, 9.5f, 7.8f)
                    moveTo(11.1f, 6.5f); lineTo(12.9f, 6.5f); lineTo(12.9f, 12.4f); lineTo(16.8f, 12.4f)
                    lineTo(16.8f, 14.1f); lineTo(11.1f, 14.1f); close()
                },
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            )
        }
    }

    val Folder: ImageVector by lazy {
        icon("Folder") {
            addPath(
                pathData = PathData {
                    moveTo(3f, 5.5f); lineTo(9.2f, 5.5f); lineTo(11.2f, 8f); lineTo(21f, 8f)
                    lineTo(21f, 19f); lineTo(3f, 19f); close()
                },
                fill = SolidColor(Color.Black),
            )
        }
    }

    val Palette: ImageVector by lazy {
        icon("Palette") {
            addPath(
                pathData = PathData {
                    ring(12f, 12f, 9.4f, 6.9f)
                    circle(15.4f, 8.6f, 1.35f)
                    circle(16.5f, 13.2f, 1.35f)
                    circle(12.6f, 17f, 1.35f)
                    moveTo(8.3f, 9.2f); arcTo(6.2f, 6.2f, 0f, false, false, 8.3f, 15.2f)
                    lineTo(10.4f, 15.2f); lineTo(11.6f, 12.2f); close()
                },
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            )
        }
    }

    val Alphabet: ImageVector by lazy {
        icon("Alphabet") {
            addPath(
                pathData = PathData {
                    moveTo(4f, 5.6f); lineTo(20f, 5.6f); lineTo(20f, 7.6f); lineTo(4f, 7.6f); close()
                    moveTo(4f, 11f); lineTo(15.5f, 11f); lineTo(15.5f, 13f); lineTo(4f, 13f); close()
                    moveTo(4f, 16.4f); lineTo(11.5f, 16.4f); lineTo(11.5f, 18.4f); lineTo(4f, 18.4f); close()
                },
                fill = SolidColor(Color.Black),
            )
        }
    }

    val Calculator: ImageVector by lazy {
        icon("Calculator") {
            addPath(
                pathData = PathData {
                    moveTo(5.5f, 2.5f); lineTo(18.5f, 2.5f); lineTo(18.5f, 21.5f); lineTo(5.5f, 21.5f); close()
                    moveTo(7.6f, 4.8f); lineTo(7.6f, 8.8f); lineTo(16.4f, 8.8f); lineTo(16.4f, 4.8f); close()
                    circle(9f, 12.4f, 1.15f)
                    circle(12f, 12.4f, 1.15f)
                    circle(15f, 12.4f, 1.15f)
                    circle(9f, 15.6f, 1.15f)
                    circle(12f, 15.6f, 1.15f)
                    circle(15f, 15.6f, 1.15f)
                    circle(9f, 18.8f, 1.15f)
                    circle(12f, 18.8f, 1.15f)
                    circle(15f, 18.8f, 1.15f)
                },
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            )
        }
    }

    val Wallpaper: ImageVector by lazy {
        icon("Wallpaper") {
            addPath(
                pathData = PathData {
                    ring(12f, 12f, 9.4f, 7.6f)
                    circle(9.2f, 9.4f, 1.6f)
                    moveTo(6.4f, 17.2f); lineTo(11f, 12.2f); lineTo(14.2f, 15.6f); lineTo(16.4f, 13.6f)
                    lineTo(18.6f, 17.2f); close()
                },
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            )
        }
    }
}
