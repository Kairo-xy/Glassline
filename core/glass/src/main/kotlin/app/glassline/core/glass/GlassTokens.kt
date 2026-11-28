package app.glassline.core.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.glassline.core.model.ThemePack

@Immutable
data class GlassConfig(
    val isDark: Boolean = true,
    val intensity: Float = 0.68f,
    val refractionEnabled: Boolean = true,
    val grainOpacity: Float = 0.045f,
    val wallpaperTintEnabled: Boolean = true,
    val wallpaperPrimary: Color = Color(0xFF4F8EF7),
    val wallpaperSecondary: Color = Color(0xFF8AB4F8),
    val wallpaperTertiary: Color = Color(0xFF283A5E),
    val wallpaperSupportsDarkText: Boolean = false,
    val themePack: ThemePack = ThemePack.WALLPAPER_ADAPTIVE,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
) {
    val clampedIntensity: Float get() = intensity.coerceIn(0.1f, 1.0f)

    val effectivePrimary: Color
        get() = if (themePack == ThemePack.WALLPAPER_ADAPTIVE) {
            wallpaperPrimary
        } else {
            Color(themePack.primaryArgb)
        }

    val effectiveSecondary: Color
        get() = if (themePack == ThemePack.WALLPAPER_ADAPTIVE) {
            wallpaperSecondary
        } else {
            Color(themePack.secondaryArgb)
        }

    val effectiveTertiary: Color
        get() = if (themePack == ThemePack.WALLPAPER_ADAPTIVE) {
            wallpaperTertiary
        } else {
            Color(themePack.tertiaryArgb)
        }

    val surfaceBaseColor: Color
        get() {
            val neutral = if (isDark) Color(0xFF0E1420) else Color(0xFFF3F6FC)
            val tintWeight = when {
                themePack != ThemePack.WALLPAPER_ADAPTIVE -> if (isDark) 0.30f else 0.22f
                wallpaperTintEnabled -> if (isDark) 0.24f else 0.16f
                else -> 0f
            }
            val tinted = if (tintWeight > 0f) lerp(neutral, effectivePrimary, tintWeight) else neutral
            val alpha = if (isDark) {
                0.32f + clampedIntensity * 0.44f
            } else {
                0.46f + clampedIntensity * 0.40f
            }
            return tinted.copy(alpha = alpha.coerceIn(0.24f, 0.90f))
        }

    val elevatedSurfaceColor: Color
        get() {
            val neutral = if (isDark) Color(0xFF151E2E) else Color(0xFFFFFFFF)
            val tintWeight = when {
                themePack != ThemePack.WALLPAPER_ADAPTIVE -> if (isDark) 0.24f else 0.18f
                wallpaperTintEnabled -> if (isDark) 0.20f else 0.14f
                else -> 0f
            }
            val tinted = if (tintWeight > 0f) lerp(neutral, effectiveSecondary, tintWeight) else neutral
            val alpha = if (isDark) {
                0.42f + clampedIntensity * 0.42f
            } else {
                0.56f + clampedIntensity * 0.34f
            }
            return tinted.copy(alpha = alpha.coerceIn(0.32f, 0.94f))
        }

    val scrimColor: Color
        get() = if (isDark) {
            lerp(Color(0xFF070A12), effectiveTertiary, 0.20f).copy(alpha = 0.50f + clampedIntensity * 0.34f)
        } else {
            lerp(Color(0xFFE7EEF8), effectiveSecondary, 0.18f).copy(alpha = 0.46f + clampedIntensity * 0.34f)
        }

    val specularTopLeft: Color
        get() = if (isDark) {
            Color.White.copy(alpha = 0.34f + clampedIntensity * 0.22f)
        } else {
            Color.White.copy(alpha = 0.76f + clampedIntensity * 0.18f)
        }

    val specularMid: Color
        get() = if (isDark) {
            effectiveSecondary.copy(alpha = 0.18f)
        } else {
            effectivePrimary.copy(alpha = 0.18f)
        }

    val specularBottomRight: Color
        get() = if (isDark) {
            Color.White.copy(alpha = 0.09f)
        } else {
            Color(0xFF1E293B).copy(alpha = 0.12f)
        }

    val innerHighlight: Color
        get() = if (isDark) {
            Color.White.copy(alpha = 0.11f + clampedIntensity * 0.08f)
        } else {
            Color.White.copy(alpha = 0.40f + clampedIntensity * 0.16f)
        }

    val contentPrimary: Color
        get() = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    val contentSecondary: Color
        get() = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)

    val accentColor: Color
        get() = if (isDark) {
            lerp(effectiveSecondary, Color.White, 0.15f)
        } else {
            lerp(effectivePrimary, Color(0xFF0F172A), 0.22f)
        }

    /**
     * Dynamic blur radius scaled by both user glass intensity and wallpaper brightness
     * (brighter wallpapers receive slightly stronger frosted diffusion to preserve text legibility).
     */
    val blurRadius: Dp
        get() {
            val contrastBoost = if (wallpaperSupportsDarkText && isDark) 1.18f else 1.0f
            return ((10f + clampedIntensity * 22f) * contrastBoost).dp
        }
}
