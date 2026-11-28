package app.glassline.core.glass

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap as tweenSnap
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset

object GlassSprings {
    fun <T> morph(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.78f, stiffness = 380f)

    fun <T> jellyMorph(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.62f, stiffness = 340f)

    fun <T> snap(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        )

    fun <T> drawer(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) tweenSnap() else spring(dampingRatio = 0.86f, stiffness = 440f)

    fun folderOffset(): SpringSpec<IntOffset> = spring(
        dampingRatio = 0.82f,
        stiffness = 420f,
    )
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
