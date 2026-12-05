package dev.cloudly.launcher.ui

import android.app.StatusBarManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.AlarmClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape as OriginalShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.cloudly.launcher.R
import dev.cloudly.launcher.accessibility.LockScreenAccessibilityService
import dev.cloudly.launcher.arcade.ArcadeScreen
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.launcher.DefaultLauncherHelper
import dev.cloudly.launcher.media.MediaControllerHelper
import dev.cloudly.launcher.media.NowPlaying
import dev.cloudly.launcher.notifications.MiniNotificationListener
import dev.cloudly.launcher.s23.boostOnTouch
import dev.cloudly.launcher.s23.systemGestureExclusion
import dev.cloudly.launcher.settings.AlphabetPosition
import dev.cloudly.launcher.settings.ClockStyle
import dev.cloudly.launcher.settings.FavoriteFolder
import dev.cloudly.launcher.settings.FavoritesAlignment
import dev.cloudly.launcher.settings.FavoritesLayoutStyle
import dev.cloudly.launcher.settings.FontChoice
import dev.cloudly.launcher.settings.GestureAction
import dev.cloudly.launcher.settings.HomeMode
import dev.cloudly.launcher.settings.IconShape
import dev.cloudly.launcher.settings.LauncherLayoutMode
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.settings.SettingsRepository
import dev.cloudly.launcher.settings.SpringStyle
import dev.cloudly.launcher.settings.resolvedForDisplay
import dev.cloudly.launcher.widgets.WidgetHostContainer
import dev.cloudly.launcher.widgets.WidgetHostManager
import dev.cloudly.launcher.widgets.WidgetPickerSheet
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

private val homeShadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f), 14f)

private sealed interface DrawerItem {
    data class Header(val letter: Char) : DrawerItem
    data class App(val entry: AppEntry) : DrawerItem
}

private sealed interface DrawerFooter {
    data object FoldersHeader : DrawerFooter
    data class Folder(val folder: FavoriteFolder) : DrawerFooter
    data object Arcade : DrawerFooter
    data object MiniHeader : DrawerFooter
    data object Settings : DrawerFooter
}

@Composable
fun LauncherScreen(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    settingsRepository: SettingsRepository,
    mediaHelper: MediaControllerHelper,
    onBoost: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    isDefaultLauncher: Boolean,
    effectiveScrimAlpha: Float = 0f,
    widgetHostManager: WidgetHostManager,
) {
    val context = LocalContext.current
    val soundEngine = remember { dev.cloudly.launcher.audio.SoundEngine(context) }
    SideEffect {
        soundEngine.enabled = settings.soundEffectsEnabled
        soundEngine.profile = settings.soundProfile
        soundEngine.volume = settings.soundVolume
    }
    DisposableEffect(soundEngine) {
        onDispose { soundEngine.release() }
    }
    CompositionLocalProvider(
        LocalHapticsEnabled provides settings.hapticsEnabled,
        dev.cloudly.launcher.audio.LocalSoundEngine provides soundEngine,
    ) {
        LauncherScreenContent(
            apps = apps,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            settingsRepository = settingsRepository,
            mediaHelper = mediaHelper,
            onBoost = onBoost,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            isDefaultLauncher = isDefaultLauncher,
            effectiveScrimAlpha = effectiveScrimAlpha,
            widgetHostManager = widgetHostManager,
        )
    }
}

