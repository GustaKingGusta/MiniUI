package dev.cloudly.launcher.settings

import org.json.JSONArray
import org.json.JSONObject

private inline fun <reified T : Enum<T>> JSONObject.enumOr(key: String, default: T): T {
    val value = optString(key)
    return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
}

object SettingsBackup {

    fun toJson(settings: LauncherSettings): String = JSONObject().apply {
        put("onboardingCompleted", settings.onboardingCompleted)
        put("homeMode", settings.homeMode.name)
        put("clockStyle", settings.clockStyle.name)
        put("clockSizeSp", settings.clockSizeSp.toDouble())
        put("clockAlignment", settings.clockAlignment.name)
        put("clockColorArgb", settings.clockColorArgb)
        put("clockFont", settings.clockFont.name)
        put("launcherFont", settings.launcherFont.name)
        put("appLabelColorArgb", settings.appLabelColorArgb)
        put("alphabetColorArgb", settings.alphabetColorArgb)
        put("alphabetBubbleColorArgb", settings.alphabetBubbleColorArgb)
        put("use24Hour", settings.use24Hour)
        put("showDate", settings.showDate)
        put("showBattery", settings.showBattery)
        put("showSystemStatusBar", settings.showSystemStatusBar)
        put("scrimAlpha", settings.scrimAlpha.toDouble())
        put("blurRadiusPx", settings.blurRadiusPx)
        put("theme", settings.theme.name)
        put("favoriteIconSizeDp", settings.favoriteIconSizeDp)
        put("listIconSizeDp", settings.listIconSizeDp)
        put("iconShape", settings.iconShape.name)
        put("themedIcons", settings.themedIcons)
        put("showFavoriteLabels", settings.showFavoriteLabels)
        put("hideListLabels", settings.hideListLabels)
        put("favoritesAlignment", settings.favoritesAlignment.name)
        put("favoritesTopOffsetDp", settings.favoritesTopOffsetDp)
        put("favoritesSpacingDp", settings.favoritesSpacingDp)
        put("homeVerticalOffsetDp", settings.homeVerticalOffsetDp)
        put("listSpacingDp", settings.listSpacingDp)
        put("listFontSizeSp", settings.listFontSizeSp)
        put("showAlphabetAtRest", settings.showAlphabetAtRest)
        put("alphabetHeightPercent", settings.alphabetHeightPercent.toDouble())
        put("alphabetVerticalOffsetDp", settings.alphabetVerticalOffsetDp)
        put("waveIntensity", settings.waveIntensity.toDouble())
        put("springStyle", settings.springStyle.name)
        put("hapticsEnabled", settings.hapticsEnabled)
        put("boostRefreshRate", settings.boostRefreshRate)
        put("buttonStyle", settings.buttonStyle.name)
        put("showSignatureOnHome", settings.showSignatureOnHome)
        put("gestureSwipeDown", settings.gestureSwipeDown.name)
        put("gestureSwipeUp", settings.gestureSwipeUp.name)
        put("gestureDoubleTap", settings.gestureDoubleTap.name)
        put("mediaPlayerEnabled", settings.mediaPlayerEnabled)
        put("notificationPreviews", settings.notificationPreviews)
        put("favoriteKeys", JSONArray(settings.favoriteKeys))
        put("favoritesInitialized", settings.favoritesInitialized)
        put("hiddenApps", JSONArray(settings.hiddenApps.toList()))
        put("customLabels", JSONObject(settings.customLabels))
        put("iconPackPackage", settings.iconPackPackage ?: JSONObject.NULL)
        put("folders", JSONArray(encodeFolders(settings.folders)))
        put("launchCounts", JSONObject(settings.launchCounts))
        put("recentApps", JSONArray(settings.recentApps))
        put("mindfulApps", JSONArray(settings.mindfulApps.toList()))
    }.toString(2)

