package app.glassline.core.glass

import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
    val clampedIntensity: Float get() = intensity.coerceIn(0.15f, 1.0f)

    /**
     * Devices below Android 12 (API 31) lack window/backdrop blur, so apply a subtle
     * frost opacity lift for legible text over busy wallpapers.
     */
    private val noBlurFallbackBoost: Float
        get() = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.08f else 0f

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
            val neutral = if (isDark) Color(0xFF101827) else Color(0xFFF6F9FF)
            val tintWeight = when {
                themePack != ThemePack.WALLPAPER_ADAPTIVE -> if (isDark) 0.26f else 0.16f
                wallpaperTintEnabled -> if (isDark) 0.20f else 0.12f
                else -> 0f
            }
            val tinted = if (tintWeight > 0f) lerp(neutral, effectivePrimary, tintWeight) else neutral
            val alpha = if (isDark) {
                0.38f + clampedIntensity * 0.34f + noBlurFallbackBoost
            } else {
                0.56f + clampedIntensity * 0.28f + noBlurFallbackBoost
            }
            return tinted.copy(alpha = alpha.coerceIn(0.32f, 0.88f))
        }

    val elevatedSurfaceColor: Color
        get() {
            val neutral = if (isDark) Color(0xFF162134) else Color(0xFFFCFDFF)
            val tintWeight = when {
                themePack != ThemePack.WALLPAPER_ADAPTIVE -> if (isDark) 0.22f else 0.14f
                wallpaperTintEnabled -> if (isDark) 0.16f else 0.10f
                else -> 0f
            }
            val tinted = if (tintWeight > 0f) lerp(neutral, effectiveSecondary, tintWeight) else neutral
            val alpha = if (isDark) {
                0.46f + clampedIntensity * 0.34f + noBlurFallbackBoost
            } else {
                0.66f + clampedIntensity * 0.24f + noBlurFallbackBoost
            }
            return tinted.copy(alpha = alpha.coerceIn(0.40f, 0.92f))
        }

    val scrimColor: Color
        get() = if (isDark) {
            lerp(Color(0xFF080C15), effectiveTertiary, 0.18f)
                .copy(alpha = (0.64f + clampedIntensity * 0.24f + noBlurFallbackBoost).coerceAtMost(0.94f))
        } else {
            lerp(Color(0xFFEEF3FB), effectiveSecondary, 0.14f)
                .copy(alpha = (0.72f + clampedIntensity * 0.20f + noBlurFallbackBoost).coerceAtMost(0.95f))
        }

    // Crisp luminous top-left specular bevel (liquid glass edge catchlight)
    val specularTopLeft: Color
        get() = if (isDark) {
            Color.White.copy(alpha = 0.42f + clampedIntensity * 0.22f)
        } else {
            Color.White.copy(alpha = 0.88f + clampedIntensity * 0.10f)
        }

    val specularMid: Color
        get() = if (isDark) {
            effectiveSecondary.copy(alpha = 0.24f)
        } else {
            Color.White.copy(alpha = 0.38f)
        }

    // Soft translucent bottom-right bounce rim — never muddy dark grey
    val specularBottomRight: Color
        get() = if (isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.White.copy(alpha = 0.48f)
        }

    val innerHighlight: Color
        get() = if (isDark) {
            Color.White.copy(alpha = 0.13f + clampedIntensity * 0.08f)
        } else {
            Color.White.copy(alpha = 0.46f + clampedIntensity * 0.16f)
        }

    val contentPrimary: Color
        get() = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    val contentSecondary: Color
        get() = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)

    val accentColor: Color
        get() = if (isDark) {
            lerp(effectiveSecondary, Color.White, 0.22f)
        } else {
            lerp(effectivePrimary, Color(0xFF0F172A), 0.32f)
        }

    val onAccentColor: Color
        get() = if (accentColor.luminance() > 0.44f) Color(0xFF0A0F1A) else Color.White

    val blurRadius: Dp
        get() {
            val contrastBoost = if (wallpaperSupportsDarkText && isDark) 1.15f else 1.0f
            return ((10f + clampedIntensity * 20f) * contrastBoost).dp
        }
}
