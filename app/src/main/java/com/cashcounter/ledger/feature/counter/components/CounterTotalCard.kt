package com.cashcounter.ledger.feature.counter.components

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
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
import androidx.compose.ui.focus.onFocusChanged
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
import com.cashcounter.ledger.core.designsystem.CaisseToggle
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.feature.counter.CashCounterUiState

/**
 * Sleek, High-Clarity Ergonomic Live Register Hero Banner:
 * - Pure solid pastel surfaces with crisp 8dp geometry.
 * - Shows Grand Total, Pieces Counter, Amount in Words, Opening Float / Net Shift Sales,
 *   and Till Target Reconciliation at a glance.
 */
@Composable
fun CounterTotalCard(
    state: CashCounterUiState,
    isExpanded: Boolean,
    showTargetInput: Boolean,
    showFloatInput: Boolean,
    onToggleTargetInput: () -> Unit,
    onExpectedChange: (String) -> Unit,
    onClearExpected: () -> Unit,
    onToggleFloatInput: () -> Unit,
    onOpeningFloatChange: (String) -> Unit,
    onDeductFloatChange: (Boolean) -> Unit,
    onClearOpeningFloat: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactTypingMode: Boolean = false,
    onExpectedFocusChanged: (Boolean) -> Unit = {},
    onFloatFocusChanged: (Boolean) -> Unit = {},
    onDismissKeyboard: () -> Unit = {},
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val heroBorder = BorderStroke(1.dp, cs.primary.copy(alpha = if (palette.isDark) 0.28f else 0.20f))

    if (isCompactTypingMode) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("counter_compact_total_bar"),
            shape = ExpressiveTheme.shapes.large,
            color = palette.heroCardBg,
            border = heroBorder,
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
                    val subtitleLine = when {
                        state.varianceStatus == TillVarianceStatus.EXACT_MATCH -> "${state.formattedTotalPieces} pcs • Exact Match"
                        state.varianceStatus == TillVarianceStatus.EXCESS -> "${state.formattedTotalPieces} pcs • Excess ${state.formattedVariance}"
                        state.varianceStatus == TillVarianceStatus.SHORTAGE -> "${state.formattedTotalPieces} pcs • Shortage ${state.formattedVariance}"
                        state.netSalesTotal != null -> "${state.formattedTotalPieces} pcs • Net Sales ${state.formattedNetSalesTotal}"
                        else -> "${state.formattedTotalPieces} pcs • ${state.amountInWords}"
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
        border = heroBorder,
        shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = if (isExpanded) 18.dp else 12.dp),
        ) {
            // Top bar: LIVE REGISTER eyebrow + Float chip + Expected Cash chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "LIVE REGISTER",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = palette.heroCardFg.copy(alpha = 0.78f),
                    maxLines = 1,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val floatActive = showFloatInput || (state.deductOpeningFloat && state.openingFloat != null)
                    Surface(
                        onClick = onToggleFloatInput,
                        shape = RoundedCornerShape(8.dp),
                        color = if (floatActive) palette.heroBadgeBg else palette.heroPillBg,
                        contentColor = if (floatActive) palette.heroBadgeFg else palette.heroPillFg,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .testTag("counter_float_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (state.openingFloat != null && state.deductOpeningFloat) {
                                    "Float"
                                } else {
                                    "Float"
                                },
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleTargetInput,
                        shape = RoundedCornerShape(8.dp),
                        color = if (showTargetInput || state.expectedAmount != null) palette.heroBadgeBg else palette.heroPillBg,
                        contentColor = if (showTargetInput || state.expectedAmount != null) palette.heroBadgeFg else palette.heroPillFg,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .testTag("counter_reconcile_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (state.expectedAmount != null) {
                                    "Target ${state.formattedExpectedAmount}"
                                } else {
                                    "Expected Cash"
                                },
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main Hero Row: Auto-Sizing Grand Total + Adaptive Pieces Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AutoSizeAmountText(
                    text = state.formattedGrandTotal,
                    color = palette.heroAmountColor,
                    maxFontSize = if (isExpanded) 42.sp else 34.sp,
                    minFontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    style = ExpressiveTheme.typography.numericHero,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("counter_grand_total_text"),
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.heroBadgeBg,
                    modifier = Modifier
                        .widthIn(min = 66.dp, max = 136.dp)
                        .testTag("counter_notes_badge"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AutoSizeAmountText(
                            text = state.formattedTotalPieces,
                            color = palette.heroBadgeFg,
                            maxFontSize = 17.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("counter_notes_count_text"),
                        )
                        Text(
                            text = "PCS",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            fontSize = 9.sp,
                            color = palette.heroBadgeFg.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = state.amountInWords,
                style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                ),
                color = palette.heroCardFg.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("counter_amount_words"),
            )

            // Live Net Shift Sales Strip when Opening Float deduction is enabled
            if (state.deductOpeningFloat && state.openingFloat != null && state.netSalesTotal != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val isNegative = state.netSalesTotal.signum() < 0
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isNegative) palette.debitContainer else palette.creditContainer,
                    contentColor = if (isNegative) palette.onDebitContainer else palette.onCreditContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = (if (isNegative) palette.debit else palette.credit).copy(alpha = 0.30f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("counter_net_sales_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Net Shift Sales (−${state.formattedOpeningFloat})",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = state.formattedNetSalesTotal,
                            style = ExpressiveTheme.typography.numericBody.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Expandable Opening Float Panel
            AnimatedVisibility(
                visible = showFloatInput,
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
                        shape = RoundedCornerShape(8.dp),
                        color = palette.heroCardFg.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.26f)),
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
                                text = "Float ₹",
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                color = palette.heroCardFg.copy(alpha = 0.90f),
                            )
                            BasicTextField(
                                value = state.openingFloatText,
                                onValueChange = onOpeningFloatChange,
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
                                    .onFocusChanged { onFloatFocusChanged(it.isFocused) }
                                    .testTag("counter_float_input"),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (state.openingFloatText.isEmpty()) {
                                            Text(
                                                text = "Opening till float (e.g. 5000)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.heroCardFg.copy(alpha = 0.58f),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                            if (state.openingFloatText.isNotEmpty()) {
                                Surface(
                                    onClick = onClearOpeningFloat,
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.heroCardFg.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("counter_float_clear"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear opening float",
                                            tint = palette.heroAmountColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Deduct float for Net Sales",
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                color = palette.heroAmountColor,
                            )
                            Text(
                                text = "Shows physical total minus opening cash",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.heroCardFg.copy(alpha = 0.78f),
                            )
                        }
                        CaisseToggle(
                            checked = state.deductOpeningFloat,
                            onCheckedChange = onDeductFloatChange,
                            enabled = state.openingFloat != null,
                            modifier = Modifier.testTag("counter_deduct_float_toggle"),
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
