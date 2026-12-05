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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

val Context.miniUIDataStore: DataStore<Preferences> by preferencesDataStore(name = "miniui_settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saveJob: kotlinx.coroutines.Job? = null

    val settings: StateFlow<LauncherSettings> = dataStore.data
        .map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, LauncherSettings())

    fun save(value: LauncherSettings) {
        saveJob?.cancel()
        saveJob = scope.launch {
            kotlinx.coroutines.delay(90)
            dataStore.edit { it.fromSettings(value) }
        }
    }

    suspend fun saveNow(value: LauncherSettings) {
        dataStore.edit { it.fromSettings(value) }
    }
}

private object Keys {
    val onboarding = booleanPreferencesKey("onboarding_completed")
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
    val verticalOffset = intPreferencesKey("vertical_offset")
    val listSpacing = intPreferencesKey("list_spacing")
    val listFontSize = intPreferencesKey("list_font_size")
    val alphabetAtRest = booleanPreferencesKey("alphabet_at_rest")
    val alphabetHeight = floatPreferencesKey("alphabet_height")
    val alphabetOffset = intPreferencesKey("alphabet_offset")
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
    homeVerticalOffsetDp = this[Keys.verticalOffset] ?: 0,
    listSpacingDp = this[Keys.listSpacing] ?: 4,
    listFontSizeSp = this[Keys.listFontSize] ?: 19,
    showAlphabetAtRest = this[Keys.alphabetAtRest] ?: true,
    alphabetHeightPercent = this[Keys.alphabetHeight] ?: 0.74f,
    alphabetVerticalOffsetDp = this[Keys.alphabetOffset] ?: 0,
    waveIntensity = this[Keys.waveIntensity] ?: 1f,
    springStyle = enumOr(Keys.springStyle, SpringStyle.NIAGARA),
    hapticsEnabled = this[Keys.haptics] ?: true,
    boostRefreshRate = this[Keys.boostRefresh] ?: true,
    buttonStyle = enumOr(Keys.buttonStyle, ButtonStyle.HIDDEN),
    showSignatureOnHome = this[Keys.signature] ?: false,
    gestureSwipeDown = enumOr(Keys.swipeDown, GestureAction.OPEN_NOTIFICATIONS),
    gestureSwipeUp = enumOr(Keys.swipeUp, GestureAction.OPEN_SEARCH),
    gestureDoubleTap = enumOr(Keys.doubleTap, GestureAction.LOCK_SCREEN),
    mediaPlayerEnabled = this[Keys.mediaPlayer] ?: true,
    notificationPreviews = this[Keys.notificationPreviews] ?: false,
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
    this[Keys.verticalOffset] = value.homeVerticalOffsetDp
    this[Keys.listSpacing] = value.listSpacingDp
    this[Keys.listFontSize] = value.listFontSizeSp
    this[Keys.alphabetAtRest] = value.showAlphabetAtRest
    this[Keys.alphabetHeight] = value.alphabetHeightPercent
    this[Keys.alphabetOffset] = value.alphabetVerticalOffsetDp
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
