package app.glassline.launcher.system

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

class GlasslineAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No event monitoring required; service only performs user-triggered global actions.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instanceRef = null
        super.onDestroy()
    }

    fun lockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun expandNotifications(): Boolean =
        performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    companion object {
        @Volatile
        private var instanceRef: WeakReference<GlasslineAccessibilityService>? = null

        val current: GlasslineAccessibilityService?
            get() = instanceRef?.get()
    }
}
