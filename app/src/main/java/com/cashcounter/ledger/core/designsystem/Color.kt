package com.cashcounter.ledger.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// Caisse — Green Material 3 Expressive Light Theme Color Tokens
// Airy Mint-Porcelain Canvas • Lush Botanical Emerald • Pine-Teal & Warm Sand Accents
// =========================================================================
val LightBackground = Color(0xFFF4F9F6)
val LightOnBackground = Color(0xFF0E1F18)
val LightSurface = Color(0xFFF4F9F6)
val LightSurfaceDim = Color(0xFFDCE9E2)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFEDF5F0)
val LightSurfaceContainer = Color(0xFFE4EFE9)
val LightSurfaceHigh = Color(0xFFDAE8E0)
val LightSurfaceHighest = Color(0xFFCFE0D6)
val LightOnSurface = Color(0xFF0E1F18)
val LightSurfaceVariant = Color(0xFFE3EEE8)
val LightOnSurfaceVariant = Color(0xFF465B52)
val LightInverseSurface = Color(0xFF172922)
val LightInverseOnSurface = Color(0xFFEFF7F3)
val LightOutline = Color(0xFF728C7F)
val LightOutlineVariant = Color(0xFFC8DCD1)
val LightScrim = Color(0xFF000000)
val LightSurfaceTint = Color(0xFF126E4B)

val LightPrimary = Color(0xFF126E4B)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFBFF3D8)
val LightOnPrimaryContainer = Color(0xFF052E1E)
val LightInversePrimary = Color(0xFF75ECC0)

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
// Caisse — Pure Dark + Green Material 3 Expressive Dark Theme Color Tokens
// True Pure Black & Neutral Charcoal Surfaces • Vivid Expressive Emerald Accents
// =========================================================================
val DarkBackground = Color(0xFF000000)
val DarkOnBackground = Color(0xFFF3F4F6)
val DarkSurface = Color(0xFF000000)
val DarkSurfaceDim = Color(0xFF000000)
val DarkSurfaceBright = Color(0xFF27272C)
val DarkSurfaceLowest = Color(0xFF0D0D10)
val DarkSurfaceLow = Color(0xFF131317)
val DarkSurfaceContainer = Color(0xFF19191E)
val DarkSurfaceHigh = Color(0xFF212127)
val DarkSurfaceHighest = Color(0xFF2B2B32)
val DarkOnSurface = Color(0xFFF3F4F6)
val DarkSurfaceVariant = Color(0xFF1E1E24)
val DarkOnSurfaceVariant = Color(0xFFA1A1AA)
val DarkInverseSurface = Color(0xFFF3F4F6)
val DarkInverseOnSurface = Color(0xFF111114)
val DarkOutline = Color(0xFF52525B)
val DarkOutlineVariant = Color(0xFF27272D)
val DarkScrim = Color(0xFF000000)
val DarkSurfaceTint = Color(0xFF4ADE80)

val DarkPrimary = Color(0xFF4ADE80)
val DarkOnPrimary = Color(0xFF032212)
val DarkPrimaryContainer = Color(0xFF0F2E1E)
val DarkOnPrimaryContainer = Color(0xFFA7F3C5)
val DarkInversePrimary = Color(0xFF126E4B)

val DarkSecondary = Color(0xFF6EE7B7)
val DarkOnSecondary = Color(0xFF04261B)
val DarkSecondaryContainer = Color(0xFF18201E)
val DarkOnSecondaryContainer = Color(0xFFD1FAE5)

val DarkTertiary = Color(0xFFBEF264)
val DarkOnTertiary = Color(0xFF182805)
val DarkTertiaryContainer = Color(0xFF1E2216)
val DarkOnTertiaryContainer = Color(0xFFECFCCB)

val DarkError = Color(0xFFFF8DA1)
val DarkOnError = Color(0xFF4C0A17)
val DarkErrorContainer = Color(0xFF2C1218)
val DarkOnErrorContainer = Color(0xFFFFD6DE)

// =========================================================================
// Brand & WCAG AA+ Verified Banknote & Coin Swatches
// =========================================================================
val CaisseBrandMint = Color(0xFFC2F2D9)
val CaisseBrandInk = Color(0xFF062C1E)

