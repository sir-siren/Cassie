package com.example.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Full Material 3 Expressive Shape Scale (including LargeIncreased, ExtraLargeIncreased,
 * ExtraExtraLarge, Asymmetric Editorial Cards, and signature organic geometric shapes).
 */
@Immutable
data class ExpressiveShapes(
    val none: CornerBasedShape = RoundedCornerShape(0.dp),
    val extraSmall: CornerBasedShape = RoundedCornerShape(6.dp),
    val small: CornerBasedShape = RoundedCornerShape(10.dp),
    val medium: CornerBasedShape = RoundedCornerShape(16.dp),
    val large: CornerBasedShape = RoundedCornerShape(20.dp),
    val largeIncreased: CornerBasedShape = RoundedCornerShape(24.dp),
    val extraLarge: CornerBasedShape = RoundedCornerShape(30.dp),
    val extraLargeIncreased: CornerBasedShape = RoundedCornerShape(36.dp),
    val extraExtraLarge: CornerBasedShape = RoundedCornerShape(48.dp),
    val asymmetricHero: CornerBasedShape = RoundedCornerShape(
        topStart = 36.dp,
        topEnd = 18.dp,
        bottomStart = 18.dp,
        bottomEnd = 36.dp,
    ),
    val full: CornerBasedShape = CircleShape,
    val cookie8: Shape = ScallopedCookieShape(lobes = 8, depthFraction = 0.09f),
    val cookie12: Shape = ScallopedCookieShape(lobes = 12, depthFraction = 0.085f),
    val sunny10: Shape = ScallopedCookieShape(lobes = 10, depthFraction = 0.115f),
    val clover4: Shape = ScallopedCookieShape(lobes = 4, depthFraction = 0.13f),
)

val DefaultExpressiveShapes = ExpressiveShapes()

val LocalExpressiveShapes = staticCompositionLocalOf { DefaultExpressiveShapes }

/**
 * Lightweight, allocation-minimal M3 Expressive Scalloped "Cookie" / Soft-Burst / Clover Shape.
 * Renders cleanly via hardware-accelerated Path on Android 7 (API 24) through Android 16.
 */
@Immutable
class ScallopedCookieShape(
    private val lobes: Int = 8,
    private val depthFraction: Float = 0.085f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(size.width, size.height) / 2f
        val meanR = maxR * (1f - depthFraction)
        val amp = maxR * depthFraction
        val steps = lobes * 10

        for (i in 0..steps) {
            val theta = (2.0 * PI * i / steps).toFloat()
            val r = meanR + amp * cos(lobes * theta)
            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Computes Material 3 Expressive segmented-list corner radii based on item position in a group.
 * Active/selected items morph all corners to [activeRadius] while inactive items share
 * tight inner seams ([innerRadius]) and generous outer caps ([outerRadius]).
 */
fun segmentedItemCorners(
    index: Int,
    count: Int,
    isEmphasized: Boolean = false,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp,
    activeRadius: Dp = 22.dp,
): Pair<Dp, Dp> {
    if (isEmphasized || count <= 1) return activeRadius to activeRadius
    val top = if (index == 0) outerRadius else innerRadius
    val bottom = if (index == count - 1) outerRadius else innerRadius
    return top to bottom
}
