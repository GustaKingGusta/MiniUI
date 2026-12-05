package dev.cloudly.launcher.settings

import androidx.compose.runtime.Immutable
import dev.cloudly.launcher.widgets.PlacedWidget

enum class LauncherLayoutMode(val label: String, val description: String) {
    VERTICAL("Vertical", "Foco & fluidez"),
    SUPERNOVA("Supernova", "Grade, dock e máxima customização"),
}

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
}

enum class GestureAction(val label: String) {
    DISABLED("Desativado"),
    OPEN_DRAWER("Abrir gaveta A-Z"),
    OPEN_WIDGETS("Abrir widgets"),
    OPEN_NOTIFICATIONS("Abrir notificações"),
    LOCK_SCREEN("Bloquear tela"),
    SWITCH_LAUNCHER("Trocar de launcher"),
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

enum class AlphabetPosition(val label: String) {
    RIGHT("Direita"),
    LEFT("Esquerda"),
    HIDDEN("Oculto"),
}

enum class AlphabetBubbleShape(val label: String) {
    CIRCLE("Círculo"),
    PILL("Pílula"),
    SQUIRCLE("Squircle"),
}

enum class FavoritesLayoutStyle(val label: String) {
    VERTICAL_LIST("Lista vertical"),
    COMPACT_GRID("Grade compacta"),
    GLASS_PILLS("Pílulas translúcidas"),
}

enum class PageTransitionEffect(val label: String) {
    SLIDE("Deslize suave"),
    DEPTH("Profundidade"),
    CARD("Cartão"),
    CUBE("Cubo"),
}

enum class DockStyle(val label: String) {
    TRANSPARENT("Transparente"),
    PILL_GLASS("Pílula glassmorphism"),
    FULL_WIDTH("Barra full-width"),
}

enum class SoundProfile(val label: String) {
    CRISP("Nítido"),
    SOFT_POP("Pop suave"),
    ARCADE_8BIT("Arcade 8-bit"),
    MUTED("Silencioso"),
}

@Immutable
data class FavoriteFolder(
    val name: String,
    val keys: List<String> = emptyList(),
)

@Immutable
data class LauncherSettings(
    val onboardingCompleted: Boolean = false,
    val launcherLayoutMode: LauncherLayoutMode = LauncherLayoutMode.VERTICAL,
    val autoDpiEnabled: Boolean = true,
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
    val favoritesHorizontalMarginDp: Int = 28,
    val favoritesIconLabelGapDp: Int = 4,
    val favoritesLayoutStyle: FavoritesLayoutStyle = FavoritesLayoutStyle.VERTICAL_LIST,
    val homeVerticalOffsetDp: Int = 0,
    val listSpacingDp: Int = 6,
    val listFontSizeSp: Int = 17,
    val showAlphabetAtRest: Boolean = true,
    val alphabetPosition: AlphabetPosition = AlphabetPosition.RIGHT,
    val alphabetHeightPercent: Float = 0.72f,
    val alphabetVerticalOffsetDp: Int = 24,
    val alphabetHorizontalPaddingDp: Int = 6,
    val alphabetFontSizeSp: Float = 0f,
    val alphabetFontWeight: Int = 700,
    val alphabetBubbleSizeDp: Int = 48,
    val alphabetBubbleShape: AlphabetBubbleShape = AlphabetBubbleShape.CIRCLE,
    val waveIntensity: Float = 1f,
    val springStyle: SpringStyle = SpringStyle.NIAGARA,
    val hapticsEnabled: Boolean = true,
    val boostRefreshRate: Boolean = true,
    val buttonStyle: ButtonStyle = ButtonStyle.HIDDEN,
    val showSignatureOnHome: Boolean = false,
    val gestureSwipeDown: GestureAction = GestureAction.OPEN_NOTIFICATIONS,
    val gestureSwipeUp: GestureAction = GestureAction.OPEN_DRAWER,
    val gestureDoubleTap: GestureAction = GestureAction.LOCK_SCREEN,
    val mediaPlayerEnabled: Boolean = true,
    val notificationPreviews: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val soundProfile: SoundProfile = SoundProfile.CRISP,
    val soundVolume: Float = 0.65f,
    val bentoCategoryOrder: List<String> = emptyList(),
    val arcadeHorizontalMode: Boolean = true,
    val arcadeShowHud: Boolean = true,
    val arcadePinnedGames: Set<String> = emptySet(),
    val arcadeRomTreeUri: String? = null,
    val arcadePreferredEmulator: String? = null,
    val supernovaColumns: Int = 4,
    val supernovaRows: Int = 6,
    val supernovaPageCount: Int = 1,
    val supernovaSubgrid: Boolean = false,
    val supernovaShowLabels: Boolean = true,
    val supernovaLabelFontSizeSp: Float = 12f,
    val supernovaLabelColorArgb: Long = 0xFFFFFFFFL,
    val supernovaDockEnabled: Boolean = true,
    val supernovaDockColumns: Int = 5,
    val supernovaDockPages: Int = 1,
    val supernovaDockStyle: DockStyle = DockStyle.PILL_GLASS,
    val supernovaDrawerColumns: Int = 4,
    val supernovaDrawerListMode: Boolean = false,
    val supernovaDrawerCategories: Boolean = true,
    val supernovaPageTransition: PageTransitionEffect = PageTransitionEffect.SLIDE,
    val supernovaGridKeys: List<String> = emptyList(),
    val dockKeys: List<String> = emptyList(),
    val placedWidgets: List<PlacedWidget> = emptyList(),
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