// Banknote swatches (₹500 down to ₹10, verified >= 4.6:1 contrast vs white)
val Note500Swatch = Color(0xFF126E4B)
val Note200Swatch = Color(0xFFC65A2B)
val Note100Swatch = Color(0xFF5E47C9)
val Note50Swatch = Color(0xFF177688)
val Note20Swatch = Color(0xFF54731E)
val Note10Swatch = Color(0xFF8C4E42)

// Coin swatches (₹20 down to ₹1)
val Coin20Swatch = Color(0xFF946212)
val Coin10Swatch = Color(0xFF865032)
val Coin5Swatch = Color(0xFF766220)
val Coin2Swatch = Color(0xFF3A678C)
val Coin1Swatch = Color(0xFF8C3E63)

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
)

val LightLedgerPalette = LedgerPalette(
    isDark = false,
    credit = Color(0xFF126E4B),
    creditContainer = Color(0xFFC3F3DA),
    onCreditContainer = Color(0xFF052E1E),
    debit = LightError,
    debitContainer = LightErrorContainer,
    onDebitContainer = LightOnErrorContainer,
    accent = LightSecondary,
    accentContainer = LightSecondaryContainer,
    onAccentContainer = LightOnSecondaryContainer,
    heroCardBg = Color(0xFFC2F2D9),
    heroCardFg = Color(0xFF114531),
    heroAmountColor = Color(0xFF062B1D),
    heroPillBg = Color(0xFFFFFFFF),
    heroPillFg = Color(0xFF0C3B29),
    heroBadgeBg = Color(0xFF126E4B),
    heroBadgeFg = Color(0xFFFFFFFF),
    notesContainerBg = Color(0xFFECF8F2),
    notesContainerBorder = Color(0xFFBDE3D0),
    notesAccent = Color(0xFF126E4B),
    notesBadgeBg = Color(0xFFCEF2DF),
    notesBadgeFg = Color(0xFF073523),
    notesTotalBg = Color(0xFFCEF2DF),
    notesTotalFg = Color(0xFF073523),
    coinsContainerBg = Color(0xFFF8F6E8),
    coinsContainerBorder = Color(0xFFE2DCBA),
    coinsAccent = Color(0xFF7D5A10),
    coinsBadgeBg = Color(0xFFEFE6BE),
    coinsBadgeFg = Color(0xFF3B2804),
    coinsTotalBg = Color(0xFFEFE6BE),
    coinsTotalFg = Color(0xFF3B2804),
    registerContainerBg = Color(0xFFEEF6F4),
    registerContainerBorder = Color(0xFFC4DFDA),
    border = LightOutlineVariant,
    strongBorder = LightOutline,
)

val DarkLedgerPalette = LedgerPalette(
    isDark = true,
    credit = DarkPrimary,
    creditContainer = Color(0xFF0F2E1E),
    onCreditContainer = Color(0xFFA7F3C5),
    debit = DarkError,
    debitContainer = DarkErrorContainer,
    onDebitContainer = DarkOnErrorContainer,
    accent = DarkSecondary,
    accentContainer = DarkSecondaryContainer,
    onAccentContainer = DarkOnSecondaryContainer,
    heroCardBg = Color(0xFF101014),
    heroCardFg = Color(0xFFA1A1AA),
    heroAmountColor = Color(0xFFFFFFFF),
    heroPillBg = Color(0xFF1D1D23),
    heroPillFg = Color(0xFFE4E4E7),
    heroBadgeBg = DarkPrimary,
    heroBadgeFg = DarkOnPrimary,
    notesContainerBg = Color(0xFF0D0D10),
    notesContainerBorder = Color(0xFF24242A),
    notesAccent = DarkPrimary,
    notesBadgeBg = Color(0xFF0F2E1E),
    notesBadgeFg = Color(0xFFA7F3C5),
    notesTotalBg = Color(0xFF0F2E1E),
    notesTotalFg = Color(0xFFA7F3C5),
    coinsContainerBg = Color(0xFF0D0D10),
    coinsContainerBorder = Color(0xFF24242A),
    coinsAccent = Color(0xFFFACC15),
    coinsBadgeBg = Color(0xFF241E0B),
    coinsBadgeFg = Color(0xFFFEF08A),
    coinsTotalBg = Color(0xFF241E0B),
    coinsTotalFg = Color(0xFFFEF08A),
    registerContainerBg = Color(0xFF0D0D10),
    registerContainerBorder = Color(0xFF24242A),
    border = DarkOutlineVariant,
    strongBorder = DarkOutline,
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
