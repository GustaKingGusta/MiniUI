package dev.cloudly.launcher.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

val Context.miniUIDataStore: DataStore<Preferences> by preferencesDataStore(name = "miniui_settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saveJob: kotlinx.coroutines.Job? = null
    private val _settings = MutableStateFlow(LauncherSettings())

    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    init {
        scope.launch {
            _settings.value = dataStore.data.first().toSettings()
            dataStore.data.collect { preferences ->
                if (saveJob?.isActive != true) {
                    _settings.value = preferences.toSettings()
                }
            }
        }
    }

    fun save(value: LauncherSettings) {
        _settings.value = value
        saveJob?.cancel()
        saveJob = scope.launch {
            kotlinx.coroutines.delay(120)
            dataStore.edit { it.fromSettings(value) }
        }
    }

    suspend fun saveNow(value: LauncherSettings) {
        dataStore.edit { it.fromSettings(value) }
    }
}

private object Keys {
    val onboarding = booleanPreferencesKey("onboarding_completed")
    val layoutMode = stringPreferencesKey("layout_mode")
    val autoDpi = booleanPreferencesKey("auto_dpi")
    val homeMode = stringPreferencesKey("home_mode")
    val clockStyle = stringPreferencesKey("clock_style")
    val clockSize = floatPreferencesKey("clock_size")
    val clockAlignment = stringPreferencesKey("clock_alignment")
    val clockColor = longPreferencesKey("clock_color")
    val clockFont = stringPreferencesKey("clock_font")
    val launcherFont = stringPreferencesKey("launcher_font")
    val appLabelColor = longPreferencesKey("app_label_color")
    val alphabetColor = longPreferencesKey("alphabet_color")
    val alphabetBubbleColor = longPreferencesKey("alphabet_bubble_color")
    val use24Hour = booleanPreferencesKey("use_24_hour")
    val showDate = booleanPreferencesKey("show_date")
    val showBattery = booleanPreferencesKey("show_battery")
    val showStatusBar = booleanPreferencesKey("show_status_bar")
    val scrimAlpha = floatPreferencesKey("scrim_alpha")
    val blurRadius = intPreferencesKey("blur_radius")
    val theme = stringPreferencesKey("theme")
    val favoriteIconSize = intPreferencesKey("favorite_icon_size")
    val listIconSize = intPreferencesKey("list_icon_size")
    val iconShape = stringPreferencesKey("icon_shape")
    val themedIcons = booleanPreferencesKey("themed_icons")
    val showFavoriteLabels = booleanPreferencesKey("show_favorite_labels")
    val hideListLabels = booleanPreferencesKey("hide_list_labels")
    val favoritesAlignment = stringPreferencesKey("favorites_alignment")
    val favoritesTopOffset = intPreferencesKey("favorites_top_offset")
    val favoritesSpacing = intPreferencesKey("favorites_spacing")
    val favoritesMargin = intPreferencesKey("favorites_margin")
    val favoritesLabelGap = intPreferencesKey("favorites_label_gap")
    val favoritesLayout = stringPreferencesKey("favorites_layout")
    val verticalOffset = intPreferencesKey("vertical_offset")
    val listSpacing = intPreferencesKey("list_spacing")
    val listFontSize = intPreferencesKey("list_font_size")
    val alphabetAtRest = booleanPreferencesKey("alphabet_at_rest")
    val alphabetPosition = stringPreferencesKey("alphabet_position")
    val alphabetHeight = floatPreferencesKey("alphabet_height")
    val alphabetOffset = intPreferencesKey("alphabet_offset")
    val alphabetHpad = intPreferencesKey("alphabet_hpad")
    val alphabetFontSize = floatPreferencesKey("alphabet_font_size")
    val alphabetFontWeight = intPreferencesKey("alphabet_font_weight")
    val alphabetBubbleSize = intPreferencesKey("alphabet_bubble_size")
    val alphabetBubbleShape = stringPreferencesKey("alphabet_bubble_shape")
    val waveIntensity = floatPreferencesKey("wave_intensity")
    val springStyle = stringPreferencesKey("spring_style")
    val haptics = booleanPreferencesKey("haptics")
    val boostRefresh = booleanPreferencesKey("boost_refresh")
    val buttonStyle = stringPreferencesKey("button_style")
    val signature = booleanPreferencesKey("signature")
    val swipeDown = stringPreferencesKey("swipe_down")
    val swipeUp = stringPreferencesKey("swipe_up")
    val doubleTap = stringPreferencesKey("double_tap")
    val mediaPlayer = booleanPreferencesKey("media_player")
    val notificationPreviews = booleanPreferencesKey("notification_previews")
    val soundEffects = booleanPreferencesKey("sound_effects")
    val soundProfile = stringPreferencesKey("sound_profile")
    val soundVolume = floatPreferencesKey("sound_volume")
    val bentoOrder = stringPreferencesKey("bento_order")
    val arcadeHorizontal = booleanPreferencesKey("arcade_horizontal")
    val arcadeHud = booleanPreferencesKey("arcade_hud")
    val arcadePinned = stringSetPreferencesKey("arcade_pinned")
    val arcadeRomTree = stringPreferencesKey("arcade_rom_tree")
    val arcadeEmulator = stringPreferencesKey("arcade_emulator")
    val snColumns = intPreferencesKey("sn_columns")
    val snRows = intPreferencesKey("sn_rows")
    val snPages = intPreferencesKey("sn_pages")
    val snSubgrid = booleanPreferencesKey("sn_subgrid")
    val snShowLabels = booleanPreferencesKey("sn_show_labels")
    val snLabelSize = floatPreferencesKey("sn_label_size")
    val snLabelColor = longPreferencesKey("sn_label_color")
    val snDockEnabled = booleanPreferencesKey("sn_dock_enabled")
    val snDockColumns = intPreferencesKey("sn_dock_columns")
    val snDockPages = intPreferencesKey("sn_dock_pages")
    val snDockStyle = stringPreferencesKey("sn_dock_style")
    val snDrawerColumns = intPreferencesKey("sn_drawer_columns")
    val snDrawerList = booleanPreferencesKey("sn_drawer_list")
    val snDrawerCategories = booleanPreferencesKey("sn_drawer_categories")
    val snTransition = stringPreferencesKey("sn_transition")
    val snGridKeys = stringPreferencesKey("sn_grid_keys")
    val dockKeys = stringPreferencesKey("dock_keys")
    val placedWidgets = stringPreferencesKey("placed_widgets")
    val favoriteKeys = stringPreferencesKey("favorite_keys")
    val favoritesInitialized = booleanPreferencesKey("favorites_initialized")
    val hiddenApps = stringSetPreferencesKey("hidden_apps")
    val customLabels = stringPreferencesKey("custom_labels")
    val iconPack = stringPreferencesKey("icon_pack")
    val folders = stringPreferencesKey("folders")
    val launchCounts = stringPreferencesKey("launch_counts")
    val recentApps = stringPreferencesKey("recent_apps")
    val mindfulApps = stringSetPreferencesKey("mindful_apps")
}

