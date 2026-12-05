package dev.cloudly.launcher.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.data.IconPack
import dev.cloudly.launcher.data.IconPackManager
import dev.cloudly.launcher.notifications.MiniNotificationListener
import dev.cloudly.launcher.settings.AlphabetBubbleShape
import dev.cloudly.launcher.settings.AlphabetPosition
import dev.cloudly.launcher.settings.AutoDpiConfigurator
import dev.cloudly.launcher.settings.ButtonStyle
import dev.cloudly.launcher.settings.ClockAlignment
import dev.cloudly.launcher.settings.ClockStyle
import dev.cloudly.launcher.settings.DockStyle
import dev.cloudly.launcher.settings.FavoriteFolder
import dev.cloudly.launcher.settings.FavoritesAlignment
import dev.cloudly.launcher.settings.FavoritesLayoutStyle
import dev.cloudly.launcher.settings.FontChoice
import dev.cloudly.launcher.settings.GestureAction
import dev.cloudly.launcher.settings.HomeMode
import dev.cloudly.launcher.settings.IconShape
import dev.cloudly.launcher.settings.LauncherLayoutMode
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.settings.PageTransitionEffect
import dev.cloudly.launcher.settings.SettingsBackup
import dev.cloudly.launcher.settings.SettingsRepository
import dev.cloudly.launcher.settings.SpringStyle
import dev.cloudly.launcher.settings.ThemeChoice
import dev.cloudly.launcher.settings.decodeFolders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    HOME("Tela Inicial & Favoritos", "Modo, alinhamento, pastas e ordem", Icons.Rounded.Home),
    CLOCK("Relógio, Mídia & Notificações", "Estilo, tamanho, cores e player", MiniIcons.Clock),
    APPEARANCE("Aparência, Fontes & Ícones", "Tema, fontes, icon packs e cores", MiniIcons.Palette),
    ALPHABET("Alfabeto & Gestos", "Onda, posição, física e gestos", MiniIcons.Alphabet),
    SUPERNOVA("Supernova (Grade & Dock)", "Páginas, grade, dock e gaveta", MiniIcons.Widgets),
    APPS("Apps Ocultos & Personalização", "Ocultar, renomear e modo consciente", Icons.AutoMirrored.Rounded.List),
    ABOUT("Backup, Apresentação & Sobre", "Exportar, importar e onboarding", Icons.Rounded.Info),
}

private enum class ColorTarget(val title: String, val allowReset: Boolean = false) {
    CLOCK("Cor do relógio e data"),
    APP_LABEL("Cor dos nomes dos apps"),
    ALPHABET("Cor das letras do alfabeto"),
    ALPHABET_BUBBLE("Cor da bolha do alfabeto", allowReset = true),
}

private enum class FontTarget { CLOCK, LAUNCHER }

private data class AppearancePreset(
    val name: String,
    val theme: ThemeChoice,
    val scrim: Float,
    val blur: Int,
    val iconShape: IconShape,
    val clockStyle: ClockStyle,
)

