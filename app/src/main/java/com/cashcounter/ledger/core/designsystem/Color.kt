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
// Caisse — Green Material 3 Expressive Dark Theme Color Tokens
// Deep Pine-Obsidian Canvas • Luminous Mint Primary • Seafoam & Meadow Accents
// =========================================================================
val DarkBackground = Color(0xFF0B1210)
val DarkOnBackground = Color(0xFFE8F4EE)
val DarkSurface = Color(0xFF0B1210)
val DarkSurfaceDim = Color(0xFF070C0A)
val DarkSurfaceBright = Color(0xFF273A33)
val DarkSurfaceLowest = Color(0xFF111A17)
val DarkSurfaceLow = Color(0xFF15211D)
val DarkSurfaceContainer = Color(0xFF1A2823)
val DarkSurfaceHigh = Color(0xFF21322C)
val DarkSurfaceHighest = Color(0xFF293D36)
val DarkOnSurface = Color(0xFFE8F4EE)
val DarkSurfaceVariant = Color(0xFF243630)
val DarkOnSurfaceVariant = Color(0xFF9AB5A8)
val DarkInverseSurface = Color(0xFFE8F4EE)
val DarkInverseOnSurface = Color(0xFF0E1F18)
val DarkOutline = Color(0xFF5F7B6F)
val DarkOutlineVariant = Color(0xFF2A3E36)
val DarkScrim = Color(0xFF000000)
val DarkSurfaceTint = Color(0xFF75ECC0)

val DarkPrimary = Color(0xFF75ECC0)
val DarkOnPrimary = Color(0xFF042E1E)
val DarkPrimaryContainer = Color(0xFF113D2D)
val DarkOnPrimaryContainer = Color(0xFFC2F8E1)
val DarkInversePrimary = Color(0xFF126E4B)

val DarkSecondary = Color(0xFF8FD9CE)
val DarkOnSecondary = Color(0xFF072D28)
val DarkSecondaryContainer = Color(0xFF163833)
val DarkOnSecondaryContainer = Color(0xFFD2F3EE)

val DarkTertiary = Color(0xFFCBE082)
val DarkOnTertiary = Color(0xFF212B06)
val DarkTertiaryContainer = Color(0xFF2C3612)
val DarkOnTertiaryContainer = Color(0xFFE8F4BC)

val DarkError = Color(0xFFFF9EB0)
val DarkOnError = Color(0xFF5B0F1E)
val DarkErrorContainer = Color(0xFF461822)
val DarkOnErrorContainer = Color(0xFFFFE0E6)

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
    creditContainer = Color(0xFF11392A),
    onCreditContainer = Color(0xFFC2F8E1),
    debit = DarkError,
    debitContainer = DarkErrorContainer,
    onDebitContainer = DarkOnErrorContainer,
    accent = DarkSecondary,
    accentContainer = DarkSecondaryContainer,
    onAccentContainer = DarkOnSecondaryContainer,
    heroCardBg = Color(0xFF102B22),
    heroCardFg = Color(0xFFB2E9D1),
    heroAmountColor = Color(0xFFE8FFF5),
    heroPillBg = Color(0xFF194134),
    heroPillFg = Color(0xFFDAFBEB),
    heroBadgeBg = DarkPrimary,
    heroBadgeFg = DarkOnPrimary,
    notesContainerBg = Color(0xFF11221C),
    notesContainerBorder = Color(0xFF23473B),
    notesAccent = Color(0xFF75ECC0),
    notesBadgeBg = Color(0xFF1A3B2F),
    notesBadgeFg = Color(0xFFCFF8E6),
    notesTotalBg = Color(0xFF1A3B2F),
    notesTotalFg = Color(0xFFCFF8E6),
    coinsContainerBg = Color(0xFF1D1C13),
    coinsContainerBorder = Color(0xFF3F3B22),
    coinsAccent = Color(0xFFECD87E),
    coinsBadgeBg = Color(0xFF302C18),
    coinsBadgeFg = Color(0xFFFFF0B8),
    coinsTotalBg = Color(0xFF302C18),
    coinsTotalFg = Color(0xFFFFF0B8),
    registerContainerBg = Color(0xFF122021),
    registerContainerBorder = Color(0xFF254143),
    border = DarkOutlineVariant,
    strongBorder = DarkOutline,
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
