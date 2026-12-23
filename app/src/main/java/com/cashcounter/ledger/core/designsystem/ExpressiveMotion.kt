/**
 * Material 3 Expressive motion durations, easing curves, and spring specs.
 *
 * Returns instant `snap()` specs when `batterySaverMode` is true (OS Battery Saver
 * or `ANIMATOR_DURATION_SCALE == 0`) so transitions emit zero extra GPU frames.
 *
 * @module core/designsystem/ExpressiveMotion
 * @fileoverview Define springs, easings, and battery-saver snaps
 * @version 3.4.0
 * @since 2.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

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

    // Spatial springs for position, scale, size, and corner morphs.
    // Snap instantaneously under OS Battery Saver or reduced motion to avoid extra GPU frames.
    fun <T> fastSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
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
            snap()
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
            snap()
        } else {
            spring(
                dampingRatio = 0.66f,
                stiffness = 500f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun <T> defaultSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            spring(
                dampingRatio = 0.8f,
                stiffness = 380f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun <T> slowSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            spring(
                dampingRatio = 0.8f,
                stiffness = 200f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    // Critically damped effects springs (zero overshoot) for color, alpha, and tonal lift.
    fun <T> fastEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 1400f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun <T> defaultEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 900f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun <T> slowEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 800f,
                visibilityThreshold = visibilityThreshold,
            )
        }

    // Duration + Easing specs for deterministic fades and container exits
    fun <T> emphasizedEnterTween(durationMillis: Int = ExpressiveMotionDuration.Medium2): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            tween(
                durationMillis = durationMillis,
                easing = ExpressiveEasing.EmphasizedDecelerate,
            )
        }

    fun <T> emphasizedExitTween(durationMillis: Int = ExpressiveMotionDuration.Short3): FiniteAnimationSpec<T> =
        if (batterySaverMode) {
            snap()
        } else {
            tween(
                durationMillis = durationMillis,
                easing = ExpressiveEasing.EmphasizedAccelerate,
            )
        }
}

val DefaultExpressiveMotion = ExpressiveMotionScheme(batterySaverMode = false)
val BatterySaverExpressiveMotion = ExpressiveMotionScheme(batterySaverMode = true)

val LocalExpressiveMotion = staticCompositionLocalOf { DefaultExpressiveMotion }
val LocalPowerSaveMode = staticCompositionLocalOf { false }
