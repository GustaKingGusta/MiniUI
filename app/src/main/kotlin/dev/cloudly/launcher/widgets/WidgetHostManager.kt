package dev.cloudly.launcher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process

class WidgetHostManager(context: Context) {

    private val appContext = context.applicationContext
    val host: AppWidgetHost = AppWidgetHost(appContext, APPWIDGET_HOST_ID)
    val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)

    fun startListening() {
        runCatching { host.startListening() }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }

    fun providers(): List<AppWidgetProviderInfo> {
        val user = Process.myUserHandle()
        return runCatching { manager.getInstalledProvidersForProfile(user) }
            .getOrElse { manager.installedProviders }
    }

    fun providerInfo(widget: PlacedWidget): AppWidgetProviderInfo? =
        runCatching {
            val component = ComponentName(widget.providerPackage, widget.providerClass)
            manager.getInstalledProvidersForProfile(Process.myUserHandle())
                .firstOrNull { it.provider == component }
                ?: manager.installedProviders.firstOrNull { it.provider == component }
        }.getOrNull()

    fun infoForId(appWidgetId: Int): AppWidgetProviderInfo? =
        runCatching { manager.getAppWidgetInfo(appWidgetId) }.getOrNull()

    fun allocateId(): Int = host.allocateAppWidgetId()

    fun bindIfAllowed(appWidgetId: Int, provider: AppWidgetProviderInfo): Boolean =
        runCatching {
            manager.bindAppWidgetIdIfAllowed(
                appWidgetId,
                provider.profile,
                provider.provider,
                Bundle.EMPTY,
            )
        }.getOrDefault(false)

    fun bindIntent(appWidgetId: Int, provider: AppWidgetProviderInfo): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
        }

    fun configureIntent(appWidgetId: Int, provider: AppWidgetProviderInfo): Intent? {
        val configure = provider.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun remove(appWidgetId: Int) {
        runCatching { host.deleteAppWidgetId(appWidgetId) }
    }
}

const val APPWIDGET_HOST_ID = 1024
const val REQUEST_PICK_WIDGET = 0x51
const val REQUEST_CONFIGURE_WIDGET = 0x52