@Composable
private fun LauncherScreenContent(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    settingsRepository: SettingsRepository,
    mediaHelper: MediaControllerHelper,
    onBoost: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    isDefaultLauncher: Boolean,
    effectiveScrimAlpha: Float,
    widgetHostManager: WidgetHostManager,
) {
    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            apps = apps,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            settingsRepository = settingsRepository,
            isDefaultLauncher = isDefaultLauncher,
            onRequestDefault = onRequestDefaultLauncher,
        )
        return
    }

    val configuration = LocalConfiguration.current
    val ui = settings.resolvedForDisplay(configuration)
    if (settings.launcherLayoutMode == LauncherLayoutMode.SUPERNOVA) {
        SupernovaHomeScreen(
            apps = apps,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            ui = ui,
            settingsRepository = settingsRepository,
            mediaHelper = mediaHelper,
            onBoost = onBoost,
            isDefaultLauncher = isDefaultLauncher,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            effectiveScrimAlpha = effectiveScrimAlpha,
            widgetHostManager = widgetHostManager,
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val statusInset = safeInsets.calculateTopPadding()
    val bottomInset = safeInsets.calculateBottomPadding()
    val startInset = safeInsets.calculateStartPadding(layoutDirection)
    val endInset = safeInsets.calculateEndPadding(layoutDirection)
    val nowPlaying by mediaHelper.nowPlaying.collectAsState()
    var lastNowPlaying by remember { mutableStateOf<NowPlaying?>(null) }
    LaunchedEffect(nowPlaying) { if (nowPlaying != null) lastNowPlaying = nowPlaying }
    val shownNowPlaying = nowPlaying ?: lastNowPlaying
    val notifications by MiniNotificationListener.latest.collectAsState()
    val visibleApps = remember(apps, settings.hiddenApps) {
        apps.filter { it.key !in settings.hiddenApps }
    }
    val favoriteEntries = remember(visibleApps, settings.favoriteKeys) {
        settings.favoriteKeys.mapNotNull { key -> visibleApps.firstOrNull { it.key == key } }
    }
    val alphabet = remember(visibleApps) {
        visibleApps.map { it.firstLetter }.distinct()
            .sortedWith(compareBy({ it == '#' }, { it }))
    }
    val scrubberChars = remember(alphabet) { listOf('☆') + alphabet + listOf('◇') }
    val drawerItems = remember(visibleApps) {
        buildList {
            var last: Char? = null
            for (entry in visibleApps) {
                if (entry.firstLetter != last) {
                    add(DrawerItem.Header(entry.firstLetter))
                    last = entry.firstLetter
                }
                add(DrawerItem.App(entry))
            }
        }
    }
    val drawerFooter = remember(settings.folders) {
        buildList {
            if (settings.folders.isNotEmpty()) {
                add(DrawerFooter.FoldersHeader)
                settings.folders.forEach { add(DrawerFooter.Folder(it)) }
            }
            add(DrawerFooter.Arcade)
            add(DrawerFooter.MiniHeader)
            add(DrawerFooter.Settings)
        }
    }
    val drawerState = rememberLazyListState()
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    var drawerOpen by rememberSaveable { mutableStateOf(settings.homeMode == HomeMode.LIST) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var widgetPickerOpen by remember { mutableStateOf(false) }
    var settingsCategory by remember { mutableStateOf<String?>(null) }
    var appSheetEntry by remember { mutableStateOf<AppEntry?>(null) }
    var popupEntry by remember { mutableStateOf<AppEntry?>(null) }
    var clockSheet by remember { mutableStateOf(false) }
    var clockColorPicker by remember { mutableStateOf(false) }
    var homeSheet by remember { mutableStateOf(false) }
    var folderPopup by remember { mutableStateOf<FavoriteFolder?>(null) }
    var mindfulEntry by remember { mutableStateOf<AppEntry?>(null) }
    var mindfulCountdown by remember { mutableIntStateOf(3) }
    var arcadeOpen by remember { mutableStateOf(false) }
    val sound = dev.cloudly.launcher.audio.LocalSoundEngine.current

    val launcherFont = FontManager.familyFor(settings.launcherFont)
    val clockFont = FontManager.familyFor(settings.clockFont)
    val appLabelStyle = TextStyle(
        color = Color(settings.appLabelColorArgb.toInt()),
        shadow = homeShadow,
        fontFamily = launcherFont,
        fontWeight = FontManager.weightFor(settings.launcherFont),
        letterSpacing = FontManager.trackingFor(settings.launcherFont),
    )

    fun updateSettings(block: (LauncherSettings) -> LauncherSettings) {
        settingsRepository.save(block(settings))
    }

    LaunchedEffect(settings.homeMode) {
        drawerOpen = settings.homeMode == HomeMode.LIST
    }

    LaunchedEffect(apps, settings.favoritesInitialized) {
        if (apps.isNotEmpty() && !settings.favoritesInitialized) {
            val preferred = listOf(
                "com.android.chrome",
                "com.android.vending",
                "com.google.android.youtube",
                "com.whatsapp",
                "com.sec.android.app.camera",
                "com.discord",
                "com.google.android.gm",
            )
            val picks = preferred.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
            val chosen = (picks + apps).distinctBy { it.key }.take(5)
            settingsRepository.save(
                settings.copy(
                    favoriteKeys = chosen.map { it.key },
                    favoritesInitialized = true,
                )
            )
        }
    }

    LaunchedEffect(mindfulEntry) {
        val entry = mindfulEntry ?: return@LaunchedEffect
        mindfulCountdown = 3
        while (mindfulCountdown > 0) {
            kotlinx.coroutines.delay(1000)
            mindfulCountdown--
        }
        repository.launch(entry)
        mindfulEntry = null
    }

    fun launchNow(entry: AppEntry) {
        if (repository.launch(entry)) {
            val counts = settings.launchCounts.toMutableMap()
            counts[entry.key] = (counts[entry.key] ?: 0) + 1
            val recents = (listOf(entry.key) + settings.recentApps.filterNot { it == entry.key })
                .take(10)
            settingsRepository.save(settings.copy(launchCounts = counts, recentApps = recents))
        }
    }

    fun openApp(entry: AppEntry) {
        if (entry.componentKey() in settings.mindfulApps) {
            mindfulEntry = entry
        } else {
            launchNow(entry)
        }
    }

    fun handleAction(action: GestureAction) {
        when (action) {
            GestureAction.DISABLED -> Unit
            GestureAction.OPEN_DRAWER -> drawerOpen = true
            GestureAction.OPEN_WIDGETS -> widgetPickerOpen = true
            GestureAction.OPEN_NOTIFICATIONS -> openNotifications(context)
            GestureAction.LOCK_SCREEN -> LockScreenAccessibilityService.lock(context)
            GestureAction.SWITCH_LAUNCHER -> DefaultLauncherHelper.openSystemHomeChooser(context)
        }
    }

    fun addWidget(widget: dev.cloudly.launcher.widgets.PlacedWidget) {
        updateSettings { it.copy(placedWidgets = it.placedWidgets + widget) }
    }

    fun removeWidget(widget: dev.cloudly.launcher.widgets.PlacedWidget) {
        widgetHostManager.remove(widget.appWidgetId)
        updateSettings { s ->
            s.copy(placedWidgets = s.placedWidgets.filterNot { it.appWidgetId == widget.appWidgetId })
        }
    }

    fun resizeWidget(widget: dev.cloudly.launcher.widgets.PlacedWidget, heightDp: Int) {
        updateSettings { s ->
            s.copy(placedWidgets = s.placedWidgets.map {
                if (it.appWidgetId == widget.appWidgetId) it.copy(heightDp = heightDp) else it
            })
        }
    }

    fun moveWidget(widget: dev.cloudly.launcher.widgets.PlacedWidget, delta: Int) {
        updateSettings { s ->
            val list = s.placedWidgets.toMutableList()
            val index = list.indexOfFirst { it.appWidgetId == widget.appWidgetId }
            val target = index + delta
            if (index >= 0 && target in list.indices) {
                val item = list.removeAt(index)
                list.add(target, item)
            }
            s.copy(placedWidgets = list)
        }
    }

    fun jumpTo(letter: Char) {
        drawerOpen = true
        val index = drawerItems.indexOfFirst { it is DrawerItem.Header && it.letter == letter }
        if (index >= 0) {
            scrollJob?.cancel()
            scrollJob = scope.launch { drawerState.scrollToItem(index) }
        }
    }

    fun scrollToFooter() {
        drawerOpen = true
        scope.launch { drawerState.animateScrollToItem(drawerItems.size) }
    }

    val springSpec: SpringSpec<Float> = when (settings.springStyle) {
        SpringStyle.SOFT -> spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessLow)
        SpringStyle.NIAGARA -> spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
        SpringStyle.ELASTIC -> spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
    }

    val drawerProgress by animateFloatAsState(
        targetValue = if (drawerOpen) 1f else 0f,
        animationSpec = springSpec,
        label = "drawerProgress",
    )

    val anyOverlay = popupEntry != null || appSheetEntry != null || folderPopup != null ||
        clockSheet || homeSheet || settingsOpen || drawerOpen || widgetPickerOpen
    BackHandler(enabled = anyOverlay) {
        when {
            popupEntry != null -> popupEntry = null
            appSheetEntry != null -> appSheetEntry = null
            folderPopup != null -> folderPopup = null
            clockSheet -> clockSheet = false
            homeSheet -> homeSheet = false
            widgetPickerOpen -> widgetPickerOpen = false
            settingsOpen -> {
                settingsOpen = false
                settingsCategory = null
            }
            drawerOpen -> drawerOpen = false
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .boostOnTouch(onBoost)
    ) {
        val thumbStart = maxHeight * 0.22f
        val screenWidthDp = maxWidth.value.toInt()
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(settings.gestureSwipeDown, settings.gestureSwipeUp, settings.gestureDoubleTap) {
                    homeGestures(
                        onSwipeDown = { handleAction(settings.gestureSwipeDown) },
                        onSwipeUp = { handleAction(settings.gestureSwipeUp) },
                        onDoubleTap = { handleAction(settings.gestureDoubleTap) },
                        onLongPress = { homeSheet = true },
                    )
                }
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.28f),
                        0.5f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = 0.28f),
                    )
                )
        )
        if (effectiveScrimAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = effectiveScrimAlpha))
            )
        }

        AnimatedVisibility(
            visible = !drawerOpen,
            enter = fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = springSpec),
            exit = fadeOut() + scaleOut(targetScale = 0.96f, animationSpec = springSpec),
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.8f,
                            stiffness = Spring.StiffnessMedium,
                        )
                    )
                    .padding(top = 48.dp + statusInset + settings.homeVerticalOffsetDp.dp)
            ) {
                Box(
                    Modifier.background(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
                ) {
                    ClockText(
                        style = settings.clockStyle,
                        sizeSp = ui.clockSizeSp,
                        use24Hour = settings.use24Hour,
                        showDate = settings.showDate,
                        showBattery = settings.showBattery,
                        color = Color(settings.clockColorArgb.toInt()),
                        fontFamily = clockFont,
                        alignment = settings.clockAlignment,
                        onLongPress = { clockSheet = true },
                        onOpenAlarms = {
                            runCatching {
                                context.startActivity(
                                    Intent(AlarmClock.ACTION_SHOW_ALARMS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        onOpenCalendar = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_MAIN)
                                        .addCategory(Intent.CATEGORY_APP_CALENDAR)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = if (settings.clockStyle == ClockStyle.CENTERED) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.padding(start = 28.dp + startInset)
                        },
                    )
                }
                AnimatedVisibility(
                    visible = settings.mediaPlayerEnabled && nowPlaying != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    MediaPill(
                        nowPlaying = shownNowPlaying,
                        onToggle = mediaHelper::toggle,
                        onNext = mediaHelper::next,
                        onPrevious = mediaHelper::previous,
                        modifier = Modifier.padding(start = 28.dp + startInset, top = 10.dp),
                    )
                }
                Spacer(Modifier.height(28.dp))
                if (favoriteEntries.isEmpty()) {
                    Text(
                        text = "Segure um app e escolha favoritar",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        style = TextStyle(shadow = homeShadow),
                        modifier = Modifier.padding(start = 28.dp + startInset),
                    )
                } else {
                    val horizontal = when (settings.favoritesAlignment) {
                        FavoritesAlignment.START -> Alignment.Start
                        FavoritesAlignment.CENTER -> Alignment.CenterHorizontally
                        FavoritesAlignment.END -> Alignment.End
                    }
                    val margin = ui.favoritesHorizontalMarginDp.dp
                    val pad = when (settings.favoritesAlignment) {
                        FavoritesAlignment.START -> PaddingValues(start = margin + startInset)
                        FavoritesAlignment.CENTER -> PaddingValues(0.dp)
                        FavoritesAlignment.END -> PaddingValues(end = margin + endInset)
                    }
                    val renderedFolders = mutableSetOf<String>()
                    val favoriteItems: @Composable (Modifier) -> Unit = { itemModifier ->
                        favoriteEntries.forEach { entry ->
                            val folder = settings.folders.firstOrNull { entry.key in it.keys }
                            if (folder != null) {
                                if (renderedFolders.add(folder.name)) {
                                    FolderFavorite(
                                        folder = folder,
                                        entries = folder.keys.mapNotNull { key ->
                                            visibleApps.firstOrNull { it.key == key }
                                        },
                                        repository = repository,
                                        iconCache = iconCache,
                                        settings = ui,
                                        labelStyle = appLabelStyle,
                                        modifier = itemModifier,
                                        onClick = { folderPopup = folder },
                                    )
                                }
                            } else {
                                FavoriteIcon(
                                    entry = entry,
                                    repository = repository,
                                    iconCache = iconCache,
                                    settings = ui,
                                    labelStyle = appLabelStyle,
                                    modifier = itemModifier,
                                    notification = if (settings.notificationPreviews) {
                                        notifications[entry.packageName]
                                    } else {
                                        null
                                    },
                                    onClick = { openApp(entry) },
                                    onSwipeRight = { popupEntry = entry },
                                    onLongPress = { appSheetEntry = entry },
                                )
                            }
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .swipeLeftToOpenArcade {
                                arcadeOpen = true
                                sound?.playArcadeBlip()
                            }
                    ) {
                    when (settings.favoritesLayoutStyle) {
                        FavoritesLayoutStyle.VERTICAL_LIST -> Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(pad)
                                .padding(top = settings.favoritesTopOffsetDp.dp),
                            horizontalAlignment = horizontal,
                            verticalArrangement = Arrangement.spacedBy(ui.favoritesSpacingDp.dp),
                        ) { favoriteItems(Modifier) }
                        FavoritesLayoutStyle.COMPACT_GRID -> Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(pad)
                                .padding(top = settings.favoritesTopOffsetDp.dp),
                            horizontalAlignment = horizontal,
                            verticalArrangement = Arrangement.spacedBy(ui.favoritesSpacingDp.dp),
                        ) {
                            favoriteEntries.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(ui.favoritesSpacingDp.dp)) {
                                    row.forEach { entry ->
                                        val folder = settings.folders.firstOrNull { entry.key in it.keys }
                                        if (folder != null) {
                                            if (renderedFolders.add(folder.name)) {
                                                FolderFavorite(
                                                    folder = folder,
                                                    entries = folder.keys.mapNotNull { key ->
                                                        visibleApps.firstOrNull { it.key == key }
                                                    },
                                                    repository = repository,
                                                    iconCache = iconCache,
                                                    settings = ui,
                                                    labelStyle = appLabelStyle,
                                                    onClick = { folderPopup = folder },
                                                )
                                            }
                                        } else {
                                            FavoriteIcon(
                                                entry = entry,
                                                repository = repository,
                                                iconCache = iconCache,
                                                settings = ui,
                                                labelStyle = appLabelStyle,
                                                notification = if (settings.notificationPreviews) {
                                                    notifications[entry.packageName]
                                                } else {
                                                    null
                                                },
                                                onClick = { openApp(entry) },
                                                onSwipeRight = { popupEntry = entry },
                                                onLongPress = { appSheetEntry = entry },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        FavoritesLayoutStyle.GLASS_PILLS -> Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(pad)
                                .padding(top = settings.favoritesTopOffsetDp.dp),
                            horizontalAlignment = horizontal,
                            verticalArrangement = Arrangement.spacedBy((ui.favoritesSpacingDp / 2).coerceAtLeast(4).dp),
                        ) {
                            favoriteEntries.forEach { entry ->
                                GlassFavoritePill(
                                    entry = entry,
                                    label = settings.customLabels[entry.key] ?: entry.label,
                                    repository = repository,
                                    iconCache = iconCache,
                                    settings = ui,
                                    notification = if (settings.notificationPreviews) {
                                        notifications[entry.packageName]
                                    } else {
                                        null
                                    },
                                    onClick = { openApp(entry) },
                                    onLongPress = { appSheetEntry = entry },
                                )
                            }
                        }
                    }
                    }
                }
                val verticalWidgets = settings.placedWidgets.filter { it.layoutMode == "VERTICAL" }
                if (verticalWidgets.isNotEmpty()) {
                    val widthDp = (screenWidthDp - 56).coerceAtLeast(120)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 28.dp + startInset, end = 28.dp + endInset)
                            .padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        verticalWidgets.forEach { widget ->
                            WidgetHostContainer(
                                widget = widget,
                                hostManager = widgetHostManager,
                                widthDp = widthDp,
                                onRemove = { removeWidget(widget) },
                                onResize = { height -> resizeWidget(widget, height) },
                                onMoveUp = { moveWidget(widget, -1) },
                                onMoveDown = { moveWidget(widget, 1) },
                            )
                        }
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .zIndex(if (drawerOpen) 2f else -1f)
                .graphicsLayer {
                    alpha = drawerProgress
                    translationY = (1f - drawerProgress) * 24.dp.toPx()
                }
        ) {
                LazyColumn(
                    state = drawerState,
                    userScrollEnabled = drawerOpen,
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(
                            start = 16.dp + startInset,
                            end = 64.dp + endInset,
                            top = thumbStart + statusInset + settings.homeVerticalOffsetDp.dp,
                        ),
                    contentPadding = PaddingValues(
                        bottom = 64.dp + if (settings.buttonStyle !=
                            dev.cloudly.launcher.settings.ButtonStyle.HIDDEN
                        ) 56.dp else 0.dp
                    ),
                ) {
                    drawerItems.forEach { item ->
                        item(
                            key = when (item) {
                                is DrawerItem.Header -> "header-${item.letter}"
                                is DrawerItem.App -> item.entry.key
                            },
                            contentType = when (item) {
                                is DrawerItem.Header -> "header"
                                is DrawerItem.App -> "app"
                            },
                        ) {
                            when (item) {
                                is DrawerItem.Header -> Text(
                                    text = item.letter.toString(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(shadow = homeShadow),
                                    modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp),
                                )
                                is DrawerItem.App -> DrawerAppRow(
                                    entry = item.entry,
                                    label = settings.customLabels[item.entry.key] ?: item.entry.label,
                                    repository = repository,
                                    iconCache = iconCache,
                                    settings = ui,
                                    labelStyle = appLabelStyle,
                                    onClick = { openApp(item.entry) },
                                    onLongClick = { appSheetEntry = item.entry },
                                )
                            }
                        }
                    }
                    drawerFooter.forEachIndexed { footerIndex, footer ->
                        item(
                            key = when (footer) {
                                DrawerFooter.FoldersHeader -> "folders-header"
                                is DrawerFooter.Folder -> "folder-$footerIndex"
                                DrawerFooter.Arcade -> "mini-arcade"
                                DrawerFooter.MiniHeader -> "mini-header"
                                DrawerFooter.Settings -> "mini-settings"
                            },
                            contentType = footer::class.java.simpleName,
                        ) {
                            when (footer) {
                                DrawerFooter.FoldersHeader -> DrawerSectionLabel("Pastas")
                                is DrawerFooter.Folder -> DrawerFolderRow(
                                    folder = footer.folder,
                                    onClick = { folderPopup = footer.folder },
                                )
                                DrawerFooter.Arcade -> DrawerArcadeRow(
                                    onClick = {
                                        drawerOpen = false
                                        arcadeOpen = true
                                    },
                                )
                                DrawerFooter.MiniHeader -> DrawerSectionLabel("MiniUI")
                                DrawerFooter.Settings -> DrawerSettingsRow(
                                    onClick = {
                                        settingsCategory = null
                                        settingsOpen = true
                                    },
                                )
                            }
                        }
                    }
                }
        }

        if (settings.showSignatureOnHome) {
            Text(
                text = "by GustaKingGusta",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                style = TextStyle(shadow = homeShadow),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset + 10.dp),
            )
        }
        if (settings.alphabetPosition != AlphabetPosition.HIDDEN) {
            AlphabetWaveScrubber(
                chars = scrubberChars,
                intensity = settings.waveIntensity,
                hapticsEnabled = settings.hapticsEnabled,
                hideAtRest = !settings.showAlphabetAtRest,
                textColor = Color(settings.alphabetColorArgb.toInt()),
                bubbleColor = if (settings.alphabetBubbleColorArgb == Long.MIN_VALUE) {
                    null
                } else {
                    Color(settings.alphabetBubbleColorArgb.toInt())
                },
                fontSizeSp = settings.alphabetFontSizeSp,
                fontWeight = settings.alphabetFontWeight,
                bubbleSizeDp = settings.alphabetBubbleSizeDp,
                bubbleShape = settings.alphabetBubbleShape,
                onBoost = onBoost,
                modifier = Modifier
                    .align(
                        if (settings.alphabetPosition == AlphabetPosition.LEFT) {
                            Alignment.CenterStart
                        } else {
                            Alignment.CenterEnd
                        }
                    )
                    .padding(
                        start = if (settings.alphabetPosition == AlphabetPosition.LEFT) {
                            startInset + ui.alphabetHorizontalPaddingDp.dp
                        } else 0.dp,
                        end = if (settings.alphabetPosition == AlphabetPosition.RIGHT) {
                            endInset + ui.alphabetHorizontalPaddingDp.dp
                        } else 0.dp,
                    )
                    .fillMaxHeight(ui.alphabetHeightPercent)
                    .offset(y = ui.alphabetVerticalOffsetDp.dp)
                    .systemGestureExclusion()
                    .zIndex(3f),
                onChar = { char ->
                    when (char) {
                        '☆' -> drawerOpen = false
                        '◇' -> scrollToFooter()
                        else -> jumpTo(char)
                    }
                },
            )
        }
        LauncherButton(
            style = settings.buttonStyle,
            onOpenDrawer = { drawerOpen = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .zIndex(3f)
                .padding(end = 24.dp, bottom = bottomInset + 20.dp),
        )
    }

    if (widgetPickerOpen) {
        WidgetPickerSheet(
            hostManager = widgetHostManager,
            settings = settings,
            onAddWidget = { widget -> addWidget(widget) },
            onDismiss = { widgetPickerOpen = false },
        )
    }

    if (settingsOpen) {
        SettingsScreen(
            settings = settings,
            apps = apps,
            appRepository = repository,
            repository = settingsRepository,
            iconCache = iconCache,
            isDefaultLauncher = isDefaultLauncher,
            onRequestDefault = onRequestDefaultLauncher,
            onBack = {
                settingsOpen = false
                settingsCategory = null
            },
            onRestartOnboarding = {
                settingsOpen = false
                settingsCategory = null
            },
            onOpenArcade = {
                settingsOpen = false
                settingsCategory = null
                arcadeOpen = true
            },
            onBoost = onBoost,
            initialCategory = settingsCategory,
        )
    }

    if (arcadeOpen) {
        ArcadeScreen(
            apps = visibleApps,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            onUpdate = ::updateSettings,
            onClose = { arcadeOpen = false },
        )
    }

    popupEntry?.let { entry ->
        val notification = notifications[entry.packageName]
        AppPopupCard(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            notification = notification,
            onLaunchShortcut = { shortcut ->
                repository.launchShortcut(entry, shortcut.id)
                popupEntry = null
            },
            onOpenApp = {
                openApp(entry)
                popupEntry = null
            },
            onManage = {
                popupEntry = null
                appSheetEntry = entry
            },
            onDismiss = { popupEntry = null },
        )
    }

    appSheetEntry?.let { entry ->
        AppContextSheet(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            settingsRepository = settingsRepository,
            onDismiss = { appSheetEntry = null },
        )
    }

    if (clockSheet) {
        ClockCustomizeSheet(
            settings = settings,
            update = ::updateSettings,
            onOpenColor = { clockColorPicker = true },
            onDismiss = { clockSheet = false },
        )
    }

    if (clockColorPicker) {
        ColorPickerDialog(
            title = "Cor do relógio e data",
            initial = Color(settings.clockColorArgb.toInt()),
            onDismiss = { clockColorPicker = false },
            onPick = { picked ->
                picked?.let { color ->
                    updateSettings { it.copy(clockColorArgb = color.toArgb().toLong()) }
                }
            },
        )
    }

    if (homeSheet) {
        HomeEditSheet(
            onManageFavorites = {
                settingsCategory = "HOME"
                settingsOpen = true
            },
            onCustomizeClock = { clockSheet = true },
            onAppearance = {
                settingsCategory = "APPEARANCE"
                settingsOpen = true
            },
            onWallpaper = {
                runCatching { context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
            },
            onAddWidget = { widgetPickerOpen = true },
            onDismiss = { homeSheet = false },
        )
    }

    folderPopup?.let { folder ->
        FolderPopup(
            folder = folder,
            entries = folder.keys.mapNotNull { key -> visibleApps.firstOrNull { it.key == key } },
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            onLaunch = { entry -> openApp(entry) },
            onDismiss = { folderPopup = null },
        )
    }

    mindfulEntry?.let { entry ->
        MindfulPauseDialog(
            entry = entry,
            countdown = mindfulCountdown,
            onContinue = {
                launchNow(entry)
                mindfulEntry = null
            },
            onBack = { mindfulEntry = null },
        )
    }
}

private fun AppEntry.componentKey(): String = key

private fun Modifier.swipeLeftToOpenArcade(onOpen: () -> Unit): Modifier = pointerInput(onOpen) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var dx = 0f
        var dy = 0f
        var released = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                released = true
                break
            }
            dx = change.position.x - down.position.x
            dy = change.position.y - down.position.y
        }
        if (released && dx < -96.dp.toPx() && abs(dx) > abs(dy) * 1.5f) onOpen()
    }
}

