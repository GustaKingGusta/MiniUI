package dev.cloudly.launcher.arcade

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

@Composable
fun ArcadeHardwareMonitorBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var batteryTemp by remember { mutableFloatStateOf(Float.NaN) }
    var batteryLevel by remember { mutableIntStateOf(-1) }
    var ramFree by remember { mutableLongStateOf(0L) }
    var ramTotal by remember { mutableLongStateOf(0L) }
    var thermal by remember { mutableIntStateOf(-1) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
                batteryTemp = if (rawTemp >= 0) rawTemp / 10f else Float.NaN
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                batteryLevel = if (level >= 0 && scale > 0) level * 100 / scale else -1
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

    LaunchedEffect(context) {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        val powerManager = context.getSystemService(PowerManager::class.java)
        while (true) {
            val info = ActivityManager.MemoryInfo()
            activityManager?.getMemoryInfo(info)
            ramFree = info.availMem
            ramTotal = info.totalMem
            thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                powerManager?.currentThermalStatus ?: -1
            } else {
                -1
            }
            delay(2000)
        }
    }

    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HudChip(
            "BAT",
            if (batteryTemp.isNaN()) "--" else "${batteryTemp.toInt()}°C",
        )
        HudChip("NÍVEL", if (batteryLevel < 0) "--" else "$batteryLevel%")
        HudChip(
            "RAM",
            if (ramTotal <= 0L) "--" else {
                val freeGb = ramFree / 1024f / 1024f / 1024f
                val totalGb = ramTotal / 1024f / 1024f / 1024f
                String.format(java.util.Locale.US, "%.1f/%.0fG", freeGb, totalGb)
            },
        )
        HudChip("TÉRM", if (thermal < 0) "--" else thermalLabel(thermal))
    }
}

private fun thermalLabel(status: Int): String = when (status) {
    0 -> "OK"
    1 -> "Leve"
    2 -> "Médio"
    3 -> "Alto"
    4 -> "Crít"
    5 -> "Emerg"
    6 -> "Encerr"
    else -> "$status"
}

@Composable
private fun HudChip(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)
        Text(value, color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp)
    }
}
