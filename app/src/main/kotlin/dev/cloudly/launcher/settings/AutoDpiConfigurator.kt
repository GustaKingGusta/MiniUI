package dev.cloudly.launcher.settings

import android.content.res.Configuration

data class DisplayProfile(
    val name: String,
    val clockSp: Float,
    val favoriteIconDp: Int,
    val favoritesSpacingDp: Int,
    val listFontSizeSp: Int,
    val alphabetHeightPercent: Float,
    val alphabetMarginDp: Int,
    val alphabetVerticalOffsetDp: Int,
    val supernovaColumns: Int,
    val supernovaRows: Int,
    val dockColumns: Int,
)

object AutoDpiConfigurator {

    fun profileFor(configuration: Configuration): DisplayProfile {
        val sw = configuration.smallestScreenWidthDp
        return when {
            sw < 360 -> DisplayProfile(
                name = "Compacto",
                clockSp = 56f,
                favoriteIconDp = 42,
                favoritesSpacingDp = 12,
                listFontSizeSp = 16,
                alphabetHeightPercent = 0.76f,
                alphabetMarginDp = 4,
                alphabetVerticalOffsetDp = 0,
                supernovaColumns = 4,
                supernovaRows = 5,
                dockColumns = 4,
            )
            sw <= 411 -> DisplayProfile(
                name = "Equilibrado",
                clockSp = 72f,
                favoriteIconDp = 48,
                favoritesSpacingDp = 16,
                listFontSizeSp = 18,
                alphabetHeightPercent = 0.72f,
                alphabetMarginDp = 6,
                alphabetVerticalOffsetDp = 0,
                supernovaColumns = 4,
                supernovaRows = 6,
                dockColumns = 5,
            )
            sw <= 599 -> DisplayProfile(
                name = "Tela Grande",
                clockSp = 82f,
                favoriteIconDp = 52,
                favoritesSpacingDp = 20,
                listFontSizeSp = 19,
                alphabetHeightPercent = 0.66f,
                alphabetMarginDp = 8,
                alphabetVerticalOffsetDp = 28,
                supernovaColumns = 5,
                supernovaRows = 6,
                dockColumns = 5,
            )
            else -> DisplayProfile(
                name = "Tablet",
                clockSp = 88f,
                favoriteIconDp = 56,
                favoritesSpacingDp = 22,
                listFontSizeSp = 20,
                alphabetHeightPercent = 0.60f,
                alphabetMarginDp = 10,
                alphabetVerticalOffsetDp = 0,
                supernovaColumns = 6,
                supernovaRows = 6,
                dockColumns = 6,
            )
        }
    }

    fun describe(configuration: Configuration): String {
        val profile = profileFor(configuration)
        return "Tela detectada: ${configuration.smallestScreenWidthDp}dp · " +
            "${configuration.densityDpi} DPI — Perfil ${profile.name}"
    }
}

fun LauncherSettings.resolvedForDisplay(configuration: Configuration): LauncherSettings {
    if (!autoDpiEnabled) return this
    val profile = AutoDpiConfigurator.profileFor(configuration)
    return copy(
        clockSizeSp = profile.clockSp,
        favoriteIconSizeDp = profile.favoriteIconDp,
        favoritesSpacingDp = profile.favoritesSpacingDp,
        listFontSizeSp = profile.listFontSizeSp,
        alphabetHeightPercent = profile.alphabetHeightPercent,
        alphabetHorizontalPaddingDp = profile.alphabetMarginDp,
        alphabetVerticalOffsetDp = profile.alphabetVerticalOffsetDp,
        supernovaColumns = profile.supernovaColumns,
        supernovaRows = profile.supernovaRows,
        supernovaDockColumns = profile.dockColumns,
    )
}