@Composable
private fun FavoriteIcon(
    entry: AppEntry,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    labelStyle: TextStyle,
    notification: dev.cloudly.launcher.notifications.NotificationPreview?,
    onClick: () -> Unit,
    onSwipeRight: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width((settings.favoriteIconSizeDp + 16).dp)
                .height((settings.favoriteIconSizeDp + 16).dp)
                .pointerInput(entry.key) {
                    favoriteGesture(onTap = onClick, onSwipeRight = onSwipeRight, onLongPress = onLongPress)
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .width(settings.favoriteIconSizeDp.dp)
                    .height(settings.favoriteIconSizeDp.dp)
                    .clip(shapeFor(settings.iconShape))
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    entry = entry,
                    repository = repository,
                    iconCache = iconCache,
                    size = settings.favoriteIconSizeDp.dp,
                    iconPack = settings.iconPackPackage,
                    themedIcons = settings.themedIcons,
                    iconShape = settings.iconShape,
                )
            }
        }
        if (settings.showFavoriteLabels) {
            Spacer(Modifier.height(settings.favoritesIconLabelGapDp.dp))
            Text(
                text = settings.customLabels[entry.key] ?: entry.label,
                color = labelStyle.color,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = labelStyle,
            )
        }
        if (notification != null) {
            Text(
                text = listOfNotNull(notification.title, notification.text).joinToString(": "),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = homeShadow),
                modifier = Modifier.width((settings.favoriteIconSizeDp + 40).dp),
            )
        }
    }
}

