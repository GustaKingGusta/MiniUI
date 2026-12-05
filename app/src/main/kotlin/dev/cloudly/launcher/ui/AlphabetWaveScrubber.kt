package dev.cloudly.launcher.ui

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.settings.AlphabetBubbleShape
import kotlinx.coroutines.delay
import kotlin.math.exp

@Stable
private class WaveScrubberState {
    var pointerY by mutableFloatStateOf(Float.NaN)
        internal set
    var heightPx by mutableFloatStateOf(0f)
        internal set
    var activeIndex by mutableIntStateOf(-1)
        internal set

    fun indexFor(y: Float, count: Int): Int {
        if (heightPx <= 0f || count <= 0) return -1
        return ((y / heightPx) * count).toInt().coerceIn(0, count - 1)
    }
}

@Composable
fun AlphabetWaveScrubber(
    chars: List<Char>,
    intensity: Float,
    hapticsEnabled: Boolean,
    hideAtRest: Boolean,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    bubbleColor: Color? = null,
    fontSizeSp: Float = 0f,
    fontWeight: Int = 700,
    bubbleSizeDp: Int = 48,
    bubbleShape: AlphabetBubbleShape = AlphabetBubbleShape.CIRCLE,
    onBoost: () -> Unit = {},
    onChar: (Char) -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val state = remember { WaveScrubberState() }
    var touching by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(!hideAtRest) }
    LaunchedEffect(touching, hideAtRest) {
        if (touching) {
            visible = true
        } else if (hideAtRest) {
            delay(1400)
            visible = false
        }
    }
    val alphabetAlpha by animateFloatAsState(if (visible) 1f else 0f, label = "alphabetAlpha")
    val resolvedBubble = bubbleColor ?: MaterialTheme.colorScheme.primaryContainer
    val bubbleText = if (resolvedBubble.luminance() > 0.5f) Color.Black else Color.White
    val slotHeightPx = if (chars.isEmpty()) 0f else state.heightPx / chars.size
    val dynamicFontSp = (slotHeightPx / (density.density * density.fontScale) * 0.5f)
        .coerceIn(9f, 13.5f)
    val resolvedFontSp = if (fontSizeSp > 0f) fontSizeSp else dynamicFontSp
    val labelStyle = TextStyle(
        color = textColor.copy(alpha = 0.94f),
        fontWeight = FontWeight(fontWeight.coerceIn(100, 900)),
        fontSize = resolvedFontSp.sp,
        shadow = Shadow(Color.Black.copy(alpha = 0.75f), Offset(0f, 2f), 10f),
    )
    val bubblePaint = remember {
        Paint().apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
    }

    Box(
        modifier
            .width(54.dp)
            .onSizeChanged { state.heightPx = it.height.toFloat() }
            .pointerInput(chars, hapticsEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touching = true
                    state.pointerY = down.position.y
                    onBoost()
                    notifyChar(state, chars, view, hapticsEnabled, onChar)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        onBoost()
                        state.pointerY = change.position.y
                        notifyChar(state, chars, view, hapticsEnabled, onChar)
                        change.consume()
                    }
                    state.pointerY = Float.NaN
                    state.activeIndex = -1
                    touching = false
                }
            }
    ) {
        if (hideAtRest && !visible) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp)
                    .width(3.dp)
                    .height(96.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
        }
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .width(28.dp)
                .fillMaxHeight()
                .graphicsLayer { alpha = alphabetAlpha },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            chars.forEachIndexed { index, char ->
                Text(
                    text = char.toString(),
                    style = labelStyle,
                    modifier = Modifier.graphicsLayer {
                        val pointer = state.pointerY
                        if (pointer.isNaN() || state.heightPx <= 0f) {
                            translationX = 0f
                            scaleX = 1f
                            scaleY = 1f
                        } else {
                            val centerY = state.heightPx * (index + 0.5f) / chars.size
                            val distance = pointer - centerY
                            val sigma = (state.heightPx / chars.size) * 2.4f
                            val influence =
                                if (sigma <= 0f) 0f
                                else exp(-(distance * distance) / (2f * sigma * sigma))
                            translationX = -32.dp.toPx() * intensity * influence
                            scaleX = 1f + 0.35f * influence
                            scaleY = 1f + 0.35f * influence
                        }
                    },
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = alphabetAlpha }
        ) {
            val pointer = state.pointerY
            if (pointer.isNaN()) return@Canvas
            val index = state.indexFor(pointer, chars.size)
            if (index < 0) return@Canvas
            val char = chars[index]
            val bubble = bubbleSizeDp.dp.toPx()
            val centerX = -32.dp.toPx()
            val centerY = pointer.coerceIn(bubble / 2f, size.height - bubble / 2f)
            when (bubbleShape) {
                AlphabetBubbleShape.CIRCLE -> drawCircle(
                    color = resolvedBubble,
                    radius = bubble / 2f,
                    center = Offset(centerX, centerY),
                )
                AlphabetBubbleShape.PILL -> {
                    val width = bubble * 1.2f
                    val height = bubble * 0.82f
                    drawRoundRect(
                        color = resolvedBubble,
                        topLeft = Offset(centerX - width / 2f, centerY - height / 2f),
                        size = androidx.compose.ui.geometry.Size(width, height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
                    )
                }
                AlphabetBubbleShape.SQUIRCLE -> {
                    val corner = bubble * 0.3f
                    drawRoundRect(
                        color = resolvedBubble,
                        topLeft = Offset(centerX - bubble / 2f, centerY - bubble / 2f),
                        size = androidx.compose.ui.geometry.Size(bubble, bubble),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner),
                    )
                }
            }
            bubblePaint.color = bubbleText.toArgb()
            bubblePaint.textSize = (bubble * 0.42f).coerceAtLeast(14.dp.toPx())
            drawContext.canvas.nativeCanvas.drawText(
                char.toString(),
                centerX,
                centerY + 7.dp.toPx(),
                bubblePaint,
            )
        }
    }
}

private fun notifyChar(
    state: WaveScrubberState,
    chars: List<Char>,
    view: View,
    hapticsEnabled: Boolean,
    onChar: (Char) -> Unit,
) {
    val index = state.indexFor(state.pointerY, chars.size)
    if (index < 0 || index == state.activeIndex) return
    state.activeIndex = index
    if (hapticsEnabled) {
        val feedback =
            if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            else HapticFeedbackConstants.CLOCK_TICK
        view.performHapticFeedback(feedback)
    }
    onChar(chars[index])
}
