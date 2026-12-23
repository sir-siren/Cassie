/**
 * Statically hoisted Compose shape scale shared across Caisse components.
 *
 * Pre-allocates corner shapes (`4dp`, `8dp`, `12dp`, `16dp`, `20dp`) once at process
 * load to avoid per-frame shape allocations during scrolling and morphing.
 *
 * @module core/designsystem/ExpressiveShapes
 * @fileoverview Hoist reusable corner shape tokens
 * @version 3.4.0
 * @since 2.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.designsystem

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private val CrispRadius4Shape: CornerBasedShape = RoundedCornerShape(4.dp)
private val CrispRadius8Shape: CornerBasedShape = RoundedCornerShape(8.dp)
private val Radius12Shape: CornerBasedShape = RoundedCornerShape(12.dp)
private val Radius16Shape: CornerBasedShape = RoundedCornerShape(16.dp)
private val Radius20Shape: CornerBasedShape = RoundedCornerShape(20.dp)

@Immutable
data class ExpressiveShapes(
    val none: CornerBasedShape = RoundedCornerShape(0.dp),
    val extraSmall: CornerBasedShape = CrispRadius4Shape,
    val small: CornerBasedShape = CrispRadius8Shape,
    val medium: CornerBasedShape = Radius12Shape,
    val large: CornerBasedShape = Radius16Shape,
    val largeIncreased: CornerBasedShape = Radius16Shape,
    val extraLarge: CornerBasedShape = Radius20Shape,
    val extraLargeIncreased: CornerBasedShape = Radius20Shape,
    val extraExtraLarge: CornerBasedShape = Radius20Shape,
    val asymmetricHero: CornerBasedShape = Radius16Shape,
    val full: CornerBasedShape = CrispRadius8Shape,
    val cookie8: Shape = CrispRadius8Shape,
    val cookie12: Shape = Radius12Shape,
    val sunny10: Shape = RoundedCornerShape(10.dp),
    val clover4: Shape = CrispRadius4Shape,
)

val DefaultExpressiveShapes = ExpressiveShapes()

val LocalExpressiveShapes = staticCompositionLocalOf { DefaultExpressiveShapes }