private inline fun <reified T : Enum<T>> Preferences.enumOr(key: Preferences.Key<String>, fallback: T): T {
    val raw = this[key] ?: return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}

private fun Preferences.toSettings(): LauncherSettings = LauncherSettings(
    onboardingCompleted = this[Keys.onboarding] ?: false,
    launcherLayoutMode = enumOr(Keys.layoutMode, LauncherLayoutMode.VERTICAL),
    autoDpiEnabled = this[Keys.autoDpi] ?: true,
    homeMode = enumOr(Keys.homeMode, HomeMode.FAVORITES),
    clockStyle = enumOr(Keys.clockStyle, ClockStyle.STACKED_BOLD),
    clockSizeSp = this[Keys.clockSize] ?: 76f,
    clockAlignment = enumOr(Keys.clockAlignment, ClockAlignment.START),
    clockColorArgb = this[Keys.clockColor] ?: 0xFFFFFFFFL,
    clockFont = enumOr(Keys.clockFont, FontChoice.SANS),
    launcherFont = enumOr(Keys.launcherFont, FontChoice.SANS),
    appLabelColorArgb = this[Keys.appLabelColor] ?: 0xFFFFFFFFL,
    alphabetColorArgb = this[Keys.alphabetColor] ?: 0xFFFFFFFFL,
    alphabetBubbleColorArgb = this[Keys.alphabetBubbleColor] ?: Long.MIN_VALUE,
    use24Hour = this[Keys.use24Hour] ?: true,
    showDate = this[Keys.showDate] ?: true,
    showBattery = this[Keys.showBattery] ?: true,
    showSystemStatusBar = this[Keys.showStatusBar] ?: false,
    scrimAlpha = this[Keys.scrimAlpha] ?: 0f,
    blurRadiusPx = this[Keys.blurRadius] ?: 0,
    theme = enumOr(Keys.theme, ThemeChoice.MATERIAL_YOU),
    favoriteIconSizeDp = this[Keys.favoriteIconSize] ?: 48,
    listIconSizeDp = this[Keys.listIconSize] ?: 46,
    iconShape = enumOr(Keys.iconShape, IconShape.CIRCLE),
    themedIcons = this[Keys.themedIcons] ?: false,
    showFavoriteLabels = this[Keys.showFavoriteLabels] ?: false,
    hideListLabels = this[Keys.hideListLabels] ?: false,
    favoritesAlignment = enumOr(Keys.favoritesAlignment, FavoritesAlignment.START),
    favoritesTopOffsetDp = this[Keys.favoritesTopOffset] ?: 0,
    favoritesSpacingDp = this[Keys.favoritesSpacing] ?: 16,
    favoritesHorizontalMarginDp = this[Keys.favoritesMargin] ?: 28,
    favoritesIconLabelGapDp = this[Keys.favoritesLabelGap] ?: 4,
    favoritesLayoutStyle = enumOr(Keys.favoritesLayout, FavoritesLayoutStyle.VERTICAL_LIST),
    homeVerticalOffsetDp = this[Keys.verticalOffset] ?: 0,
    listSpacingDp = this[Keys.listSpacing] ?: 4,
    listFontSizeSp = this[Keys.listFontSize] ?: 19,
    showAlphabetAtRest = this[Keys.alphabetAtRest] ?: true,
    alphabetPosition = enumOr(Keys.alphabetPosition, AlphabetPosition.RIGHT),
    alphabetHeightPercent = this[Keys.alphabetHeight] ?: 0.74f,
    alphabetVerticalOffsetDp = this[Keys.alphabetOffset] ?: 0,
    alphabetHorizontalPaddingDp = this[Keys.alphabetHpad] ?: 6,
    alphabetFontSizeSp = this[Keys.alphabetFontSize] ?: 0f,
    alphabetFontWeight = this[Keys.alphabetFontWeight] ?: 700,
    alphabetBubbleSizeDp = this[Keys.alphabetBubbleSize] ?: 48,
    alphabetBubbleShape = enumOr(Keys.alphabetBubbleShape, AlphabetBubbleShape.CIRCLE),
    waveIntensity = this[Keys.waveIntensity] ?: 1f,
    springStyle = enumOr(Keys.springStyle, SpringStyle.NIAGARA),
    hapticsEnabled = this[Keys.haptics] ?: true,
    boostRefreshRate = this[Keys.boostRefresh] ?: true,
    buttonStyle = enumOr(Keys.buttonStyle, ButtonStyle.HIDDEN),
    showSignatureOnHome = this[Keys.signature] ?: false,
    gestureSwipeDown = enumOr(Keys.swipeDown, GestureAction.OPEN_NOTIFICATIONS),
    gestureSwipeUp = enumOr(Keys.swipeUp, GestureAction.OPEN_DRAWER),
    gestureDoubleTap = enumOr(Keys.doubleTap, GestureAction.LOCK_SCREEN),
    mediaPlayerEnabled = this[Keys.mediaPlayer] ?: true,
    notificationPreviews = this[Keys.notificationPreviews] ?: false,
    soundEffectsEnabled = this[Keys.soundEffects] ?: true,
    soundProfile = enumOr(Keys.soundProfile, SoundProfile.CRISP),
    soundVolume = this[Keys.soundVolume] ?: 0.65f,
    bentoCategoryOrder = (this[Keys.bentoOrder] ?: "").split('\u0001').filter { it.isNotBlank() },
    arcadeHorizontalMode = this[Keys.arcadeHorizontal] ?: true,
    arcadeShowHud = this[Keys.arcadeHud] ?: true,
    arcadePinnedGames = this[Keys.arcadePinned] ?: emptySet(),
    arcadeRomTreeUri = this[Keys.arcadeRomTree]?.takeIf { it.isNotBlank() },
    arcadePreferredEmulator = this[Keys.arcadeEmulator]?.takeIf { it.isNotBlank() },
    supernovaColumns = this[Keys.snColumns] ?: 4,
    supernovaRows = this[Keys.snRows] ?: 6,
    supernovaPageCount = this[Keys.snPages] ?: 1,
    supernovaSubgrid = this[Keys.snSubgrid] ?: false,
    supernovaShowLabels = this[Keys.snShowLabels] ?: true,
    supernovaLabelFontSizeSp = this[Keys.snLabelSize] ?: 12f,
    supernovaLabelColorArgb = this[Keys.snLabelColor] ?: 0xFFFFFFFFL,
    supernovaDockEnabled = this[Keys.snDockEnabled] ?: true,
    supernovaDockColumns = this[Keys.snDockColumns] ?: 5,
    supernovaDockPages = this[Keys.snDockPages] ?: 1,
    supernovaDockStyle = enumOr(Keys.snDockStyle, DockStyle.PILL_GLASS),
    supernovaDrawerColumns = this[Keys.snDrawerColumns] ?: 4,
    supernovaDrawerListMode = this[Keys.snDrawerList] ?: false,
    supernovaDrawerCategories = this[Keys.snDrawerCategories] ?: true,
    supernovaPageTransition = enumOr(Keys.snTransition, PageTransitionEffect.SLIDE),
    supernovaGridKeys = (this[Keys.snGridKeys] ?: "").split('\u0001').filter { it.isNotBlank() },
    dockKeys = (this[Keys.dockKeys] ?: "").split('\u0001').filter { it.isNotBlank() },
    placedWidgets = decodeWidgets(this[Keys.placedWidgets]),
    favoriteKeys = (this[Keys.favoriteKeys] ?: "").split('\u0001').filter { it.isNotBlank() },
    favoritesInitialized = this[Keys.favoritesInitialized] ?: false,
    hiddenApps = this[Keys.hiddenApps] ?: emptySet(),
    customLabels = decodeLabels(this[Keys.customLabels]),
    iconPackPackage = this[Keys.iconPack]?.takeIf { it.isNotBlank() },
    folders = decodeFolders(this[Keys.folders]),
    launchCounts = decodeCounts(this[Keys.launchCounts]),
    recentApps = (this[Keys.recentApps] ?: "").split('\u0001').filter { it.isNotBlank() },
    mindfulApps = this[Keys.mindfulApps] ?: emptySet(),
)

