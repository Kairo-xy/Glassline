package app.glassline.core.glass

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * Reusable wallpaper-adaptive frosted glass card.
 *
 * Uses dynamic blurring scaled to the underlying wallpaper color palette (via RenderEffect on
 * Android 12+ and layered wallpaper-tinted scrims on Android 8-11), specular rim lighting,
 * procedural film grain, and an interactive AGSL refraction ripple on touch (with a Canvas
 * caustic ripple fallback on Android 8-12).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = true,
    enableDynamicBlur: Boolean = true,
    enableRipple: Boolean = true,
    enableRefraction: Boolean = true,
    borderWidth: Dp = 1.dp,
    accessibilityLabel: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassConfig.current
    val shape = RoundedCornerShape(cornerRadius)
    val scope = rememberCoroutineScope()

    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }
    val rippleProgress = remember { Animatable(0f) }

    // Dynamic wallpaper-derived backdrop gradient & adaptive blur intensity
    val backdropTint = remember(glass) {
        val base = if (elevated) glass.elevatedSurfaceColor else glass.surfaceBaseColor
        if (glass.wallpaperTintEnabled) {
            Brush.linearGradient(
                colors = listOf(
                    lerp(base, glass.effectivePrimary, if (glass.isDark) 0.24f else 0.16f)
                        .copy(alpha = base.alpha),
                    lerp(base, glass.effectiveTertiary, if (glass.isDark) 0.22f else 0.12f)
                        .copy(alpha = (base.alpha + 0.06f).coerceAtMost(0.95f)),
                ),
            )
        } else {
            Brush.linearGradient(listOf(base, base))
        }
    }

    val specularBorder = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                glass.specularTopLeft,
                glass.specularMid,
                glass.specularBottomRight,
            ),
        )
    }

    val innerSheen = remember(glass) {
        Brush.verticalGradient(
            colors = listOf(
                glass.innerHighlight,
                glass.innerHighlight.copy(alpha = 0f),
            ),
        )
    }

    val dynamicBlurRadius = remember(glass.blurRadius, elevated) {
        if (elevated) glass.blurRadius else glass.blurRadius * 0.72f
    }

    val clickableModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
    } else {
        Modifier
    }

    val semanticsModifier = if (!accessibilityLabel.isNullOrBlank()) {
        Modifier.semantics { contentDescription = accessibilityLabel }
    } else {
        Modifier
    }

    val ripplePointerModifier = if (enableRipple && !glass.reducedMotion) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                    if (down != null) {
                        rippleOrigin = down.position
                        scope.launch {
                            rippleProgress.snapTo(0.01f)
                            rippleProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                            )
                            rippleProgress.snapTo(0f)
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(semanticsModifier)
            .clip(shape)
            .then(ripplePointerModifier)
            .then(clickableModifier)
            .then(
                if (enableRefraction && glass.refractionEnabled && !glass.reducedMotion) {
                    Modifier.liquidGlassRefraction(
                        enabled = true,
                        strength = glass.clampedIntensity,
                        cornerRadius = cornerRadius,
                    )
                } else {
                    Modifier
                },
            )
            .then(
                if (enableRipple && !glass.reducedMotion) {
                    Modifier.liquidGlassRippleEffect(
                        enabled = true,
                        origin = rippleOrigin,
                        progress = rippleProgress.value,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        // Wallpaper-sampled dynamic blurred backdrop layer (RenderEffect on API 31+, layered tint fallback on API 26-30)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (enableDynamicBlur) {
                        Modifier.liquidGlassBlur(
                            radius = dynamicBlurRadius,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        )
                    } else {
                        Modifier
                    },
                )
                .background(backdropTint, shape),
        )

        // Specular sheen, film grain, fallback caustic ripple, and glass border
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    drawContent()
                    val cr = cornerRadius.toPx()
                    drawRoundRect(
                        brush = innerSheen,
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size(
                            width = (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                            height = (size.height * 0.44f).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius(cr, cr),
                    )
                    drawRoundRect(
                        color = glass.innerHighlight.copy(alpha = glass.innerHighlight.alpha * 0.55f),
                        topLeft = Offset(1.5f, 1.5f),
                        size = Size(
                            width = (size.width - 3f).coerceAtLeast(0f),
                            height = (size.height - 3f).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    // Caustic touch ripple fallback for API 26-32 (plus subtle highlight rim on API 33+)
                    val p = rippleProgress.value
                    if (p > 0.01f && p < 0.99f && !glass.reducedMotion) {
                        val maxR = hypot(size.width, size.height) * 0.85f
                        val radius = maxR * p
                        val alpha = (1f - p) * (if (glass.isDark) 0.28f else 0.34f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    glass.effectiveSecondary.copy(alpha = alpha),
                                    Color.White.copy(alpha = alpha * 0.9f),
                                    Color.Transparent,
                                ),
                                center = rippleOrigin,
                                radius = radius.coerceAtLeast(4f),
                            ),
                            radius = radius,
                            center = rippleOrigin,
                        )
                    }
                }
                .glassGrainOverlay(glass.grainOpacity)
                .border(width = borderWidth, brush = specularBorder, shape = shape),
        )

        // Foreground content rendered sharp above blurred backdrop
        Box(content = content)
    }
}
