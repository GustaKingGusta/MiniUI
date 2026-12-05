package dev.cloudly.launcher.s23

import android.app.Activity
import android.hardware.display.DisplayManager
import android.os.SystemClock
import android.view.Display
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DisplayRefreshController(private val activity: Activity) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var restoreJob: Job? = null
    private var lastBoost = 0L

    private val display: Display?
        get() = activity.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)

    private val highRefreshMode: Display.Mode? by lazy {
        val current = display?.mode ?: return@lazy null
        display?.supportedModes
            ?.filter {
                it.physicalWidth == current.physicalWidth &&
                    it.physicalHeight == current.physicalHeight &&
                    it.refreshRate > current.refreshRate + 1f
            }
            ?.maxByOrNull { it.refreshRate }
    }

    fun boost(timeoutMs: Long = 1200) {
        val mode = highRefreshMode ?: return
        val now = SystemClock.uptimeMillis()
        if (now - lastBoost < 200 && restoreJob?.isActive == true) return
        lastBoost = now
        try {
            val attributes = activity.window.attributes
            if (attributes.preferredDisplayModeId != mode.modeId) {
                attributes.preferredDisplayModeId = mode.modeId
                activity.window.attributes = attributes
            }
        } catch (_: Exception) {
            return
        }
        restoreJob?.cancel()
        restoreJob = scope.launch {
            delay(timeoutMs)
            releaseToLtpo()
        }
    }

    fun releaseToLtpo() {
        try {
            val attributes = activity.window.attributes
            if (attributes.preferredDisplayModeId != 0) {
                attributes.preferredDisplayModeId = 0
                activity.window.attributes = attributes
            }
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        restoreJob?.cancel()
        releaseToLtpo()
        scope.cancel()
    }
}
