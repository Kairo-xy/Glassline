package app.glassline.core.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.graphicsLayer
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
 * Reusable wallpaper-adaptive Liquid Glass card.
 *
 * Engineered for zero-lag 60/120Hz performance with crystal-clear optical layering:
 * - Multi-stop diagonal wallpaper-tinted translucent body (no muddy blurred edge artifacts)
 * - Full-height seamless specular top sheen & subtle bottom caustic rim (zero mid-card seam)
 * - Crisp diagonal specular bevel border + single shared film-grain texture
 * - Smooth GPU-composited touch ripple and spring tactile press squish on interactive cards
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
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val scope = rememberCoroutineScope()
    val isInteractive = onClick != null || onLongClick != null
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isInteractive && isPressed && !glass.reducedMotion) 0.965f else 1f,
        animationSpec = GlassSprings.snap(glass.reducedMotion),
        label = "glassCardPress",
    )

    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }
    val rippleProgress = remember { Animatable(0f) }

    // Smooth diagonal wallpaper/theme-tinted liquid glass fill
    val backdropTint = remember(glass, elevated) {
        val base = if (elevated) glass.elevatedSurfaceColor else glass.surfaceBaseColor
        val shouldTint = glass.wallpaperTintEnabled ||
            glass.themePack != app.glassline.core.model.ThemePack.WALLPAPER_ADAPTIVE
        if (shouldTint) {
            val topColor = lerp(base, glass.effectiveSecondary, if (glass.isDark) 0.22f else 0.10f)
                .copy(alpha = (base.alpha + 0.04f).coerceAtMost(0.92f))
            val midColor = lerp(base, glass.effectivePrimary, if (glass.isDark) 0.16f else 0.07f)
                .copy(alpha = base.alpha)
            val bottomColor = lerp(base, glass.effectiveTertiary, if (glass.isDark) 0.22f else 0.10f)
                .copy(alpha = (base.alpha + 0.02f).coerceAtMost(0.90f))
            Brush.linearGradient(colors = listOf(topColor, midColor, bottomColor))
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    base.copy(alpha = (base.alpha + 0.04f).coerceAtMost(0.92f)),
                    base,
                ),
            )
        }
    }

    // Crisp luminous diagonal specular bevel
    val specularBorder = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                glass.specularTopLeft,
                glass.specularMid,
                glass.specularBottomRight,
            ),
        )
    }

    // Seamless full-height glossy glass reflection (fades smoothly to transparent — zero mid-card seam!)
    val topGlossBrush = remember(glass, enableDynamicBlur) {
        val sheenScale = if (enableDynamicBlur) 1f else 0.72f
        val highlight = glass.innerHighlight.copy(alpha = (glass.innerHighlight.alpha * sheenScale).coerceIn(0f, 1f))
        Brush.verticalGradient(
            0.0f to highlight,
            0.28f to highlight.copy(alpha = highlight.alpha * 0.28f),
            0.58f to Color.Transparent,
            0.88f to Color.Transparent,
            1.0f to glass.specularBottomRight.copy(alpha = if (glass.isDark) 0.10f else 0.22f),
        )
    }

    val clickableModifier = if (isInteractive) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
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

    val ripplePointerModifier = if (enableRipple && !glass.reducedMotion && isInteractive) {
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
                                animationSpec = tween(
                                    durationMillis = GlassSprings.RIPPLE_DURATION_MS,
                                    easing = FastOutSlowInEasing,
                                ),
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
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(shape)
            .background(backdropTint, shape)
            .drawWithContent {
                val cr = cornerRadius.toPx()
                // Seamless full-card liquid glass gloss sheen & bottom caustic bounce (drawn behind content)
                drawRoundRect(
                    brush = topGlossBrush,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(cr, cr),
                )

                // Subtle inner crystalline edge hairline
                if (enableRefraction && glass.refractionEnabled) {
                    val inset = 1.dp.toPx()
                    drawRoundRect(
                        color = glass.innerHighlight.copy(alpha = glass.innerHighlight.alpha * 0.45f),
                        topLeft = Offset(inset, inset),
                        size = Size(
                            width = (size.width - inset * 2f).coerceAtLeast(0f),
                            height = (size.height - inset * 2f).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius((cr - inset).coerceAtLeast(0f), (cr - inset).coerceAtLeast(0f)),
                        style = Stroke(width = 0.75.dp.toPx()),
                    )
                }

                // Foreground content rendered sharp & crisp
                drawContent()

                // Smooth zero-lag luminous caustic touch ripple
                val p = rippleProgress.value
                if (p > 0.01f && p < 0.99f && !glass.reducedMotion) {
                    val maxR = hypot(size.width, size.height) * 0.9f
                    val radius = (maxR * p).coerceAtLeast(4f)
                    val alpha = (1f - p) * (if (glass.isDark) 0.28f else 0.36f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                glass.effectiveSecondary.copy(alpha = alpha * 0.85f),
                                Color.White.copy(alpha = alpha),
                                Color.Transparent,
                            ),
                            center = rippleOrigin,
                            radius = radius,
                        ),
                        radius = radius,
                        center = rippleOrigin,
                    )
                }
            }
            .glassGrainOverlay(glass.grainOpacity)
            .border(width = borderWidth, brush = specularBorder, shape = shape)
            .then(ripplePointerModifier)
            .then(clickableModifier),
        content = content,
    )
}
