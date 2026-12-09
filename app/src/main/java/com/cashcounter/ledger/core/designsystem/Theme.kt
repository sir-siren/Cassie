package com.cashcounter.ledger.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.model.AccentColor
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled

val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Immutable
data class ExpressiveElevation(
    val level0: Dp = 0.dp,
    val level1: Dp = 1.dp,
    val level2: Dp = 3.dp,
    val level3: Dp = 6.dp,
    val level4: Dp = 8.dp,
)

@Immutable
data class ExpressiveSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)

val DefaultExpressiveElevation = ExpressiveElevation()
val DefaultExpressiveSpacing = ExpressiveSpacing()

val LocalExpressiveElevation = staticCompositionLocalOf { DefaultExpressiveElevation }
val LocalExpressiveSpacing = staticCompositionLocalOf { DefaultExpressiveSpacing }
val LocalCompactDensity = staticCompositionLocalOf { false }

object ExpressiveTheme {
    val motion: ExpressiveMotionScheme
        @Composable @ReadOnlyComposable get() = LocalExpressiveMotion.current

    val shapes: ExpressiveShapes
        @Composable @ReadOnlyComposable get() = LocalExpressiveShapes.current

    val typography: ExpressiveTypography
        @Composable @ReadOnlyComposable get() = LocalExpressiveTypography.current

    val palette: LedgerPalette
        @Composable @ReadOnlyComposable get() = LocalLedgerPalette.current

    val elevation: ExpressiveElevation
        @Composable @ReadOnlyComposable get() = LocalExpressiveElevation.current

    val spacing: ExpressiveSpacing
        @Composable @ReadOnlyComposable get() = LocalExpressiveSpacing.current

    val compactDensity: Boolean
        @Composable @ReadOnlyComposable get() = LocalCompactDensity.current
}

@Composable
fun CashLedgerTheme(
    themeMode: String = "SYSTEM",
    accentColor: AccentColor = AccentColor.EMERALD,
    hapticsEnabled: Boolean = true,
    powerSaveMode: Boolean = false,
    compactDensity: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = remember(darkTheme, accentColor) {
        if (darkTheme) buildDarkColorScheme(accentColor) else buildLightColorScheme(accentColor)
    }
    val ledgerPalette = remember(darkTheme, accentColor) {
        if (darkTheme) buildDarkLedgerPalette(accentColor) else buildLightLedgerPalette(accentColor)
    }
    val activeMotion = if (powerSaveMode) BatterySaverExpressiveMotion else DefaultExpressiveMotion

    CompositionLocalProvider(
        LocalLedgerPalette provides ledgerPalette,
        LocalExpressiveMotion provides activeMotion,
        LocalPowerSaveMode provides powerSaveMode,
        LocalExpressiveShapes provides DefaultExpressiveShapes,
        LocalExpressiveTypography provides DefaultExpressiveTypography,
        LocalExpressiveElevation provides DefaultExpressiveElevation,
        LocalExpressiveSpacing provides DefaultExpressiveSpacing,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalCompactDensity provides compactDensity,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}
