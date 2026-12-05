package dev.cloudly.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.cloudly.launcher.settings.ClockAlignment
import dev.cloudly.launcher.settings.ClockStyle
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clockShadow = Shadow(
    color = Color.Black.copy(alpha = 0.85f),
    offset = Offset(0f, 2f),
    blurRadius = 14f,
)

private val subtitleContactShadow = Shadow(
    color = Color.Black.copy(alpha = 0.9f),
    offset = Offset(0f, 1f),
    blurRadius = 2f,
)

private val subtitleAmbientShadow = Shadow(
    color = Color.Black.copy(alpha = 0.6f),
    offset = Offset(0f, 3f),
    blurRadius = 12f,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockText(
    style: ClockStyle,
    sizeSp: Float,
    use24Hour: Boolean,
    showDate: Boolean,
    showBattery: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontFamily: FontFamily = FontFamily.SansSerif,
    alignment: ClockAlignment = ClockAlignment.START,
    onLongPress: (() -> Unit)? = null,
    onOpenAlarms: (() -> Unit)? = null,
    onOpenCalendar: (() -> Unit)? = null,
) {
    if (style == ClockStyle.HIDDEN) return

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val context = LocalContext.current
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                now = LocalDateTime.now()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L - (System.currentTimeMillis() % 60_000L) + 15L)
            now = LocalDateTime.now()
        }
    }
    val battery = rememberBatteryLevel()
    val hour = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH" else "hh"))
    val minute = now.format(DateTimeFormatter.ofPattern("mm"))
    val date = now.format(
        DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))
    ).replaceFirstChar { it.uppercase() }

    val timeStyle = TextStyle(color = color, shadow = clockShadow, fontFamily = fontFamily)
    val subtitleStyle = TextStyle(
        color = color.copy(alpha = 0.78f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = fontFamily,
    )
    val lineHeight = (sizeSp * 0.84f).sp
    val horizontal = when {
        style == ClockStyle.CENTERED -> Alignment.CenterHorizontally
        alignment == ClockAlignment.CENTER -> Alignment.CenterHorizontally
        alignment == ClockAlignment.END -> Alignment.End
        else -> Alignment.Start
    }
    val containerModifier =
        if (style == ClockStyle.CENTERED || alignment != ClockAlignment.START) modifier.fillMaxWidth()
        else modifier

    val timeModifier = Modifier.combinedClickable(
        onClick = { onOpenAlarms?.invoke() },
        onLongClick = onLongPress,
    )

    val hourText: @Composable (Modifier) -> Unit = { extra ->
        Text(
            text = hour,
            modifier = extra,
            style = timeStyle.copy(
                fontSize = sizeSp.sp,
                lineHeight = lineHeight,
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp,
            ),
        )
    }
    val minuteText: @Composable (Modifier) -> Unit = { extra ->
        Text(
            text = minute,
            modifier = extra,
            style = timeStyle.copy(
                fontSize = sizeSp.sp,
                lineHeight = lineHeight,
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp,
            ),
        )
    }

    when (style) {
        ClockStyle.STACKED_BOLD -> Column(containerModifier, horizontalAlignment = horizontal) {
            hourText(timeModifier)
            minuteText(timeModifier)
            ClockSubtitle(
                date = date,
                battery = battery,
                showDate = showDate,
                showBattery = showBattery,
                style = subtitleStyle,
                onOpenCalendar = onOpenCalendar,
            )
        }
        ClockStyle.HORIZONTAL -> Column(containerModifier, horizontalAlignment = horizontal) {
            Text(
                text = "$hour:$minute",
                modifier = timeModifier,
                style = timeStyle.copy(fontSize = (sizeSp * 0.62f).sp, fontWeight = FontWeight.Light),
            )
            ClockSubtitle(
                date = date,
                battery = battery,
                showDate = showDate,
                showBattery = showBattery,
                style = subtitleStyle,
                onOpenCalendar = onOpenCalendar,
            )
        }
        ClockStyle.CENTERED -> Column(containerModifier, horizontalAlignment = Alignment.CenterHorizontally) {
            hourText(timeModifier.align(Alignment.CenterHorizontally))
            minuteText(timeModifier.align(Alignment.CenterHorizontally))
            ClockSubtitle(
                date = date,
                battery = battery,
                showDate = showDate,
                showBattery = showBattery,
                style = subtitleStyle,
                onOpenCalendar = onOpenCalendar,
            )
        }
        ClockStyle.HIDDEN -> Unit
    }
}

@Composable
private fun ClockSubtitle(
    date: String,
    battery: Int,
    showDate: Boolean,
    showBattery: Boolean,
    style: TextStyle,
    onOpenCalendar: (() -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (showDate) {
            ShadowedSubtitle(text = date, style = style, onClick = onOpenCalendar)
        }
        if (showDate && showBattery && battery >= 0) Text("  ·  ", style = style)
        if (showBattery && battery >= 0) {
            ShadowedSubtitle(text = "$battery%", style = style)
        }
    }
}

@Composable
private fun ShadowedSubtitle(
    text: String,
    style: TextStyle,
    onClick: (() -> Unit)? = null,
) {
    Box {
        Text(
            text = text,
            style = style.copy(shadow = subtitleAmbientShadow),
            modifier = Modifier.clearAndSetSemantics { },
        )
        Text(
            text = text,
            style = style.copy(shadow = subtitleContactShadow),
            modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier,
        )
    }
}

@Composable
private fun rememberBatteryLevel(): Int {
    val context = LocalContext.current
    var level by remember { mutableIntStateOf(-1) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                val raw = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                level = if (raw >= 0 && scale > 0) raw * 100 / scale else -1
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return level
}
