package com.cashcounter.ledger.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// Caisse v3.0.0 — Figma "Light Theme" page: warm cream surfaces, ink borders,
// lime primary fills with dark-olive strokes. Source: Figma file Caisse,
// page Light Theme (Counter/Calculator/History/Settings frames, 2026-12-10).
// =========================================================================
val LightBackground = Color(0xFFFFFBEE)
val LightOnBackground = Color(0xFF141414)
val LightSurface = Color(0xFFFFFBEE)
val LightSurfaceDim = Color(0xFFF2EDDE)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFFFFEFA)
val LightSurfaceContainer = Color(0xFFFFFBEE)
val LightSurfaceHigh = Color(0xFFF2EDDE)
val LightSurfaceHighest = Color(0xFFEBE5D6)
val LightOnSurface = Color(0xFF141414)
val LightSurfaceVariant = Color(0xFFF2EDDE)
val LightOnSurfaceVariant = Color(0xFF595959)
val LightInverseSurface = Color(0xFF141414)
val LightInverseOnSurface = Color(0xFFFFFBEE)
val LightOutline = Color(0xFF141414)          // Ink border (Figma strokes)
val LightOutlineVariant = Color(0xFF1F1F1F)   // Figma hairlines are crisp ink too
val LightScrim = Color(0xFF000000)

// Figma Light Theme semantic accents (Counter top actions, step pill, disabled button, What's New)
val LightUndoContainer = Color(0xFFC9D0FF)
val LightUndoIcon = Color(0xFF2B3AC0)
val LightRedoContainer = Color(0xFFEAC8FF)
val LightRedoIcon = Color(0xFF6E21A8)
val LightStepPillBg = Color(0xFFAE8CFF)
val LightStepPillBorder = Color(0xFF290166)
val LightStepChipUnselectedBorder = Color(0xFFB8B2A4)
val LightCoinsStepLabel = Color(0xFF855000)
val LightDisabledButtonBg = Color(0xFFE6E0CE)
val LightDisabledButtonFg = Color(0xFF5A564D)

val LightChangelogIconBg = Color(0xFFD5EB9A)

val LightChangelogNewCard = Color(0xFFF7F7FF)
val LightChangelogNewBorder = Color(0xFFE3E6FF)
val LightChangelogNewBadge = Color(0xFFC9D2FF)
val LightChangelogNewAccent = Color(0xFF2B3AC0)

val LightChangelogDesignCard = Color(0xFFFDF6FF)
val LightChangelogDesignBorder = Color(0xFFF1DAFF)
val LightChangelogDesignBadge = Color(0xFFECC8FF)
val LightChangelogDesignAccent = Color(0xFF7A28A8)

val LightChangelogSpeedCard = Color(0xFFFFF5F8)
val LightChangelogSpeedBorder = Color(0xFFFFD8E7)
val LightChangelogSpeedBadge = Color(0xFFFFC5DE)
val LightChangelogSpeedAccent = Color(0xFF9E1F58)
val LightChangelogSpeedBullet = Color(0xFF067A5B)

val LightChangelogChangesCard = Color(0xFFFFF9F2)
val LightChangelogChangesBorder = Color(0xFFF5E0C7)
val LightChangelogChangesBadge = Color(0xFFFCE0C0)
val LightChangelogChangesAccent = Color(0xFF854D0E)

val LightPrimary = Color(0xFFC6E86B)          // Figma lime fill
val LightOnPrimary = Color(0xFF141414)
val LightPrimaryContainer = Color(0xFFCAED6F)
val LightOnPrimaryContainer = Color(0xFF141414)
val LightInversePrimary = Color(0xFF126E4B)
val LightSurfaceTint = LightPrimary

val LightSecondary = Color(0xFF3E5004)
val LightOnSecondary = Color(0xFFFFFBEE)
val LightSecondaryContainer = Color(0xFFEDF4CF)
val LightOnSecondaryContainer = Color(0xFF3E5004)

val LightTertiary = Color(0xFF486600)
val LightOnTertiary = Color(0xFFFFFBEE)
val LightTertiaryContainer = Color(0xFFEDF4CF)
val LightOnTertiaryContainer = Color(0xFF243807)

val LightError = Color(0xFFB42318)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFF9A98)
val LightOnErrorContainer = Color(0xFF57090F)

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

