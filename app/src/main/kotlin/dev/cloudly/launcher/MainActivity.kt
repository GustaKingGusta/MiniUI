package dev.cloudly.launcher

import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.launcher.DefaultLauncherHelper
import dev.cloudly.launcher.media.MediaControllerHelper
import dev.cloudly.launcher.s23.DisplayRefreshController
import dev.cloudly.launcher.settings.SettingsRepository
import dev.cloudly.launcher.settings.miniUIDataStore
import dev.cloudly.launcher.ui.LauncherScreen
import dev.cloudly.launcher.ui.theme.LauncherTheme
import dev.cloudly.launcher.widgets.PlacedWidget
import dev.cloudly.launcher.widgets.WidgetHostManager
import java.util.function.Consumer

class MainActivity : ComponentActivity() {

    private lateinit var displayController: DisplayRefreshController
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var mediaHelper: MediaControllerHelper
    private lateinit var widgetHostManager: WidgetHostManager
    private val launcherApps by lazy { getSystemService(LauncherApps::class.java) }
    private val repository by lazy { AppRepository(this) }
    private val iconCache: IconCache by lazy {
        val manager = getSystemService(ActivityManager::class.java)
        val memoryClassMb = manager?.memoryClass ?: 256
        val maxBytes = ((memoryClassMb * 1024L * 1024L) / 16L)
            .coerceIn(6L * 1024 * 1024, 24L * 1024 * 1024)
            .toInt()
        IconCache(maxBytes)
    }
    private var currentBlurRadius = -1
    private var crossWindowBlurEnabled by mutableStateOf(false)
    private val blurListener = Consumer<Boolean> { enabled -> crossWindowBlurEnabled = enabled }
    private var launcherRoleHeld by mutableStateOf(false)
    private val roleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            launcherRoleHeld = DefaultLauncherHelper(this).isDefault()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            crossWindowBlurEnabled = windowManager.isCrossWindowBlurEnabled
            windowManager.addCrossWindowBlurEnabledListener(blurListener)
        } else {
            crossWindowBlurEnabled = false
        }

        displayController = DisplayRefreshController(this)
        settingsRepository = SettingsRepository(applicationContext.miniUIDataStore)
        mediaHelper = MediaControllerHelper(this)
        widgetHostManager = WidgetHostManager(this)
        launcherRoleHeld = DefaultLauncherHelper(this).isDefault()
        repository.start()
        mediaHelper.start()
        handlePinRequest(intent)

        setContent {
            val settings by settingsRepository.settings.collectAsState()
            LauncherTheme(settings.theme) {
                val apps by repository.apps.collectAsState()
                ReportDrawnWhen { apps.isNotEmpty() }
                LaunchedEffect(settings.showSystemStatusBar) {
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        if (settings.showSystemStatusBar) show(WindowInsetsCompat.Type.statusBars())
                        else hide(WindowInsetsCompat.Type.statusBars())
                    }
                }
                LaunchedEffect(settings.blurRadiusPx) {
                    applyWallpaperBlur(settings.blurRadiusPx)
                }
                val effectiveScrimAlpha =
                    if (settings.blurRadiusPx > 0 && !crossWindowBlurEnabled) {
                        maxOf(settings.scrimAlpha, (settings.blurRadiusPx / 80f) * 0.42f)
                    } else {
                        settings.scrimAlpha
                    }
                LauncherScreen(
                    apps = apps,
                    repository = repository,
                    iconCache = iconCache,
                    settings = settings,
                    settingsRepository = settingsRepository,
                    mediaHelper = mediaHelper,
                    onBoost = { if (settings.boostRefreshRate) displayController.boost() },
                    onRequestDefaultLauncher = {
                        DefaultLauncherHelper(this@MainActivity).request(roleLauncher)
                    },
                    isDefaultLauncher = launcherRoleHeld,
                    effectiveScrimAlpha = effectiveScrimAlpha,
                    widgetHostManager = widgetHostManager,
                )
            }
        }
    }

    private fun applyWallpaperBlur(radiusPx: Int) {
        if (radiusPx == currentBlurRadius) return
        currentBlurRadius = radiusPx
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        try {
            if (radiusPx <= 0) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.setBackgroundBlurRadius(0)
            } else {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val params = window.attributes
                params.blurBehindRadius = radiusPx
                window.attributes = params
                window.setBackgroundBlurRadius(radiusPx)
            }
        } catch (_: Exception) {
        }
    }

    override fun onStart() {
        super.onStart()
        if (::widgetHostManager.isInitialized) widgetHostManager.startListening()
    }

    override fun onStop() {
        if (::widgetHostManager.isInitialized) widgetHostManager.stopListening()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::widgetHostManager.isInitialized) handlePinRequest(intent)
    }

    private fun handlePinRequest(intent: Intent?) {
        val request = intent?.let {
            runCatching { launcherApps?.getPinItemRequest(it) }.getOrNull()
        } ?: return
        if (request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET) return
        val appWidgetId = widgetHostManager.allocateId()
        val options = Bundle().apply { putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId) }
        if (!request.accept(options)) {
            widgetHostManager.remove(appWidgetId)
            return
        }
        val info = request.getAppWidgetProviderInfo(this) ?: return
        val settings = settingsRepository.settings.value
        val widget = PlacedWidget(
            appWidgetId = appWidgetId,
            providerPackage = info.provider.packageName,
            providerClass = info.provider.className,
            layoutMode = settings.launcherLayoutMode.name,
            page = 0,
            spanX = settings.supernovaColumns.coerceAtLeast(2),
            spanY = 2,
            heightDp = info.minHeight.coerceIn(80, 480).takeIf { it > 0 } ?: 160,
        )
        settingsRepository.save(settings.copy(placedWidgets = settings.placedWidgets + widget))
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> iconCache.clear()
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> iconCache.trimToHalf()
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { windowManager.removeCrossWindowBlurEnabledListener(blurListener) }
        }
        mediaHelper.stop()
        repository.stop()
        displayController.destroy()
        super.onDestroy()
    }
}
