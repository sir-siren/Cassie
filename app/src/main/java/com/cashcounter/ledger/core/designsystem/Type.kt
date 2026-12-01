package com.cashcounter.ledger.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R

/**
 * Unified Google Sans Flex Font Family — used exclusively across the entire app.
 * Declaring only the base Regular resource allows Android/Compose FontSynthesis to render
 * true crisp Bold and ExtraBold weights across all headings, totals, badges, and buttons.
 */
val GoogleSansFlex = FontFamily(
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Normal),
)

val GoogleSansFlexDisplay: FontFamily = GoogleSansFlex
val GoogleSansFlexBody: FontFamily = GoogleSansFlex
val GoogleSansFlexNumeric: FontFamily = GoogleSansFlex

/**
 * Material 3 Baseline 15-Token Typography powered exclusively by Google Sans Flex.
 */
val LedgerTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 57.sp,
        lineHeight = 62.sp,
        letterSpacing = (-1.0).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.75).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp,
    ),
)

/**
 * Material 3 Expressive Typography Tokens + Tabular Numeric Scale,
 * 100% powered by Google Sans Flex.
 */
@Immutable
data class ExpressiveTypography(
    val editorialBrand: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    val editorialHeadline: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.5).sp,
    ),
    val editorialHeadlineItalic: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.3).sp,
    ),
    val editorialSubtitleItalic: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    val displayLargeEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 57.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.25).sp,
    ),
    val displayMediumEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 46.sp,
        lineHeight = 50.sp,
        letterSpacing = (-1.0).sp,
    ),
    val displaySmallEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.8).sp,
    ),
    val headlineLargeEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.7).sp,
    ),
    val headlineMediumEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 29.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.55).sp,
    ),
    val headlineSmallEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.45).sp,
    ),
    val titleLargeEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
    ),
    val titleMediumEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ),
    val titleSmallEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    val bodyLargeEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    val bodyMediumEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    val bodySmallEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp,
    ),
    val labelLargeEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
    ),
    val labelMediumEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp,
    ),
    val labelSmallEmphasized: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexBody,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp,
    ),
    // Bold Oversized Tabular Numeric Scale (zero-jitter live counters & calculator)
    val numericDisplay: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    ),
    val numericHero: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum",
    ),
    val numericHeadline: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    ),
    val numericTitle: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    val numericBody: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum",
    ),
)

val DefaultExpressiveTypography = ExpressiveTypography()

val LocalExpressiveTypography = staticCompositionLocalOf { DefaultExpressiveTypography }
