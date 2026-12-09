package com.cashcounter.ledger.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// Caisse v3.0.0 — Calm Neutral Surfaces + Soft Hairline Borders
// =========================================================================
val LightBackground = Color(0xFFF6F8F7)
val LightOnBackground = Color(0xFF101C17)
val LightSurface = Color(0xFFF6F8F7)
val LightSurfaceDim = Color(0xFFE5ECE8)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFF0F4F2)
val LightSurfaceContainer = Color(0xFFE8EEEC)
val LightSurfaceHigh = Color(0xFFE0E7E4)
val LightSurfaceHighest = Color(0xFFD6DFDB)
val LightOnSurface = Color(0xFF101C17)
val LightSurfaceVariant = Color(0xFFE8EEEC)
val LightOnSurfaceVariant = Color(0xFF4B5E56)
val LightInverseSurface = Color(0xFF172620)
val LightInverseOnSurface = Color(0xFFF1F7F4)
val LightOutline = Color(0xFFB8C5BE)          // Soft dimmed strong border
val LightOutlineVariant = Color(0xFFDCE3DF)   // Soft subtle hairline border
val LightScrim = Color(0xFF000000)

val LightPrimary = Color(0xFF126E4B)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFBFF3D8)
val LightOnPrimaryContainer = Color(0xFF052E1E)
val LightInversePrimary = Color(0xFF75ECC0)
val LightSurfaceTint = LightPrimary

val LightSecondary = Color(0xFF2E6A60)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD5EFEA)
val LightOnSecondaryContainer = Color(0xFF0B302A)

val LightTertiary = Color(0xFF5D6826)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE8F0C4)
val LightOnTertiaryContainer = Color(0xFF212906)

val LightError = Color(0xFFBA2D45)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFE4E8)
val LightOnErrorContainer = Color(0xFF5B0F1E)

// =========================================================================
// Caisse v3.0.0 — AMOLED True Black Dark Theme (Calm, Restrained Accents)
// =========================================================================
val DarkBackground = Color(0xFF000000)
val DarkOnBackground = Color(0xFFFFFFFF)
val DarkSurface = Color(0xFF000000)
val DarkSurfaceDim = Color(0xFF000000)
val DarkSurfaceBright = Color(0xFF1E1E1E)
val DarkSurfaceLowest = Color(0xFF000000)
val DarkSurfaceLow = Color(0xFF070707)
val DarkSurfaceContainer = Color(0xFF0C0C0C)
val DarkSurfaceHigh = Color(0xFF121212)
val DarkSurfaceHighest = Color(0xFF1A1A1A)
val DarkOnSurface = Color(0xFFF2F4F3)
val DarkSurfaceVariant = Color(0xFF101211)
val DarkOnSurfaceVariant = Color(0xFF949B97)
val DarkInverseSurface = Color(0xFFF2F4F3)
val DarkInverseOnSurface = Color(0xFF000000)
val DarkOutline = Color(0xFF2D3632)           // Soft dimmed strong border
val DarkOutlineVariant = Color(0xFF1F2422)    // Soft subtle hairline border
val DarkScrim = Color(0xFF000000)
val DarkSurfaceTint = Color(0xFF000000)

val DarkPrimary = Color(0xFF34A876)           // Calm sage-emerald (no neon glare)
val DarkOnPrimary = Color(0xFF041A11)
val DarkPrimaryContainer = Color(0xFF11261F)
val DarkOnPrimaryContainer = Color(0xFFC4E8D5)
val DarkInversePrimary = Color(0xFF126E4B)

val DarkSecondary = Color(0xFFD4D4D4)
val DarkOnSecondary = Color(0xFF000000)
val DarkSecondaryContainer = Color(0xFF121212)
val DarkOnSecondaryContainer = Color(0xFFE5E5E5)

val DarkTertiary = Color(0xFFA3A3A3)
val DarkOnTertiary = Color(0xFF000000)
val DarkTertiaryContainer = Color(0xFF181818)
val DarkOnTertiaryContainer = Color(0xFFC4E8D5)

val DarkError = Color(0xFFFF6B81)
val DarkOnError = Color(0xFF000000)
val DarkErrorContainer = Color(0xFF1C0C10)
val DarkOnErrorContainer = Color(0xFFFF8DA1)

// =========================================================================
// Brand & WCAG AA+ Verified Banknote & Coin Swatches
// =========================================================================
val CaisseBrandMint = Color(0xFFC2F2D9)
val CaisseBrandInk = Color(0xFF062C1E)

val Note500Swatch = Color(0xFF126E4B)
val Note200Swatch = Color(0xFFC65A2B)
val Note100Swatch = Color(0xFF5E47C9)
val Note50Swatch = Color(0xFF177688)
val Note20Swatch = Color(0xFF54731E)
val Note10Swatch = Color(0xFF8C4E42)

