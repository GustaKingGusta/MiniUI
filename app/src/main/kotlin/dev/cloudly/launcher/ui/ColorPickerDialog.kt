package dev.cloudly.launcher.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Locale

private val quickPalette = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFE6E1FF),
    Color(0xFFD0BCFF),
    Color(0xFFA78BFA),
    Color(0xFF7C6CF6),
    Color(0xFF4DD0E1),
    Color(0xFF8BE9F2),
    Color(0xFF6EE7B7),
    Color(0xFFFFD54F),
    Color(0xFFFFB74D),
    Color(0xFFFF8A80),
    Color(0xFFFF6B6B),
    Color(0xFF9E9E9E),
    Color(0xFF222226),
)

private fun Color.toHex(): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and toArgb())

private fun parseHex(raw: String): Color? {
    val cleaned = raw.trim().removePrefix("#")
    return runCatching {
        if (cleaned.length == 6) Color(("FF$cleaned").toLong(16))
        else if (cleaned.length == 8) Color(cleaned.toLong(16))
        else null
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    title: String,
    initial: Color,
    allowReset: Boolean = false,
    onDismiss: () -> Unit,
    onPick: (Color?) -> Unit,
) {
    var color by remember { mutableStateOf(initial) }
    var hex by remember { mutableStateOf(initial.toHex()) }
    val hsv = remember(color) {
        FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }
    }

    fun setColor(next: Color) {
        color = next
        hex = next.toHex()
    }

    fun setHsv(h: Float = hsv[0], s: Float = hsv[1], v: Float = hsv[2]) {
        setColor(Color(AndroidColor.HSVToColor(floatArrayOf(h, s, v))))
    }

    val rgb = remember(color) {
        intArrayOf(
            AndroidColor.red(color.toArgb()),
            AndroidColor.green(color.toArgb()),
            AndroidColor.blue(color.toArgb()),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFF111113)) {
            Column(
                Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(title, color = Color.White, fontSize = 18.sp)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { raw ->
                            hex = raw
                            parseHex(raw)?.let { color = it }
                        },
                        singleLine = true,
                        label = { Text("HEX") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    quickPalette.forEach { preset ->
                        Box(
                            Modifier
                                .padding(bottom = 10.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(preset)
                                .border(
                                    width = if (preset == color) 2.dp else 1.dp,
                                    color = if (preset == color) Color.White else Color.White.copy(alpha = 0.2f),
                                    shape = CircleShape,
                                )
                                .clickable { setColor(preset) }
                        )
                    }
                }
                ColorSlider("Matiz", hsv[0], 0f..360f) { setHsv(h = it) }
                ColorSlider("Saturação", hsv[1], 0f..1f) { setHsv(s = it) }
                ColorSlider("Brilho", hsv[2], 0f..1f) { setHsv(v = it) }
                ColorSlider("Vermelho", rgb[0].toFloat(), 0f..255f) {
                    setColor(Color(it.toInt(), rgb[1], rgb[2]))
                }
                ColorSlider("Verde", rgb[1].toFloat(), 0f..255f) {
                    setColor(Color(rgb[0], it.toInt(), rgb[2]))
                }
                ColorSlider("Azul", rgb[2].toFloat(), 0f..255f) {
                    setColor(Color(rgb[0], rgb[1], it.toInt()))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (allowReset) {
                        TextButton(onClick = {
                            onPick(null)
                            onDismiss()
                        }) { Text("Restaurar padrão", color = Color.White.copy(alpha = 0.6f)) }
                    }
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(onClick = {
                        onPick(color)
                        onDismiss()
                    }) { Text("Aplicar") }
                }
            }
        }
    }
}

@Composable
private fun ColorSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text(
                text = if (range.endInclusive > 2f) value.toInt().toString() else "${(value * 100).toInt()}%",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
            )
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
