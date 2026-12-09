@file:OptIn(ExperimentalTextApi::class)

package com.cashcounter.ledger.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R

// Locally bundled official Google Sans Flex variable font (.ttf).
// Standard UI text uses normal width (100) with true variable weights.
val GoogleSansFlex = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800)),
    ),
)

// Exact Google Sans Flex variable settings for ALL numbers across Dark & Light themes:
// Slant = 0, Width = 64, Weight = 500, Grad = 100, Rond = 0.
private val GoogleSansFlexNumericVariation = FontVariation.Settings(
    FontVariation.slant(0f),
    FontVariation.width(64f),
    FontVariation.weight(500),
    FontVariation.grade(100),
    FontVariation.Setting("ROND", 0f),
)

// Register all standard FontWeight slots to the exact numeric variation so no call site
// triggers Android faux-bold synthesis or reverts to default width.
val GoogleSansFlexNumeric: FontFamily = FontFamily(
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Thin, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.ExtraLight, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Light, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Normal, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Medium, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.SemiBold, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Bold, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.ExtraBold, variationSettings = GoogleSansFlexNumericVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Black, variationSettings = GoogleSansFlexNumericVariation),
)

// Exact Google Sans Flex variable settings for top screen headers ("Counter", "Calculator", "History", "Settings"):
// Slant = 0, Width = 64, Weight = 400, Grad = 100, Rond = 0.
private val GoogleSansFlexHeaderVariation = FontVariation.Settings(
    FontVariation.slant(0f),
    FontVariation.width(64f),
    FontVariation.weight(400),
    FontVariation.grade(100),
    FontVariation.Setting("ROND", 0f),
)

val GoogleSansFlexHeader: FontFamily = FontFamily(
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Normal, variationSettings = GoogleSansFlexHeaderVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Medium, variationSettings = GoogleSansFlexHeaderVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.SemiBold, variationSettings = GoogleSansFlexHeaderVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.Bold, variationSettings = GoogleSansFlexHeaderVariation),
    Font(resId = R.font.google_sans_flex, weight = FontWeight.ExtraBold, variationSettings = GoogleSansFlexHeaderVariation),
)

val GoogleSansFlexDisplay: FontFamily = GoogleSansFlex
val GoogleSansFlexBody: FontFamily = GoogleSansFlex

private val NumericTokenRegex = Regex("""(?:[₹+\-−±]\s?)?\d[\d,.:]*(?:%|B\b)?""")

private val NumericSpanStyle = SpanStyle(
    fontFamily = GoogleSansFlexNumeric,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
)

/**
 * Applies [GoogleSansFlexNumeric] (slnt=0, wdth=64, wght=500, GRAD=100, ROND=0) with tabular
 * numerals to every numeric token inside mixed label+number strings, while keeping surrounding
 * prose in the standard font family.
 */
fun styledNumericText(text: String): AnnotatedString {
    if (!text.any { it in '0'..'9' }) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        NumericTokenRegex.findAll(text).forEach { match ->
            addStyle(
                style = NumericSpanStyle,
                start = match.range.first,
                end = match.range.last + 1,
            )
        }
    }
}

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

@Immutable
data class ExpressiveTypography(
    val screenHeader: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexHeader,
        fontWeight = FontWeight.Normal,
        fontSize = 35.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
    ),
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
    val numericDisplay: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Medium,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    val numericHero: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    val numericHeadline: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Medium,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    val numericTitle: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    val numericBody: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
    val numericLabel: TextStyle = TextStyle(
        fontFamily = GoogleSansFlexNumeric,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    ),
)

val DefaultExpressiveTypography = ExpressiveTypography()

val LocalExpressiveTypography = staticCompositionLocalOf { DefaultExpressiveTypography }
