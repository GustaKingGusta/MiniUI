package dev.cloudly.launcher.settings

import androidx.compose.runtime.Immutable

enum class HomeMode(val label: String) {
    FAVORITES("Favoritos minimalista"),
    LIST("Lista A-Z direta"),
}

enum class ClockStyle(val label: String) {
    STACKED_BOLD("Empilhado bold"),
    HORIZONTAL("Horizontal fino"),
    CENTERED("Centralizado"),
    HIDDEN("Oculto"),
}

enum class ThemeChoice(val label: String) {
    MATERIAL_YOU("Material You"),
    LAVENDER("Lavanda pastel"),
    PURE_WHITE("Branco puro"),
    CYAN("Ciano"),
    AMBER("Âmbar"),
    EMERALD("Esmeralda"),
}

enum class IconShape(val label: String) {
    CIRCLE("Círculo"),
    SQUIRCLE("Squircle"),
    ORIGINAL("Original"),
}

enum class SpringStyle(val label: String) {
    SOFT("Suave"),
    NIAGARA("Niagara clássico"),
    ELASTIC("Elástico"),
}

enum class ButtonStyle(val label: String) {
    HIDDEN("Oculto"),
    RING("Anel minimalista"),
    SEARCH("Lupa fina"),
}

enum class GestureAction(val label: String) {
    DISABLED("Desativado"),
    OPEN_SEARCH("Abrir busca"),
    OPEN_NOTIFICATIONS("Abrir notificações"),
    OPEN_DRAWER("Abrir gaveta A-Z"),
    LOCK_SCREEN("Bloquear tela"),
}

enum class FavoritesAlignment(val label: String) {
    START("Esquerda"),
    CENTER("Centro"),
    END("Direita"),
}

enum class ClockAlignment(val label: String) {
    START("Esquerda"),
    CENTER("Centro"),
    END("Direita"),
}

enum class FontChoice(val label: String) {
    SANS("Padrão Sans"),
    GEOMETRIC("Geométrica Bold"),
    SERIF("Serif Editorial"),
    MONO("Monospace Tech"),
    CUSTOM("Fonte importada"),
}

@Immutable
data class FavoriteFolder(
    val name: String,
    val keys: List<String> = emptyList(),
)

@Immutable
data class LauncherSettings(
    val onboardingCompleted: Boolean = false,
    val homeMode: HomeMode = HomeMode.FAVORITES,
    val clockStyle: ClockStyle = ClockStyle.STACKED_BOLD,
    val clockSizeSp: Float = 72f,
    val clockAlignment: ClockAlignment = ClockAlignment.START,
    val clockColorArgb: Long = 0xFFFFFFFFL,
    val clockFont: FontChoice = FontChoice.SANS,
    val launcherFont: FontChoice = FontChoice.SANS,
    val appLabelColorArgb: Long = 0xFFFFFFFFL,
    val alphabetColorArgb: Long = 0xFFFFFFFFL,
    val alphabetBubbleColorArgb: Long = Long.MIN_VALUE,
    val use24Hour: Boolean = true,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val showSystemStatusBar: Boolean = false,
    val scrimAlpha: Float = 0f,
    val blurRadiusPx: Int = 0,
    val theme: ThemeChoice = ThemeChoice.MATERIAL_YOU,
    val favoriteIconSizeDp: Int = 48,
    val listIconSizeDp: Int = 42,
    val iconShape: IconShape = IconShape.CIRCLE,
    val themedIcons: Boolean = false,
    val showFavoriteLabels: Boolean = false,
    val hideListLabels: Boolean = false,
    val favoritesAlignment: FavoritesAlignment = FavoritesAlignment.START,
    val favoritesTopOffsetDp: Int = 0,
    val favoritesSpacingDp: Int = 16,
    val homeVerticalOffsetDp: Int = 0,
    val listSpacingDp: Int = 6,
    val listFontSizeSp: Int = 17,
    val showAlphabetAtRest: Boolean = true,
    val alphabetHeightPercent: Float = 0.72f,
    val alphabetVerticalOffsetDp: Int = 24,
    val waveIntensity: Float = 1f,
    val springStyle: SpringStyle = SpringStyle.NIAGARA,
    val hapticsEnabled: Boolean = true,
    val boostRefreshRate: Boolean = true,
    val buttonStyle: ButtonStyle = ButtonStyle.HIDDEN,
    val showSignatureOnHome: Boolean = false,
    val gestureSwipeDown: GestureAction = GestureAction.OPEN_NOTIFICATIONS,
    val gestureSwipeUp: GestureAction = GestureAction.OPEN_SEARCH,
    val gestureDoubleTap: GestureAction = GestureAction.LOCK_SCREEN,
    val mediaPlayerEnabled: Boolean = true,
    val notificationPreviews: Boolean = false,
    val favoriteKeys: List<String> = emptyList(),
    val favoritesInitialized: Boolean = false,
    val hiddenApps: Set<String> = emptySet(),
    val customLabels: Map<String, String> = emptyMap(),
    val iconPackPackage: String? = null,
    val folders: List<FavoriteFolder> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val recentApps: List<String> = emptyList(),
    val mindfulApps: Set<String> = emptySet(),
)
