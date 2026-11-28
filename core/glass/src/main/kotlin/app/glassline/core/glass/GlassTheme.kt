package app.glassline.core.glass

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.glassline.core.model.GlassThemeMode
import app.glassline.core.model.LauncherSettings
import app.glassline.core.model.ThemePack
import java.time.LocalTime

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

private val GlassTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 36.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun GlasslineTheme(
    settings: LauncherSettings,
    wallpaperPrimaryArgb: Int,
    wallpaperSecondaryArgb: Int,
    wallpaperTertiaryArgb: Int,
    wallpaperSupportsDarkText: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = remember(settings.themeMode, settings.themePack, systemDark, wallpaperSupportsDarkText) {
        when (settings.themeMode) {
            GlassThemeMode.SYSTEM -> systemDark
            GlassThemeMode.LIGHT -> false
            GlassThemeMode.DARK -> true
            GlassThemeMode.AUTO_WALLPAPER -> {
                if (settings.themePack != ThemePack.WALLPAPER_ADAPTIVE) {
                    settings.themePack.preferDark
                } else {
                    !wallpaperSupportsDarkText
                }
            }
            GlassThemeMode.AUTO_TIME -> {
                val hour = LocalTime.now().hour
                hour < 6 || hour >= 19
            }
        }
    }

    val glassConfig = remember(
        isDark,
        settings.glassIntensity,
        settings.refractionEnabled,
        settings.grainOpacity,
        settings.wallpaperTintEnabled,
        settings.themePack,
        settings.hapticsEnabled,
        settings.reducedMotion,
        wallpaperPrimaryArgb,
        wallpaperSecondaryArgb,
        wallpaperTertiaryArgb,
        wallpaperSupportsDarkText,
    ) {
        GlassConfig(
            isDark = isDark,
            intensity = settings.glassIntensity,
            refractionEnabled = settings.refractionEnabled,
            grainOpacity = settings.grainOpacity,
            wallpaperTintEnabled = settings.wallpaperTintEnabled,
            wallpaperPrimary = Color(wallpaperPrimaryArgb),
            wallpaperSecondary = Color(wallpaperSecondaryArgb),
            wallpaperTertiary = Color(wallpaperTertiaryArgb),
            wallpaperSupportsDarkText = wallpaperSupportsDarkText,
            themePack = settings.themePack,
            hapticsEnabled = settings.hapticsEnabled,
            reducedMotion = settings.reducedMotion,
        )
    }

    val colorScheme = remember(isDark, glassConfig) {
        if (isDark) {
            darkColorScheme(
                primary = glassConfig.accentColor,
                secondary = glassConfig.effectiveSecondary,
                background = Color.Transparent,
                surface = glassConfig.surfaceBaseColor,
                onPrimary = Color(0xFF0A0F1A),
                onSurface = glassConfig.contentPrimary,
                onSurfaceVariant = glassConfig.contentSecondary,
            )
        } else {
            lightColorScheme(
                primary = glassConfig.accentColor,
                secondary = glassConfig.effectivePrimary,
                background = Color.Transparent,
                surface = glassConfig.surfaceBaseColor,
                onPrimary = Color.White,
                onSurface = glassConfig.contentPrimary,
                onSurfaceVariant = glassConfig.contentSecondary,
            )
        }
    }

    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GlassTypography,
            content = content,
        )
    }
}
