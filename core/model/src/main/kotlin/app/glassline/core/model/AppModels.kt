package app.glassline.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppCategory(val displayName: String) {
    GAMES("Games"),
    SOCIAL("Social"),
    COMMUNICATION("Communication"),
    MEDIA("Media"),
    INTERNET("Internet"),
    TOOLS("Tools"),
    WORK("Work"),
    SETTINGS("Settings"),
    FINANCE("Finance"),
    PHOTOGRAPHY("Photography"),
    NAVIGATION("Navigation"),
    SYSTEM("System"),
}

@Serializable
data class CustomCategory(
    val id: String,
    val name: String,
)

@Serializable
data class AppKey(
    val packageName: String,
    val className: String,
    val userSerial: Long = 0L,
) {
    val id: String
        get() = "$packageName/$className#$userSerial"
}

@Serializable
data class AppOverride(
    val customLabel: String? = null,
    val customIconPackPackage: String? = null,
    val badgeColorArgb: Int? = null,
)

data class AppEntry(
    val key: AppKey,
    val label: String,
    val category: AppCategory,
    val customCategoryId: String? = null,
    val isHidden: Boolean = false,
    val isSystemApp: Boolean = false,
    val installTimeMs: Long = 0L,
)

@Serializable
enum class IconMaskShape(val displayName: String) {
    SYSTEM("System Default"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded Square"),
    TEARDROP("Teardrop"),
    HEXAGON("Hexagon"),
}

@Serializable
enum class GlassThemeMode(val displayName: String) {
    SYSTEM("Follow System"),
    LIGHT("Frosted Light"),
    DARK("Obsidian Glass"),
    AUTO_WALLPAPER("Auto (Wallpaper)"),
    AUTO_TIME("Auto (Time of Day)"),
}

@Serializable
enum class ThemePack(
    val displayName: String,
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val tertiaryArgb: Long,
    val preferDark: Boolean,
) {
    WALLPAPER_ADAPTIVE("Adaptive", 0xFF4F8EF7, 0xFF8AB4F8, 0xFF283A5E, true),
    FROSTED_ICE("Frosted Ice", 0xFF7DD3FC, 0xFFE0F2FE, 0xFF0284C7, false),
    AURORA("Aurora", 0xFF34D399, 0xFF818CF8, 0xFF064E3B, true),
    MIDNIGHT_INK("Midnight Ink", 0xFF6366F1, 0xFF94A3B8, 0xFF0F172A, true),
    SUNSET_GEL("Sunset Gel", 0xFFFB7185, 0xFFFDBA74, 0xFF7C2D12, true),
    NEON_CRYSTAL("Neon Crystal", 0xFF22D3EE, 0xFFF472B6, 0xFF1E1B4B, true),
    SOFT_PEARL("Soft Pearl", 0xFFD6D3D1, 0xFFFDE68A, 0xFF57534E, false),
}

@Serializable
enum class GestureAction(val displayName: String) {
    NONE("None"),
    LOCK_SCREEN("Lock Screen"),
    EXPAND_NOTIFICATIONS("Expand Notifications"),
    OPEN_SEARCH("Unified Search"),
    OPEN_DRAWER("App Drawer"),
    OPEN_SETTINGS("Glassline Settings"),
    TOGGLE_FOCUS_MODE("Toggle Focus Mode"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    LAUNCH_APP("Launch Specific App"),
}

@Serializable
data class GestureBinding(
    val action: GestureAction,
    val targetAppKeyId: String? = null,
)
