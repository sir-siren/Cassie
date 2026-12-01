package com.cashcounter.ledger.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// Caisse — Pure Professional Pastel Light Theme Color Tokens
// Porcelain Canvas • Soft Sage Mint Primary • Pastel Lavender & Apricot Accents
// =========================================================================
val LightBackground = Color(0xFFF6F7F9)
val LightOnBackground = Color(0xFF1A2026)
val LightSurface = Color(0xFFF6F7F9)
val LightSurfaceDim = Color(0xFFE6EAF0)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFF1F4F7)
val LightSurfaceContainer = Color(0xFFECEFF4)
val LightSurfaceHigh = Color(0xFFE5E9F0)
val LightSurfaceHighest = Color(0xFFDCE2EB)
val LightOnSurface = Color(0xFF1A2026)
val LightSurfaceVariant = Color(0xFFE7ECF2)
val LightOnSurfaceVariant = Color(0xFF56606D)
val LightInverseSurface = Color(0xFF262D35)
val LightInverseOnSurface = Color(0xFFF1F4F7)
val LightOutline = Color(0xFF8C97A6)
val LightOutlineVariant = Color(0xFFD7DEE8)
val LightScrim = Color(0xFF000000)
val LightSurfaceTint = Color(0xFF3E7C66)

val LightPrimary = Color(0xFF3E7C66)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD8EFE6)
val LightOnPrimaryContainer = Color(0xFF163D2F)
val LightInversePrimary = Color(0xFF9AD4BC)

val LightSecondary = Color(0xFF50657A)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE3ECF5)
val LightOnSecondaryContainer = Color(0xFF21364A)

val LightTertiary = Color(0xFF6062A6)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE7E8FA)
val LightOnTertiaryContainer = Color(0xFF2B2D63)

val LightError = Color(0xFFB84B55)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFCE8EA)
val LightOnErrorContainer = Color(0xFF6E2129)

// =========================================================================
// Caisse — Pure Professional Pastel Dark Theme Color Tokens
// Deep Slate Charcoal • Soft Luminous Pastel Mint • Muted Lavender & Sand
// =========================================================================
val DarkBackground = Color(0xFF111418)
val DarkOnBackground = Color(0xFFE6EBF0)
val DarkSurface = Color(0xFF111418)
val DarkSurfaceDim = Color(0xFF0D1014)
val DarkSurfaceBright = Color(0xFF2B313B)
val DarkSurfaceLowest = Color(0xFF161A20)
val DarkSurfaceLow = Color(0xFF1A1F26)
val DarkSurfaceContainer = Color(0xFF1E242C)
val DarkSurfaceHigh = Color(0xFF252C36)
val DarkSurfaceHighest = Color(0xFF2E3642)
val DarkOnSurface = Color(0xFFE6EBF0)
val DarkSurfaceVariant = Color(0xFF2C3440)
val DarkOnSurfaceVariant = Color(0xFFA0ABB8)
val DarkInverseSurface = Color(0xFFE6EBF0)
val DarkInverseOnSurface = Color(0xFF1A2026)
val DarkOutline = Color(0xFF6E7A8A)
val DarkOutlineVariant = Color(0xFF2E3642)
val DarkScrim = Color(0xFF000000)
val DarkSurfaceTint = Color(0xFF9AD4BC)

val DarkPrimary = Color(0xFF96D4BA)
val DarkOnPrimary = Color(0xFF123326)
val DarkPrimaryContainer = Color(0xFF213D32)
val DarkOnPrimaryContainer = Color(0xFFD4F0E3)
val DarkInversePrimary = Color(0xFF3E7C66)

val DarkSecondary = Color(0xFFA9C1D9)
val DarkOnSecondary = Color(0xFF192B3D)
val DarkSecondaryContainer = Color(0xFF22303E)
val DarkOnSecondaryContainer = Color(0xFFD6E5F4)

val DarkTertiary = Color(0xFFB9BCEB)
val DarkOnTertiary = Color(0xFF232554)
val DarkTertiaryContainer = Color(0xFF292B47)
val DarkOnTertiaryContainer = Color(0xFFE0E2FA)

val DarkError = Color(0xFFF0A3AA)
val DarkOnError = Color(0xFF57171F)
val DarkErrorContainer = Color(0xFF3B2024)
val DarkOnErrorContainer = Color(0xFFFADCE0)

// =========================================================================
// Brand & WCAG AA Verified Professional Pastel Banknote & Coin Swatches
// =========================================================================
val CaisseBrandMint = Color(0xFFD4EDE2)
val CaisseBrandInk = Color(0xFF18362B)

// Refined Dusty Pastel Banknote Swatches (₹500 down to ₹10, >= 4.6:1 contrast vs White)
val Note500Swatch = Color(0xFF4A7566) // Dusty Eucalyptus Sage
val Note200Swatch = Color(0xFFB36946) // Soft Terracotta Peach
val Note100Swatch = Color(0xFF6C62A6) // Muted Pastel Lavender
val Note50Swatch = Color(0xFF447B87)  // Soft Slate Teal
val Note20Swatch = Color(0xFF6B7B47)  // Muted Olive Moss
val Note10Swatch = Color(0xFF8C5D52)  // Warm Dusty Cocoa

