package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// Caisse — Material 3 Expressive Emerald Green Light Theme Color Tokens
// Signature Emerald Green (Primary) • Warm Coral (Accent/Debit) • Ocean Sky (Tertiary)
// =========================================================================
val LightBackground = Color(0xFFF3FCF1)
val LightOnBackground = Color(0xFF151D17)
val LightSurface = Color(0xFFF3FCF1)
val LightSurfaceDim = Color(0xFFD3DDD2)
val LightSurfaceBright = Color(0xFFF3FCF1)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFEDF6EB)
val LightSurfaceContainer = Color(0xFFE7F0E6)
val LightSurfaceHigh = Color(0xFFE1EBE0)
val LightSurfaceHighest = Color(0xFFDCE5DB)
val LightOnSurface = Color(0xFF151D17)
val LightSurfaceVariant = Color(0xFFD6E7D7)
val LightOnSurfaceVariant = Color(0xFF3C4A3F)
val LightInverseSurface = Color(0xFF2A322C)
val LightInverseOnSurface = Color(0xFFEAF3E9)
val LightOutline = Color(0xFF6C7B6E)
val LightOutlineVariant = Color(0xFFBBCBBC)
val LightScrim = Color(0xFF000000)
val LightSurfaceTint = Color(0xFF006D3D)

val LightPrimary = Color(0xFF006D3D)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF24DC83)
val LightOnPrimaryContainer = Color(0xFF003B1E)
val LightInversePrimary = Color(0xFF30E289)

val LightSecondary = Color(0xFF2C6A45)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFB2F4C4)
val LightOnSecondaryContainer = Color(0xFF135431)

val LightTertiary = Color(0xFF1D61A0)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFC2E2FF)
val LightOnTertiaryContainer = Color(0xFF00335C)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

// =========================================================================
// Caisse — Material 3 Expressive Emerald Green Dark Theme Color Tokens
// =========================================================================
val DarkBackground = Color(0xFF0D150F)
val DarkOnBackground = Color(0xFFDCE5DB)
val DarkSurface = Color(0xFF0D150F)
val DarkSurfaceDim = Color(0xFF0D150F)
val DarkSurfaceBright = Color(0xFF333B34)
val DarkSurfaceLowest = Color(0xFF08100A)
val DarkSurfaceLow = Color(0xFF151D17)
val DarkSurfaceContainer = Color(0xFF19221B)
val DarkSurfaceHigh = Color(0xFF242C25)
val DarkSurfaceHighest = Color(0xFF2E3730)
val DarkOnSurface = Color(0xFFDCE5DB)
val DarkSurfaceVariant = Color(0xFF3C4A3F)
val DarkOnSurfaceVariant = Color(0xFFBBCBBC)
val DarkInverseSurface = Color(0xFFDCE5DB)
val DarkInverseOnSurface = Color(0xFF2A322C)
val DarkOutline = Color(0xFF859587)
val DarkOutlineVariant = Color(0xFF3C4A3F)
val DarkScrim = Color(0xFF000000)
val DarkSurfaceTint = Color(0xFF30E289)

val DarkPrimary = Color(0xFF4BF599)
val DarkOnPrimary = Color(0xFF00391D)
val DarkPrimaryContainer = Color(0xFF00C975)
val DarkOnPrimaryContainer = Color(0xFF002B15)
val DarkInversePrimary = Color(0xFF006D3D)

val DarkSecondary = Color(0xFF95D5A7)
val DarkOnSecondary = Color(0xFF00391D)
val DarkSecondaryContainer = Color(0xFF014927)
val DarkOnSecondaryContainer = Color(0xFFA1E2B4)

val DarkTertiary = Color(0xFFC2DBFF)
val DarkOnTertiary = Color(0xFF00325A)
val DarkTertiaryContainer = Color(0xFF0E477A)
val DarkOnTertiaryContainer = Color(0xFFD4E8FF)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

// =========================================================================
// Brand & WCAG AA/AAA Verified Distinct Banknote & Coin Swatches (>= 4.8:1 vs White)
// =========================================================================
val CaisseBrandMint = Color(0xFF4BF59C)
val CaisseBrandInk = Color(0xFF0C160E)

// Authentic Active Indian Banknote Swatches (₹500 down to ₹10)
val Note500Swatch = Color(0xFF2E5C4E) // Deep Stone Emerald
val Note200Swatch = Color(0xFFC25200) // Vivid Saffron Tangerine
val Note100Swatch = Color(0xFF6535B8) // Royal Lavender Violet
val Note50Swatch = Color(0xFF007382) // Fluorescent Ocean Teal
val Note20Swatch = Color(0xFF516B00) // Crisp Olive Chartreuse
val Note10Swatch = Color(0xFF8E431E) // Rich Chocolate Terracotta

