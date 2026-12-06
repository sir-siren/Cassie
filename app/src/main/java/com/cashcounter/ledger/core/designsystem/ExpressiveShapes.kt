package com.cashcounter.ledger.core.designsystem

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CrispRadius4Shape: CornerBasedShape = RoundedCornerShape(4.dp)
private val CrispRadius8Shape: CornerBasedShape = RoundedCornerShape(8.dp)

/**
 * Crisp 8dp / 4dp Material 3 Expressive Shape Scale — statically hoisted for zero-allocation
 * 60 fps rendering across cards, buttons, chips, badges, dialogs, and segmented rows.
 */
@Immutable
data class ExpressiveShapes(
    val none: CornerBasedShape = RoundedCornerShape(0.dp),
    val extraSmall: CornerBasedShape = CrispRadius4Shape,
    val small: CornerBasedShape = CrispRadius4Shape,
    val medium: CornerBasedShape = CrispRadius8Shape,
    val large: CornerBasedShape = CrispRadius8Shape,
    val largeIncreased: CornerBasedShape = CrispRadius8Shape,
    val extraLarge: CornerBasedShape = CrispRadius8Shape,
    val extraLargeIncreased: CornerBasedShape = CrispRadius8Shape,
    val extraExtraLarge: CornerBasedShape = CrispRadius8Shape,
    val asymmetricHero: CornerBasedShape = CrispRadius8Shape,
    val full: CornerBasedShape = CrispRadius8Shape,
    val cookie8: Shape = CrispRadius8Shape,
    val cookie12: Shape = CrispRadius8Shape,
    val sunny10: Shape = CrispRadius8Shape,
    val clover4: Shape = CrispRadius8Shape,
)

val DefaultExpressiveShapes = ExpressiveShapes()

val LocalExpressiveShapes = staticCompositionLocalOf { DefaultExpressiveShapes }

/**
 * Computes segmented-list corner radii: 8dp on outer group ends and active items,
 * and 4dp between adjacent rows in the same list.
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
