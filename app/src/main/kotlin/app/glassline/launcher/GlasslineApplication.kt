package app.glassline.launcher

import android.app.Application
import app.glassline.core.data.AppRepository
import app.glassline.core.data.CalendarEventsRepository
import app.glassline.core.data.IconPackManager
import app.glassline.core.data.SettingsRepository
import app.glassline.core.data.UnifiedSearchEngine
import app.glassline.core.data.WallpaperTintRepository
import app.glassline.launcher.system.MotionSensorController
import app.glassline.launcher.system.QuickTogglesController
import app.glassline.launcher.system.SystemActionController
import app.glassline.launcher.system.WidgetHostController

class AppContainer(application: Application) {
    val settingsRepository = SettingsRepository(application)
    val appRepository = AppRepository(application)
    val iconPackManager = IconPackManager(application)
    val calendarRepository = CalendarEventsRepository(application)
    val searchEngine = UnifiedSearchEngine(application, calendarRepository)
    val wallpaperTintRepository = WallpaperTintRepository(application)
    val systemActions = SystemActionController(application)
    val widgetHostController = WidgetHostController(application)
    val quickToggles = QuickTogglesController(application)
    val motionSensors = MotionSensorController(application)
}

class GlasslineApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
