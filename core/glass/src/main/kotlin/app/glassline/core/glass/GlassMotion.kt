package app.glassline.core.glass

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap as tweenSnap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

object GlassSprings {
    const val RIPPLE_DURATION_MS: Int = 440

    fun <T> morph(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.78f, stiffness = 420f)

    fun <T> jellyMorph(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.64f, stiffness = 360f)

    fun <T> snap(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )

    fun <T> drawer(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.86f, stiffness = 480f)

    fun <T> sheet(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.82f, stiffness = 440f)

    fun folderOffset(): SpringSpec<IntOffset> = spring(
        dampingRatio = 0.82f,
        stiffness = 440f,
    )
}

/**
 * Pure GPU-composited spring press squish (skips layout & relayout, stays silky 120Hz).
 */
fun Modifier.glassPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.92f,
    reducedMotion: Boolean = false,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = GlassSprings.snap(reducedMotion),
        label = "glassPressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

enum class GlassHapticKind {
    TAP,
    LONG_PRESS,
    SNAP,
    CONFIRM,
    BOUNCE,
}

fun View.performGlassHaptic(kind: GlassHapticKind, enabled: Boolean) {
    if (!enabled) return
    val constant = when (kind) {
        GlassHapticKind.TAP -> HapticFeedbackConstants.KEYBOARD_TAP
        GlassHapticKind.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
        GlassHapticKind.SNAP -> HapticFeedbackConstants.CLOCK_TICK
        GlassHapticKind.CONFIRM -> HapticFeedbackConstants.CONTEXT_CLICK
        GlassHapticKind.BOUNCE -> HapticFeedbackConstants.VIRTUAL_KEY
    }
    performHapticFeedback(constant)
}
