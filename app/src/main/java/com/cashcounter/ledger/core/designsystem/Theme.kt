package com.cashcounter.ledger.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.model.HapticIntensity
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticIntensity
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    inversePrimary = LightInversePrimary,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = LightSurfaceTint,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceLowest,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    scrim = LightScrim,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = DarkInversePrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = DarkSurfaceTint,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    scrim = DarkScrim,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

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
val LocalAutoClearClipboard = staticCompositionLocalOf { true }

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
}

@Composable
fun CashLedgerTheme(
    themeMode: String = "SYSTEM",
    hapticsEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    powerSaveMode: Boolean = false,
    autoClearClipboard: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerPalette = if (darkTheme) DarkLedgerPalette else LightLedgerPalette
    val activeMotion = if (powerSaveMode) BatterySaverExpressiveMotion else DefaultExpressiveMotion
    CaisseHaptics.setActiveIntensity(hapticIntensity)

    CompositionLocalProvider(
        LocalLedgerPalette provides ledgerPalette,
        LocalExpressiveMotion provides activeMotion,
        LocalPowerSaveMode provides powerSaveMode,
        LocalExpressiveShapes provides DefaultExpressiveShapes,
        LocalExpressiveTypography provides DefaultExpressiveTypography,
        LocalExpressiveElevation provides DefaultExpressiveElevation,
        LocalExpressiveSpacing provides DefaultExpressiveSpacing,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalHapticIntensity provides hapticIntensity,
        LocalAutoClearClipboard provides autoClearClipboard,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}
