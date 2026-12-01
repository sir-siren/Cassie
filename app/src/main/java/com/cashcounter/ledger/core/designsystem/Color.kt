package com.cashcounter.ledger.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Editorial Sport-Tech Light Palette: warm chalk canvas, deep ink typography,
// electric lemon hero accents, court violet banknote blocks, and signal coral highlights.
val LightBackground = Color(0xFFF5F3EA)
val LightOnBackground = Color(0xFF171719)
val LightSurface = Color(0xFFF5F3EA)
val LightSurfaceDim = Color(0xFFE6E2D5)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceLowest = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFEFECE0)
val LightSurfaceContainer = Color(0xFFE8E4D5)
val LightSurfaceHigh = Color(0xFFE0DBC9)
val LightSurfaceHighest = Color(0xFFD6D0BC)
val LightOnSurface = Color(0xFF171719)
val LightSurfaceVariant = Color(0xFFE8E4D5)
val LightOnSurfaceVariant = Color(0xFF55555D)
val LightInverseSurface = Color(0xFF171719)
val LightInverseOnSurface = Color(0xFFF5F3EA)
val LightOutline = Color(0xFF7B7A82)
val LightOutlineVariant = Color(0xFFD4CFC0)
val LightScrim = Color(0xFF000000)
val LightSurfaceTint = Color(0xFF171719)

val LightPrimary = Color(0xFF171719)
val LightOnPrimary = Color(0xFFF0E84A)
val LightPrimaryContainer = Color(0xFFF0E84A)
val LightOnPrimaryContainer = Color(0xFF171719)
val LightInversePrimary = Color(0xFFF0E84A)

val LightSecondary = Color(0xFF6D35D6)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFECE2FF)
val LightOnSecondaryContainer = Color(0xFF250F57)

val LightTertiary = Color(0xFFD93B22)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFE4DF)
val LightOnTertiaryContainer = Color(0xFF5E1408)

val LightError = Color(0xFFC92A2A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFE5E5)
val LightOnErrorContainer = Color(0xFF611010)

// Editorial Sport-Tech Dark Palette: deep charcoal court surfaces paired with electric lemon,
// luminous court violet, and signal coral for glare-free shift counting.
val DarkBackground = Color(0xFF111114)
val DarkOnBackground = Color(0xFFF5F3EA)
val DarkSurface = Color(0xFF111114)
val DarkSurfaceDim = Color(0xFF0B0B0D)
val DarkSurfaceBright = Color(0xFF2B2B34)
val DarkSurfaceLowest = Color(0xFF17171C)
val DarkSurfaceLow = Color(0xFF1D1D24)
val DarkSurfaceContainer = Color(0xFF24242D)
val DarkSurfaceHigh = Color(0xFF2C2C36)
val DarkSurfaceHighest = Color(0xFF353542)
val DarkOnSurface = Color(0xFFF5F3EA)
val DarkSurfaceVariant = Color(0xFF2B2B35)
val DarkOnSurfaceVariant = Color(0xFFA6A6B0)
val DarkInverseSurface = Color(0xFFF5F3EA)
val DarkInverseOnSurface = Color(0xFF171719)
val DarkOutline = Color(0xFF72727E)
val DarkOutlineVariant = Color(0xFF33333E)
val DarkScrim = Color(0xFF000000)
val DarkSurfaceTint = Color(0xFFF0E84A)

val DarkPrimary = Color(0xFFF0E84A)
val DarkOnPrimary = Color(0xFF141417)
val DarkPrimaryContainer = Color(0xFF2C2B14)
val DarkOnPrimaryContainer = Color(0xFFF6EF76)
val DarkInversePrimary = Color(0xFF171719)

val DarkSecondary = Color(0xFFB98EFF)
val DarkOnSecondary = Color(0xFF1D0C44)
val DarkSecondaryContainer = Color(0xFF281B45)
val DarkOnSecondaryContainer = Color(0xFFEDE4FF)

val DarkTertiary = Color(0xFFFF725C)
val DarkOnTertiary = Color(0xFF3D0C05)
val DarkTertiaryContainer = Color(0xFF421A14)
val DarkOnTertiaryContainer = Color(0xFFFFE3DE)

val DarkError = Color(0xFFFF8A80)
val DarkOnError = Color(0xFF5C0D0D)
val DarkErrorContainer = Color(0xFF461818)
val DarkOnErrorContainer = Color(0xFFFFE0DD)

// Brand badge accents (electric lemon on charcoal ink).
val CaisseBrandMint = Color(0xFFF0E84A)
val CaisseBrandInk = Color(0xFF171719)

