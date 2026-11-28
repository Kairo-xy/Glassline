package app.glassline.launcher

import app.glassline.core.model.GestureAction
import app.glassline.core.model.GlassThemeMode
import app.glassline.core.model.HomeLayoutConfig
import app.glassline.core.model.LauncherSettings
import app.glassline.core.model.ThemePack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlasslineSanityTest {

    @Test
    fun defaultLauncherSettingsProvideSensibleGridAndWidgets() {
        val settings = LauncherSettings()
        assertEquals(4, settings.gridColumns)
        assertEquals(5, settings.gridRows)
        assertEquals(GlassThemeMode.AUTO_WALLPAPER, settings.themeMode)
        assertEquals(ThemePack.WALLPAPER_ADAPTIVE, settings.themePack)
        assertEquals(GestureAction.OPEN_DRAWER, settings.swipeUpGesture)
        assertEquals(GestureAction.LOCK_SCREEN, settings.doubleTapGesture)
        assertTrue(settings.homeLayout.widgetPageWidgets.isNotEmpty())
        assertEquals(HomeLayoutConfig.defaultWidgetPage().size, settings.homeLayout.widgetPageWidgets.size)
        assertTrue(settings.pinnedSearchActions.isNotEmpty())
    }
}
