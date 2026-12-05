package dev.cloudly.launcher.ui

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import dev.cloudly.launcher.accessibility.LockScreenAccessibilityService
import dev.cloudly.launcher.arcade.ArcadeScreen
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.launcher.DefaultLauncherHelper
import dev.cloudly.launcher.media.MediaControllerHelper
import dev.cloudly.launcher.notifications.MiniNotificationListener
import dev.cloudly.launcher.settings.AlphabetPosition
import dev.cloudly.launcher.settings.DockStyle
import dev.cloudly.launcher.settings.FavoriteFolder
import dev.cloudly.launcher.settings.GestureAction
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.settings.PageTransitionEffect
import dev.cloudly.launcher.settings.SettingsRepository
import dev.cloudly.launcher.widgets.PlacedWidget
import dev.cloudly.launcher.widgets.WidgetHostContainer
import dev.cloudly.launcher.widgets.WidgetHostManager
import dev.cloudly.launcher.widgets.WidgetPickerSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private val snShadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(0f, 2f), 12f)

private enum class DrawerTab(val label: String) {
    ALL("Todos"),
    GAMES("Jogos"),
    SOCIAL("Social"),
    MEDIA("Mídia"),
    WORK("Produtividade"),
}

@Composable
fun SupernovaHomeScreen(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    ui: LauncherSettings,
    settingsRepository: SettingsRepository,
    mediaHelper: MediaControllerHelper,
    onBoost: () -> Unit,
    isDefaultLauncher: Boolean,
    onRequestDefaultLauncher: () -> Unit,
    effectiveScrimAlpha: Float,
    widgetHostManager: WidgetHostManager,
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val statusInset = safeInsets.calculateTopPadding()
    val bottomInset = safeInsets.calculateBottomPadding()
    val startInset = safeInsets.calculateStartPadding(layoutDirection)
    val endInset = safeInsets.calculateEndPadding(layoutDirection)
    val notifications by MiniNotificationListener.latest.collectAsState()

    val visibleApps = remember(apps, settings.hiddenApps) {
        apps.filter { it.key !in settings.hiddenApps }
    }
    val appByKey = remember(visibleApps) { visibleApps.associateBy { it.key } }

    val gridKeys = remember(settings.supernovaGridKeys, settings.favoriteKeys, visibleApps) {
        val base = settings.supernovaGridKeys.ifEmpty {
            settings.favoriteKeys + visibleApps.map { it.key }
        }.filter { appByKey.containsKey(it) }
        base + visibleApps.map { it.key }.filter { it !in base }
    }
    val dockKeys = remember(settings.dockKeys, settings.favoriteKeys, visibleApps) {
        val base = settings.dockKeys.ifEmpty {
            settings.favoriteKeys.take(settings.supernovaDockColumns * settings.supernovaDockPages)
        }
        base.filter { appByKey.containsKey(it) }
    }

    val pageSize = settings.supernovaColumns * settings.supernovaRows
    val neededPages = ceil(gridKeys.size / pageSize.toFloat()).toInt().coerceAtLeast(1)
    val pageCount = maxOf(settings.supernovaPageCount, neededPages).coerceIn(1, 7)
    val pagerState = rememberPagerState(pageCount = { pageCount })

    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsCategory by remember { mutableStateOf<String?>(null) }
    var widgetPickerOpen by remember { mutableStateOf(false) }
    var homeSheet by remember { mutableStateOf(false) }
    var overviewOpen by remember { mutableStateOf(false) }
    var appSheetEntry by remember { mutableStateOf<AppEntry?>(null) }
    var popupEntry by remember { mutableStateOf<AppEntry?>(null) }
    var folderPopup by remember { mutableStateOf<FavoriteFolder?>(null) }
    var mindfulEntry by remember { mutableStateOf<AppEntry?>(null) }
    var mindfulCountdown by remember { mutableIntStateOf(3) }
    var drawerTab by rememberSaveable { mutableStateOf(DrawerTab.ALL) }
    var arcadeOpen by remember { mutableStateOf(false) }
    var drawerListMode by rememberSaveable { mutableStateOf(settings.supernovaDrawerListMode) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    fun update(block: (LauncherSettings) -> LauncherSettings) {
        settingsRepository.save(block(settings))
    }

    fun launchNow(entry: AppEntry) {
        if (repository.launch(entry)) {
            val counts = settings.launchCounts.toMutableMap()
            counts[entry.key] = (counts[entry.key] ?: 0) + 1
            val recents = (listOf(entry.key) + settings.recentApps.filterNot { it == entry.key }).take(10)
            settingsRepository.save(settings.copy(launchCounts = counts, recentApps = recents))
        }
    }

    fun openApp(entry: AppEntry) {
        if (entry.key in settings.mindfulApps) mindfulEntry = entry else launchNow(entry)
    }

    LaunchedEffect(mindfulEntry) {
        val entry = mindfulEntry ?: return@LaunchedEffect
        mindfulCountdown = 3
        while (mindfulCountdown > 0) {
            delay(1000)
            mindfulCountdown--
        }
        repository.launch(entry)
        mindfulEntry = null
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

    fun moveGridKey(from: Int, to: Int) {
        val list = gridKeys.toMutableList()
        if (from !in list.indices || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        update { it.copy(supernovaGridKeys = list) }
    }

    fun createFolder(sourceKey: String, targetKey: String) {
        val existing = settings.folders.firstOrNull { targetKey in it.keys }
        val folders = if (existing != null) {
            settings.folders.map {
                if (it.name == existing.name) it.copy(keys = (it.keys + sourceKey).distinct()) else it
            }
        } else {
            val targetLabel = appByKey[targetKey]?.label ?: "Pasta"
            settings.folders + FavoriteFolder(name = targetLabel, keys = listOf(targetKey, sourceKey))
        }
        update {
            it.copy(
                folders = folders,
                supernovaGridKeys = gridKeys - sourceKey,
                favoriteKeys = (it.favoriteKeys + targetKey).distinct(),
            )
        }
    }

    val anyOverlay = drawerOpen || settingsOpen || widgetPickerOpen || homeSheet || overviewOpen ||
        appSheetEntry != null || popupEntry != null || folderPopup != null
    BackHandler(enabled = anyOverlay) {
        when {
            appSheetEntry != null -> appSheetEntry = null
            popupEntry != null -> popupEntry = null
            folderPopup != null -> folderPopup = null
            widgetPickerOpen -> widgetPickerOpen = false
            homeSheet -> homeSheet = false
            overviewOpen -> overviewOpen = false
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
            .pointerInput(Unit) { detectPinch { overviewOpen = true } }
            .pointerInput(settings.gestureSwipeDown) {
                detectHomeSwipe(
                    onSwipeUp = { drawerOpen = true },
                    onSwipeDown = { handleAction(settings.gestureSwipeDown) },
                    onDoubleTap = { handleAction(settings.gestureDoubleTap) },
                    onLongPress = { homeSheet = true },
                )
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.30f),
                        0.5f to Color.Black.copy(alpha = 0.12f),
                        1f to Color.Black.copy(alpha = 0.34f),
                    )
                )
        )
        if (effectiveScrimAlpha > 0f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = effectiveScrimAlpha)))
        }

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 24.dp + startInset,
                        end = 24.dp + endInset,
                        top = 20.dp + statusInset,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClockText(
                    style = settings.clockStyle,
                    sizeSp = (ui.clockSizeSp * 0.62f).coerceAtLeast(28f),
                    use24Hour = settings.use24Hour,
                    showDate = settings.showDate,
                    showBattery = false,
                    color = Color(settings.clockColorArgb.toInt()),
                    fontFamily = FontManager.familyFor(settings.clockFont),
                    alignment = settings.clockAlignment,
                )
                Spacer(Modifier.weight(1f))
                if (settings.mediaPlayerEnabled) {
                    MiniMediaButton(mediaHelper)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                pageSpacing = 12.dp,
            ) { pageIndex ->
                val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            when (settings.supernovaPageTransition) {
                                PageTransitionEffect.SLIDE -> Unit
                                PageTransitionEffect.DEPTH -> {
                                    val scale = 1f - (abs(pageOffset) * 0.14f).coerceIn(0f, 0.2f)
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = 1f - (abs(pageOffset) * 0.35f).coerceIn(0f, 0.4f)
                                }
                                PageTransitionEffect.CARD -> {
                                    translationX = -pageOffset * 90.dp.toPx()
                                    scaleX = 1f - (abs(pageOffset) * 0.1f).coerceIn(0f, 0.15f)
                                    scaleY = 1f - (abs(pageOffset) * 0.1f).coerceIn(0f, 0.15f)
                                }
                                PageTransitionEffect.CUBE -> {
                                    rotationY = pageOffset * 35f
                                    cameraDistance = 24f * density
                                }
                            }
                        }
                ) {
                    SupernovaPage(
                        pageIndex = pageIndex,
                        keys = gridKeys.drop(pageIndex * pageSize).take(pageSize),
                        widgets = settings.placedWidgets.filter {
                            it.layoutMode == "SUPERNOVA" && it.page == pageIndex
                        },
                        appByKey = appByKey,
                        folders = settings.folders,
                        repository = repository,
                        iconCache = iconCache,
                        settings = ui,
                        labels = settings.customLabels,
                        columns = settings.supernovaColumns,
                        rows = settings.supernovaRows,
                        draggingKey = draggingKey,
                        dragOffset = dragOffset,
                        widgetHostManager = widgetHostManager,
                        onOpenApp = { openApp(it) },
                        onLongPressApp = { appSheetEntry = it },
                        onSwipeUpApp = { popupEntry = it },
                        onOpenFolder = { folderPopup = it },
                        onWidgetRemove = { widget ->
                            widgetHostManager.remove(widget.appWidgetId)
                            update { s ->
                                s.copy(placedWidgets = s.placedWidgets.filterNot {
                                    it.appWidgetId == widget.appWidgetId
                                })
                            }
                        },
                        onWidgetResize = { widget, height ->
                            update { s ->
                                s.copy(placedWidgets = s.placedWidgets.map {
                                    if (it.appWidgetId == widget.appWidgetId) it.copy(heightDp = height) else it
                                })
                            }
                        },
                        onWidgetMove = { widget, delta ->
                            update { s ->
                                val list = s.placedWidgets.toMutableList()
                                val index = list.indexOfFirst { it.appWidgetId == widget.appWidgetId }
                                val target = index + delta
                                if (index >= 0 && target in list.indices) {
                                    val item = list.removeAt(index)
                                    list.add(target, item)
                                }
                                s.copy(placedWidgets = list)
                            }
                        },
                        onDragStart = { key -> draggingKey = key; dragOffset = Offset.Zero },
                        onDrag = { offset -> dragOffset = offset },
                        onDragEnd = { sourceIndex, dx, dy ->
                            val source = gridKeys.getOrNull(pageIndex * pageSize + sourceIndex)
                            val targetIndex = sourceIndex + dx + dy * settings.supernovaColumns
                            val target = gridKeys.getOrNull(pageIndex * pageSize + targetIndex)
                            if (source != null && target != null && source != target &&
                                abs(dx) + abs(dy) <= 1
                            ) {
                                createFolder(source, target)
                            } else if (sourceIndex >= 0 && targetIndex in 0 until pageSize &&
                                targetIndex != sourceIndex
                            ) {
                                moveGridKey(pageIndex * pageSize + sourceIndex, pageIndex * pageSize + targetIndex)
                            }
                            draggingKey = null
                            dragOffset = Offset.Zero
                        },
                        onDragCancel = { draggingKey = null; dragOffset = Offset.Zero },
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(pageCount) { index ->
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (index == pagerState.currentPage) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == pagerState.currentPage) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.3f)
                            )
                    )
                }
            }

            if (settings.supernovaDockEnabled && dockKeys.isNotEmpty()) {
                SupernovaDock(
                    keys = dockKeys,
                    appByKey = appByKey,
                    repository = repository,
                    iconCache = iconCache,
                    settings = ui,
                    labels = settings.customLabels,
                    columns = settings.supernovaDockColumns,
                    pages = settings.supernovaDockPages,
                    style = settings.supernovaDockStyle,
                    bottomInset = bottomInset,
                    onOpenApp = { openApp(it) },
                    onLongPressApp = { appSheetEntry = it },
                )
            } else {
                Spacer(Modifier.height(bottomInset + 10.dp))
            }
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 }),
            modifier = Modifier.fillMaxSize(),
        ) {
            SupernovaDrawer(
                apps = visibleApps,
                repository = repository,
                iconCache = iconCache,
                settings = ui,
                labels = settings.customLabels,
                startInset = startInset,
                endInset = endInset,
                statusInset = statusInset,
                tab = drawerTab,
                onTab = { drawerTab = it },
                listMode = drawerListMode,
                onToggleListMode = { drawerListMode = !drawerListMode },
                categoriesEnabled = settings.supernovaDrawerCategories,
                columns = settings.supernovaDrawerColumns,
                alphabetPosition = settings.alphabetPosition,
                alphabetHeight = ui.alphabetHeightPercent,
                onOpenApp = { openApp(it) },
                onLongPressApp = { appSheetEntry = it },
                onOpenSettings = {
                    drawerOpen = false
                    settingsCategory = null
                    settingsOpen = true
                },
                onOpenArcade = {
                    drawerOpen = false
                    arcadeOpen = true
                },
            )
        }

    }

    if (widgetPickerOpen) {
        WidgetPickerSheet(
            hostManager = widgetHostManager,
            settings = settings,
            onAddWidget = { widget ->
                update { it.copy(placedWidgets = it.placedWidgets + widget) }
            },
            onDismiss = { widgetPickerOpen = false },
        )
    }

    if (homeSheet) {
        HomeEditSheet(
            onManageFavorites = {
                homeSheet = false
                settingsCategory = "HOME"
                settingsOpen = true
            },
            onCustomizeClock = {
                homeSheet = false
                settingsCategory = "CLOCK"
                settingsOpen = true
            },
            onAppearance = {
                homeSheet = false
                settingsCategory = "APPEARANCE"
                settingsOpen = true
            },
            onWallpaper = {
                homeSheet = false
                runCatching { context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
            },
            onAddWidget = {
                homeSheet = false
                widgetPickerOpen = true
            },
            onDismiss = { homeSheet = false },
        )
    }

    if (overviewOpen) {
        OverviewDialog(
            pageCount = pageCount,
            onAddPage = {
                update { it.copy(supernovaPageCount = (pageCount + 1).coerceAtMost(7)) }
            },
            onRemovePage = {
                update { it.copy(supernovaPageCount = (pageCount - 1).coerceAtLeast(1)) }
            },
            onAddWidget = { overviewOpen = false; widgetPickerOpen = true },
            onOpenSettings = {
                overviewOpen = false
                settingsCategory = null
                settingsOpen = true
            },
            onDismiss = { overviewOpen = false },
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
            onUpdate = { block -> update(block) },
            onClose = { arcadeOpen = false },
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

    popupEntry?.let { entry ->
        AppPopupCard(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            notification = notifications[entry.packageName],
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

    folderPopup?.let { folder ->
        FolderPopup(
            folder = folder,
            entries = folder.keys.mapNotNull { appByKey[it] },
            repository = repository,
            iconCache = iconCache,
            settings = settings,
            onLaunch = { openApp(it) },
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

@Composable
private fun SupernovaPage(
    pageIndex: Int,
    keys: List<String>,
    widgets: List<PlacedWidget>,
    appByKey: Map<String, AppEntry>,
    folders: List<FavoriteFolder>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    labels: Map<String, String>,
    columns: Int,
    rows: Int,
    draggingKey: String?,
    dragOffset: Offset,
    widgetHostManager: WidgetHostManager,
    onOpenApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onSwipeUpApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteFolder) -> Unit,
    onWidgetRemove: (PlacedWidget) -> Unit,
    onWidgetResize: (PlacedWidget, Int) -> Unit,
    onWidgetMove: (PlacedWidget, Int) -> Unit,
    onDragStart: (String) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: (Int, Int, Int) -> Unit,
    onDragCancel: () -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        val cellWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxWidth / columns).toPx()
        }
        val cellHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) {
            ((maxHeight * 0.82f) / rows).toPx()
        }
        val pageWidthDp = maxWidth.value.toInt()
        Column(Modifier.fillMaxSize()) {
            widgets.forEach { widget ->
                WidgetHostContainer(
                    widget = widget,
                    hostManager = widgetHostManager,
                    widthDp = (pageWidthDp - 28).coerceAtLeast(120),
                    onRemove = { onWidgetRemove(widget) },
                    onResize = { height -> onWidgetResize(widget, height) },
                    onMoveUp = { onWidgetMove(widget, -1) },
                    onMoveDown = { onWidgetMove(widget, 1) },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            val renderedFolders = mutableSetOf<String>()
            Column(Modifier.weight(1f)) {
                repeat(rows) { rowIndex ->
                    Row(Modifier.weight(1f)) {
                        repeat(columns) { columnIndex ->
                            val index = rowIndex * columns + columnIndex
                            val key = keys.getOrNull(index)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (key != null) {
                                    val entry = appByKey[key]
                                    val folder = folders.firstOrNull { key in it.keys }
                                    if (folder != null) {
                                        if (renderedFolders.add(folder.name)) {
                                            SupernovaFolderCell(
                                                folder = folder,
                                                entries = folder.keys.mapNotNull { appByKey[it] },
                                                repository = repository,
                                                iconCache = iconCache,
                                                settings = settings,
                                                label = folder.name,
                                                onClick = { onOpenFolder(folder) },
                                            )
                                        }
                                    } else if (entry != null) {
                                        val dragging = draggingKey == key
                                        SupernovaAppCell(
                                            entry = entry,
                                            label = labels[key] ?: entry.label,
                                            repository = repository,
                                            iconCache = iconCache,
                                            settings = settings,
                                            dragging = dragging,
                                            dragOffset = if (dragging) dragOffset else Offset.Zero,
                                            cellWidthPx = cellWidthPx,
                                            cellHeightPx = cellHeightPx,
                                            onClick = { onOpenApp(entry) },
                                            onLongPress = { onLongPressApp(entry) },
                                            onSwipeUp = { onSwipeUpApp(entry) },
                                            onDragStart = { onDragStart(key) },
                                            onDrag = onDrag,
                                            onDragEnd = { dx, dy -> onDragEnd(index, dx, dy) },
                                            onDragCancel = onDragCancel,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupernovaAppCell(
    entry: AppEntry,
    label: String,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    dragging: Boolean,
    dragOffset: Offset,
    cellWidthPx: Float,
    cellHeightPx: Float,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeUp: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: (Int, Int) -> Unit,
    onDragCancel: () -> Unit,
) {
    Column(
        Modifier
            .graphicsLayer {
                if (dragging) {
                    translationX = dragOffset.x
                    translationY = dragOffset.y
                    scaleX = 1.08f
                    scaleY = 1.08f
                    alpha = 0.9f
                }
            }
            .zIndex(if (dragging) 10f else 0f)
            .pointerInput(entry.key) {
                gridIconGesture(
                    onClick = onClick,
                    onLongPress = onLongPress,
                    onSwipeUp = onSwipeUp,
                    onDragStart = onDragStart,
                    onDrag = onDrag,
                    onDragEnd = {
                        val dx = if (cellWidthPx > 0f) (dragOffset.x / cellWidthPx).roundToInt() else 0
                        val dy = if (cellHeightPx > 0f) (dragOffset.y / cellHeightPx).roundToInt() else 0
                        onDragEnd(dx, dy)
                    },
                    onDragCancel = onDragCancel,
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            size = 46.dp,
            iconPack = settings.iconPackPackage,
            themedIcons = settings.themedIcons,
            iconShape = settings.iconShape,
        )
        if (settings.supernovaShowLabels) {
            Text(
                text = label,
                color = Color(settings.supernovaLabelColorArgb.toInt()),
                fontSize = settings.supernovaLabelFontSizeSp.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = snShadow),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
            )
        }
    }
}

@Composable
private fun SupernovaFolderCell(
    folder: FavoriteFolder,
    entries: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    label: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .pointerInput(folder.name) { detectTapGestures(onTap = { onClick() }) },
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                entries.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        row.forEach { entry ->
                            AppIcon(
                                entry = entry,
                                repository = repository,
                                iconCache = iconCache,
                                size = 22.dp,
                                iconPack = settings.iconPackPackage,
                                themedIcons = settings.themedIcons,
                                iconShape = settings.iconShape,
                            )
                        }
                    }
                }
            }
        }
        if (settings.supernovaShowLabels) {
            Text(
                text = label,
                color = Color(settings.supernovaLabelColorArgb.toInt()),
                fontSize = settings.supernovaLabelFontSizeSp.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = snShadow),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun SupernovaDock(
    keys: List<String>,
    appByKey: Map<String, AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    labels: Map<String, String>,
    columns: Int,
    pages: Int,
    style: DockStyle,
    bottomInset: androidx.compose.ui.unit.Dp,
    onOpenApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
) {
    val perPage = columns.coerceAtLeast(1)
    val pageCount = pages.coerceIn(1, 3)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val containerModifier = when (style) {
        DockStyle.TRANSPARENT -> Modifier.fillMaxWidth()
        DockStyle.PILL_GLASS -> Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0x99141418))
        DockStyle.FULL_WIDTH -> Modifier
            .fillMaxWidth()
            .background(Color(0xCC111113))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = bottomInset + 8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = containerModifier.padding(vertical = 8.dp),
        ) { page ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pageKeys = keys.drop(page * perPage).take(perPage)
                repeat(perPage) { slot ->
                    val entry = pageKeys.getOrNull(slot)?.let { appByKey[it] }
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        if (entry != null) {
                            AppIcon(
                                entry = entry,
                                repository = repository,
                                iconCache = iconCache,
                                size = 44.dp,
                                iconPack = settings.iconPackPackage,
                                themedIcons = settings.themedIcons,
                                iconShape = settings.iconShape,
                                modifier = Modifier.pointerInput(entry.key) {
                                    detectTapGestures(
                                        onTap = { onOpenApp(entry) },
                                        onLongPress = { onLongPressApp(entry) },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
        if (pageCount > 1) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(pageCount) { index ->
                    Box(
                        Modifier
                            .padding(horizontal = 2.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == pagerState.currentPage) Color.White.copy(alpha = 0.8f)
                                else Color.White.copy(alpha = 0.25f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun SupernovaDrawer(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    labels: Map<String, String>,
    startInset: androidx.compose.ui.unit.Dp,
    endInset: androidx.compose.ui.unit.Dp,
    statusInset: androidx.compose.ui.unit.Dp,
    tab: DrawerTab,
    onTab: (DrawerTab) -> Unit,
    listMode: Boolean,
    onToggleListMode: () -> Unit,
    categoriesEnabled: Boolean,
    columns: Int,
    alphabetPosition: AlphabetPosition,
    alphabetHeight: Float,
    onOpenApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenArcade: () -> Unit,
) {
    val filtered = remember(apps, tab) {
        when (tab) {
            DrawerTab.ALL -> apps
            DrawerTab.GAMES -> apps.filter { it.category == ApplicationInfo.CATEGORY_GAME }
            DrawerTab.SOCIAL -> apps.filter { it.category == ApplicationInfo.CATEGORY_SOCIAL }
            DrawerTab.MEDIA -> apps.filter {
                it.category in listOf(
                    ApplicationInfo.CATEGORY_AUDIO,
                    ApplicationInfo.CATEGORY_VIDEO,
                    ApplicationInfo.CATEGORY_IMAGE,
                )
            }
            DrawerTab.WORK -> apps.filter { it.category == ApplicationInfo.CATEGORY_PRODUCTIVITY }
        }
    }
    val alphabet = remember(filtered) {
        filtered.map { it.firstLetter }.distinct().sortedWith(compareBy({ it == '#' }, { it }))
    }
    val listState = rememberLazyListState()
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            .padding(top = statusInset + 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp + startInset, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Apps", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                text = if (listMode) "Grade" else "Lista A-Z",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.07f))
                    .clickable(onClick = onToggleListMode)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (categoriesEnabled) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp + startInset, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DrawerTab.entries.forEach { item ->
                    Text(
                        text = item.label,
                        color = if (item == tab) MaterialTheme.colorScheme.onPrimary
                        else Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (item == tab) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .clickable { onTab(item) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (listMode) {
            Box(Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp + startInset, end = 56.dp + endInset),
                    contentPadding = PaddingValues(bottom = 20.dp),
                ) {
                    items(filtered.size, key = { filtered[it].key }) { index ->
                        val entry = filtered[index]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .pointerInput(entry.key) {
                                    detectTapGestures(
                                        onTap = { onOpenApp(entry) },
                                        onLongPress = { onLongPressApp(entry) },
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = settings.listSpacingDp.dp + 2.dp),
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
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = labels[entry.key] ?: entry.label,
                                color = Color.White,
                                fontSize = settings.listFontSizeSp.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    item(key = "arcade") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .clickable(onClick = onOpenArcade)
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    MiniIcons.Gamepad,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("MiniUI Arcade", color = Color.White, fontSize = 16.sp)
                                Text(
                                    "Jogos, emuladores e gamepad",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                    item(key = "settings") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "M",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("Configurações do MiniUI", color = Color.White, fontSize = 16.sp)
                                Text(
                                    "Personalizar launcher",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
                if (alphabetPosition != AlphabetPosition.HIDDEN && alphabet.isNotEmpty()) {
                    val scrubberScope = rememberCoroutineScope()
                    AlphabetWaveScrubber(
                        chars = listOf('☆') + alphabet + listOf('◇'),
                        intensity = settings.waveIntensity,
                        hapticsEnabled = settings.hapticsEnabled,
                        hideAtRest = !settings.showAlphabetAtRest,
                        textColor = Color(settings.alphabetColorArgb.toInt()),
                        fontSizeSp = settings.alphabetFontSizeSp,
                        fontWeight = settings.alphabetFontWeight,
                        bubbleSizeDp = settings.alphabetBubbleSizeDp,
                        bubbleShape = settings.alphabetBubbleShape,
                        modifier = Modifier
                            .align(
                                if (alphabetPosition == AlphabetPosition.LEFT) Alignment.CenterStart
                                else Alignment.CenterEnd
                            )
                            .padding(
                                start = if (alphabetPosition == AlphabetPosition.LEFT) startInset else 0.dp,
                                end = if (alphabetPosition == AlphabetPosition.RIGHT) endInset else 0.dp,
                            )
                            .fillMaxHeight(alphabetHeight)
                            .padding(vertical = 8.dp),
                        onChar = { char ->
                            if (char != '☆' && char != '◇') {
                                val index = filtered.indexOfFirst { it.firstLetter == char }
                                if (index >= 0) scrubberScope.launch { listState.scrollToItem(index) }
                            }
                        },
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns.coerceIn(3, 6)),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp + startInset, vertical = 6.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                gridItems(filtered, key = { it.key }) { entry ->
                    Column(
                        Modifier
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .pointerInput(entry.key) {
                                detectTapGestures(
                                    onTap = { onOpenApp(entry) },
                                    onLongPress = { onLongPressApp(entry) },
                                )
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppIcon(
                            entry = entry,
                            repository = repository,
                            iconCache = iconCache,
                            size = 48.dp,
                            iconPack = settings.iconPackPackage,
                            themedIcons = settings.themedIcons,
                            iconShape = settings.iconShape,
                        )
                        Text(
                            text = labels[entry.key] ?: entry.label,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp),
                        )
                    }
                }
                item(key = "arcade-grid", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .clickable(onClick = onOpenArcade)
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("MiniUI Arcade", color = Color.White, fontSize = 15.sp)
                        Spacer(Modifier.weight(1f))
                        Text("▸", color = MaterialTheme.colorScheme.primary)
                    }
                }
                item(key = "settings-grid", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Configurações do MiniUI", color = Color.White, fontSize = 15.sp)
                        Spacer(Modifier.weight(1f))
                        Text("→", color = Color.White.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMediaButton(mediaHelper: MediaControllerHelper) {
    val nowPlaying by mediaHelper.nowPlaying.collectAsState()
    val current = nowPlaying ?: return
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.3f))
            .clickable { mediaHelper.toggle() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (current.isPlaying) "❚❚" else "▶",
            color = Color.White,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun OverviewDialog(
    pageCount: Int,
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF2111113))
                .padding(20.dp)
                .fillMaxWidth(),
        ) {
            Text("Visão geral", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                "$pageCount ${if (pageCount == 1) "página" else "páginas"} na tela inicial",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Páginas", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(
                    "−",
                    color = Color.White,
                    fontSize = 20.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onRemovePage)
                        .padding(horizontal = 10.dp),
                )
                Text("$pageCount", color = Color.White, fontSize = 14.sp)
                Text(
                    "+",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 20.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAddPage)
                        .padding(horizontal = 10.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Adicionar widget",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable(onClick = onAddWidget)
                    .padding(14.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Configurações do MiniUI",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable(onClick = onOpenSettings)
                    .padding(14.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Fechar",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(onClick = onDismiss)
                    .padding(8.dp),
            )
        }
    }
}

private suspend fun PointerInputScope.detectPinch(onPinch: () -> Unit) {
    detectTransformGestures { _, _, zoom, _ ->
        if (zoom < 0.85f) onPinch()
    }
}

private suspend fun PointerInputScope.detectHomeSwipe(
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    var lastTap = 0L
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val downTime = android.os.SystemClock.uptimeMillis()
        var total = Offset.Zero
        var released = false
        var longFired = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            total = change.position - down.position
            if (!change.pressed) {
                released = true
                break
            }
            if (!longFired &&
                abs(total.x) < viewConfiguration.touchSlop &&
                abs(total.y) < viewConfiguration.touchSlop &&
                android.os.SystemClock.uptimeMillis() - downTime >= viewConfiguration.longPressTimeoutMillis
            ) {
                longFired = true
                onLongPress()
            }
        }
        if (!released || longFired) return@awaitEachGesture
        when {
            total.y < -70.dp.toPx() -> onSwipeUp()
            total.y > 70.dp.toPx() -> onSwipeDown()
            total.getDistance() < 12.dp.toPx() -> {
                val now = android.os.SystemClock.uptimeMillis()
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

private suspend fun PointerInputScope.gridIconGesture(
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeUp: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val downTime = android.os.SystemClock.uptimeMillis()
        var total = Offset.Zero
        var dragging = false
        var longFired = false
        var cancelled = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            total = change.position - down.position
            if (!change.pressed) {
                if (change.isConsumed && dragging) cancelled = true
                break
            }
            val elapsed = android.os.SystemClock.uptimeMillis() - downTime
            if (!dragging && elapsed >= viewConfiguration.longPressTimeoutMillis &&
                total.getDistance() > viewConfiguration.touchSlop
            ) {
                dragging = true
                onDragStart()
            }
            if (dragging) {
                onDrag(total)
                change.consume()
            } else if (!longFired && elapsed >= viewConfiguration.longPressTimeoutMillis &&
                total.getDistance() < viewConfiguration.touchSlop
            ) {
                longFired = true
                onLongPress()
            }
        }
        when {
            dragging && !cancelled -> onDragEnd()
            dragging -> onDragCancel()
            longFired -> Unit
            total.y < -48.dp.toPx() && abs(total.y) > abs(total.x) -> onSwipeUp()
            total.getDistance() < 12.dp.toPx() -> onClick()
        }
    }
}