private fun androidx.datastore.preferences.core.MutablePreferences.fromSettings(value: LauncherSettings) {
    this[Keys.onboarding] = value.onboardingCompleted
    this[Keys.layoutMode] = value.launcherLayoutMode.name
    this[Keys.autoDpi] = value.autoDpiEnabled
    this[Keys.homeMode] = value.homeMode.name
    this[Keys.clockStyle] = value.clockStyle.name
    this[Keys.clockSize] = value.clockSizeSp
    this[Keys.clockAlignment] = value.clockAlignment.name
    this[Keys.clockColor] = value.clockColorArgb
    this[Keys.clockFont] = value.clockFont.name
    this[Keys.launcherFont] = value.launcherFont.name
    this[Keys.appLabelColor] = value.appLabelColorArgb
    this[Keys.alphabetColor] = value.alphabetColorArgb
    this[Keys.alphabetBubbleColor] = value.alphabetBubbleColorArgb
    this[Keys.use24Hour] = value.use24Hour
    this[Keys.showDate] = value.showDate
    this[Keys.showBattery] = value.showBattery
    this[Keys.showStatusBar] = value.showSystemStatusBar
    this[Keys.scrimAlpha] = value.scrimAlpha
    this[Keys.blurRadius] = value.blurRadiusPx
    this[Keys.theme] = value.theme.name
    this[Keys.favoriteIconSize] = value.favoriteIconSizeDp
    this[Keys.listIconSize] = value.listIconSizeDp
    this[Keys.iconShape] = value.iconShape.name
    this[Keys.themedIcons] = value.themedIcons
    this[Keys.showFavoriteLabels] = value.showFavoriteLabels
    this[Keys.hideListLabels] = value.hideListLabels
    this[Keys.favoritesAlignment] = value.favoritesAlignment.name
    this[Keys.favoritesTopOffset] = value.favoritesTopOffsetDp
    this[Keys.favoritesSpacing] = value.favoritesSpacingDp
    this[Keys.favoritesMargin] = value.favoritesHorizontalMarginDp
    this[Keys.favoritesLabelGap] = value.favoritesIconLabelGapDp
    this[Keys.favoritesLayout] = value.favoritesLayoutStyle.name
    this[Keys.verticalOffset] = value.homeVerticalOffsetDp
    this[Keys.listSpacing] = value.listSpacingDp
    this[Keys.listFontSize] = value.listFontSizeSp
    this[Keys.alphabetAtRest] = value.showAlphabetAtRest
    this[Keys.alphabetPosition] = value.alphabetPosition.name
    this[Keys.alphabetHeight] = value.alphabetHeightPercent
    this[Keys.alphabetOffset] = value.alphabetVerticalOffsetDp
    this[Keys.alphabetHpad] = value.alphabetHorizontalPaddingDp
    this[Keys.alphabetFontSize] = value.alphabetFontSizeSp
    this[Keys.alphabetFontWeight] = value.alphabetFontWeight
    this[Keys.alphabetBubbleSize] = value.alphabetBubbleSizeDp
    this[Keys.alphabetBubbleShape] = value.alphabetBubbleShape.name
    this[Keys.waveIntensity] = value.waveIntensity
    this[Keys.springStyle] = value.springStyle.name
    this[Keys.haptics] = value.hapticsEnabled
    this[Keys.boostRefresh] = value.boostRefreshRate
    this[Keys.buttonStyle] = value.buttonStyle.name
    this[Keys.signature] = value.showSignatureOnHome
    this[Keys.swipeDown] = value.gestureSwipeDown.name
    this[Keys.swipeUp] = value.gestureSwipeUp.name
    this[Keys.doubleTap] = value.gestureDoubleTap.name
    this[Keys.mediaPlayer] = value.mediaPlayerEnabled
    this[Keys.notificationPreviews] = value.notificationPreviews
    this[Keys.soundEffects] = value.soundEffectsEnabled
    this[Keys.soundProfile] = value.soundProfile.name
    this[Keys.soundVolume] = value.soundVolume
    this[Keys.bentoOrder] = value.bentoCategoryOrder.joinToString("\u0001")
    this[Keys.arcadeHorizontal] = value.arcadeHorizontalMode
    this[Keys.arcadeHud] = value.arcadeShowHud
    this[Keys.arcadePinned] = value.arcadePinnedGames
    this[Keys.arcadeRomTree] = value.arcadeRomTreeUri ?: ""
    this[Keys.arcadeEmulator] = value.arcadePreferredEmulator ?: ""
    this[Keys.snColumns] = value.supernovaColumns
    this[Keys.snRows] = value.supernovaRows
    this[Keys.snPages] = value.supernovaPageCount
    this[Keys.snSubgrid] = value.supernovaSubgrid
    this[Keys.snShowLabels] = value.supernovaShowLabels
    this[Keys.snLabelSize] = value.supernovaLabelFontSizeSp
    this[Keys.snLabelColor] = value.supernovaLabelColorArgb
    this[Keys.snDockEnabled] = value.supernovaDockEnabled
    this[Keys.snDockColumns] = value.supernovaDockColumns
    this[Keys.snDockPages] = value.supernovaDockPages
    this[Keys.snDockStyle] = value.supernovaDockStyle.name
    this[Keys.snDrawerColumns] = value.supernovaDrawerColumns
    this[Keys.snDrawerList] = value.supernovaDrawerListMode
    this[Keys.snDrawerCategories] = value.supernovaDrawerCategories
    this[Keys.snTransition] = value.supernovaPageTransition.name
    this[Keys.snGridKeys] = value.supernovaGridKeys.joinToString("\u0001")
    this[Keys.dockKeys] = value.dockKeys.joinToString("\u0001")
    this[Keys.placedWidgets] = encodeWidgets(value.placedWidgets)
    this[Keys.favoriteKeys] = value.favoriteKeys.joinToString("\u0001")
    this[Keys.favoritesInitialized] = value.favoritesInitialized
    this[Keys.hiddenApps] = value.hiddenApps
    this[Keys.customLabels] = encodeLabels(value.customLabels)
    this[Keys.iconPack] = value.iconPackPackage ?: ""
    this[Keys.folders] = encodeFolders(value.folders)
    this[Keys.launchCounts] = encodeCounts(value.launchCounts)
    this[Keys.recentApps] = value.recentApps.joinToString("\u0001")
    this[Keys.mindfulApps] = value.mindfulApps
}

