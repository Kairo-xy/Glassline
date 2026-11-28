package app.glassline.core.glass

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap

private object GrainTextureCache {
    val imageBitmap: ImageBitmap by lazy {
        val size = 96
        val pixels = IntArray(size * size)
        var state = 0x6D2B79F5
        for (i in pixels.indices) {
            // Fast deterministic xorshift32 monochrome film grain
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            val luma = (state ushr 24) and 0xFF
            val alpha = if ((state and 0x3) == 0) 110 else 48
            pixels[i] = (alpha shl 24) or (luma shl 16) or (luma shl 8) or luma
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    // Single shared ShaderBrush across the entire process — zero per-card allocations
    val sharedBrush: ShaderBrush by lazy {
        ShaderBrush(
            ImageShader(
                image = imageBitmap,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated,
            ),
        )
    }
}

@Composable
fun rememberGrainBrush(): ShaderBrush = remember { GrainTextureCache.sharedBrush }

fun Modifier.glassGrainOverlay(opacity: Float): Modifier {
    if (opacity <= 0.002f) return this
    val clamped = opacity.coerceIn(0f, 0.22f)
    return this.drawWithContent {
        drawContent()
        drawRect(brush = GrainTextureCache.sharedBrush, alpha = clamped)
    }
}