val Coin20Swatch = Color(0xFF946212)
val Coin10Swatch = Color(0xFF865032)
val Coin5Swatch = Color(0xFF766220)
val Coin2Swatch = Color(0xFF3A678C)
val Coin1Swatch = Color(0xFF8C3E63)

fun buildLightColorScheme(): ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = Color(0xFFD5F3E3),
    onPrimaryContainer = Color(0xFF063020),
    inversePrimary = DarkPrimary,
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
    surfaceTint = LightPrimary,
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

fun buildDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = LightPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnPrimaryContainer,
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

@Immutable
data class CalculatorPalette(
    val screenBg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val limeFill: Color,
    val limeBorder: Color,
    val limeContent: Color,
    val pinkFill: Color,
    val pinkBorder: Color,
    val pinkContent: Color,
    val zeroKeyFill: Color,
    val zeroKeyBorder: Color,
    val zeroKeyContent: Color,
    val equalsFill: Color,
    val equalsBorder: Color,
    val equalsContent: Color,
    val digitFill: Color,
    val digitBorder: Color,
    val digitContent: Color,
    val chipDisabledBorder: Color,
    val chipDisabledContent: Color,
)

@Immutable
data class LedgerPalette(
    val isDark: Boolean,
    val credit: Color,
    val creditContainer: Color,
    val onCreditContainer: Color,
    val debit: Color,
    val debitContainer: Color,
    val onDebitContainer: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val heroCardBg: Color,
    val heroCardFg: Color,
    val heroAmountColor: Color,
    val heroPillBg: Color,
    val heroPillFg: Color,
    val heroBadgeBg: Color,
    val heroBadgeFg: Color,
    val notesContainerBg: Color,
    val notesContainerBorder: Color,
    val notesAccent: Color,
    val notesBadgeBg: Color,
    val notesBadgeFg: Color,
    val notesTotalBg: Color,
    val notesTotalFg: Color,
    val coinsContainerBg: Color,
    val coinsContainerBorder: Color,
    val coinsAccent: Color,
    val coinsBadgeBg: Color,
    val coinsBadgeFg: Color,
    val coinsTotalBg: Color,
    val coinsTotalFg: Color,
    val registerContainerBg: Color,
    val registerContainerBorder: Color,
    val border: Color,
    val strongBorder: Color,
    val navBarBg: Color,
    val navBarDivider: Color,
    val navPillBg: Color,
    val navActiveIcon: Color,
    val navInactiveIcon: Color,
    val navLabelActive: Color,
    val navLabelInactive: Color,
    val calc: CalculatorPalette,
)

fun buildLightLedgerPalette(): LedgerPalette = LedgerPalette(
    isDark = false,
    credit = Color(0xFF126E4B),
    creditContainer = Color(0xFFD0F2DF),
    onCreditContainer = Color(0xFF052E1E),
    debit = LightError,
    debitContainer = LightErrorContainer,
    onDebitContainer = LightOnErrorContainer,
    accent = LightPrimary,
    accentContainer = Color(0xFFD5F3E3),
    onAccentContainer = Color(0xFF063020),
    heroCardBg = Color(0xFFD2F2E1),
    heroCardFg = Color(0xFF124632),
    heroAmountColor = Color(0xFF062B1D),
    heroPillBg = Color(0xFFFFFFFF),
    heroPillFg = Color(0xFF124632),
    heroBadgeBg = LightPrimary,
    heroBadgeFg = Color(0xFFFFFFFF),
    notesContainerBg = Color(0xFFF1F9F5),
    notesContainerBorder = LightOutlineVariant,
    notesAccent = LightPrimary,
    notesBadgeBg = Color(0xFFD6F1E2),
    notesBadgeFg = Color(0xFF083825),
    notesTotalBg = Color(0xFFD6F1E2),
    notesTotalFg = Color(0xFF083825),
    coinsContainerBg = Color(0xFFFAF8F0),
    coinsContainerBorder = Color(0xFFE2DBCA),
    coinsAccent = Color(0xFF7D5A10),
    coinsBadgeBg = Color(0xFFF2EACD),
    coinsBadgeFg = Color(0xFF3B2804),
    coinsTotalBg = Color(0xFFF2EACD),
    coinsTotalFg = Color(0xFF3B2804),
    registerContainerBg = Color(0xFFF5F8F7),
    registerContainerBorder = LightOutlineVariant,
    border = LightOutlineVariant,
    strongBorder = LightOutline,
    navBarBg = Color(0xFFFFFFFF),
    navBarDivider = Color(0xFFE6ECE9),
    navPillBg = Color(0xFFD4F5DC),
    navActiveIcon = Color(0xFF0B3B24),
    navInactiveIcon = Color(0xFF4A5550),
    navLabelActive = Color(0xFF101C17),
    navLabelInactive = Color(0xFF56635D),
    calc = CalculatorPalette(
        screenBg = Color(0xFFFFFDF4),
        cardBg = Color(0xFFFFFDF4),
        cardBorder = Color(0xFF1E1E1C),
        inkPrimary = Color(0xFF161614),
        inkMuted = Color(0xFF8C8C84),
        limeFill = Color(0xFFC5E86C),
        limeBorder = Color(0xFF4A6B16),
        limeContent = Color(0xFF243807),
        pinkFill = Color(0xFFFAD7EC),
        pinkBorder = Color(0xFFC94A86),
        pinkContent = Color(0xFF9E1F5B),
        zeroKeyFill = Color(0xFF141413),
        zeroKeyBorder = Color(0xFF141413),
        zeroKeyContent = Color(0xFFFFFFFF),
        equalsFill = Color(0xFFA985FF),
        equalsBorder = Color(0xFF5B35B5),
        equalsContent = Color(0xFF290166),
        digitFill = Color(0xFFFFFDF4),
        digitBorder = Color(0xFF1E1E1C),
        digitContent = Color(0xFF161614),
        chipDisabledBorder = Color(0xFF94948C),
        chipDisabledContent = Color(0xFF8C8C84),
    ),
)