// High-contrast denomination swatches (verified >= 4.5:1 against white text).
val Note500Swatch = Color(0xFF0E7C4D)
val Note200Swatch = Color(0xFFC84B1F)
val Note100Swatch = Color(0xFF6D35D6)
val Note50Swatch = Color(0xFF176B87)
val Note20Swatch = Color(0xFF567318)
val Note10Swatch = Color(0xFF8C463B)

val Coin20Swatch = Color(0xFF8E5E0D)
val Coin10Swatch = Color(0xFF844D2E)
val Coin5Swatch = Color(0xFF735E1E)
val Coin2Swatch = Color(0xFF366088)
val Coin1Swatch = Color(0xFF883960)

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
    credit = Color(0xFF0E7C4D),
    creditContainer = Color(0xFFD5F4E6),
    onCreditContainer = Color(0xFF063822),
    debit = Color(0xFFD93B22),
    debitContainer = Color(0xFFFFE4DF),
    onDebitContainer = Color(0xFF5E1408),
    accent = LightSecondary,
    accentContainer = LightSecondaryContainer,
    onAccentContainer = LightOnSecondaryContainer,
    heroCardBg = Color(0xFFF0E84A),
    heroCardFg = Color(0xFF2A2A2E),
    heroAmountColor = Color(0xFF141417),
    heroPillBg = Color(0xFFFFFFFF),
    heroPillFg = Color(0xFF171719),
    heroBadgeBg = Color(0xFF171719),
    heroBadgeFg = Color(0xFFF0E84A),
    notesContainerBg = Color(0xFFF2ECFF),
    notesContainerBorder = Color(0xFFD8C7FF),
    notesAccent = Color(0xFF6D35D6),
    notesBadgeBg = Color(0xFFE3D5FF),
    notesBadgeFg = Color(0xFF250F57),
    notesTotalBg = Color(0xFFE3D5FF),
    notesTotalFg = Color(0xFF250F57),
    coinsContainerBg = Color(0xFFFAF3DC),
    coinsContainerBorder = Color(0xFFE8D59B),
    coinsAccent = Color(0xFF8A5900),
    coinsBadgeBg = Color(0xFFF3E2AC),
    coinsBadgeFg = Color(0xFF3E2700),
    coinsTotalBg = Color(0xFFF3E2AC),
    coinsTotalFg = Color(0xFF3E2700),
    registerContainerBg = Color(0xFFFFF0ED),
    registerContainerBorder = Color(0xFFF6C6BC),
    border = LightOutlineVariant,
    strongBorder = LightOutline,
)

val DarkLedgerPalette = LedgerPalette(
    isDark = true,
    credit = Color(0xFF5AE4A4),
    creditContainer = Color(0xFF113526),
    onCreditContainer = Color(0xFFC8F9E2),
    debit = Color(0xFFFF725C),
    debitContainer = Color(0xFF421A14),
    onDebitContainer = Color(0xFFFFE3DE),
    accent = DarkSecondary,
    accentContainer = DarkSecondaryContainer,
    onAccentContainer = DarkOnSecondaryContainer,
    heroCardBg = Color(0xFF1B1B22),
    heroCardFg = Color(0xFFD8D6CC),
    heroAmountColor = Color(0xFFF0E84A),
    heroPillBg = Color(0xFF292933),
    heroPillFg = Color(0xFFF5F3EA),
    heroBadgeBg = Color(0xFFF0E84A),
    heroBadgeFg = Color(0xFF141417),
    notesContainerBg = Color(0xFF1A1529),
    notesContainerBorder = Color(0xFF3B2B63),
    notesAccent = Color(0xFFC29BFF),
    notesBadgeBg = Color(0xFF2A1F4A),
    notesBadgeFg = Color(0xFFEDE4FF),
    notesTotalBg = Color(0xFF2A1F4A),
    notesTotalFg = Color(0xFFEDE4FF),
    coinsContainerBg = Color(0xFF211D13),
    coinsContainerBorder = Color(0xFF4B3F22),
    coinsAccent = Color(0xFFF1DC7B),
    coinsBadgeBg = Color(0xFF38301B),
    coinsBadgeFg = Color(0xFFFFEDC2),
    coinsTotalBg = Color(0xFF38301B),
    coinsTotalFg = Color(0xFFFFEDC2),
    registerContainerBg = Color(0xFF251717),
    registerContainerBorder = Color(0xFF532B26),
    border = DarkOutlineVariant,
    strongBorder = DarkOutline,
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }
