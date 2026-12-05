package dev.cloudly.launcher.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class NotificationPreview(
    val key: String,
    val packageName: String,
    val title: String?,
    val text: String?,
    val postedAt: Long,
)

class MiniNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        publish()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publish()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publish()
    }

    private fun publish() {
        val previews = activeNotifications.orEmpty().asSequence()
            .filter { it.packageName != packageName }
            .filter { it.notification.flags and Notification.FLAG_ONGOING_EVENT == 0 }
            .map { sbn ->
                val extras = sbn.notification.extras
                NotificationPreview(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                    text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                    postedAt = sbn.postTime,
                )
            }
            .groupBy { it.packageName }
            .mapValues { (_, list) -> list.maxByOrNull { it.postedAt } }
            .mapNotNull { it.value }
        _latest.value = previews.associateBy { it.packageName }
    }

    companion object {
        private val _latest = MutableStateFlow<Map<String, NotificationPreview>>(emptyMap())
        val latest: StateFlow<Map<String, NotificationPreview>> = _latest.asStateFlow()

        fun isAccessGranted(context: Context): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            return manager.isNotificationListenerAccessGranted(
                ComponentName(context, MiniNotificationListener::class.java)
            )
        }

        fun requestAccess(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
