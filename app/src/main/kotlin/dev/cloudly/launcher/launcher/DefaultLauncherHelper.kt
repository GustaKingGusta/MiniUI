package dev.cloudly.launcher.launcher

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher

data class InstalledLauncher(
    val packageName: String,
    val activityName: String,
    val label: String,
)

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

    fun otherLaunchers(): List<InstalledLauncher> = getOtherLaunchers(activity)

    companion object {

        fun getOtherLaunchers(context: Context): List<InstalledLauncher> {
            val packageManager = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            return runCatching {
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                    .asSequence()
                    .map { it.activityInfo }
                    .filter { it.packageName != context.packageName }
                    .map {
                        InstalledLauncher(
                            packageName = it.packageName,
                            activityName = it.name,
                            label = it.loadLabel(packageManager).toString(),
                        )
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
                    .toList()
            }.getOrDefault(emptyList())
        }

        fun openSystemHomeChooser(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.onFailure {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    runCatching {
                        context.startActivity(
                            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
        }

        fun launchHomeApp(context: Context, launcher: InstalledLauncher) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME)
                        .setClassName(launcher.packageName, launcher.activityName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
