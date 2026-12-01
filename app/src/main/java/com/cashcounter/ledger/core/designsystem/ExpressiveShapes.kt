package com.cashcounter.ledger.core.designsystem

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unified 8dp Ergonomic Architectural Shape System:
 * Crisp 8dp radius across every container, hero card, button, chip, toggle, and text input
 * for clean visual precision and calm professional geometry.
 */
@Immutable
data class ExpressiveShapes(
    val none: CornerBasedShape = RoundedCornerShape(0.dp),
    val extraSmall: CornerBasedShape = RoundedCornerShape(8.dp),
    val small: CornerBasedShape = RoundedCornerShape(8.dp),
    val medium: CornerBasedShape = RoundedCornerShape(8.dp),
    val large: CornerBasedShape = RoundedCornerShape(8.dp),
    val largeIncreased: CornerBasedShape = RoundedCornerShape(8.dp),
    val extraLarge: CornerBasedShape = RoundedCornerShape(8.dp),
    val extraLargeIncreased: CornerBasedShape = RoundedCornerShape(8.dp),
    val extraExtraLarge: CornerBasedShape = RoundedCornerShape(8.dp),
    val asymmetricHero: CornerBasedShape = RoundedCornerShape(8.dp),
    val full: CornerBasedShape = RoundedCornerShape(8.dp),
    val cookie8: Shape = RoundedCornerShape(8.dp),
    val cookie12: Shape = RoundedCornerShape(8.dp),
    val sunny10: Shape = RoundedCornerShape(8.dp),
    val clover4: Shape = RoundedCornerShape(8.dp),
)

val DefaultExpressiveShapes = ExpressiveShapes()

val LocalExpressiveShapes = staticCompositionLocalOf { DefaultExpressiveShapes }

/**
 * Computes clean segmented-list corner radii using the unified 8dp outer / 4dp inner geometry.
 */
fun segmentedItemCorners(
    index: Int,
    count: Int,
    isEmphasized: Boolean = false,
    outerRadius: Dp = 8.dp,
    innerRadius: Dp = 4.dp,
    activeRadius: Dp = 8.dp,
): Pair<Dp, Dp> {
    if (isEmphasized || count <= 1) return activeRadius to activeRadius
    val top = if (index == 0) outerRadius else innerRadius
    val bottom = if (index == count - 1) outerRadius else innerRadius
    return top to bottom
}