fun buildDarkLedgerPalette(): LedgerPalette = LedgerPalette(
    isDark = true,
    credit = DarkPrimary,
    creditContainer = DarkPrimaryContainer,
    onCreditContainer = DarkOnPrimaryContainer,
    debit = DarkError,
    debitContainer = DarkErrorContainer,
    onDebitContainer = DarkOnErrorContainer,
    accent = DarkPrimary,
    accentContainer = DarkPrimaryContainer,
    onAccentContainer = DarkOnPrimaryContainer,
    heroCardBg = Color(0xFF000000),
    heroCardFg = Color(0xFF949B97),
    heroAmountColor = Color(0xFFFFFFFF),
    heroPillBg = Color(0xFF111312),
    heroPillFg = Color(0xFFE5E8E6),
    heroBadgeBg = DarkPrimaryContainer,
    heroBadgeFg = DarkOnPrimaryContainer,
    notesContainerBg = Color(0xFF000000),
    notesContainerBorder = DarkOutlineVariant,
    notesAccent = DarkPrimary,
    notesBadgeBg = Color(0xFF131615),
    notesBadgeFg = Color(0xFFA2B0A9),
    notesTotalBg = Color(0xFF131615),
    notesTotalFg = Color(0xFFEDF2EF),
    coinsContainerBg = Color(0xFF000000),
    coinsContainerBorder = DarkOutlineVariant,
    coinsAccent = Color(0xFFD6B356),
    coinsBadgeBg = Color(0xFF161511),
    coinsBadgeFg = Color(0xFFD6B356),
    coinsTotalBg = Color(0xFF161511),
    coinsTotalFg = Color(0xFFF2EFE8),
    registerContainerBg = Color(0xFF000000),
    registerContainerBorder = DarkOutlineVariant,
    border = DarkOutlineVariant,
    strongBorder = DarkOutline,
    navBarBg = Color(0xFF000000),
    navBarDivider = Color(0xFF1C201E),
    navPillBg = Color(0xFF103629),
    navActiveIcon = Color(0xFFD8FDD2),
    navInactiveIcon = Color(0xFF98A09C),
    navLabelActive = Color(0xFFF4F6F5),
    navLabelInactive = Color(0xFF8C9490),
    calc = CalculatorPalette(
        screenBg = DarkBackground,
        cardBg = DarkSurfaceLowest,
        cardBorder = DarkOutlineVariant,
        inkPrimary = Color(0xFFFFFFFF),
        inkMuted = DarkOnSurfaceVariant,
        limeFill = DarkPrimaryContainer,
        limeBorder = DarkOutline,
        limeContent = DarkOnPrimaryContainer,
        pinkFill = DarkErrorContainer,
        pinkBorder = DarkError.copy(alpha = 0.48f),
        pinkContent = DarkOnErrorContainer,
        zeroKeyFill = DarkSurfaceHigh,
        zeroKeyBorder = DarkOutlineVariant,
        zeroKeyContent = DarkOnSurface,
        equalsFill = DarkPrimary,
        equalsBorder = DarkPrimary,
        equalsContent = DarkOnPrimary,
        digitFill = DarkSurfaceHigh,
        digitBorder = DarkOutlineVariant,
        digitContent = DarkOnSurface,
        chipDisabledBorder = DarkOutlineVariant.copy(alpha = 0.5f),
        chipDisabledContent = DarkOnSurfaceVariant.copy(alpha = 0.45f),
    ),
)

val LightLedgerPalette = buildLightLedgerPalette()
val DarkLedgerPalette = buildDarkLedgerPalette()

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