    fun fromJson(raw: String, fallback: LauncherSettings): LauncherSettings? = runCatching {
        val json = JSONObject(raw)
        fun strings(key: String): List<String> {
            val array = json.optJSONArray(key) ?: return emptyList()
            return buildList { for (i in 0 until array.length()) add(array.getString(i)) }
        }
        fallback.copy(
            onboardingCompleted = json.optBoolean("onboardingCompleted", fallback.onboardingCompleted),
            homeMode = json.enumOr("homeMode", fallback.homeMode),
            clockStyle = json.enumOr("clockStyle", fallback.clockStyle),
            clockSizeSp = json.optDouble("clockSizeSp", fallback.clockSizeSp.toDouble()).toFloat(),
            clockAlignment = json.enumOr("clockAlignment", fallback.clockAlignment),
            clockColorArgb = json.optLong("clockColorArgb", fallback.clockColorArgb),
            clockFont = json.enumOr("clockFont", fallback.clockFont),
            launcherFont = json.enumOr("launcherFont", fallback.launcherFont),
            appLabelColorArgb = json.optLong("appLabelColorArgb", fallback.appLabelColorArgb),
            alphabetColorArgb = json.optLong("alphabetColorArgb", fallback.alphabetColorArgb),
            alphabetBubbleColorArgb = json.optLong("alphabetBubbleColorArgb", fallback.alphabetBubbleColorArgb),
            use24Hour = json.optBoolean("use24Hour", fallback.use24Hour),
            showDate = json.optBoolean("showDate", fallback.showDate),
            showBattery = json.optBoolean("showBattery", fallback.showBattery),
            showSystemStatusBar = json.optBoolean("showSystemStatusBar", fallback.showSystemStatusBar),
            scrimAlpha = json.optDouble("scrimAlpha", fallback.scrimAlpha.toDouble()).toFloat(),
            blurRadiusPx = json.optInt("blurRadiusPx", fallback.blurRadiusPx),
            theme = json.enumOr("theme", fallback.theme),
            favoriteIconSizeDp = json.optInt("favoriteIconSizeDp", fallback.favoriteIconSizeDp),
            listIconSizeDp = json.optInt("listIconSizeDp", fallback.listIconSizeDp),
            iconShape = json.enumOr("iconShape", fallback.iconShape),
            themedIcons = json.optBoolean("themedIcons", fallback.themedIcons),
            showFavoriteLabels = json.optBoolean("showFavoriteLabels", fallback.showFavoriteLabels),
            hideListLabels = json.optBoolean("hideListLabels", fallback.hideListLabels),
            favoritesAlignment = json.enumOr("favoritesAlignment", fallback.favoritesAlignment),
            favoritesTopOffsetDp = json.optInt("favoritesTopOffsetDp", fallback.favoritesTopOffsetDp),
            favoritesSpacingDp = json.optInt("favoritesSpacingDp", fallback.favoritesSpacingDp),
            homeVerticalOffsetDp = json.optInt("homeVerticalOffsetDp", fallback.homeVerticalOffsetDp),
            listSpacingDp = json.optInt("listSpacingDp", fallback.listSpacingDp),
            listFontSizeSp = json.optInt("listFontSizeSp", fallback.listFontSizeSp),
            showAlphabetAtRest = json.optBoolean("showAlphabetAtRest", fallback.showAlphabetAtRest),
            alphabetHeightPercent = json.optDouble("alphabetHeightPercent", fallback.alphabetHeightPercent.toDouble()).toFloat(),
            alphabetVerticalOffsetDp = json.optInt("alphabetVerticalOffsetDp", fallback.alphabetVerticalOffsetDp),
            waveIntensity = json.optDouble("waveIntensity", fallback.waveIntensity.toDouble()).toFloat(),
            springStyle = json.enumOr("springStyle", fallback.springStyle),
            hapticsEnabled = json.optBoolean("hapticsEnabled", fallback.hapticsEnabled),
            boostRefreshRate = json.optBoolean("boostRefreshRate", fallback.boostRefreshRate),
            buttonStyle = json.enumOr("buttonStyle", fallback.buttonStyle),
            showSignatureOnHome = json.optBoolean("showSignatureOnHome", fallback.showSignatureOnHome),
            gestureSwipeDown = json.enumOr("gestureSwipeDown", fallback.gestureSwipeDown),
            gestureSwipeUp = json.enumOr("gestureSwipeUp", fallback.gestureSwipeUp),
            gestureDoubleTap = json.enumOr("gestureDoubleTap", fallback.gestureDoubleTap),
            mediaPlayerEnabled = json.optBoolean("mediaPlayerEnabled", fallback.mediaPlayerEnabled),
            notificationPreviews = json.optBoolean("notificationPreviews", fallback.notificationPreviews),
            favoriteKeys = if (json.has("favoriteKeys")) strings("favoriteKeys") else fallback.favoriteKeys,
            favoritesInitialized = json.optBoolean("favoritesInitialized", fallback.favoritesInitialized),
            hiddenApps = if (json.has("hiddenApps")) strings("hiddenApps").toSet() else fallback.hiddenApps,
            customLabels = json.optJSONObject("customLabels")?.let { obj ->
                buildMap { obj.keys().forEach { key -> put(key, obj.getString(key)) } }
            } ?: fallback.customLabels,
            iconPackPackage = if (json.isNull("iconPackPackage")) null
                else json.optString("iconPackPackage").takeIf { it.isNotBlank() } ?: fallback.iconPackPackage,
            folders = if (json.has("folders")) decodeFolders(json.optJSONArray("folders")?.toString())
                else fallback.folders,
            launchCounts = json.optJSONObject("launchCounts")?.let { obj ->
                buildMap { obj.keys().forEach { key -> put(key, obj.getInt(key)) } }
            } ?: fallback.launchCounts,
            recentApps = if (json.has("recentApps")) strings("recentApps") else fallback.recentApps,
            mindfulApps = if (json.has("mindfulApps")) strings("mindfulApps").toSet() else fallback.mindfulApps,
        )
    }.getOrNull()
}
