package dev.cloudly.launcher.arcade

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GAME_BUTTONS = listOf(
    "A" to KeyEvent.KEYCODE_BUTTON_A,
    "B" to KeyEvent.KEYCODE_BUTTON_B,
    "X" to KeyEvent.KEYCODE_BUTTON_X,
    "Y" to KeyEvent.KEYCODE_BUTTON_Y,
    "L1" to KeyEvent.KEYCODE_BUTTON_L1,
    "R1" to KeyEvent.KEYCODE_BUTTON_R1,
    "L2" to KeyEvent.KEYCODE_BUTTON_L2,
    "R2" to KeyEvent.KEYCODE_BUTTON_R2,
    "Start" to KeyEvent.KEYCODE_BUTTON_START,
    "Select" to KeyEvent.KEYCODE_BUTTON_SELECT,
    "▲" to KeyEvent.KEYCODE_DPAD_UP,
    "▼" to KeyEvent.KEYCODE_DPAD_DOWN,
    "◀" to KeyEvent.KEYCODE_DPAD_LEFT,
    "▶" to KeyEvent.KEYCODE_DPAD_RIGHT,
)

@Suppress("DEPRECATION")
@Composable
internal fun GamepadTester(
    pressedKeys: MutableMap<Int, Boolean>,
    axes: MutableMap<Int, Float>,
    deviceName: String?,
    onDevice: (String?) -> Unit,
    onClose: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .padding(20.dp)
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                onDevice(event.nativeKeyEvent.device?.name)
                when (event.type) {
                    KeyEventType.KeyDown -> pressedKeys[code] = true
                    KeyEventType.KeyUp -> pressedKeys[code] = false
                    else -> Unit
                }
                if (code == KeyEvent.KEYCODE_BUTTON_B && event.type == KeyEventType.KeyDown) onClose()
                false
            }
            .pointerInteropFilter { event ->
                val source = event.source
                if (source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK ||
                    source and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD
                ) {
                    onDevice(event.device?.name)
                    axes[MotionEvent.AXIS_X] = event.getAxisValue(MotionEvent.AXIS_X)
                    axes[MotionEvent.AXIS_Y] = event.getAxisValue(MotionEvent.AXIS_Y)
                    axes[MotionEvent.AXIS_Z] = event.getAxisValue(MotionEvent.AXIS_Z)
                    axes[MotionEvent.AXIS_RZ] = event.getAxisValue(MotionEvent.AXIS_RZ)
                    true
                } else {
                    false
                }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text("Testador de Gamepad", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                deviceName ?: "Nenhum controle detectado",
                color = accent,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(14.dp))
            GAME_BUTTONS.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, code) ->
                        val active = pressedKeys[code] == true
                        Box(
                            Modifier
                                .size(width = 62.dp, height = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) accent else Color.White.copy(alpha = 0.07f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                color = if (active) Color.Black else Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(8.dp))
            listOf(
                "AXIS_X" to MotionEvent.AXIS_X,
                "AXIS_Y" to MotionEvent.AXIS_Y,
                "AXIS_Z" to MotionEvent.AXIS_Z,
                "AXIS_RZ" to MotionEvent.AXIS_RZ,
            ).forEach { (label, axis) ->
                val value = axes[axis] ?: 0f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        modifier = Modifier.width(62.dp),
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.5f + (value.coerceIn(-1f, 1f) / 2f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        String.format(java.util.Locale.US, "%.2f", value),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        modifier = Modifier.width(44.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
                Text("Fechar")
            }
        }
    }
}