private fun decodeLabels(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val json = JSONObject(raw)
        buildMap {
            json.keys().forEach { key -> put(key, json.getString(key)) }
        }
    }.getOrDefault(emptyMap())
}

private fun encodeLabels(labels: Map<String, String>): String {
    val json = JSONObject()
    labels.forEach { (key, value) -> json.put(key, value) }
    return json.toString()
}

internal fun decodeFolders(raw: String?): List<FavoriteFolder> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val keys = item.optJSONArray("keys") ?: JSONArray()
                add(
                    FavoriteFolder(
                        name = item.getString("name"),
                        keys = buildList { for (k in 0 until keys.length()) add(keys.getString(k)) },
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

internal fun encodeFolders(folders: List<FavoriteFolder>): String {
    val array = JSONArray()
    folders.forEach { folder ->
        array.put(
            JSONObject().apply {
                put("name", folder.name)
                put("keys", JSONArray(folder.keys))
            }
        )
    }
    return array.toString()
}

internal fun decodeWidgets(raw: String?): List<dev.cloudly.launcher.widgets.PlacedWidget> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    dev.cloudly.launcher.widgets.PlacedWidget(
                        appWidgetId = item.getInt("appWidgetId"),
                        providerPackage = item.getString("providerPackage"),
                        providerClass = item.getString("providerClass"),
                        layoutMode = item.optString("layoutMode", "VERTICAL"),
                        page = item.optInt("page", 0),
                        cellX = item.optInt("cellX", 0),
                        cellY = item.optInt("cellY", 0),
                        spanX = item.optInt("spanX", 4),
                        spanY = item.optInt("spanY", 2),
                        heightDp = item.optInt("heightDp", 160),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

internal fun encodeWidgets(widgets: List<dev.cloudly.launcher.widgets.PlacedWidget>): String {
    val array = JSONArray()
    widgets.forEach { widget ->
        array.put(
            JSONObject().apply {
                put("appWidgetId", widget.appWidgetId)
                put("providerPackage", widget.providerPackage)
                put("providerClass", widget.providerClass)
                put("layoutMode", widget.layoutMode)
                put("page", widget.page)
                put("cellX", widget.cellX)
                put("cellY", widget.cellY)
                put("spanX", widget.spanX)
                put("spanY", widget.spanY)
                put("heightDp", widget.heightDp)
            }
        )
    }
    return array.toString()
}

internal fun decodeCounts(raw: String?): Map<String, Int> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val json = JSONObject(raw)
        buildMap { json.keys().forEach { key -> put(key, json.getInt(key)) } }
    }.getOrDefault(emptyMap())
}

internal fun encodeCounts(counts: Map<String, Int>): String {
    val json = JSONObject()
    counts.forEach { (key, value) -> json.put(key, value) }
    return json.toString()
}
