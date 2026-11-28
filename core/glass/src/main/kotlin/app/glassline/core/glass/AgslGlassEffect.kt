package app.glassline.core.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * AGSL liquid-glass edge refraction and subtle chromatic dispersion shader for Android 13+ (API 33+).
 * Falls back transparently on older Android versions where Compose specular layers handle the glass look.
 */
private const val GLASS_REFRACTION_AGSL = """
    uniform shader content;
    uniform float2 resolution;
    uniform float strength;
    uniform float cornerRadius;

    float roundedBoxSdf(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        if (resolution.x <= 1.0 || resolution.y <= 1.0) {
            return content.eval(fragCoord);
        }
        float2 center = resolution * 0.5;
        float2 p = fragCoord - center;
        float dist = roundedBoxSdf(p, center, cornerRadius);
        float rimBand = smoothstep(-28.0, 0.0, dist);
        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0, 0.0);
        float disp = rimBand * strength * 5.5;

        float2 rCoord = clamp(fragCoord - dir * (disp * 1.15), float2(0.0), resolution - 1.0);
        float2 gCoord = clamp(fragCoord - dir * disp, float2(0.0), resolution - 1.0);
        float2 bCoord = clamp(fragCoord - dir * (disp * 0.85), float2(0.0), resolution - 1.0);

        half r = content.eval(rCoord).r;
        half g = content.eval(gCoord).g;
        half b = content.eval(bCoord).b;
        half a = content.eval(gCoord).a;
        return half4(r, g, b, a);
    }
"""

/**
 * AGSL touch refraction ripple shader for Android 13+ (API 33+).
 */
private const val GLASS_RIPPLE_AGSL = """
    uniform shader content;
    uniform float2 resolution;
    uniform float2 origin;
    uniform float progress;

    half4 main(float2 fragCoord) {
        if (resolution.x <= 1.0 || resolution.y <= 1.0 || progress <= 0.001 || progress >= 0.999) {
            return content.eval(fragCoord);
        }
        float maxRadius = length(resolution) * 0.75;
        float waveRadius = progress * maxRadius;
        float2 delta = fragCoord - origin;
        float dist = length(delta);
        float band = exp(-pow((dist - waveRadius) / 36.0, 2.0));
        float fade = (1.0 - progress) * band;
        float2 dir = dist > 0.001 ? normalize(delta) : float2(0.0, 0.0);
        float2 sampleCoord = clamp(fragCoord - dir * (fade * 14.0), float2(0.0), resolution - 1.0);
        half4 sampled = content.eval(sampleCoord);
        return half4(
            clamp(sampled.r + fade * 0.08, 0.0, 1.0),
            clamp(sampled.g + fade * 0.09, 0.0, 1.0),
            clamp(sampled.b + fade * 0.11, 0.0, 1.0),
            sampled.a
        );
    }
"""

fun Modifier.liquidGlassBlur(
    radius: Dp,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radius.value <= 0.5f) {
        return@composed this
    }
    val radiusPx = with(LocalDensity.current) { radius.toPx() }.coerceAtLeast(1f)
    val cachedEffect = remember(radiusPx) { createBlurComposeEffect(radiusPx) }
    if (cachedEffect == null) return@composed this
    this.graphicsLayer {
        renderEffect = cachedEffect
    }
}

fun Modifier.liquidGlassRefraction(
    enabled: Boolean,
    strength: Float,
    cornerRadius: Dp,
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || strength <= 0.02f) {
        return@composed this
    }
    val cornerPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val shader = remember { createRuntimeShaderSafely(GLASS_REFRACTION_AGSL) } ?: return@composed this
    this.graphicsLayer {
        if (size.width > 2f && size.height > 2f) {
            runCatching {
                shader.setFloatUniform("resolution", size.width, size.height)
                shader.setFloatUniform("strength", strength.coerceIn(0f, 1f))
                shader.setFloatUniform("cornerRadius", cornerPx)
                renderEffect = AndroidRenderEffect
                    .createRuntimeShaderEffect(shader, "content")
                    .asComposeRenderEffect()
            }
        }
    }
}

fun Modifier.liquidGlassRippleEffect(
    enabled: Boolean,
    origin: Offset,
    progress: Float,
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || progress <= 0.001f || progress >= 0.999f) {
        return@composed this
    }
    val shader = remember { createRuntimeShaderSafely(GLASS_RIPPLE_AGSL) } ?: return@composed this
    this.graphicsLayer {
        if (size.width > 2f && size.height > 2f) {
            runCatching {
                shader.setFloatUniform("resolution", size.width, size.height)
                shader.setFloatUniform("origin", origin.x, origin.y)
                shader.setFloatUniform("progress", progress)
                renderEffect = AndroidRenderEffect
                    .createRuntimeShaderEffect(shader, "content")
                    .asComposeRenderEffect()
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurComposeEffect(radiusPx: Float): ComposeRenderEffect? =
    runCatching {
        AndroidRenderEffect
            .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }.getOrNull()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createRuntimeShaderSafely(agslSource: String): RuntimeShader? =
    runCatching { RuntimeShader(agslSource) }.getOrNull()