@Composable
private fun FolderFavorite(
    folder: FavoriteFolder,
    entries: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    labelStyle: TextStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width((settings.favoriteIconSizeDp + 16).dp)
                .height((settings.favoriteIconSizeDp + 16).dp)
                .clip(shapeFor(settings.iconShape))
                .background(Color.White.copy(alpha = 0.06f))
                .pointerInput(folder.name) {
                    detectTapGestures(onTap = { onClick() })
                },
            contentAlignment = Alignment.Center,
        ) {
            val mini = (settings.favoriteIconSizeDp / 2 - 3).dp
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                entries.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        row.forEach { entry ->
                            AppIcon(
                                entry = entry,
                                repository = repository,
                                iconCache = iconCache,
                                size = mini,
                                iconPack = settings.iconPackPackage,
                                themedIcons = settings.themedIcons,
                                iconShape = settings.iconShape,
                            )
                        }
                    }
                }
            }
        }
        if (settings.showFavoriteLabels) {
            Text(
                text = folder.name,
                color = labelStyle.color,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = labelStyle,
            )
        }
    }
}

@Composable
private fun GlassFavoritePill(
    entry: AppEntry,
    label: String,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    notification: dev.cloudly.launcher.notifications.NotificationPreview?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .pointerInput(entry.key) {
                detectTapGestures(onTap = { onClick() }, onLongPress = { onLongPress() })
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            size = settings.favoriteIconSizeDp.dp,
            iconPack = settings.iconPackPackage,
            themedIcons = settings.themedIcons,
            iconShape = settings.iconShape,
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                color = Color.White,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = homeShadow),
            )
            notification?.let {
                Text(
                    text = listOfNotNull(it.title, it.text).joinToString(": "),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
    }
}

