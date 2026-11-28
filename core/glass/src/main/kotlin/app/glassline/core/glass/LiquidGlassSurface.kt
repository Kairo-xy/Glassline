package app.glassline.core.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.glassline.core.model.IconMaskShape
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    refractContent: Boolean = false,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassConfig.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val baseFill = if (elevated) glass.elevatedSurfaceColor else glass.surfaceBaseColor

    val specularBorder = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                glass.specularTopLeft,
                glass.specularMid,
                glass.specularBottomRight,
            ),
        )
    }

    val topGlossBrush = remember(glass) {
        Brush.verticalGradient(
            0.0f to glass.innerHighlight,
            0.30f to glass.innerHighlight.copy(alpha = glass.innerHighlight.alpha * 0.25f),
            0.60f to Color.Transparent,
            1.0f to glass.specularBottomRight.copy(alpha = if (glass.isDark) 0.10f else 0.20f),
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseFill, shape)
            .drawWithContent {
                val cr = cornerRadius.toPx()
                drawRoundRect(
                    brush = topGlossBrush,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(cr, cr),
                )
                if (refractContent && glass.refractionEnabled) {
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
                drawContent()
            }
            .glassGrainOverlay(glass.grainOpacity)
            .border(width = borderWidth, brush = specularBorder, shape = shape),
        content = content,
    )
}

fun IconMaskShape.toComposeShape(): Shape = when (this) {
    IconMaskShape.SYSTEM -> RoundedCornerShape(26)
    IconMaskShape.CIRCLE -> CircleShape
    IconMaskShape.SQUIRCLE -> RoundedCornerShape(34)
    IconMaskShape.ROUNDED_SQUARE -> RoundedCornerShape(22)
    IconMaskShape.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomEndPercent = 16,
        bottomStartPercent = 50,
    )
    IconMaskShape.HEXAGON -> HexagonShape
}

private object HexagonShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(cx, cy) * 0.96f
        for (i in 0 until 6) {
            val angle = Math.toRadians((60 * i - 30).toDouble())
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
