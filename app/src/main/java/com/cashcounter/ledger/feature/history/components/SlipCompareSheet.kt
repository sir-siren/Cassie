package com.cashcounter.ledger.feature.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.denominationAccentColor
import com.cashcounter.ledger.domain.history.SlipDiffEngine
import java.math.BigInteger

private val SheetShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
private val CardShape = RoundedCornerShape(10.dp)
private val PillShape = RoundedCornerShape(4.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlipCompareSheet(
    base: CashCountRecord,
    target: CashCountRecord,
    wordsLanguage: WordsLanguage,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val diff = remember(base.id, target.id, base.counts, target.counts) {
        SlipDiffEngine.compare(base, target)
    }
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val currency = Currencies.byCode(target.currencyCode)
    val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping

    RegisterBackdropBlurEffect()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        shape = SheetShape,
    ) {
        ApplyWindowBlurBehind()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("slip_compare_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = CaisseIcons.CompareArrows,
                    contentDescription = null,
                    tint = if (palette.isDark) cs.primary else palette.accent,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Slip Comparison",
                        style = ExpressiveTheme.typography.editorialHeadline,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Spotting exact note, coin, and settlement differences",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            // Side-by-side header cards (Base vs Target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompareSlipHeaderCard(
                    badge = "BASE SLIP",
                    record = base,
                    wordsLanguage = wordsLanguage,
                    modifier = Modifier.weight(1f),
                )
                CompareSlipHeaderCard(
                    badge = "TARGET SLIP",
                    record = target,
                    wordsLanguage = wordsLanguage,
                    modifier = Modifier.weight(1f),
                )
            }

            // Delta Summary Strip
            Surface(
                shape = CardShape,
                color = if (diff.isIdentical) palette.creditContainer else cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, if (diff.isIdentical) palette.credit.copy(alpha = 0.35f) else palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (diff.isIdentical) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.onCreditContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "Exact Match — Zero Variance",
                                style = ExpressiveTheme.typography.titleSmallEmphasized,
                                color = palette.onCreditContainer,
                            )
                            Text(
                                text = "Both slips have identical denomination counts and settlement totals.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onCreditContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "VARIANCE SUMMARY (TARGET − BASE)",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = cs.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DeltaMetricBox(
                                label = "CASH DELTA",
                                value = formatSignedMinorCurrency(diff.cashDeltaMinor, currency, useIndianGrouping),
                                sign = diff.cashDeltaMinor.signum(),
                                modifier = Modifier.weight(1f),
                            )
                            DeltaMetricBox(
                                label = "PIECES",
                                value = formatSignedPieces(diff.pieceDelta, useIndianGrouping),
                                sign = diff.pieceDelta.signum(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (diff.digitalDelta.signum() != 0 || base.hasDigitalSettlement || target.hasDigitalSettlement) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DeltaMetricBox(
                                    label = "DIGITAL DELTA",
                                    value = formatSignedMinorCurrency(diff.digitalDelta.multiply(BIG_HUNDRED), currency, useIndianGrouping),
                                    sign = diff.digitalDelta.signum(),
                                    modifier = Modifier.weight(1f),
                                )
                                DeltaMetricBox(
                                    label = "SHIFT TOTAL Δ",
                                    value = formatSignedMinorCurrency(diff.grandDeltaMinor, currency, useIndianGrouping),
                                    sign = diff.grandDeltaMinor.signum(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Per-Denomination Diff Table
            if (diff.denominationDiffs.isNotEmpty()) {
                Surface(
                    shape = CardShape,
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = styledNumericText("DENOMINATION DIFFERENCES (${diff.denominationDiffs.size})"),
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = cs.onSurfaceVariant,
                        )
                        diff.denominationDiffs.forEachIndexed { idx, row ->
                            val accent = denominationAccentColor(
                                value = if (row.spec.isSubUnit) row.spec.minorUnitValue else row.spec.value,
                                isCoin = row.spec.isCoin,
                                isSubUnit = row.spec.isSubUnit,
                            )
                            val deltaColor = if (row.countDelta.signum() > 0) palette.credit else palette.debit
                            if (idx > 0) {
                                HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = PillShape,
                                    color = accent,
                                    modifier = Modifier.defaultMinSize(minWidth = 56.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = row.spec.formattedBadgeLabel(currency.symbol),
                                            style = ExpressiveTheme.typography.numericLabel.copy(fontSize = 11.sp),
                                            color = Color.White,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = styledNumericText("${CurrencyFormatter.formatDigits(row.baseCount, useIndianGrouping)} → ${CurrencyFormatter.formatDigits(row.targetCount, useIndianGrouping)}"),
                                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = styledNumericText("${formatSignedPieces(row.countDelta, useIndianGrouping)} pcs"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = deltaColor,
                                    )
                                }
                                AutoSizeAmountText(
                                    text = formatSignedMinorCurrency(row.valueDeltaMinor, currency, useIndianGrouping),
                                    color = deltaColor,
                                    maxFontSize = 14.sp,
                                    minFontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                }
            }

            ExpressiveMorphButton(
                onClick = onDismiss,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slip_compare_done_button"),
            ) {
                Text("Done Comparing", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CompareSlipHeaderCard(
    badge: String,
    record: CashCountRecord,
    wordsLanguage: WordsLanguage,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val currency = Currencies.byCode(record.currencyCode)
    val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping
    Surface(
        shape = CardShape,
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = badge,
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                fontSize = 9.5.sp,
                color = if (palette.isDark) cs.primary else palette.accent,
            )
            Text(
                text = record.partyName.ifBlank { record.shiftTag.ifBlank { record.flowType.label } },
                style = ExpressiveTheme.typography.labelMediumEmphasized,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = styledNumericText(DateFormatter.formatDateTime(record.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AutoSizeAmountText(
                text = CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping),
                color = cs.onSurface,
                maxFontSize = 15.sp,
                minFontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DeltaMetricBox(
    label: String,
    value: String,
    sign: Int,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val (bg, fg) = when {
        sign > 0 -> palette.creditContainer to palette.onCreditContainer
        sign < 0 -> palette.debitContainer to palette.onDebitContainer
        else -> cs.surfaceContainerHigh to cs.onSurface
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                fontSize = 9.5.sp,
                color = fg.copy(alpha = 0.80f),
            )
            AutoSizeAmountText(
                text = value,
                color = fg,
                maxFontSize = 14.sp,
                minFontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)

private fun formatSignedMinorCurrency(
    amountMinor: BigInteger,
    currency: CurrencyConfig,
    useIndianGrouping: Boolean,
): String {
    val absStr = CurrencyFormatter.formatMinorUnits(amountMinor.abs(), currency, useIndianGrouping)
    return when {
        amountMinor.signum() > 0 -> "+$absStr"
        amountMinor.signum() < 0 -> "−$absStr"
        else -> absStr
    }
}

private fun formatSignedPieces(pieces: BigInteger, useIndianGrouping: Boolean): String {
    val absStr = CurrencyFormatter.formatDigits(pieces.abs(), useIndianGrouping)
    return when {
        pieces.signum() > 0 -> "+$absStr"
        pieces.signum() < 0 -> "−$absStr"
        else -> "0"
    }
}
