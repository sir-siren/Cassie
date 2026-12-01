package com.cashcounter.ledger.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Creates a smooth Material 3 Expressive scalloped "cookie" / sunburst [Shape] using polar
 * cosine modulation. Allocated once as static singletons so drawing has zero per-frame overhead.
 */
private fun createScallopedCookieShape(
    lobes: Int,
    depthFraction: Float,
    samplesPerLobe: Int = 8,
): Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val maxRadius = min(cx, cy)
    val baseRadius = maxRadius * (1f - depthFraction)
    val amplitude = maxRadius * depthFraction
    val totalSteps = lobes * samplesPerLobe
    val twoPi = 2.0 * PI
    for (i in 0 until totalSteps) {
        val theta = (i.toDouble() / totalSteps) * twoPi - (PI / 2.0)
        val r = baseRadius + amplitude * cos(lobes * (theta + PI / 2.0)).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val StaticCookie8Shape: Shape = createScallopedCookieShape(lobes = 8, depthFraction = 0.085f)
private val StaticCookie12Shape: Shape = createScallopedCookieShape(lobes = 12, depthFraction = 0.068f)
private val StaticSunny10Shape: Shape = createScallopedCookieShape(lobes = 10, depthFraction = 0.08f)
private val StaticClover4Shape: Shape = createScallopedCookieShape(lobes = 4, depthFraction = 0.105f)

/**
 * Authentic Material 3 Expressive Shape Scale:
 * Generous rounded containers (22dp–36dp), full pill CTAs/chips/toggles, and organic scalloped
 * cookie emblems — all hoisted statically for 60 fps efficiency on low-end ARM Cortex-A53 devices.
 */
@Immutable
data class ExpressiveShapes(
    val none: CornerBasedShape = RoundedCornerShape(0.dp),
    val extraSmall: CornerBasedShape = RoundedCornerShape(8.dp),
    val small: CornerBasedShape = RoundedCornerShape(12.dp),
    val medium: CornerBasedShape = RoundedCornerShape(16.dp),
    val large: CornerBasedShape = RoundedCornerShape(22.dp),
    val largeIncreased: CornerBasedShape = RoundedCornerShape(24.dp),
    val extraLarge: CornerBasedShape = RoundedCornerShape(28.dp),
    val extraLargeIncreased: CornerBasedShape = RoundedCornerShape(32.dp),
    val extraExtraLarge: CornerBasedShape = RoundedCornerShape(36.dp),
    val asymmetricHero: CornerBasedShape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = 22.dp,
        bottomEnd = 22.dp,
    ),
    val full: CornerBasedShape = CircleShape,
    val cookie8: Shape = StaticCookie8Shape,
    val cookie12: Shape = StaticCookie12Shape,
    val sunny10: Shape = StaticSunny10Shape,
    val clover4: Shape = StaticClover4Shape,
)

val DefaultExpressiveShapes = ExpressiveShapes()

val LocalExpressiveShapes = staticCompositionLocalOf { DefaultExpressiveShapes }

/**
 * Computes Material 3 Expressive segmented-list corner radii:
 * Generous 20dp outer corners on group ends, crisp 8dp inner corners between adjacent items,
 * and emphasized 20dp all-round when active.
 */
fun segmentedItemCorners(
    index: Int,
    count: Int,
    isEmphasized: Boolean = false,
    outerRadius: Dp = 20.dp,
    innerRadius: Dp = 8.dp,
    activeRadius: Dp = 20.dp,
): Pair<Dp, Dp> {
    if (isEmphasized || count <= 1) return activeRadius to activeRadius
    val top = if (index == 0) outerRadius else innerRadius
    val bottom = if (index == count - 1) outerRadius else innerRadius
    return top to bottom
}