private val appearancePresets = listOf(
    AppearancePreset("Grace Minimal", ThemeChoice.PURE_WHITE, 0.10f, 0, IconShape.CIRCLE, ClockStyle.STACKED_BOLD),
    AppearancePreset("AMOLED Puro", ThemeChoice.LAVENDER, 0f, 0, IconShape.SQUIRCLE, ClockStyle.HORIZONTAL),
    AppearancePreset("Glass Pastel", ThemeChoice.MATERIAL_YOU, 0.24f, 32, IconShape.CIRCLE, ClockStyle.CENTERED),
    AppearancePreset("Editorial Serif", ThemeChoice.AMBER, 0.14f, 0, IconShape.ORIGINAL, ClockStyle.HORIZONTAL),
)

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    appRepository: dev.cloudly.launcher.data.AppRepository,
    repository: SettingsRepository,
    iconCache: IconCache,
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
    onBack: () -> Unit,
    onRestartOnboarding: () -> Unit,
    onOpenArcade: () -> Unit = {},
    onBoost: () -> Unit = {},
    initialCategory: String? = null,
) {
    val context = LocalContext.current
    val soundEngine = dev.cloudly.launcher.audio.LocalSoundEngine.current
    var shockwave by remember { mutableIntStateOf(0) }
    var reorderBento by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var categoryName by rememberSaveable { mutableStateOf(initialCategory) }
    var preview by remember { mutableStateOf(settings) }
    var showHidden by remember { mutableStateOf(false) }
    var showMindful by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showIconPacks by remember { mutableStateOf(false) }
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    var fontTarget by remember { mutableStateOf<FontTarget?>(null) }
    var folderEditor by remember { mutableStateOf<FavoriteFolder?>(null) }
    var createFolder by remember { mutableStateOf(false) }
    var showLauncherSwitcher by remember { mutableStateOf(false) }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val installedPacks by produceState(initialValue = emptyList<IconPack>()) {
        value = withContext(Dispatchers.IO) { IconPackManager.installedPacks(context) }
    }

    fun update(block: (LauncherSettings) -> LauncherSettings) {
        preview = block(preview)
        repository.save(preview)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(SettingsBackup.toJson(preview).toByteArray())
                }
            }
            Toast.makeText(context, "Configurações exportadas", Toast.LENGTH_SHORT).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            val restored = raw?.let { SettingsBackup.fromJson(it, preview) }
            if (restored != null) {
                preview = restored
                repository.save(restored)
                Toast.makeText(context, "Configurações importadas", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Arquivo inválido", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val fontLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = fontTarget
        if (uri != null && target != null && FontManager.importFont(context, uri)) {
            update { current ->
                when (target) {
                    FontTarget.CLOCK -> current.copy(clockFont = FontChoice.CUSTOM)
                    FontTarget.LAUNCHER -> current.copy(launcherFont = FontChoice.CUSTOM)
                }
            }
            Toast.makeText(context, "Fonte importada", Toast.LENGTH_SHORT).show()
        }
        fontTarget = null
    }

    fun importFont(target: FontTarget) {
        fontTarget = target
        fontLauncher.launch(
            arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "*/*")
        )
    }

    val category = categoryName?.let { name -> SettingsCategory.entries.firstOrNull { it.name == name } }

    BackHandler {
        if (category != null) categoryName = null else onBack()
    }

    fun LazyListScope.categoryItems(cat: SettingsCategory, fullQuery: String) {
        when (cat) {
            SettingsCategory.HOME -> {
                if (matchesQuery(fullQuery, "Estilo do launcher")) item {
                    SettingsChoice(
                        "Estilo do launcher",
                        LauncherLayoutMode.entries,
                        preview.launcherLayoutMode,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(launcherLayoutMode = value) } }
                }
                if (matchesQuery(fullQuery, "Modo Auto DPI")) item {
                    AutoDpiCard(
                        enabled = preview.autoDpiEnabled,
                        description = AutoDpiConfigurator.describe(configuration),
                    ) { value -> update { it.copy(autoDpiEnabled = value) } }
                }
                if (matchesQuery(fullQuery, "Modo da Home")) item {
                    SettingsChoice("Modo da Home", HomeMode.entries, preview.homeMode, fullQuery, { it.label }) {
                        value -> update { it.copy(homeMode = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Posição horizontal dos favoritos")) item {
                    SettingsChoice(
                        "Posição horizontal dos favoritos",
                        FavoritesAlignment.entries,
                        preview.favoritesAlignment,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(favoritesAlignment = value) } }
                }
                if (matchesQuery(fullQuery, "Posição vertical dos favoritos")) item {
                    SettingsSlider(
                        "Posição vertical dos favoritos",
                        preview.favoritesTopOffsetDp.toFloat(),
                        0f..260f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(favoritesTopOffsetDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Espaçamento entre favoritos")) item {
                    SettingsSlider(
                        "Espaçamento entre favoritos",
                        preview.favoritesSpacingDp.toFloat(),
                        4f..48f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value ->
                        update { it.copy(favoritesSpacingDp = value.toInt(), autoDpiEnabled = false) }
                    }
                }
                if (matchesQuery(fullQuery, "Margem horizontal dos favoritos")) item {
                    SettingsSlider(
                        "Margem horizontal dos favoritos",
                        preview.favoritesHorizontalMarginDp.toFloat(),
                        12f..64f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(favoritesHorizontalMarginDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Distância ícone e nome")) item {
                    SettingsSlider(
                        "Distância ícone e nome",
                        preview.favoritesIconLabelGapDp.toFloat(),
                        2f..20f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(favoritesIconLabelGapDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Estilo dos favoritos")) item {
                    SettingsChoice(
                        "Estilo dos favoritos",
                        FavoritesLayoutStyle.entries,
                        preview.favoritesLayoutStyle,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(favoritesLayoutStyle = value) } }
                }
                if (matchesQuery(fullQuery, "Mostrar nomes ao lado dos favoritos")) item {
                    SettingsToggle(
                        "Mostrar nomes ao lado dos favoritos",
                        preview.showFavoriteLabels,
                        fullQuery,
                    ) { value -> update { it.copy(showFavoriteLabels = value) } }
                }
                if (matchesQuery(fullQuery, "Assinatura minimalista na Home")) item {
                    SettingsToggle(
                        "Assinatura minimalista na Home",
                        preview.showSignatureOnHome,
                        fullQuery,
                    ) { value -> update { it.copy(showSignatureOnHome = value) } }
                }
                if (matchesQuery(fullQuery, "Favoritos")) item {
                    FavoritesManager(
                        settings = preview,
                        apps = apps,
                        update = ::update,
                        onCreateFolder = { createFolder = true },
                        onEditFolder = { folderEditor = it },
                    )
                }
            }
            SettingsCategory.CLOCK -> {
                if (matchesQuery(fullQuery, "Estilo do relógio")) item {
                    SettingsChoice("Estilo do relógio", ClockStyle.entries, preview.clockStyle, fullQuery, { it.label }) {
                        value -> update { it.copy(clockStyle = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Tamanho do relógio")) item {
                    SettingsSlider("Tamanho do relógio", preview.clockSizeSp, 44f..96f, fullQuery, { "${it.toInt()}sp" }) {
                        value -> update { it.copy(clockSizeSp = value, autoDpiEnabled = false) }
                    }
                }
                if (matchesQuery(fullQuery, "Alinhamento do relógio")) item {
                    SettingsChoice(
                        "Alinhamento do relógio",
                        ClockAlignment.entries,
                        preview.clockAlignment,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(clockAlignment = value) } }
                }
                if (matchesQuery(fullQuery, "Cor do relógio e data")) item {
                    SettingsColorRow("Cor do relógio e data", Color(preview.clockColorArgb.toInt()), fullQuery) {
                        colorTarget = ColorTarget.CLOCK
                    }
                }
                if (matchesQuery(fullQuery, "Fonte do relógio")) item {
                    SettingsChoice("Fonte do relógio", FontChoice.entries, preview.clockFont, fullQuery, { it.label }) {
                        value -> update { it.copy(clockFont = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Importar fonte externa do relógio")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Edit,
                        title = "Importar fonte externa do relógio (.ttf/otf)",
                        query = fullQuery,
                        subtitle = "Usa a fonte importada no relógio",
                    ) { importFont(FontTarget.CLOCK) }
                }
                if (matchesQuery(fullQuery, "Formato 24h")) item {
                    SettingsToggle("Formato 24h", preview.use24Hour, fullQuery) { value ->
                        update { it.copy(use24Hour = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Mostrar data")) item {
                    SettingsToggle("Mostrar data", preview.showDate, fullQuery) { value ->
                        update { it.copy(showDate = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Mostrar bateria")) item {
                    SettingsToggle("Mostrar bateria", preview.showBattery, fullQuery) { value ->
                        update { it.copy(showBattery = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Barra de status do sistema")) item {
                    SettingsToggle("Barra de status do sistema", preview.showSystemStatusBar, fullQuery) { value ->
                        update { it.copy(showSystemStatusBar = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Player de mídia contextual")) item {
                    SettingsToggle("Player de mídia contextual", preview.mediaPlayerEnabled, fullQuery) { value ->
                        update { it.copy(mediaPlayerEnabled = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Prévias de notificações")) item {
                    SettingsToggle("Prévias de notificações", preview.notificationPreviews, fullQuery) { value ->
                        update { it.copy(notificationPreviews = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Permissão de notificações")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Notifications,
                        title = "Permissão de notificações",
                        query = fullQuery,
                        subtitle = if (MiniNotificationListener.isAccessGranted(context)) "Ativada"
                        else "Toque para ativar",
                    ) { MiniNotificationListener.requestAccess(context) }
                }
            }
            SettingsCategory.APPEARANCE -> {
                if (matchesQuery(fullQuery, "Modo Auto DPI")) item {
                    AutoDpiCard(
                        enabled = preview.autoDpiEnabled,
                        description = AutoDpiConfigurator.describe(configuration),
                    ) { value -> update { it.copy(autoDpiEnabled = value) } }
                }
                if (matchesQuery(fullQuery, "Presets")) item {
                    PresetsCarousel(onApply = { preset ->
                        update {
                            it.copy(
                                theme = preset.theme,
                                scrimAlpha = preset.scrim,
                                blurRadiusPx = preset.blur,
                                iconShape = preset.iconShape,
                                clockStyle = preset.clockStyle,
                            )
                        }
                    })
                }
                if (matchesQuery(fullQuery, "Tema de cores")) item {
                    SettingsChoice("Tema de cores", ThemeChoice.entries, preview.theme, fullQuery, { it.label }) {
                        value -> update { it.copy(theme = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Cor dos nomes dos apps")) item {
                    SettingsColorRow(
                        "Cor dos nomes dos apps",
                        Color(preview.appLabelColorArgb.toInt()),
                        fullQuery,
                    ) { colorTarget = ColorTarget.APP_LABEL }
                }
                if (matchesQuery(fullQuery, "Cor das letras do alfabeto")) item {
                    SettingsColorRow(
                        "Cor das letras do alfabeto",
                        Color(preview.alphabetColorArgb.toInt()),
                        fullQuery,
                    ) { colorTarget = ColorTarget.ALPHABET }
                }
                if (matchesQuery(fullQuery, "Cor da bolha do alfabeto")) item {
                    SettingsColorRow(
                        "Cor da bolha do alfabeto",
                        if (preview.alphabetBubbleColorArgb == Long.MIN_VALUE) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color(preview.alphabetBubbleColorArgb.toInt())
                        },
                        fullQuery,
                        subtitle = "Padrão: Material You pastel",
                    ) { colorTarget = ColorTarget.ALPHABET_BUBBLE }
                }
                if (matchesQuery(fullQuery, "Fonte do launcher")) item {
                    SettingsChoice(
                        "Fonte do launcher",
                        FontChoice.entries,
                        preview.launcherFont,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(launcherFont = value) } }
                }
                if (matchesQuery(fullQuery, "Importar fonte externa do launcher")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Edit,
                        title = "Importar fonte externa do launcher (.ttf/otf)",
                        query = fullQuery,
                        subtitle = "Aplica em nomes e listas",
                    ) { importFont(FontTarget.LAUNCHER) }
                }
                if (matchesQuery(fullQuery, "Formato dos ícones")) item {
                    SettingsChoice("Formato dos ícones", IconShape.entries, preview.iconShape, fullQuery, { it.label }) {
                        value -> update { it.copy(iconShape = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Ícones temáticos")) item {
                    SettingsToggle(
                        "Ícones temáticos (Material You)",
                        preview.themedIcons,
                        fullQuery,
                        subtitle = "Usa a camada monocromática dos apps com as cores do tema",
                    ) { value -> update { it.copy(themedIcons = value) } }
                }
                if (matchesQuery(fullQuery, "Icon pack externo")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Star,
                        title = "Icon pack externo",
                        query = fullQuery,
                        subtitle = installedPacks.firstOrNull { it.packageName == preview.iconPackPackage }?.label
                            ?: "Nenhum (ícones originais)",
                    ) { showIconPacks = true }
                }
                if (matchesQuery(fullQuery, "Ícones dos favoritos")) item {
                    SettingsSlider(
                        "Ícones dos favoritos",
                        preview.favoriteIconSizeDp.toFloat(),
                        36f..64f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value ->
                        update { it.copy(favoriteIconSizeDp = value.toInt(), autoDpiEnabled = false) }
                    }
                }
                if (matchesQuery(fullQuery, "Ícones da lista")) item {
                    SettingsSlider(
                        "Ícones da lista",
                        preview.listIconSizeDp.toFloat(),
                        36f..56f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(listIconSizeDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Escurecimento do wallpaper")) item {
                    SettingsSlider(
                        "Escurecimento do wallpaper",
                        preview.scrimAlpha,
                        0f..0.85f,
                        fullQuery,
                        { "${(it * 100).toInt()}%" },
                    ) { value -> update { it.copy(scrimAlpha = value) } }
                }
                if (matchesQuery(fullQuery, "Perfil de som")) item {
                    SettingsChoice(
                        "Perfil de som",
                        dev.cloudly.launcher.settings.SoundProfile.entries,
                        preview.soundProfile,
                        fullQuery,
                        { it.label },
                    ) { value ->
                        update { it.copy(soundProfile = value) }
                        soundEngine?.profile = value
                        soundEngine?.playTap()
                    }
                }
                if (matchesQuery(fullQuery, "Volume dos efeitos sonoros")) item {
                    SettingsSlider(
                        "Volume dos efeitos sonoros",
                        preview.soundVolume,
                        0f..1f,
                        fullQuery,
                        { "${(it * 100).toInt()}%" },
                    ) { value ->
                        update { it.copy(soundVolume = value) }
                        soundEngine?.volume = value
                    }
                }
                if (matchesQuery(fullQuery, "Efeitos sonoros")) item {
                    SettingsToggle(
                        "Efeitos sonoros",
                        preview.soundEffectsEnabled,
                        fullQuery,
                        subtitle = "Cliques, pops e sons do Arcade",
                    ) { value ->
                        update { it.copy(soundEffectsEnabled = value) }
                        if (value) soundEngine?.playPop()
                    }
                }
                if (matchesQuery(fullQuery, "Desfoque do wallpaper")) item {
                    SettingsSlider(
                        "Desfoque do wallpaper",
                        preview.blurRadiusPx.toFloat(),
                        0f..80f,
                        fullQuery,
                        { "${it.toInt()}px" },
                    ) { value -> update { it.copy(blurRadiusPx = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Papel de parede do sistema")) item {
                    SettingsAction(
                        icon = MiniIcons.Wallpaper,
                        title = "Papel de parede do sistema",
                        query = fullQuery,
                    ) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
                    }
                }
            }
            SettingsCategory.ALPHABET -> {
                if (matchesQuery(fullQuery, "Posição do alfabeto")) item {
                    SettingsChoice(
                        "Posição do alfabeto",
                        AlphabetPosition.entries,
                        preview.alphabetPosition,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(alphabetPosition = value) } }
                }
                if (matchesQuery(fullQuery, "Altura da barra do alfabeto")) item {
                    SettingsSlider(
                        "Altura da barra do alfabeto",
                        preview.alphabetHeightPercent,
                        0.35f..0.95f,
                        fullQuery,
                        { "${(it * 100).toInt()}%" },
                    ) { value ->
                        update { it.copy(alphabetHeightPercent = value, autoDpiEnabled = false) }
                    }
                }
                if (matchesQuery(fullQuery, "Tamanho da fonte das letras")) item {
                    SettingsSlider(
                        "Tamanho da fonte das letras",
                        preview.alphabetFontSizeSp,
                        0f..18f,
                        fullQuery,
                        { if (it <= 0f) "Automático" else "${it.toInt()}sp" },
                    ) { value -> update { it.copy(alphabetFontSizeSp = value) } }
                }
                if (matchesQuery(fullQuery, "Peso da fonte das letras")) item {
                    SettingsChoice(
                        "Peso da fonte das letras",
                        listOf(400, 600, 700, 900),
                        preview.alphabetFontWeight,
                        fullQuery,
                        { if (it == 400) "Regular" else if (it == 900) "Black" else it.toString() },
                    ) { value -> update { it.copy(alphabetFontWeight = value) } }
                }
                if (matchesQuery(fullQuery, "Afastamento da borda")) item {
                    SettingsSlider(
                        "Afastamento da borda",
                        preview.alphabetHorizontalPaddingDp.toFloat(),
                        0f..24f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(alphabetHorizontalPaddingDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Tamanho da bolha")) item {
                    SettingsSlider(
                        "Tamanho da bolha",
                        preview.alphabetBubbleSizeDp.toFloat(),
                        36f..68f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(alphabetBubbleSizeDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Formato da bolha")) item {
                    SettingsChoice(
                        "Formato da bolha",
                        AlphabetBubbleShape.entries,
                        preview.alphabetBubbleShape,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(alphabetBubbleShape = value) } }
                }
                if (matchesQuery(fullQuery, "Posição vertical da barra do alfabeto")) item {
                    SettingsSlider(
                        "Posição vertical da barra do alfabeto",
                        preview.alphabetVerticalOffsetDp.toFloat(),
                        -120f..120f,
                        fullQuery,
                        { "${it.toInt()}dp" },
                    ) { value -> update { it.copy(alphabetVerticalOffsetDp = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Mostrar alfabeto em repouso")) item {
                    SettingsToggle(
                        "Mostrar alfabeto em repouso",
                        preview.showAlphabetAtRest,
                        fullQuery,
                    ) { value -> update { it.copy(showAlphabetAtRest = value) } }
                }
                if (matchesQuery(fullQuery, "Intensidade da onda")) item {
                    SettingsSlider(
                        "Intensidade da onda",
                        preview.waveIntensity,
                        0f..1.5f,
                        fullQuery,
                        { "${(it * 100).toInt()}%" },
                    ) { value -> update { it.copy(waveIntensity = value) } }
                }
                if (matchesQuery(fullQuery, "Rigidez da mola")) item {
                    SettingsChoice("Rigidez da mola", SpringStyle.entries, preview.springStyle, fullQuery, { it.label }) {
                        value -> update { it.copy(springStyle = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Vibração háptica")) item {
                    SettingsToggle("Vibração háptica", preview.hapticsEnabled, fullQuery) { value ->
                        update { it.copy(hapticsEnabled = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Boost 120Hz LTPO")) item {
                    SettingsToggle("Boost 120Hz LTPO", preview.boostRefreshRate, fullQuery) { value ->
                        update { it.copy(boostRefreshRate = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Botão flutuante")) item {
                    SettingsChoice("Botão flutuante", ButtonStyle.entries, preview.buttonStyle, fullQuery, { it.label }) {
                        value -> update { it.copy(buttonStyle = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Deslizar para baixo")) item {
                    SettingsChoice(
                        "Deslizar para baixo",
                        GestureAction.entries,
                        preview.gestureSwipeDown,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(gestureSwipeDown = value) } }
                }
                if (matchesQuery(fullQuery, "Deslizar para cima")) item {
                    SettingsChoice(
                        "Deslizar para cima",
                        GestureAction.entries,
                        preview.gestureSwipeUp,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(gestureSwipeUp = value) } }
                }
                if (matchesQuery(fullQuery, "Toque duplo na área vazia")) item {
                    SettingsChoice(
                        "Toque duplo na área vazia",
                        GestureAction.entries,
                        preview.gestureDoubleTap,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(gestureDoubleTap = value) } }
                }
            }
            SettingsCategory.SUPERNOVA -> {
                if (matchesQuery(fullQuery, "Colunas da grade")) item {
                    SettingsSlider(
                        "Colunas da grade",
                        preview.supernovaColumns.toFloat(),
                        4f..7f,
                        fullQuery,
                        { "${it.toInt()}" },
                    ) { value -> update { it.copy(supernovaColumns = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Linhas da grade")) item {
                    SettingsSlider(
                        "Linhas da grade",
                        preview.supernovaRows.toFloat(),
                        4f..8f,
                        fullQuery,
                        { "${it.toInt()}" },
                    ) { value -> update { it.copy(supernovaRows = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Subgrade (meia célula)")) item {
                    SettingsToggle("Subgrade (meia célula)", preview.supernovaSubgrid, fullQuery) { value ->
                        update { it.copy(supernovaSubgrid = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Páginas da tela inicial")) item {
                    SettingsSlider(
                        "Páginas da tela inicial",
                        preview.supernovaPageCount.toFloat(),
                        1f..7f,
                        fullQuery,
                        { "${it.toInt()}" },
                    ) { value -> update { it.copy(supernovaPageCount = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Transição de páginas")) item {
                    SettingsChoice(
                        "Transição de páginas",
                        PageTransitionEffect.entries,
                        preview.supernovaPageTransition,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(supernovaPageTransition = value) } }
                }
                if (matchesQuery(fullQuery, "Mostrar nomes na grade")) item {
                    SettingsToggle("Mostrar nomes na grade", preview.supernovaShowLabels, fullQuery) { value ->
                        update { it.copy(supernovaShowLabels = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Tamanho da fonte dos nomes")) item {
                    SettingsSlider(
                        "Tamanho da fonte dos nomes",
                        preview.supernovaLabelFontSizeSp,
                        9f..16f,
                        fullQuery,
                        { "${it.toInt()}sp" },
                    ) { value -> update { it.copy(supernovaLabelFontSizeSp = value) } }
                }
                if (matchesQuery(fullQuery, "Dock inferior")) item {
                    SettingsToggle("Dock inferior", preview.supernovaDockEnabled, fullQuery) { value ->
                        update { it.copy(supernovaDockEnabled = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Estilo do dock")) item {
                    SettingsChoice(
                        "Estilo do dock",
                        DockStyle.entries,
                        preview.supernovaDockStyle,
                        fullQuery,
                        { it.label },
                    ) { value -> update { it.copy(supernovaDockStyle = value) } }
                }
                if (matchesQuery(fullQuery, "Ícones no dock")) item {
                    SettingsSlider(
                        "Ícones no dock",
                        preview.supernovaDockColumns.toFloat(),
                        4f..7f,
                        fullQuery,
                        { "${it.toInt()}" },
                    ) { value -> update { it.copy(supernovaDockColumns = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Páginas do dock")) item {
                    SettingsSlider(
                        "Páginas do dock",
                        preview.supernovaDockPages.toFloat(),
                        1f..3f,
                        fullQuery,
                        { "${it.toInt()}" },
                    ) { value -> update { it.copy(supernovaDockPages = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Colunas da gaveta")) item {
                    SettingsSlider(
                        "Colunas da gaveta",
                        preview.supernovaDrawerColumns.toFloat(),
                        3f..6f,
                        fullQuery,
                        { "${it.toInt()}" },
                    ) { value -> update { it.copy(supernovaDrawerColumns = value.toInt()) } }
                }
                if (matchesQuery(fullQuery, "Gaveta em lista A-Z")) item {
                    SettingsToggle("Gaveta em lista A-Z", preview.supernovaDrawerListMode, fullQuery) { value ->
                        update { it.copy(supernovaDrawerListMode = value) }
                    }
                }
                if (matchesQuery(fullQuery, "Abas de categorias na gaveta")) item {
                    SettingsToggle("Abas de categorias na gaveta", preview.supernovaDrawerCategories, fullQuery) { value ->
                        update { it.copy(supernovaDrawerCategories = value) }
                    }
                }
            }
            SettingsCategory.APPS -> {
                if (matchesQuery(fullQuery, "Apps ocultos")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Close,
                        title = "Apps ocultos",
                        query = fullQuery,
                        subtitle = "${preview.hiddenApps.size} ocultos",
                    ) { showHidden = true }
                }
                if (matchesQuery(fullQuery, "Renomear apps")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Edit,
                        title = "Renomear apps",
                        query = fullQuery,
                        subtitle = "Nome customizado por app",
                    ) { showRename = true }
                }
                if (matchesQuery(fullQuery, "Modo consciente")) item {
                    SettingsAction(
                        icon = MiniIcons.Clock,
                        title = "Modo consciente",
                        query = fullQuery,
                        subtitle = "${preview.mindfulApps.size} apps com pausa de 3s",
                    ) { showMindful = true }
                }
            }
            SettingsCategory.ABOUT -> {
                if (matchesQuery(fullQuery, "Exportar configurações")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Share,
                        title = "Exportar configurações (.json)",
                        query = fullQuery,
                        subtitle = "Salva um backup de tudo",
                    ) { exportLauncher.launch("miniui-settings.json") }
                }
                if (matchesQuery(fullQuery, "Importar configurações")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Refresh,
                        title = "Importar configurações (.json)",
                        query = fullQuery,
                        subtitle = "Restaura um backup salvo",
                    ) { importLauncher.launch(arrayOf("application/json", "text/*")) }
                }
                if (matchesQuery(fullQuery, "Refazer apresentação inicial")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Refresh,
                        title = "Refazer apresentação inicial (Onboarding)",
                        query = fullQuery,
                        subtitle = "Abre o assistente de boas-vindas novamente",
                    ) {
                        update { it.copy(onboardingCompleted = false) }
                        onRestartOnboarding()
                    }
                }
                if (matchesQuery(fullQuery, "Launcher padrão")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Home,
                        title = "Launcher padrão",
                        query = fullQuery,
                        subtitle = if (isDefaultLauncher) "MiniUI já é a tela inicial"
                        else "Definir MiniUI como tela inicial",
                    ) { onRequestDefault() }
                }
                if (matchesQuery(fullQuery, "Trocar de Launcher")) item {
                    SettingsAction(
                        icon = Icons.Rounded.Home,
                        title = "Trocar de Launcher / Voltar ao Padrão",
                        query = fullQuery,
                        subtitle = "Abrir o launcher original ou outro instalado",
                    ) { showLauncherSwitcher = true }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    if (category != null) categoryName = null else onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White,
                    )
                }
                Text(
                    text = category?.title ?: "Configurações",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (category == null) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar configuração", color = Color.White.copy(alpha = 0.4f)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.4f))
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.06f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val active = category
                if (active == null && query.isBlank()) {
                    item { OrionHeader(isDefaultLauncher, onRequestDefault) }
                    item {
                        OrionQuickToggles(
                            settings = preview,
                            update = ::update,
                            onOpenArcade = onOpenArcade,
                            onSwitchLauncher = { showLauncherSwitcher = true },
                            onShockwave = { shockwave++ },
                        )
                    }
                    item {
                        OrionBentoGrid(
                            order = bentoOrder(preview),
                            reorderMode = reorderBento,
                            onToggleReorder = { reorderBento = !reorderBento },
                            onOpen = { key -> if (key == "ARCADE") onOpenArcade() else categoryName = key },
                            onReorder = { from, to ->
                                val list = bentoOrder(preview).toMutableList()
                                if (from in list.indices && to in list.indices) {
                                    val item = list.removeAt(from)
                                    list.add(to, item)
                                    update { it.copy(bentoCategoryOrder = list) }
                                }
                            },
                        )
                    }
                    item { CreatorFooter() }
                } else if (active == null) {
                    SettingsCategory.entries.forEach { entry ->
                        item(key = "header-${entry.name}") { SettingsSectionTitle(entry.title) }
                        categoryItems(entry, query)
                    }
                } else {
                    if (active in listOf(
                            SettingsCategory.HOME,
                            SettingsCategory.CLOCK,
                            SettingsCategory.APPEARANCE,
                            SettingsCategory.ALPHABET,
                        )
                    ) {
                        item(key = "live-preview") {
                            LivePreviewCard(active, preview, apps, appRepository, iconCache)
                        }
                    }
                    categoryItems(active, "")
                    item { CreatorFooter() }
                }
            }
        }
    }
        LauncherChoiceShockwave(
            trigger = shockwave,
            modifier = Modifier.fillMaxSize(),
            onBoost = onBoost,
        )
    }

    if (showHidden) {
        HiddenAppsDialog(
            apps = apps,
            hidden = preview.hiddenApps,
            onToggle = { key, hidden ->
                update { s ->
                    s.copy(hiddenApps = if (hidden) s.hiddenApps + key else s.hiddenApps - key)
                }
            },
            onDismiss = { showHidden = false },
        )
    }

    if (showMindful) {
        HiddenAppsDialog(
            apps = apps,
            hidden = preview.mindfulApps,
            onToggle = { key, marked ->
                update { s ->
                    s.copy(mindfulApps = if (marked) s.mindfulApps + key else s.mindfulApps - key)
                }
            },
            onDismiss = { showMindful = false },
            title = "Modo consciente",
            subtitle = "Pausa de 3s antes de abrir estes apps",
        )
    }

    if (showRename) {
        RenameAppsDialog(
            apps = apps,
            customLabels = preview.customLabels,
            onDismiss = { showRename = false },
            onSave = { labels -> update { it.copy(customLabels = labels) } },
        )
    }

    if (showLauncherSwitcher) {
        LauncherSwitcherDialog(onDismiss = { showLauncherSwitcher = false })
    }

    if (showIconPacks) {
        IconPackDialog(
            packs = installedPacks,
            selected = preview.iconPackPackage,
            onSelect = { pack ->
                update { it.copy(iconPackPackage = pack) }
                iconCache.clear()
                showIconPacks = false
            },
            onDismiss = { showIconPacks = false },
        )
    }

    colorTarget?.let { target ->
        ColorPickerDialog(
            title = target.title,
            initial = colorFor(target, preview),
            allowReset = target.allowReset,
            onDismiss = { colorTarget = null },
            onPick = { picked -> update { applyColor(target, picked, it) } },
        )
    }

    if (createFolder) {
        FolderAppsDialog(
            initial = null,
            apps = apps,
            onSave = { folder ->
                update { s -> s.copy(folders = s.folders + folder) }
                createFolder = false
            },
            onDismiss = { createFolder = false },
        )
    }

    folderEditor?.let { folder ->
        FolderAppsDialog(
            initial = folder,
            apps = apps,
            onSave = { edited ->
                update { s ->
                    s.copy(
                        folders = s.folders.map {
                            if (it.name == folder.name) edited else it
                        }
                    )
                }
                folderEditor = null
            },
            onDismiss = { folderEditor = null },
        )
    }
}

@Composable
private fun LivePreviewCard(
    category: SettingsCategory,
    settings: LauncherSettings,
    apps: List<AppEntry>,
    appRepository: dev.cloudly.launcher.data.AppRepository,
    iconCache: IconCache,
) {
    val fontClock = FontManager.familyFor(settings.clockFont)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
            .padding(14.dp)
    ) {
        Text(
            "PRÉVIA AO VIVO",
            style = androidx.compose.ui.text.TextStyle(
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 9.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (category != SettingsCategory.ALPHABET) {
                ClockText(
                    style = if (settings.clockStyle == ClockStyle.HIDDEN) ClockStyle.STACKED_BOLD
                    else settings.clockStyle,
                    sizeSp = (settings.clockSizeSp * 0.36f).coerceAtLeast(18f),
                    use24Hour = settings.use24Hour,
                    showDate = settings.showDate,
                    showBattery = false,
                    color = Color(settings.clockColorArgb.toInt()),
                    fontFamily = fontClock,
                    alignment = settings.clockAlignment,
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    listOf('A', 'F', 'M', 'S', 'Z').forEach { letter ->
                        Text(
                            letter.toString(),
                            color = Color(settings.alphabetColorArgb.toInt()).copy(alpha = 0.94f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                apps.take(3).forEach { entry ->
                    AppIcon(
                        entry,
                        appRepository,
                        iconCache,
                        30.dp,
                        iconPack = settings.iconPackPackage,
                        themedIcons = settings.themedIcons,
                        iconShape = settings.iconShape,
                    )
                }
            }
            if (category == SettingsCategory.ALPHABET) {
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val bubble = if (settings.alphabetBubbleColorArgb == Long.MIN_VALUE) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color(settings.alphabetBubbleColorArgb.toInt())
                    }
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(bubble),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "M",
                            color = if (bubble.luminance() > 0.5f) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetsCarousel(onApply: (AppearancePreset) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text("Presets visuais", color = Color.White, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            appearancePresets.forEach { preset ->
                Column(
                    Modifier
                        .width(132.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardBackground)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .bouncyPress(onClick = { onApply(preset) })
                        .padding(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF8BE9F2)))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(preset.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        preset.clockStyle.label,
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesManager(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    update: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onCreateFolder: () -> Unit,
    onEditFolder: (FavoriteFolder) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Text("Favoritos (ordem da Home)", color = Color.White, fontSize = 15.sp)
        settings.favoriteKeys.forEachIndexed { index, key ->
            val entry = apps.firstOrNull { it.key == key }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = settings.customLabels[key] ?: entry?.label ?: key,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = {
                    if (index > 0) {
                        update { s -> s.copy(favoriteKeys = s.favoriteKeys.move(index, index - 1)) }
                    }
                }) {
                    Icon(Icons.Rounded.KeyboardArrowUp, "Mover para cima", tint = Color.White)
                }
                IconButton(onClick = {
                    if (index < settings.favoriteKeys.lastIndex) {
                        update { s -> s.copy(favoriteKeys = s.favoriteKeys.move(index, index + 1)) }
                    }
                }) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Mover para baixo", tint = Color.White)
                }
                IconButton(onClick = {
                    update { s ->
                        s.copy(
                            favoriteKeys = s.favoriteKeys - key,
                            folders = s.folders.map { folder -> folder.copy(keys = folder.keys - key) },
                        )
                    }
                }) {
                    Icon(Icons.Rounded.Close, "Remover", tint = Color(0xFFFF6B6B))
                }
            }
        }
        settings.folders.forEach { folder ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pasta: ${folder.name} (${folder.keys.size})",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { onEditFolder(folder) }) {
                    Icon(Icons.Rounded.Edit, "Editar pasta", tint = Color.White)
                }
                IconButton(onClick = {
                    update { s -> s.copy(folders = s.folders.filterNot { it.name == folder.name }) }
                }) {
                    Icon(Icons.Rounded.Delete, "Excluir pasta", tint = Color(0xFFFF6B6B))
                }
            }
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.06f))
                .bouncyPress(onClick = onCreateFolder)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Nova pasta", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
        }
    }
}

private fun colorFor(target: ColorTarget, settings: LauncherSettings): Color = when (target) {
    ColorTarget.CLOCK -> Color(settings.clockColorArgb.toInt())
    ColorTarget.APP_LABEL -> Color(settings.appLabelColorArgb.toInt())
    ColorTarget.ALPHABET -> Color(settings.alphabetColorArgb.toInt())
    ColorTarget.ALPHABET_BUBBLE ->
        if (settings.alphabetBubbleColorArgb == Long.MIN_VALUE) Color(0xFFD0BCFF)
        else Color(settings.alphabetBubbleColorArgb.toInt())
}

private fun applyColor(
    target: ColorTarget,
    color: Color?,
    settings: LauncherSettings,
): LauncherSettings {
    val argb = color?.toArgb()?.toLong() ?: Long.MIN_VALUE
    return when (target) {
        ColorTarget.CLOCK -> settings.copy(clockColorArgb = argb)
        ColorTarget.APP_LABEL -> settings.copy(appLabelColorArgb = argb)
        ColorTarget.ALPHABET -> settings.copy(alphabetColorArgb = argb)
        ColorTarget.ALPHABET_BUBBLE -> settings.copy(alphabetBubbleColorArgb = argb)
    }
}

private fun bentoOrder(settings: LauncherSettings): List<String> {
    val defaults = SettingsCategory.entries.map { it.name } + "ARCADE"
    val saved = settings.bentoCategoryOrder.filter { it in defaults }
    return saved + defaults.filter { it !in saved }
}

@Composable
private fun AutoDpiCard(
    enabled: Boolean,
    description: String,
    onToggle: (Boolean) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .clickable { onToggle(!enabled) }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Modo Auto DPI",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(description, color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
            }
            Text(
                if (enabled) "Ativado" else "Desativado",
                color = if (enabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private fun List<String>.move(from: Int, to: Int): List<String> {
    if (from !in indices || to !in indices) return this
    val mutable = toMutableList()
    val item = mutable.removeAt(from)
    mutable.add(to, item)
    return mutable
}
