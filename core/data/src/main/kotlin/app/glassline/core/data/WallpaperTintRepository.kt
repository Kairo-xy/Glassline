package app.glassline.core.data

import android.annotation.SuppressLint
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WallpaperTintPalette(
    val primaryArgb: Int = 0xFF4F8EF7.toInt(),
    val secondaryArgb: Int = 0xFF8AB4F8.toInt(),
    val tertiaryArgb: Int = 0xFF283A5E.toInt(),
    val supportsDarkText: Boolean = false,
)

class WallpaperTintRepository(private val context: Context) {

    private val wallpaperManager: WallpaperManager? = runCatching {
        WallpaperManager.getInstance(context)
    }.getOrNull()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _palette = MutableStateFlow(WallpaperTintPalette())
    val palette: StateFlow<WallpaperTintPalette> = _palette.asStateFlow()

    private val colorsListener: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        WallpaperManager.OnColorsChangedListener { colors, which ->
            if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                if (colors != null) {
                    _palette.value = colors.toTintPalette()
                } else {
                    refresh()
                }
            }
        }.also { listener ->
            runCatching {
                wallpaperManager?.addOnColorsChangedListener(
                    listener,
                    Handler(Looper.getMainLooper()),
                )
            }
        }
    } else {
        null
    }

    init {
        refresh()
    }

    fun refresh() {
        scope.launch {
            _palette.value = sampleCurrentPalette()
        }
    }

    @SuppressLint("MissingPermission")
    private fun sampleCurrentPalette(): WallpaperTintPalette {
        val wm = wallpaperManager ?: return WallpaperTintPalette()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val colors = runCatching {
                wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
            if (colors != null) {
                return colors.toTintPalette()
            }
        }

        // API 26 fallback (or OEMs returning null WallpaperColors) via peekDrawable + Palette.
        // Wrapped safely in case wallpaper read permission is unavailable on Android 13+.
        val drawable = runCatching { wm.peekDrawable() }.getOrNull()
        if (drawable != null) {
            return runCatching {
                val scaled: Bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                    Bitmap.createScaledBitmap(drawable.bitmap, 96, 96, true)
                } else {
                    Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { bmp ->
                        val canvas = Canvas(bmp)
                        drawable.setBounds(0, 0, 96, 96)
                        drawable.draw(canvas)
                    }
                }
                val pal = Palette.from(scaled).generate()
                if (drawable !is BitmapDrawable || scaled !== drawable.bitmap) {
                    scaled.recycle()
                }
                val primary = pal.getVibrantColor(pal.getDominantColor(0xFF4F8EF7.toInt()))
                val secondary = pal.getLightVibrantColor(pal.getMutedColor(0xFF8AB4F8.toInt()))
                val tertiary = pal.getDarkMutedColor(0xFF1D2B44.toInt())
                WallpaperTintPalette(
                    primaryArgb = primary,
                    secondaryArgb = secondary,
                    tertiaryArgb = tertiary,
                    supportsDarkText = isColorLight(primary),
                )
            }.getOrDefault(WallpaperTintPalette())
        }
        return WallpaperTintPalette()
    }

    private fun WallpaperColors.toTintPalette(): WallpaperTintPalette {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return WallpaperTintPalette()
        val p = primaryColor.toArgb()
        val s = secondaryColor?.toArgb() ?: p
        val t = tertiaryColor?.toArgb() ?: s
        val darkTextHint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        } else {
            isColorLight(p)
        }
        return WallpaperTintPalette(
            primaryArgb = p,
            secondaryArgb = s,
            tertiaryArgb = t,
            supportsDarkText = darkTextHint,
        )
    }

    private fun isColorLight(argb: Int): Boolean {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luminance > 0.62
    }

    fun dispose() {
        val listener = colorsListener
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && listener is WallpaperManager.OnColorsChangedListener) {
            runCatching { wallpaperManager?.removeOnColorsChangedListener(listener) }
        }
        scope.cancel()
    }
}
