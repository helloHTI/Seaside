package com.seaside.showcase.ui.motion

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

/** Duration tokens at 100% intensity; both the factor and the clamp are applied in [Motion]. */
object Dur {
    const val INSTANT = 100
    const val FAST = 150
    const val BASE = 240
    const val EMPHASIZED = 400
    const val MORPH = 560
    const val AMBIENT = 800
}

/** Defined once. No ad-hoc curves anywhere in the app. */
object Ease {
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val Emphasized: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val Exit: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
}

object Springs {
    fun <T> smooth(): SpringSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

    fun <T> bouncy(): SpringSpec<T> =
        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)

    fun <T> stiff(): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessHigh)
}

/**
 * Turns a base duration token into the duration actually used: multiplied by the
 * user's motion intensity, clamped to 80…720 ms, and collapsed to a 100 ms fade
 * when the system has animations switched off.
 */
@Immutable
class Motion(
    val intensity: Float = 1f,
    val systemScale: Float = 1f
) {
    val animationsOn: Boolean get() = systemScale > 0.0f
    val reduced: Boolean get() = !animationsOn || intensity <= 0.25f
    val ambientAllowed: Boolean get() = animationsOn && intensity > 0.25f

    fun duration(baseMs: Int): Int {
        if (!animationsOn) return 100
        return (baseMs * intensity).roundToInt().coerceIn(80, 720)
    }

    fun <T> tweenSpec(baseMs: Int, easing: Easing = Ease.Standard): TweenSpec<T> =
        androidx.compose.animation.core.tween(
            durationMillis = duration(baseMs),
            delayMillis = 0,
            easing = easing
        )

    fun <T> springSpec(spec: SpringSpec<T>): AnimationSpec<T> =
        if (!animationsOn) tweenSpec(Dur.FAST) else spec

    fun staggerDelay(index: Int): Int {
        if (!animationsOn) return 0
        val step = (40 * intensity).roundToInt()
        return (index.coerceIn(0, 6) * step).coerceAtMost(240)
    }
}

val LocalMotion = staticCompositionLocalOf { Motion() }
