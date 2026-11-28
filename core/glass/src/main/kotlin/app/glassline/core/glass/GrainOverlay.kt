package app.glassline.core.glass

import android.graphics.Bitmap
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap

private object GrainTextureCache {
    val imageBitmap: ImageBitmap by lazy {
        val size = 128
        val pixels = IntArray(size * size)
        var state = 0x6D2B79F5
        for (i in pixels.indices) {
            // Fast deterministic xorshift32 monochrome film grain
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            val luma = (state ushr 24) and 0xFF
            val alpha = if ((state and 0x3) == 0) 145 else 72
            pixels[i] = (alpha shl 24) or (luma shl 16) or (luma shl 8) or luma
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}

@Composable
fun rememberGrainBrush(): ShaderBrush = remember {
    val shader = ImageShader(
        image = GrainTextureCache.imageBitmap,
        tileModeX = TileMode.Repeated,
        tileModeY = TileMode.Repeated,
    )
    ShaderBrush(shader)
}

fun Modifier.glassGrainOverlay(opacity: Float): Modifier {
    if (opacity <= 0.002f) return this
    return this.drawWithCache {
        val shader = ImageShader(
            image = GrainTextureCache.imageBitmap,
            tileModeX = TileMode.Repeated,
            tileModeY = TileMode.Repeated,
        )
        val brush = ShaderBrush(shader)
        onDrawWithContent {
            drawContent()
            drawRect(brush = brush, alpha = opacity.coerceIn(0f, 0.25f))
        }
    }
}
