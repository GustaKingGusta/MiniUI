package dev.cloudly.launcher.s23

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt

fun Context.isDesktopMode(): Boolean {
    val uiModeManager = getSystemService(UiModeManager::class.java)
    val mode = uiModeManager?.currentModeType
    val configMode = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
    return mode == Configuration.UI_MODE_TYPE_DESK || configMode == Configuration.UI_MODE_TYPE_DESK
}

private class ExclusionFrame {
    var originX = 0f
    var originY = 0f
    var widthPx = 0f
    var heightPx = 0f
    var fingerY = Float.NaN
}

fun Modifier.systemGestureExclusion(focusY: Float = Float.NaN): Modifier = composed {
    val view = LocalView.current
    val density = LocalDensity.current
    val maxHeightPx = with(density) { 200.dp.toPx() }
    val frame = remember { ExclusionFrame() }
    val fixedFocusY = focusY

    fun updateRects() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val height = frame.heightPx
        if (height <= 0f) return
        val rectHeight = min(height, maxHeightPx)
        val focus = when {
            !fixedFocusY.isNaN() -> frame.originY + fixedFocusY
            !frame.fingerY.isNaN() -> frame.fingerY
            else -> frame.originY + height / 2f
        }
        val top = (focus - rectHeight / 2f)
            .coerceIn(frame.originY, frame.originY + height - rectHeight)
        view.systemGestureExclusionRects = listOf(
            Rect(
                frame.originX.roundToInt(),
                top.roundToInt(),
                (frame.originX + frame.widthPx).roundToInt(),
                (top + rectHeight).roundToInt(),
            )
        )
    }

    DisposableEffect(view) {
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                view.systemGestureExclusionRects = emptyList()
            }
        }
    }

    this
        .onGloballyPositioned { coordinates ->
            val origin = coordinates.positionInWindow()
            frame.originX = origin.x
            frame.originY = origin.y
            frame.widthPx = coordinates.size.width.toFloat()
            frame.heightPx = coordinates.size.height.toFloat()
            updateRects()
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.firstOrNull { it.pressed }
                    frame.fingerY = if (pressed != null) frame.originY + pressed.position.y else Float.NaN
                    updateRects()
                }
            }
        }
}

fun Modifier.boostOnTouch(onBoost: () -> Unit): Modifier = pointerInput(onBoost) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        onBoost()
    }
}
