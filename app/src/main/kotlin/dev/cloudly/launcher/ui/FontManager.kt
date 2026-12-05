package dev.cloudly.launcher.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.settings.FontChoice
import java.io.File

object FontManager {

    private const val CUSTOM_FILE = "custom_font.ttf"

    fun customFontFile(context: Context): File = File(context.filesDir, CUSTOM_FILE)

    fun hasCustomFont(context: Context): Boolean = customFontFile(context).exists()

    fun importFont(context: Context, uri: Uri): Boolean = runCatching {
        val target = customFontFile(context)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return false
        true
    }.getOrDefault(false)

    fun weightFor(choice: FontChoice): FontWeight = when (choice) {
        FontChoice.GEOMETRIC -> FontWeight.Bold
        FontChoice.SERIF -> FontWeight.Medium
        FontChoice.MONO -> FontWeight.Normal
        else -> FontWeight.Normal
    }

    fun trackingFor(choice: FontChoice): TextUnit = when (choice) {
        FontChoice.GEOMETRIC -> 0.4.sp
        FontChoice.MONO -> (-0.2).sp
        FontChoice.SERIF -> 0.1.sp
        else -> 0.sp
    }

    @Composable
    fun familyFor(choice: FontChoice): FontFamily {
        val context = LocalContext.current
        val file = remember(choice) { customFontFile(context) }
        return when (choice) {
            FontChoice.SANS -> FontFamily.SansSerif
            FontChoice.GEOMETRIC -> FontFamily.SansSerif
            FontChoice.SERIF -> FontFamily.Serif
            FontChoice.MONO -> FontFamily.Monospace
            FontChoice.CUSTOM ->
                if (file.exists()) {
                    FontFamily(
                        Font(file, weight = FontWeight.Normal),
                        Font(file, weight = FontWeight.Medium),
                        Font(file, weight = FontWeight.SemiBold),
                        Font(file, weight = FontWeight.Bold),
                        Font(file, weight = FontWeight.Black),
                    )
                } else {
                    FontFamily.SansSerif
                }
        }
    }
}
