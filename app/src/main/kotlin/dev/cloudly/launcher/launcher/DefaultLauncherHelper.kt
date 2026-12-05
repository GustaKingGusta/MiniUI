package dev.cloudly.launcher.launcher

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher

data class InstalledLauncher(
    val packageName: String,
    val activityName: String,
    val label: String,
)

class DefaultLauncherHelper(private val activity: Activity) {

    private val roleManager: RoleManager?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.getSystemService(RoleManager::class.java)
        } else {
            null
        }

    fun isDefault(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = roleManager
            if (manager != null) return manager.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val resolved = activity.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        return resolved?.activityInfo?.packageName == activity.packageName
    }

    fun request(launcher: ActivityResultLauncher<Intent>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = roleManager
            if (manager != null && manager.isRoleHeld(RoleManager.ROLE_HOME)) return
            val intent = if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                manager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else {
                Intent(Settings.ACTION_HOME_SETTINGS)
            }
            runCatching { launcher.launch(intent) }
            return
        }
        runCatching { launcher.launch(Intent(Settings.ACTION_HOME_SETTINGS)) }
            .onFailure {
                runCatching {
                    launcher.launch(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
                }
            }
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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val roleManager = context.getSystemService(RoleManager::class.java)
                    if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                        runCatching {
                            context.startActivity(
                                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        return@onFailure
                    }
                }
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_HOME)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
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
