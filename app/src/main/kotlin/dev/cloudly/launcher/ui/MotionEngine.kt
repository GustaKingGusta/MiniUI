package dev.cloudly.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.orionGamerStretch(
    enabled: Boolean = true,
    maxStretch: Float = 0.12f,
): Modifier = composed {
    var origin by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    val press = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                origin = Offset(
                    (down.position.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                    (down.position.y / size.height.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                )
                drag = Offset.Zero
                scope.launch { press.animateTo(1f, spring(stiffness = Spring.StiffnessHigh)) }
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    drag = change.position - down.position
                }
                drag = Offset.Zero
                scope.launch {
                    press.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
            }
        }
        .graphicsLayer {
            transformOrigin = TransformOrigin(origin.x, origin.y)
            val stretch = maxStretch * press.value
            val sx = if (size.width > 0) (drag.x / size.width).coerceIn(-1f, 1f) else 0f
            val sy = if (size.height > 0) (drag.y / size.height).coerceIn(-1f, 1f) else 0f
            val ax = abs(sx)
            val ay = abs(sy)
            scaleX = 1f + stretch * (ax - ay * 0.5f)
            scaleY = 1f + stretch * (ay - ax * 0.5f)
        }
}

fun Modifier.chromaticBorderSweep(
    active: Boolean,
    colors: List<Color> = listOf(
        Color(0xFF6EE7B7),
        Color(0xFF8BE9F2),
        Color(0xFFD0BCFF),
        Color(0xFF6EE7B7),
    ),
    cornerRadius: Dp = 28.dp,
    strokeWidth: Dp = 1.5f.dp,
): Modifier = composed {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            while (true) {
                angle.animateTo(angle.value + 360f, tween(1600, easing = LinearEasing))
                angle.snapTo(angle.value % 360f)
            }
        } else {
            angle.snapTo(0f)
        }
    }
    this.drawWithContent {
        drawContent()
        val value = angle.value
        if (!active && value == 0f) return@drawWithContent
        val radians = Math.toRadians(value.toDouble())
        val center = Offset(
            size.width / 2f + cos(radians).toFloat() * size.width / 2f,
            size.height / 2f + sin(radians).toFloat() * size.height / 2f,
        )
        drawRoundRect(
            brush = Brush.sweepGradient(colors, center = center),
            cornerRadius = CornerRadius(cornerRadius.toPx()),
            style = Stroke(width = strokeWidth.toPx()),
        )
    }
}

@Composable
fun LauncherChoiceShockwave(
    trigger: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    onBoost: () -> Unit = {},
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            onBoost()
            progress.snapTo(0f)
            progress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
            progress.snapTo(0f)
        }
    }
    Canvas(modifier) {
        val value = progress.value
        if (value <= 0f || value >= 1f) return@Canvas
        val radius = size.minDimension * 0.55f * value
        drawCircle(
            color = color.copy(alpha = (1f - value) * 0.55f),
            radius = radius,
            style = Stroke(width = (1f + (1f - value) * 5f).dp.toPx()),
        )
        drawCircle(
            color = color.copy(alpha = (1f - value) * 0.3f),
            radius = radius * 0.7f,
            style = Stroke(width = (1f + (1f - value) * 3f).dp.toPx()),
        )
    }
}
