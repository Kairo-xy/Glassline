package app.glassline.core.model

import kotlinx.serialization.Serializable

@Serializable
data class LauncherSettings(
    val themeMode: GlassThemeMode = GlassThemeMode.AUTO_WALLPAPER,
    val themePack: ThemePack = ThemePack.WALLPAPER_ADAPTIVE,
    val wallpaperTintEnabled: Boolean = true,
    val glassIntensity: Float = 0.68f,
    val refractionEnabled: Boolean = true,
    val grainOpacity: Float = 0.045f,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val gyroParallaxEnabled: Boolean = true,
    val shakeToShuffleEnabled: Boolean = true,
    val focusModeEnabled: Boolean = false,
    val distractingAppKeys: Set<String> = emptySet(),
    val iconMaskShape: IconMaskShape = IconMaskShape.SQUIRCLE,
    val iconPackPackage: String? = null,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val showDock: Boolean = true,
    val showDockCategoryRow: Boolean = true,
    val showHomeLabels: Boolean = true,
    val showDrawerCategories: Boolean = true,
    val showNotificationBadges: Boolean = true,
    val hiddenAppsLockEnabled: Boolean = false,
    val hiddenAppsPinHash: String? = null,
    val doubleTapGesture: GestureAction = GestureAction.LOCK_SCREEN,
    val swipeDownGesture: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val swipeUpGesture: GestureAction = GestureAction.OPEN_DRAWER,
    val twoFingerTapGesture: GestureAction = GestureAction.OPEN_SEARCH,
    val gestureBindings: Map<String, GestureBinding> = emptyMap(),
    val hiddenAppKeys: Set<String> = emptySet(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val customCategories: List<CustomCategory> = emptyList(),
    val customCategoryAssignments: Map<String, String> = emptyMap(),
    val appOverrides: Map<String, AppOverride> = emptyMap(),
    val recentAppKeys: List<String> = emptyList(),
    val pinnedSearchActions: List<String> = listOf("wifi", "bluetooth", "flashlight", "focus", "qr_pair"),
    val homeLayout: HomeLayoutConfig = HomeLayoutConfig(),
) {
    fun bindingFor(slot: String, fallback: GestureAction): GestureBinding =
        gestureBindings[slot] ?: GestureBinding(action = fallback)
}

@Serializable
data class PairingBundle(
    val formatVersion: Int = 2,
    val exportedAtEpochMs: Long,
    val deviceName: String,
    val settings: LauncherSettings,
)
