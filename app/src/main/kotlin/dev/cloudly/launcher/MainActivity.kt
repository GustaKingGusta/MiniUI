package dev.cloudly.launcher

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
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
import java.util.function.Consumer

class MainActivity : ComponentActivity() {

    private lateinit var displayController: DisplayRefreshController
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var mediaHelper: MediaControllerHelper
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

        crossWindowBlurEnabled = windowManager.isCrossWindowBlurEnabled
        windowManager.addCrossWindowBlurEnabledListener(blurListener)

        displayController = DisplayRefreshController(this)
        settingsRepository = SettingsRepository(applicationContext.miniUIDataStore)
        mediaHelper = MediaControllerHelper(this)
        launcherRoleHeld = DefaultLauncherHelper(this).isDefault()
        repository.start()
        mediaHelper.start()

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
                )
            }
        }
    }

    private fun applyWallpaperBlur(radiusPx: Int) {
        if (radiusPx == currentBlurRadius) return
        currentBlurRadius = radiusPx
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

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) iconCache.clear()
    }

    override fun onDestroy() {
        runCatching { windowManager.removeCrossWindowBlurEnabledListener(blurListener) }
        mediaHelper.stop()
        repository.stop()
        displayController.destroy()
        super.onDestroy()
    }
}
