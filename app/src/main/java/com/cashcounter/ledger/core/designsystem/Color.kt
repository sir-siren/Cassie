package com.cashcounter.ledger.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cashcounter.ledger.core.model.AccentColor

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

/** Accent specification for the 4 curated Caisse v3.0.0 color themes. */
@Immutable
data class AccentPaletteSpec(
    val accent: AccentColor,
    val swatchPreview: Color,
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightHeroBg: Color,
    val lightHeroFg: Color,
    val lightHeroAmount: Color,
    val lightNotesBg: Color,
    val lightNotesBadgeBg: Color,
    val lightNotesBadgeFg: Color,
    val lightNavPillBg: Color,
    val lightNavActiveIcon: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkNavPillBg: Color,
    val darkNavActiveIcon: Color,
)

fun accentSpecFor(accent: AccentColor): AccentPaletteSpec = when (accent) {
    AccentColor.EMERALD -> AccentPaletteSpec(
        accent = AccentColor.EMERALD,
        swatchPreview = Color(0xFF1E8E63),
        lightPrimary = Color(0xFF126E4B),
        lightPrimaryContainer = Color(0xFFD5F3E3),
        lightOnPrimaryContainer = Color(0xFF063020),
        lightHeroBg = Color(0xFFD2F2E1),
        lightHeroFg = Color(0xFF124632),
        lightHeroAmount = Color(0xFF062B1D),
        lightNotesBg = Color(0xFFF1F9F5),
        lightNotesBadgeBg = Color(0xFFD6F1E2),
        lightNotesBadgeFg = Color(0xFF083825),
        lightNavPillBg = Color(0xFFD4F5DC),
        lightNavActiveIcon = Color(0xFF0B3B24),
        darkPrimary = Color(0xFF34A876),
        darkOnPrimary = Color(0xFF041A11),
        darkPrimaryContainer = Color(0xFF11261F),
        darkOnPrimaryContainer = Color(0xFFC4E8D5),
        darkNavPillBg = Color(0xFF103629),
        darkNavActiveIcon = Color(0xFFD8FDD2),
    )

    AccentColor.BLUE -> AccentPaletteSpec(
        accent = AccentColor.BLUE,
        swatchPreview = Color(0xFF2563EB),
        lightPrimary = Color(0xFF1A5FA8),
        lightPrimaryContainer = Color(0xFFD7E8FD),
        lightOnPrimaryContainer = Color(0xFF0A274A),
        lightHeroBg = Color(0xFFD8E9FD),
        lightHeroFg = Color(0xFF153D6E),
        lightHeroAmount = Color(0xFF08203D),
        lightNotesBg = Color(0xFFF2F7FD),
        lightNotesBadgeBg = Color(0xFFDAE9FA),
        lightNotesBadgeFg = Color(0xFF0B2F57),
        lightNavPillBg = Color(0xFFD6E8FF),
        lightNavActiveIcon = Color(0xFF0A2C55),
        darkPrimary = Color(0xFF4E9AE6),
        darkOnPrimary = Color(0xFF06192C),
        darkPrimaryContainer = Color(0xFF112338),
        darkOnPrimaryContainer = Color(0xFFC8E2FC),
        darkNavPillBg = Color(0xFF0F2C4A),
        darkNavActiveIcon = Color(0xFFD4E9FF),
    )

    AccentColor.AMBER -> AccentPaletteSpec(
        accent = AccentColor.AMBER,
        swatchPreview = Color(0xFFD97706),
        lightPrimary = Color(0xFF9E6208),
        lightPrimaryContainer = Color(0xFFFCE8C2),
        lightOnPrimaryContainer = Color(0xFF3E2300),
        lightHeroBg = Color(0xFFFAE7C3),
        lightHeroFg = Color(0xFF5A3706),
        lightHeroAmount = Color(0xFF331D00),
        lightNotesBg = Color(0xFFFDF8EE),
        lightNotesBadgeBg = Color(0xFFF7E5C0),
        lightNotesBadgeFg = Color(0xFF472A02),
        lightNavPillBg = Color(0xFFFBE6BE),
        lightNavActiveIcon = Color(0xFF422500),
        darkPrimary = Color(0xFFD69E36),
        darkOnPrimary = Color(0xFF211500),
        darkPrimaryContainer = Color(0xFF2A200D),
        darkOnPrimaryContainer = Color(0xFFF6DFB0),
        darkNavPillBg = Color(0xFF36280E),
        darkNavActiveIcon = Color(0xFFFDEBC4),
    )

    AccentColor.PURPLE -> AccentPaletteSpec(
        accent = AccentColor.PURPLE,
        swatchPreview = Color(0xFF7C3AED),
        lightPrimary = Color(0xFF6640B8),
        lightPrimaryContainer = Color(0xFFE7DEFD),
        lightOnPrimaryContainer = Color(0xFF241152),
        lightHeroBg = Color(0xFFE7DEFC),
        lightHeroFg = Color(0xFF3A2073),
        lightHeroAmount = Color(0xFF1F0E47),
        lightNotesBg = Color(0xFFF7F4FD),
        lightNotesBadgeBg = Color(0xFFE6DCFA),
        lightNotesBadgeFg = Color(0xFF2D1561),
        lightNavPillBg = Color(0xFFE6DCFF),
        lightNavActiveIcon = Color(0xFF281259),
        darkPrimary = Color(0xFF9F7AEA),
        darkOnPrimary = Color(0xFF180C30),
        darkPrimaryContainer = Color(0xFF221838),
        darkOnPrimaryContainer = Color(0xFFE1D5FA),
        darkNavPillBg = Color(0xFF2B1D4A),
        darkNavActiveIcon = Color(0xFFE8DCFF),
    )
}

