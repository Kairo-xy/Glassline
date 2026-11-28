package app.glassline.launcher.system

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.glassline.core.data.NotificationBadgeStore

class GlasslineNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        publishActiveCounts()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishActiveCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishActiveCounts()
    }

    override fun onListenerDisconnected() {
        NotificationBadgeStore.clear()
        super.onListenerDisconnected()
    }

    private fun publishActiveCounts() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val counts = HashMap<String, Int>()
        for (sbn in active) {
            if (sbn.isOngoing) continue
            val pkg = sbn.packageName ?: continue
            counts[pkg] = (counts[pkg] ?: 0) + 1
        }
        NotificationBadgeStore.updateCounts(counts)
    }
}