// Saturated Figma badge stroke/text colors (Light Theme page). Pastel fills
// pair with these in denominationBadgeColors() (core/ui/AdaptiveUi.kt).
val Note500Swatch = Color(0xFF067A5B)
val Note200Swatch = Color(0xFFB44A00)
val Note100Swatch = Color(0xFF4B2ED6)
val Note50Swatch = Color(0xFF086779)
val Note20Swatch = Color(0xFF486600)
val Note10Swatch = Color(0xFFB42318)

val Coin20Swatch = Color(0xFF855000)
val Coin10Swatch = Color(0xFFA85B32)
val Coin5Swatch = Color(0xFF8A6D00)
val Coin2Swatch = Color(0xFF256F9E)
val Coin1Swatch = Color(0xFFA93A6B)

fun buildLightColorScheme(): ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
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
    credit = Color(0xFF067A5B),
    creditContainer = Color(0xFFD3F2E4),
    onCreditContainer = Color(0xFF052E1E),
    debit = LightError,
    debitContainer = LightErrorContainer,
    onDebitContainer = LightOnErrorContainer,
    accent = Color(0xFF3E5004),
    accentContainer = Color(0xFFC6E86B),
    onAccentContainer = Color(0xFF141414),
    heroCardBg = Color(0xFFCAED6F),
    heroCardFg = Color(0xFF141414),
    heroAmountColor = Color(0xFF141414),
    heroPillBg = Color(0xFF141414),
    heroPillFg = Color(0xFFFFFBEE),
    heroBadgeBg = Color(0xFF141414),
    heroBadgeFg = Color(0xFFFFFBEE),
    notesContainerBg = Color(0xFFFFFBEE),
    notesContainerBorder = Color(0xFF141414),
    notesAccent = Color(0xFF141414),
    notesBadgeBg = Color(0xFF141414),
    notesBadgeFg = Color(0xFFFFFBEE),
    notesTotalBg = Color(0xFF141414),
    notesTotalFg = Color(0xFFFFFBEE),
    coinsContainerBg = Color(0xFFFFFBEE),
    coinsContainerBorder = Color(0xFF141414),
    coinsAccent = Color(0xFF141414),
    coinsBadgeBg = Color(0xFF141414),
    coinsBadgeFg = Color(0xFFFFFBEE),
    coinsTotalBg = Color(0xFF141414),
    coinsTotalFg = Color(0xFFFFFBEE),
    registerContainerBg = Color(0xFFFFFBEE),
    registerContainerBorder = Color(0xFF141414),
    border = Color(0xFF1F1F1F),
    strongBorder = Color(0xFF141414),
    navBarBg = Color(0xFFFFFBEE),
    navBarDivider = Color(0xFF141414).copy(alpha = 0.12f),
    navPillBg = Color(0xFFC6E86B),
    navActiveIcon = Color(0xFF141414),
    navInactiveIcon = Color(0xFF222222),
    navLabelActive = Color(0xFF141414),
    navLabelInactive = Color(0xFF595959),
    calc = CalculatorPalette(
        screenBg = Color(0xFFFFFBEE),
        cardBg = Color(0xFFFFFBEE),
        cardBorder = Color(0xFF141414),
        inkPrimary = Color(0xFF141414),
        inkMuted = Color(0xFF8A8A8A),
        limeFill = Color(0xFFC6E86B),
        limeBorder = Color(0xFF3E5004),
        limeContent = Color(0xFF3E5004),
        pinkFill = Color(0xFFFF9A98),
        pinkBorder = Color(0xFF57090F),
        pinkContent = Color(0xFF57090F),
        zeroKeyFill = Color(0xFF141414),
        zeroKeyBorder = Color(0xFF141414),
        zeroKeyContent = Color(0xFFFFFBEE),
        equalsFill = Color(0xFFBA9AFF),
        equalsBorder = Color(0xFF290166),
        equalsContent = Color(0xFF290166),
        digitFill = Color(0xFFFFFBEE),
        digitBorder = Color(0xFF141414),
        digitContent = Color(0xFF141414),
        chipDisabledBorder = Color(0xFF8C8C8C),
        chipDisabledContent = Color(0xFF8A8A8A),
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
