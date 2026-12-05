package dev.cloudly.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer

@Immutable
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val activityName: String,
    val firstLetter: Char,
    val isSystem: Boolean,
    val category: Int = 0,
)

@Immutable
data class AppShortcut(val id: String, val label: String)

fun normalizeForSort(value: String): String {
    val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "")
}

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val packageManager = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val user: UserHandle = Process.myUserHandle()
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val packLock = Any()

    @Volatile
    private var cachedPack: String? = null

    @Volatile
    private var cachedFilter: Map<String, String> = emptyMap()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            scope.launch { load() }
        }

        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            scope.launch { load() }
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            scope.launch { load() }
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            scope.launch { load() }
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            scope.launch { load() }
        }
    }

    fun start() {
        launcherApps?.registerCallback(callback)
        scope.launch { load() }
    }

    fun stop() {
        launcherApps?.unregisterCallback(callback)
    }

    suspend fun load() {
        val entries = withContext(Dispatchers.IO) {
            launcherApps?.getActivityList(null, user).orEmpty().mapNotNull { info ->
                val packageName = info.applicationInfo.packageName
                if (packageName == context.packageName) return@mapNotNull null
                val rawLabel = info.label?.toString()?.trim().orEmpty().ifEmpty { packageName }
                val normalized = normalizeForSort(rawLabel)
                AppEntry(
                    key = packageName + "/" + info.name,
                    label = rawLabel,
                    packageName = packageName,
                    activityName = info.name,
                    firstLetter = normalized.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#',
                    isSystem = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    category = info.applicationInfo.category,
                )
            }.distinctBy { it.key }.sortedBy { normalizeForSort(it.label).lowercase() }
        }
        _apps.value = entries
    }

    fun loadIcon(entry: AppEntry, iconPack: String? = null): Drawable? {
        if (iconPack != null) {
            val drawableName = synchronized(packLock) {
                if (cachedPack != iconPack) {
                    cachedFilter = IconPackManager.loadAppFilter(context, iconPack)
                    cachedPack = iconPack
                }
                cachedFilter["${entry.packageName}/${entry.activityName}"]
                    ?: cachedFilter[entry.packageName]
            }
            if (drawableName != null) {
                IconPackManager.loadIcon(context, iconPack, drawableName)?.let { return it }
            }
        }
        return try {
            packageManager.getActivityIcon(ComponentName(entry.packageName, entry.activityName))
        } catch (_: Exception) {
            null
        }
    }

    fun launch(entry: AppEntry): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(entry.packageName, entry.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        )
        true
    } catch (_: Exception) {
        false
    }

    fun shortcuts(entry: AppEntry): List<AppShortcut> {
        val apps = launcherApps ?: return emptyList()
        return try {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(entry.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            apps.getShortcuts(query, user).orEmpty().mapNotNull { info ->
                val label = info.shortLabel ?: info.longLabel ?: return@mapNotNull null
                AppShortcut(info.id, label.toString())
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchShortcut(entry: AppEntry, shortcutId: String): Boolean = try {
        launcherApps?.startShortcut(
            entry.packageName,
            shortcutId,
            null as Rect?,
            null as Bundle?,
            user,
        )
        true
    } catch (_: Exception) {
        false
    }
}
