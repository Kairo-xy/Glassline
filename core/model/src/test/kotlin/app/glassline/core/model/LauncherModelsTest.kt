package app.glassline.core.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherModelsTest {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Test
    fun pairingBundleRoundTripsCleanlyWithV2Fields() {
        val original = PairingBundle(
            exportedAtEpochMs = 1_764_300_000_000L,
            deviceName = "Pixel 9 Pro",
            settings = LauncherSettings(
                themeMode = GlassThemeMode.AUTO_WALLPAPER,
                themePack = ThemePack.AURORA,
                glassIntensity = 0.82f,
                reducedMotion = true,
                focusModeEnabled = true,
                iconMaskShape = IconMaskShape.HEXAGON,
                hiddenAppKeys = setOf("com.example.secret/Main#0"),
                customCategories = listOf(CustomCategory("cat_1", "Reading")),
                customCategoryAssignments = mapOf("com.example.reader/Main#0" to "cat_1"),
                appOverrides = mapOf("com.example.app/Main#0" to AppOverride(customLabel = "Notes")),
                homeLayout = HomeLayoutConfig(
                    pageCount = 3,
                    dockPageCount = 2,
                    items = listOf(
                        HomeItem.AppShortcut(
                            id = "sc1",
                            page = 0,
                            row = 1,
                            col = 2,
                            packageName = "com.example.app",
                            className = "com.example.app.Main",
                        ),
                        HomeItem.FolderItem(
                            id = "fld1",
                            page = 0,
                            row = 2,
                            col = 1,
                            title = "Work",
                            children = listOf(FolderChild("com.example.docs", "Main")),
                        ),
                    ),
                ),
            ),
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<PairingBundle>(encoded)
        assertEquals(original, decoded)
    }
}