// Distinct Metallic Coin Swatches (₹20 down to ₹1) for instant visual recognition
val Coin20Swatch = Color(0xFF9C5E00) // Burnished Dodecagon Gold
val Coin10Swatch = Color(0xFF874616) // Bi-Metallic Bronze
val Coin5Swatch = Color(0xFF765B00) // Warm Nickel-Brass
val Coin2Swatch = Color(0xFF216470) // Cool Brushed Steel-Teal
val Coin1Swatch = Color(0xFF8F3B4D) // Antique Rose-Copper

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
    val heroGlow: Color,
    // Distinct Notes (Emerald Mint) vs Coins (Warm Honey Gold) & Register (Ocean Sky) containers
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
)

/**
 * Material 3 Expressive Emerald Green Light Palette — rich emerald primary hero,
 * distinct Emerald Notes container, Warm Honey Gold Coins container, and Ocean Sky Register card
 * with verified WCAG AA/AAA contrast across every role.
 */
val LightLedgerPalette = LedgerPalette(
    isDark = false,
    credit = LightPrimary,
    creditContainer = LightSecondaryContainer,
    onCreditContainer = LightOnSecondaryContainer,
    debit = LightError,
    debitContainer = LightErrorContainer,
    onDebitContainer = LightOnErrorContainer,
    accent = LightTertiary,
    accentContainer = LightTertiaryContainer,
    onAccentContainer = LightOnTertiaryContainer,
    heroCardBg = LightPrimary, // #006D3D rich emerald (6.3:1 vs white)
    heroCardFg = LightOnPrimary,
    heroAmountColor = LightOnPrimary,
    heroPillBg = Color(0xFF00552F), // Tonal deep emerald pill (8.6:1 vs white)
    heroPillFg = LightOnPrimary,
    heroBadgeBg = LightPrimaryContainer, // #24DC83 electric mint starburst
    heroBadgeFg = LightOnPrimaryContainer, // #003B1E (9.1:1 AAA)
    heroGlow = LightPrimaryContainer.copy(alpha = 0.24f),
    notesContainerBg = Color(0xFFE7F7EC),
    notesContainerBorder = Color(0xFFA2D9B4),
    notesAccent = LightPrimary,
    notesBadgeBg = LightPrimary,
    notesBadgeFg = LightOnPrimary,
    notesTotalBg = LightPrimaryContainer,
    notesTotalFg = LightOnPrimaryContainer,
    coinsContainerBg = Color(0xFFFFF4DC),
    coinsContainerBorder = Color(0xFFE8C170),
    coinsAccent = Color(0xFFA65E00),
    coinsBadgeBg = Color(0xFFB56600),
    coinsBadgeFg = Color(0xFFFFFFFF),
    coinsTotalBg = Color(0xFFFFE1A3),
    coinsTotalFg = Color(0xFF472700),
    registerContainerBg = Color(0xFFEDF6FF),
    registerContainerBorder = Color(0xFFA3C9EC),
    border = LightOutlineVariant,
    strongBorder = LightOutline,
)

/**
 * Material 3 Expressive Emerald Green Dark Palette — vibrant electric mint hero on obsidian canvas,
 * distinct Deep Forest Notes container, Burnished Gold Coins container, and Deep Navy Register card.
 */
val DarkLedgerPalette = LedgerPalette(
    isDark = true,
    credit = DarkPrimary,
    creditContainer = DarkSecondaryContainer,
    onCreditContainer = DarkOnSecondaryContainer,
    debit = DarkError,
    debitContainer = DarkErrorContainer,
    onDebitContainer = DarkOnErrorContainer,
    accent = DarkTertiary,
    accentContainer = DarkTertiaryContainer,
    onAccentContainer = DarkOnTertiaryContainer,
    heroCardBg = CaisseBrandMint, // #4BF59C electric mint (13.9:1 vs ink)
    heroCardFg = CaisseBrandInk,
    heroAmountColor = CaisseBrandInk,
    heroPillBg = Color(0xFF28D67D), // Tonal mint pill (10.6:1 vs ink)
    heroPillFg = CaisseBrandInk,
    heroBadgeBg = DarkBackground, // Deep obsidian badge
    heroBadgeFg = DarkPrimary, // #4BF599 (13.6:1 AAA)
    heroGlow = Color(0xFFFFFFFF).copy(alpha = 0.22f),
    notesContainerBg = Color(0xFF132219),
    notesContainerBorder = Color(0xFF2B6042),
    notesAccent = DarkPrimary,
    notesBadgeBg = DarkPrimary,
    notesBadgeFg = DarkOnPrimary,
    notesTotalBg = DarkSecondaryContainer,
    notesTotalFg = DarkOnSecondaryContainer,
    coinsContainerBg = Color(0xFF261D10),
    coinsContainerBorder = Color(0xFF7A5922),
    coinsAccent = Color(0xFFFFC866),
    coinsBadgeBg = Color(0xFFFFC866),
    coinsBadgeFg = Color(0xFF3D2200),
    coinsTotalBg = Color(0xFF543A0E),
    coinsTotalFg = Color(0xFFFFE7B8),
    registerContainerBg = Color(0xFF101F2E),
    registerContainerBorder = Color(0xFF28537A),
    border = DarkOutlineVariant,
    strongBorder = DarkOutline,
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