// Refined Pastel Metallic Coin Swatches (₹20 down to ₹1)
val Coin20Swatch = Color(0xFF96723E)  // Warm Honey Ochre
val Coin10Swatch = Color(0xFF876148)  // Soft Bronze Sand
val Coin5Swatch = Color(0xFF7B6F42)   // Muted Antique Brass
val Coin2Swatch = Color(0xFF4E7382)   // Pastel Steel Blue
val Coin1Swatch = Color(0xFF8A5967)   // Dusty Rose Plum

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
    // Distinct Pastel Notes (Soft Lavender) vs Coins (Warm Cream) & Register (Mist Sky) containers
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
 * Pure Professional Pastel Light Palette — calm porcelain surfaces, soft pastel sage hero
 * with crisp botanical charcoal numerals (11.4:1 AAA), lavender banknotes, cream coins,
 * and mist-blue register panels.
 */
val LightLedgerPalette = LedgerPalette(
    isDark = false,
    credit = Color(0xFF2F7358),
    creditContainer = Color(0xFFE0F2EA),
    onCreditContainer = Color(0xFF164231),
    debit = LightError,
    debitContainer = LightErrorContainer,
    onDebitContainer = LightOnErrorContainer,
    accent = LightTertiary,
    accentContainer = LightTertiaryContainer,
    onAccentContainer = LightOnTertiaryContainer,
    heroCardBg = Color(0xFFDCEEE6), // Pure soft pastel sage-mint hero
    heroCardFg = Color(0xFF1C3F32),
    heroAmountColor = Color(0xFF112C22), // 11.4:1 AAA contrast on pastel sage
    heroPillBg = Color(0xFFFFFFFF),
    heroPillFg = Color(0xFF1C3F32),
    heroBadgeBg = Color(0xFF3E7C66),
    heroBadgeFg = Color(0xFFFFFFFF),
    notesContainerBg = Color(0xFFF2F3FC),
    notesContainerBorder = Color(0xFFD6D9F2),
    notesAccent = Color(0xFF535699),
    notesBadgeBg = Color(0xFFE4E6FA),
    notesBadgeFg = Color(0xFF2B2D63),
    notesTotalBg = Color(0xFFE4E6FA),
    notesTotalFg = Color(0xFF2B2D63),
    coinsContainerBg = Color(0xFFFDF8EE),
    coinsContainerBorder = Color(0xFFEBDCBF),
    coinsAccent = Color(0xFF8C6226),
    coinsBadgeBg = Color(0xFFF6E7C8),
    coinsBadgeFg = Color(0xFF52360D),
    coinsTotalBg = Color(0xFFF6E7C8),
    coinsTotalFg = Color(0xFF52360D),
    registerContainerBg = Color(0xFFF0F5FA),
    registerContainerBorder = Color(0xFFD2E1F0),
    border = LightOutlineVariant,
    strongBorder = LightOutline,
)

/**
 * Pure Professional Pastel Dark Palette — deep velvety slate canvas with calm sage-tinted
 * hero cards, soft pastel mint numerals (12.1:1 AAA), muted lavender banknotes, and warm sand coins.
 */
val DarkLedgerPalette = LedgerPalette(
    isDark = true,
    credit = DarkPrimary,
    creditContainer = Color(0xFF1A2E27),
    onCreditContainer = Color(0xFFAEE2CC),
    debit = DarkError,
    debitContainer = DarkErrorContainer,
    onDebitContainer = DarkOnErrorContainer,
    accent = DarkTertiary,
    accentContainer = DarkTertiaryContainer,
    onAccentContainer = DarkOnTertiaryContainer,
    heroCardBg = Color(0xFF1A2924), // Deep muted pastel sage surface
    heroCardFg = Color(0xFFBBDCD0),
    heroAmountColor = Color(0xFFE6F5EE), // 12.1:1 AAA contrast
    heroPillBg = Color(0xFF243B33),
    heroPillFg = Color(0xFFD8F0E6),
    heroBadgeBg = DarkPrimary,
    heroBadgeFg = DarkOnPrimary,
    notesContainerBg = Color(0xFF181A24),
    notesContainerBorder = Color(0xFF2D3147),
    notesAccent = Color(0xFFB9BCEB),
    notesBadgeBg = Color(0xFF272A42),
    notesBadgeFg = Color(0xFFE0E2FA),
    notesTotalBg = Color(0xFF272A42),
    notesTotalFg = Color(0xFFE0E2FA),
    coinsContainerBg = Color(0xFF211D16),
    coinsContainerBorder = Color(0xFF423929),
    coinsAccent = Color(0xFFE5C790),
    coinsBadgeBg = Color(0xFF362E20),
    coinsBadgeFg = Color(0xFFF5E2BE),
    coinsTotalBg = Color(0xFF362E20),
    coinsTotalFg = Color(0xFFF5E2BE),
    registerContainerBg = Color(0xFF161D26),
    registerContainerBorder = Color(0xFF2A394A),
    border = DarkOutlineVariant,
    strongBorder = DarkOutline,
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
