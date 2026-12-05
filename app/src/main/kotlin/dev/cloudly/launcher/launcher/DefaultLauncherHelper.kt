package dev.cloudly.launcher.launcher

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher

class DefaultLauncherHelper(private val activity: Activity) {

    private val roleManager: RoleManager?
        get() = activity.getSystemService(RoleManager::class.java)

    fun isDefault(): Boolean = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) ?: false

    fun request(launcher: ActivityResultLauncher<Intent>) {
        val manager = roleManager ?: return
        if (manager.isRoleHeld(RoleManager.ROLE_HOME)) return
        val intent =
            if (manager.isRoleAvailable(RoleManager.ROLE_HOME)) manager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            else Intent(Settings.ACTION_HOME_SETTINGS)
        runCatching { launcher.launch(intent) }
    }
}