fun buildLightColorScheme(accent: AccentColor = AccentColor.EMERALD): ColorScheme {
    val spec = accentSpecFor(accent)
    return lightColorScheme(
        primary = spec.lightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = spec.lightPrimaryContainer,
        onPrimaryContainer = spec.lightOnPrimaryContainer,
        inversePrimary = spec.darkPrimary,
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
        surfaceTint = spec.lightPrimary,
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
}

fun buildDarkColorScheme(accent: AccentColor = AccentColor.EMERALD): ColorScheme {
    val spec = accentSpecFor(accent)
    return darkColorScheme(
        primary = spec.darkPrimary,
        onPrimary = spec.darkOnPrimary,
        primaryContainer = spec.darkPrimaryContainer,
        onPrimaryContainer = spec.darkOnPrimaryContainer,
        inversePrimary = spec.lightPrimary,
        secondary = DarkSecondary,
        onSecondary = DarkOnSecondary,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = DarkTertiary,
        onTertiary = DarkOnTertiary,
        tertiaryContainer = DarkTertiaryContainer,
        onTertiaryContainer = spec.darkOnPrimaryContainer,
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
}

@Immutable
data class LedgerPalette(
    val isDark: Boolean,
    val accentColor: AccentColor,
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
)

fun buildLightLedgerPalette(accent: AccentColor = AccentColor.EMERALD): LedgerPalette {
    val spec = accentSpecFor(accent)
    return LedgerPalette(
        isDark = false,
        accentColor = accent,
        credit = Color(0xFF126E4B),
        creditContainer = Color(0xFFD0F2DF),
        onCreditContainer = Color(0xFF052E1E),
        debit = LightError,
        debitContainer = LightErrorContainer,
        onDebitContainer = LightOnErrorContainer,
        accent = spec.lightPrimary,
        accentContainer = spec.lightPrimaryContainer,
        onAccentContainer = spec.lightOnPrimaryContainer,
        heroCardBg = spec.lightHeroBg,
        heroCardFg = spec.lightHeroFg,
        heroAmountColor = spec.lightHeroAmount,
        heroPillBg = Color(0xFFFFFFFF),
        heroPillFg = spec.lightHeroFg,
        heroBadgeBg = spec.lightPrimary,
        heroBadgeFg = Color(0xFFFFFFFF),
        notesContainerBg = spec.lightNotesBg,
        notesContainerBorder = LightOutlineVariant,
        notesAccent = spec.lightPrimary,
        notesBadgeBg = spec.lightNotesBadgeBg,
        notesBadgeFg = spec.lightNotesBadgeFg,
        notesTotalBg = spec.lightNotesBadgeBg,
        notesTotalFg = spec.lightNotesBadgeFg,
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
        navPillBg = spec.lightNavPillBg,
        navActiveIcon = spec.lightNavActiveIcon,
        navInactiveIcon = Color(0xFF4A5550),
        navLabelActive = Color(0xFF101C17),
        navLabelInactive = Color(0xFF56635D),
    )
}

fun buildDarkLedgerPalette(accent: AccentColor = AccentColor.EMERALD): LedgerPalette {
    val spec = accentSpecFor(accent)
    return LedgerPalette(
        isDark = true,
        accentColor = accent,
        credit = Color(0xFF34A876),
        creditContainer = Color(0xFF11261F),
        onCreditContainer = Color(0xFFC4E8D5),
        debit = DarkError,
        debitContainer = DarkErrorContainer,
        onDebitContainer = DarkOnErrorContainer,
        accent = spec.darkPrimary,
        accentContainer = spec.darkPrimaryContainer,
        onAccentContainer = spec.darkOnPrimaryContainer,
        heroCardBg = Color(0xFF000000),
        heroCardFg = Color(0xFF949B97),
        heroAmountColor = Color(0xFFFFFFFF),
        heroPillBg = Color(0xFF111312),
        heroPillFg = Color(0xFFE5E8E6),
        heroBadgeBg = spec.darkPrimaryContainer,
        heroBadgeFg = spec.darkOnPrimaryContainer,
        notesContainerBg = Color(0xFF000000),
        notesContainerBorder = DarkOutlineVariant,
        notesAccent = spec.darkPrimary,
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
        navPillBg = spec.darkNavPillBg,
        navActiveIcon = spec.darkNavActiveIcon,
        navInactiveIcon = Color(0xFF98A09C),
        navLabelActive = Color(0xFFF4F6F5),
        navLabelInactive = Color(0xFF8C9490),
    )
}

val LightLedgerPalette = buildLightLedgerPalette(AccentColor.EMERALD)
val DarkLedgerPalette = buildDarkLedgerPalette(AccentColor.EMERALD)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
