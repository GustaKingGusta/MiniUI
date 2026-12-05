package dev.cloudly.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.cloudly.launcher.settings.ButtonStyle

@Composable
fun LauncherButton(
    style: ButtonStyle,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (style == ButtonStyle.HIDDEN) return
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .pointerInput(style) {
                detectTapGestures(onTap = { onOpenDrawer() })
            },
        contentAlignment = Alignment.Center,
    ) {
        when (style) {
            ButtonStyle.RING -> Canvas(Modifier.size(18.dp)) {
                drawCircle(
                    color = Color.White,
                    radius = size.minDimension / 2f - 1.dp.toPx(),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }
            ButtonStyle.HIDDEN -> Unit
        }
    }
}