@Composable
private fun DrawerAppRow(
    entry: AppEntry,
    label: String,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    labelStyle: TextStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(entry.key) {
                rowGesture(onTap = onClick, onLongPress = onLongClick)
            }
            .padding(horizontal = 14.dp, vertical = (settings.listSpacingDp + 4).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            size = settings.listIconSizeDp.dp,
            iconPack = settings.iconPackPackage,
            themedIcons = settings.themedIcons,
            iconShape = settings.iconShape,
        )
        if (!settings.hideListLabels) {
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                color = labelStyle.color,
                fontSize = settings.listFontSizeSp.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = labelStyle,
            )
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.45f),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 14.dp, top = 20.dp, bottom = 6.dp),
    )
}

@Composable
private fun DrawerFolderRow(folder: FavoriteFolder, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .bouncyPress(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MiniIcons.Folder,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(folder.name, color = Color.White, fontSize = 17.sp)
        Spacer(Modifier.weight(1f))
        Text("${folder.keys.size}", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
    }
}

@Composable
private fun DrawerArcadeRow(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            .bouncyPress(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MiniIcons.Gamepad,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("MiniUI Arcade", color = Color.White, fontSize = 17.sp)
            Text(
                "Jogos, emuladores e gamepad",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun DrawerSettingsRow(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .bouncyPress(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher),
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("Configurações do MiniUI", color = Color.White, fontSize = 17.sp)
            Text(
                "Personalizar launcher",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 12.sp,
            )
        }
        Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun MindfulPauseDialog(
    entry: AppEntry,
    countdown: Int,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onBack) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xF2111113))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Pausa consciente",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Você está prestes a abrir ${entry.label}.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (countdown > 0) countdown.toString() else "•",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Voltar",
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onBack)
                        .padding(vertical = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    text = "Continuar",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onContinue)
                        .padding(vertical = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

internal fun openNotifications(context: Context) {
    val manager = context.getSystemService(StatusBarManager::class.java) ?: return
    runCatching { manager.javaClass.getMethod("expandNotificationsPanel").invoke(manager) }
}

private fun shapeFor(shape: IconShape): Shape = when (shape) {
    IconShape.CIRCLE -> androidx.compose.foundation.shape.CircleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(percent = 30)
    IconShape.ORIGINAL -> OriginalShape
}

private suspend fun PointerInputScope.favoriteGesture(
    onTap: () -> Unit,
    onSwipeRight: () -> Unit,
    onLongPress: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val downTime = SystemClock.uptimeMillis()
        var dx = 0f
        var dy = 0f
        var released = false
        var longFired = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                released = true
                break
            }
            dx = change.position.x - down.position.x
            dy = change.position.y - down.position.y
            if (dx > 12.dp.toPx()) change.consume()
            if (!longFired &&
                abs(dx) < viewConfiguration.touchSlop &&
                abs(dy) < viewConfiguration.touchSlop &&
                SystemClock.uptimeMillis() - downTime >= viewConfiguration.longPressTimeoutMillis
            ) {
                longFired = true
                onLongPress()
            }
        }
        if (!released || longFired) return@awaitEachGesture
        if (dx > 56.dp.toPx() && abs(dx) > abs(dy)) {
            onSwipeRight()
        } else if (abs(dx) < 12.dp.toPx() && abs(dy) < 12.dp.toPx()) {
            onTap()
        }
    }
}

