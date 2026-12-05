package dev.cloudly.launcher.data

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import org.xmlpull.v1.XmlPullParser

data class IconPack(val packageName: String, val label: String)

object IconPackManager {

    private val themeActions = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.teslacoilsw.launcher.THEME",
    )

    fun installedPacks(context: Context): List<IconPack> {
        val manager = context.packageManager
        val found = LinkedHashMap<String, IconPack>()
        themeActions.forEach { action ->
            val intent = Intent(action).addCategory(Intent.CATEGORY_DEFAULT)
            manager.queryIntentActivities(intent, 0).forEach { info ->
                val pkg = info.activityInfo.packageName
                found[pkg] = IconPack(pkg, info.loadLabel(manager).toString())
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    fun loadAppFilter(context: Context, pack: String): Map<String, String> = runCatching {
        val resources = context.packageManager.getResourcesForApplication(pack)
        val xmlId = resources.getIdentifier("appfilter", "xml", pack)
        if (xmlId == 0) return emptyMap()
        val parser = resources.getXml(xmlId)
        val result = HashMap<String, String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    val key = componentKey(component)
                    if (key != null) result[key] = drawable
                }
            }
            event = parser.next()
        }
        result
    }.getOrDefault(emptyMap())

    fun loadIcon(context: Context, pack: String, drawableName: String): Drawable? = runCatching {
        val resources: Resources = context.packageManager.getResourcesForApplication(pack)
        val id = resources.getIdentifier(drawableName, "drawable", pack)
        if (id == 0) null else ResourcesCompat.getDrawable(resources, id, context.theme)
    }.getOrNull()

    private fun componentKey(component: String): String? {
        val inner = component
            .removePrefix("ComponentInfo")
            .trim()
            .removeSurrounding("{", "}")
        if (inner.isBlank()) return null
        return inner
    }
}
