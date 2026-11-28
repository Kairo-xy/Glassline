package app.glassline.launcher.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent

class WidgetHostController(private val context: Context) {

    companion object {
        private const val HOST_ID = 0x474C53 // "GLS"
    }

    val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(context)
    }.getOrNull()

    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    fun hasAvailableWidgets(): Boolean = runCatching {
        !appWidgetManager?.installedProviders.isNullOrEmpty()
    }.getOrDefault(false)

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateWidgetId(): Int = runCatching {
        appWidgetHost.allocateAppWidgetId()
    }.getOrDefault(-1)

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId == -1) return
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun buildPickIntent(appWidgetId: Int): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }

    fun getWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? = runCatching {
        appWidgetManager?.getAppWidgetInfo(appWidgetId)
    }.getOrNull()

    fun createHostView(appWidgetId: Int): AppWidgetHostView? {
        val info = getWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }
}