private suspend fun PointerInputScope.rowGesture(onTap: () -> Unit, onLongPress: () -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val moved = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var moved = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    moved = true
                    break
                }
            }
            moved
        }
        when (moved) {
            null -> onLongPress()
            false -> onTap()
            true -> Unit
        }
    }
}

private suspend fun PointerInputScope.homeGestures(
    onSwipeDown: () -> Unit,
    onSwipeUp: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    var lastTap = 0L
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        val downTime = SystemClock.uptimeMillis()
        var dy = 0f
        var released = false
        var longFired = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                released = true
                break
            }
            dy = change.position.y - down.position.y
            if (abs(dy) > 24.dp.toPx()) change.consume()
            if (!longFired &&
                abs(dy) < viewConfiguration.touchSlop &&
                SystemClock.uptimeMillis() - downTime >= viewConfiguration.longPressTimeoutMillis
            ) {
                longFired = true
                onLongPress()
            }
        }
        if (!released || longFired) return@awaitEachGesture
        when {
            dy > 80.dp.toPx() -> onSwipeDown()
            dy < -80.dp.toPx() -> onSwipeUp()
            abs(dy) < 12.dp.toPx() -> {
                val now = SystemClock.uptimeMillis()
                if (now - lastTap < 300) {
                    onDoubleTap()
                    lastTap = 0
                } else {
                    lastTap = now
                }
            }
        }
    }
}
