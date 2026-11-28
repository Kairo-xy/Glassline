package app.glassline.launcher.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.GlassHapticKind
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.performGlassHaptic
import app.glassline.launcher.system.ParallaxTilt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.hypot
import kotlin.random.Random

private data class MarbleBumper(
    val normX: Float,
    val normY: Float,
    val normRadius: Float,
)

@Composable
fun GlassMarbleGame(
    tiltFlow: StateFlow<ParallaxTilt>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current
    val tilt by tiltFlow.collectAsStateWithLifecycle()

    var score by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(1) }

    var marbleX by remember { mutableFloatStateOf(0.2f) }
    var marbleY by remember { mutableFloatStateOf(0.8f) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }

    var goalX by remember { mutableFloatStateOf(0.8f) }
    var goalY by remember { mutableFloatStateOf(0.2f) }
    var touchForceX by remember { mutableFloatStateOf(0f) }
    var touchForceY by remember { mutableFloatStateOf(0f) }

    var bumpers by remember {
        mutableStateOf(
            listOf(
                MarbleBumper(0.50f, 0.50f, 0.085f),
                MarbleBumper(0.32f, 0.34f, 0.06f),
                MarbleBumper(0.68f, 0.66f, 0.06f),
            ),
        )
    }

    fun respawnLevel(nextScore: Int) {
        score = nextScore
        level = 1 + nextScore / 3
        goalX = Random.nextFloat() * 0.65f + 0.18f
        goalY = Random.nextFloat() * 0.65f + 0.18f
        bumpers = List(minOf(6, 2 + level)) {
            MarbleBumper(
                normX = Random.nextFloat() * 0.68f + 0.16f,
                normY = Random.nextFloat() * 0.68f + 0.16f,
                normRadius = 0.055f + Random.nextFloat() * 0.03f,
            )
        }
    }

    val latestTilt by rememberUpdatedState(tilt)

    LaunchedEffect(Unit) {
        while (true) {
            val currentTilt = latestTilt
            val ax = (currentTilt.x * 0.0045f) + touchForceX
            val ay = (-currentTilt.y * 0.0045f) + touchForceY
            velX = (velX + ax) * 0.965f
            velY = (velY + ay) * 0.965f

            marbleX += velX
            marbleY += velY

            val r = 0.045f
            if (marbleX < r) {
                marbleX = r
                velX = -velX * 0.65f
            } else if (marbleX > 1f - r) {
                marbleX = 1f - r
                velX = -velX * 0.65f
            }
            if (marbleY < r) {
                marbleY = r
                velY = -velY * 0.65f
            } else if (marbleY > 1f - r) {
                marbleY = 1f - r
                velY = -velY * 0.65f
            }

            for (b in bumpers) {
                val dx = marbleX - b.normX
                val dy = marbleY - b.normY
                val dist = hypot(dx, dy)
                val minDist = r + b.normRadius
                if (dist in 0.0001f..minDist) {
                    val nx = dx / dist
                    val ny = dy / dist
                    marbleX = b.normX + nx * minDist
                    marbleY = b.normY + ny * minDist
                    val dot = velX * nx + velY * ny
                    if (dot < 0f) {
                        velX -= 1.75f * dot * nx
                        velY -= 1.75f * dot * ny
                        view.performGlassHaptic(GlassHapticKind.BOUNCE, glass.hapticsEnabled)
                    }
                }
            }

            if (hypot(marbleX - goalX, marbleY - goalY) < 0.08f) {
                view.performGlassHaptic(GlassHapticKind.CONFIRM, glass.hapticsEnabled)
                respawnLevel(score + 1)
            }
            delay(16L)
        }
    }

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glass.scrimColor)
            .padding(
                top = statusPadding.calculateTopPadding() + 8.dp,
                bottom = navPadding.calculateBottomPadding() + 12.dp,
                start = 16.dp,
                end = 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Glass Marble",
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.contentPrimary,
                )
                Text(
                    text = "Tilt device or drag anywhere • Score $score • Lv $level",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.contentSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCard(cornerRadius = 16.dp) {
                    IconButton(
                        onClick = {
                            marbleX = 0.2f
                            marbleY = 0.8f
                            velX = 0f
                            velY = 0f
                            respawnLevel(0)
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = glass.contentPrimary)
                    }
                }
                GlassCard(cornerRadius = 16.dp) {
                    IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = glass.contentPrimary)
                    }
                }
            }
        }

        GlassCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            cornerRadius = 30.dp,
            elevated = true,
            enableRipple = false,
            accessibilityLabel = "Glass Marble Board",
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                touchForceX = 0f
                                touchForceY = 0f
                            },
                            onDragCancel = {
                                touchForceX = 0f
                                touchForceY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                touchForceX = (dragAmount.x * 0.00028f).coerceIn(-0.008f, 0.008f)
                                touchForceY = (dragAmount.y * 0.00028f).coerceIn(-0.008f, 0.008f)
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val minSide = minOf(size.width, size.height)

                    // Goal pocket
                    val gx = goalX * size.width
                    val gy = goalY * size.height
                    val goalRadius = minSide * 0.065f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.accentColor.copy(alpha = 0.75f),
                                glass.accentColor.copy(alpha = 0.15f),
                                Color.Transparent,
                            ),
                            center = Offset(gx, gy),
                            radius = goalRadius * 1.4f,
                        ),
                        radius = goalRadius * 1.4f,
                        center = Offset(gx, gy),
                    )
                    drawCircle(
                        color = glass.accentColor,
                        radius = goalRadius * 0.75f,
                        center = Offset(gx, gy),
                        style = Stroke(width = 2.dp.toPx()),
                    )

                    // Specular glass bumpers
                    bumpers.forEach { b ->
                        val bx = b.normX * size.width
                        val by = b.normY * size.height
                        val br = b.normRadius * minSide
                        drawCircle(
                            color = glass.surfaceBaseColor.copy(alpha = 0.65f),
                            radius = br,
                            center = Offset(bx, by),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            radius = br,
                            center = Offset(bx, by),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }

                    // Refractive glass marble
                    val mx = marbleX * size.width
                    val my = marbleY * size.height
                    val mr = minSide * 0.045f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                glass.effectiveSecondary.copy(alpha = 0.78f),
                                glass.effectivePrimary.copy(alpha = 0.85f),
                            ),
                            center = Offset(mx - mr * 0.28f, my - mr * 0.28f),
                            radius = mr * 1.15f,
                        ),
                        radius = mr,
                        center = Offset(mx, my),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f),
                        radius = mr,
                        center = Offset(mx, my),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                Spacer(Modifier.height(1.dp))
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Secret Easter Egg • Guide the marble into the glowing ring",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = glass.contentSecondary,
                    )
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}
