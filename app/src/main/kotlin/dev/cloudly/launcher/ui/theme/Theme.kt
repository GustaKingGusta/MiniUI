package dev.cloudly.launcher.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.cloudly.launcher.settings.ThemeChoice

@Composable
fun LauncherTheme(choice: ThemeChoice = ThemeChoice.MATERIAL_YOU, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val base = when (choice) {
        ThemeChoice.MATERIAL_YOU -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicDarkColorScheme(context)
        } else {
            darkColorScheme(
                primary = Color(0xFFD0BCFF),
                onPrimary = Color(0xFF381E72),
                primaryContainer = Color(0xFF4F378B),
                onPrimaryContainer = Color(0xFFEADDFF),
            )
        }
        ThemeChoice.LAVENDER -> darkColorScheme(
            primary = Color(0xFFD0BCFF),
            onPrimary = Color(0xFF381E72),
            primaryContainer = Color(0xFF4F378B),
            onPrimaryContainer = Color(0xFFEADDFF),
        )
        ThemeChoice.PURE_WHITE -> darkColorScheme(
            primary = Color.White,
            onPrimary = Color.Black,
            primaryContainer = Color(0xFFE6E6E6),
            onPrimaryContainer = Color.Black,
        )
        ThemeChoice.CYAN -> darkColorScheme(
            primary = Color(0xFF4DD0E1),
            onPrimary = Color(0xFF00363D),
            primaryContainer = Color(0xFF004F58),
            onPrimaryContainer = Color(0xFF97F0FF),
        )
        ThemeChoice.AMBER -> darkColorScheme(
            primary = Color(0xFFFFD54F),
            onPrimary = Color(0xFF3E2E00),
            primaryContainer = Color(0xFF5A4300),
            onPrimaryContainer = Color(0xFFFFE082),
        )
        ThemeChoice.EMERALD -> darkColorScheme(
            primary = Color(0xFF6EE7B7),
            onPrimary = Color(0xFF00382A),
            primaryContainer = Color(0xFF00513C),
            onPrimaryContainer = Color(0xFF8FF8CE),
        )
    }
    val colors = base.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceVariant = Color(0xFF141414),
        onBackground = Color(0xFFEDEDED),
        onSurface = Color(0xFFEDEDED),
    )
    MaterialTheme(colorScheme = colors, content = content)
}
