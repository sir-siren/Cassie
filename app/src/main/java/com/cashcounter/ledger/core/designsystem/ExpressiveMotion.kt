package com.cashcounter.ledger.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Official Material 3 Expressive Motion System:
 * - 6 Physics-Based Spring Tokens (Spatial + Effects)
 * - Official Easing Curves (Emphasized, EmphasizedDecelerate, EmphasizedAccelerate, Standard)
 * - Official Duration Tokens (Short1..Long2)
 */
@Immutable
object ExpressiveMotionDuration {
    const val Short1 = 50
    const val Short2 = 100
    const val Short3 = 150
    const val Short4 = 200
    const val Medium1 = 250
    const val Medium2 = 300
    const val Medium3 = 350
    const val Medium4 = 400
    const val Long1 = 450
    const val Long2 = 500
}

@Immutable
object ExpressiveEasing {
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val StandardDecelerate: Easing = CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)
}

@Immutable
class ExpressiveMotionScheme(
    val batterySaverMode: Boolean = false,
) {

    // Spatial Physics Springs — silky organic bounce for position, scale, size, and corner morphs.
    // Under OS Battery Saver, springs settle critically-damped & faster so the GPU returns to 0-FPS idle sooner.
    fun <T> fastSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 2000f,
                visibilityThreshold = visibilityThreshold,
            )
        } else {
            spring(
                dampingRatio = 0.68f,
                stiffness = 560f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    // Crisp, responsive glide spring for sliding pills, segmented controls, and bottom nav indicators.
    fun <T> slidingPillSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 2400f,
                visibilityThreshold = visibilityThreshold,
            )
        } else {
            spring(
                dampingRatio = 0.88f,
                stiffness = 920f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    // Tactile glide + gentle rebound spring for toggle switches and status indicators.
    fun <T> toggleSpringSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 2000f,
                visibilityThreshold = visibilityThreshold,
            )
        } else {
            spring(
                dampingRatio = 0.66f,
                stiffness = 500f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun <T> defaultSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 1400f,
                visibilityThreshold = visibilityThreshold,
            )
        } else {
            spring(
                dampingRatio = 0.8f,
                stiffness = 380f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun <T> slowSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 1000f,
                visibilityThreshold = visibilityThreshold,
            )
        } else {
            spring(
                dampingRatio = 0.8f,
                stiffness = 200f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    // Effects Physics Springs — critically damped (zero overshoot) for silky color, alpha, tonal lift
    fun <T> fastEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (batterySaverMode) 4000f else 1400f,
            visibilityThreshold = visibilityThreshold,
        )

    fun <T> defaultEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (batterySaverMode) 2800f else 900f,
            visibilityThreshold = visibilityThreshold,
        )

    fun <T> slowEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (batterySaverMode) 2000f else 800f,
            visibilityThreshold = visibilityThreshold,
        )

    // Duration + Easing specs for deterministic fades and container exits
    fun <T> emphasizedEnterTween(durationMillis: Int = ExpressiveMotionDuration.Medium2): FiniteAnimationSpec<T> =
        tween(
            durationMillis = if (batterySaverMode) (durationMillis / 2).coerceAtLeast(80) else durationMillis,
            easing = ExpressiveEasing.EmphasizedDecelerate,
        )

    fun <T> emphasizedExitTween(durationMillis: Int = ExpressiveMotionDuration.Short3): FiniteAnimationSpec<T> =
        tween(
            durationMillis = if (batterySaverMode) (durationMillis / 2).coerceAtLeast(60) else durationMillis,
            easing = ExpressiveEasing.EmphasizedAccelerate,
        )
}

val DefaultExpressiveMotion = ExpressiveMotionScheme(batterySaverMode = false)
val BatterySaverExpressiveMotion = ExpressiveMotionScheme(batterySaverMode = true)

val LocalExpressiveMotion = staticCompositionLocalOf { DefaultExpressiveMotion }
val LocalPowerSaveMode = staticCompositionLocalOf { false }
