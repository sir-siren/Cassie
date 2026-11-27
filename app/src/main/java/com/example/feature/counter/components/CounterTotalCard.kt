package com.example.feature.counter.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.ExpressiveCookieBadge
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.designsystem.GoogleSansFlexNumeric
import com.example.core.model.TillVarianceStatus
import com.example.core.ui.AutoSizeAmountText
import com.example.feature.counter.CashCounterUiState
import java.math.BigInteger

private val BIG_THOUSAND = BigInteger.valueOf(1_000L)

/**
 * Live Cash Register Hero Card:
 * - Zero truncation: auto-sizing typography with multi-line fallback for arbitrary-precision totals.
 * - Adaptive Pieces Badge: scalloped burst for 0..999 pieces, adaptive pill for 1,000+.
 * - Built-in Till Reconciliation (Expected vs. Actual variance check).
 */
@Composable
fun CounterTotalCard(
    state: CashCounterUiState,
    isExpanded: Boolean,
    showTargetInput: Boolean,
    onToggleTargetInput: () -> Unit,
    onExpectedChange: (String) -> Unit,
    onClearExpected: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactTypingMode: Boolean = false,
    onExpectedFocusChanged: (Boolean) -> Unit = {},
    onDismissKeyboard: () -> Unit = {},
) {
    val palette = ExpressiveTheme.palette
    val glowColor = palette.heroGlow

    if (isCompactTypingMode) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("counter_compact_total_bar"),
            shape = ExpressiveTheme.shapes.large,
            color = palette.heroCardBg,
            shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level1,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeAmountText(
                        text = state.formattedGrandTotal,
                        color = palette.heroAmountColor,
                        maxFontSize = 22.sp,
                        minFontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        style = ExpressiveTheme.typography.numericHeadline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("counter_grand_total_text"),
                    )
                    val subtitleLine = when (state.varianceStatus) {
                        TillVarianceStatus.EXACT_MATCH -> "${state.formattedTotalPieces} pcs • Exact Match"
                        TillVarianceStatus.EXCESS -> "${state.formattedTotalPieces} pcs • Excess ${state.formattedVariance}"
                        TillVarianceStatus.SHORTAGE -> "${state.formattedTotalPieces} pcs • Shortage ${state.formattedVariance}"
                        TillVarianceStatus.NONE -> "${state.formattedTotalPieces} pcs • ${state.amountInWords}"
                    }
                    Text(
                        text = subtitleLine,
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = palette.heroCardFg.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    onClick = onDismissKeyboard,
                    shape = ExpressiveTheme.shapes.full,
                    color = palette.heroBadgeBg,
                    contentColor = palette.heroBadgeFg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("counter_hide_keyboard_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardHide,
                            contentDescription = "Hide keyboard",
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Done",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveTheme.shapes.asymmetricHero,
        color = palette.heroCardBg,
        shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level2,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val center = Offset(size.width * 0.90f, size.height * 0.16f)
                    val radius = size.width * 0.65f
                    val brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = center,
                        radius = radius,
                    )
                    onDrawBehind {
                        drawCircle(brush = brush, radius = radius, center = center)
                    }
                }
                .padding(horizontal = 20.dp, vertical = if (isExpanded) 20.dp else 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = ExpressiveTheme.shapes.full,
                        color = palette.heroPillBg,
                    ) {
                        Text(
                            text = "LIVE CASH REGISTER",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = palette.heroPillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AutoSizeAmountText(
                        text = state.formattedGrandTotal,
                        color = palette.heroAmountColor,
                        maxFontSize = if (isExpanded) 44.sp else 36.sp,
                        minFontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        style = ExpressiveTheme.typography.numericHero,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("counter_grand_total_text"),
                    )
                }

                AdaptiveNotesBadge(
                    totalPieces = state.totalPieces,
                    formattedTotalPieces = state.formattedTotalPieces,
                    isExpanded = isExpanded,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.amountInWords,
                style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                ),
                color = palette.heroCardFg.copy(alpha = 0.92f),
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("counter_amount_words"),
            )

            // Quick Utility Strip: Till Target Reconciliation toggle
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onToggleTargetInput,
                    shape = ExpressiveTheme.shapes.full,
                    color = if (showTargetInput) palette.heroBadgeBg else palette.heroPillBg,
                    contentColor = if (showTargetInput) palette.heroBadgeFg else palette.heroPillFg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("counter_reconcile_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (state.expectedAmount != null) {
                                "Target ${state.formattedExpectedAmount}"
                            } else {
                                "Expected Cash"
                            },
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Expandable Expected Cash Input + Live Variance Banner
            AnimatedVisibility(
                visible = showTargetInput,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = ExpressiveTheme.shapes.large,
                        color = palette.heroCardFg.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Expected ₹",
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                color = palette.heroCardFg.copy(alpha = 0.90f),
                            )
                            BasicTextField(
                                value = state.expectedAmountText,
                                onValueChange = onExpectedChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onDismissKeyboard() },
                                ),
                                textStyle = TextStyle(
                                    fontFamily = GoogleSansFlexNumeric,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    fontFeatureSettings = "tnum",
                                    color = palette.heroAmountColor,
                                ),
                                cursorBrush = SolidColor(palette.heroAmountColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { onExpectedFocusChanged(it.isFocused) }
                                    .testTag("counter_expected_input"),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (state.expectedAmountText.isEmpty()) {
                                            Text(
                                                text = "Enter POS / target total",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.heroCardFg.copy(alpha = 0.58f),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                            if (state.expectedAmountText.isNotEmpty()) {
                                Surface(
                                    onClick = onClearExpected,
                                    shape = ExpressiveTheme.shapes.full,
                                    color = palette.heroCardFg.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("counter_expected_clear"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear expected target",
                                            tint = palette.heroAmountColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.varianceStatus != TillVarianceStatus.NONE) {
                        val (statusBg, statusFg, statusIcon, statusHeadline) = when (state.varianceStatus) {
                            TillVarianceStatus.EXACT_MATCH -> Quad(
                                palette.heroBadgeBg,
                                palette.heroBadgeFg,
                                Icons.Filled.CheckCircle,
                                "Exact Match — Till Balanced",
                            )
                            TillVarianceStatus.EXCESS -> Quad(
                                palette.creditContainer,
                                palette.onCreditContainer,
                                Icons.AutoMirrored.Filled.TrendingUp,
                                "Excess ${state.formattedVariance}",
                            )
                            TillVarianceStatus.SHORTAGE -> Quad(
                                palette.debitContainer,
                                palette.onDebitContainer,
                                Icons.AutoMirrored.Filled.TrendingDown,
                                "Shortage ${state.formattedVariance}",
                            )
                            TillVarianceStatus.NONE -> Quad(
                                palette.heroPillBg,
                                palette.heroPillFg,
                                Icons.Filled.Flag,
                                "",
                            )
                        }
                        Surface(
                            shape = ExpressiveTheme.shapes.medium,
                            color = statusBg,
                            contentColor = statusFg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {}
                                .testTag("counter_variance_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = state.varianceStatus.label,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = statusHeadline,
                                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun AdaptiveNotesBadge(
    totalPieces: BigInteger,
    formattedTotalPieces: String,
    isExpanded: Boolean,
) {
    val palette = ExpressiveTheme.palette
    val isHighCount = totalPieces >= BIG_THOUSAND

    if (!isHighCount) {
        ExpressiveCookieBadge(
            containerColor = palette.heroBadgeBg,
            shape = ExpressiveTheme.shapes.sunny10,
            modifier = Modifier
                .size(if (isExpanded) 80.dp else 72.dp)
                .testTag("counter_notes_badge"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 6.dp),
            ) {
                AutoSizeAmountText(
                    text = formattedTotalPieces,
                    color = palette.heroBadgeFg,
                    maxFontSize = if (isExpanded) 21.sp else 19.sp,
                    minFontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("counter_notes_count_text"),
                )
                Text(
                    text = "PIECES",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    fontSize = 9.sp,
                    color = palette.heroBadgeFg.copy(alpha = 0.88f),
                )
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.heroBadgeBg,
            modifier = Modifier
                .defaultMinSize(minWidth = 84.dp, minHeight = 58.dp)
                .widthIn(max = 148.dp)
                .testTag("counter_notes_badge"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AutoSizeAmountText(
                    text = formattedTotalPieces,
                    color = palette.heroBadgeFg,
                    maxFontSize = 18.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("counter_notes_count_text"),
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "PIECES",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    fontSize = 9.sp,
                    color = palette.heroBadgeFg.copy(alpha = 0.88f),
                )
            }
        }
    }
}
