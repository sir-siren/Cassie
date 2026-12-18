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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ConnectedActionItem
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedActionBar
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.denominationAccentColor
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.math.BigInteger

private val HeroCardShape = RoundedCornerShape(10.dp)
private val BreakdownCardShape = RoundedCornerShape(10.dp)
private val TopSheetShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
private val ChipShape4 = RoundedCornerShape(4.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailSheet(
    record: CashCountRecord,
    wordsLanguage: WordsLanguage,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
    onCompare: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareImage: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit,
) {
    RegisterBackdropBlurEffect()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = TopSheetShape,
    ) {
        ApplyWindowBlurBehind()
        HistoryDetailContent(
            record = record,
            wordsLanguage = wordsLanguage,
            onReload = onReload,
            onCompare = onCompare,
            onCopy = onCopy,
            onShare = onShare,
            onShareImage = onShareImage,
            onExportPdf = onExportPdf,
            onDelete = onDelete,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun HistoryDetailContent(
    record: CashCountRecord,
    wordsLanguage: WordsLanguage,
    onReload: () -> Unit,
    onCompare: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareImage: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency = Currencies.byCode(record.currencyCode)
    val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val activeDenoms = remember(record.id, record.counts, currency.code) {
        currency.denominations.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) spec to qty else null
        }
    }
    val (flowBg, flowFg) = when (record.flowType) {
        CashFlowType.CASH_IN -> palette.creditContainer to palette.onCreditContainer
        CashFlowType.CASH_OUT -> palette.debitContainer to palette.onDebitContainer
        CashFlowType.COUNT_ONLY -> cs.surfaceContainerHigh to cs.onSurfaceVariant
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Title & Metadata Tags
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(shape = ChipShape4, color = flowBg) {
                    Text(
                        text = record.flowType.label,
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = flowFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (record.shiftTag.isNotBlank()) {
                    Surface(shape = ChipShape4, color = cs.tertiaryContainer) {
                        Text(
                            text = record.shiftTag,
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = cs.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (record.drawerName.isNotBlank() && record.drawerName != "Main Register") {
                    Surface(
                        shape = ChipShape4,
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Text(
                            text = record.drawerName,
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                text = styledNumericText(DateFormatter.formatDateTime(record.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
            Text(
                text = record.partyName.ifBlank { "Caisse Cash Slip" },
                style = ExpressiveTheme.typography.editorialHeadline,
                color = cs.onSurface,
            )
            if (record.remark.isNotBlank()) {
                Text(
                    text = record.remark,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        // Glanceable Total Hero Summary
        Surface(
            shape = HeroCardShape,
            color = palette.heroCardBg,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AutoSizeAmountText(
                        text = CurrencyFormatter.formatMinorUnits(record.exactCashTotalMinor(), currency, useIndianGrouping),
                        color = palette.heroAmountColor,
                        maxFontSize = 28.sp,
                        minFontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        style = ExpressiveTheme.typography.numericHeadline,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = ChipShape4,
                        color = palette.heroPillBg,
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Text(
                            text = styledNumericText("${CurrencyFormatter.formatDigits(record.totalPieces, useIndianGrouping)} PCS"),
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = palette.heroPillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Text(
                    text = NumberToWordsConverter.convertMinorUnits(record.exactCashTotalMinor(), currency, wordsLanguage),
                    style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(fontSize = 12.5.sp),
                    color = palette.heroCardFg.copy(alpha = 0.85f),
                )
            }
        }

        // Digital Settlement Z-Report Card (only when recorded)
        if (record.hasDigitalSettlement) {
            Surface(
                shape = BreakdownCardShape,
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "DIGITAL SETTLEMENT (Z-REPORT)",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = cs.onSurfaceVariant,
                    )
                    if (record.upiAmount.signum() > 0) {
                        SettlementRow("UPI", CurrencyFormatter.formatWhole(record.upiAmount, currency, useIndianGrouping))
                    }
                    if (record.cardAmount.signum() > 0) {
                        SettlementRow("Card", CurrencyFormatter.formatWhole(record.cardAmount, currency, useIndianGrouping))
                    }
                    if (record.bankAmount.signum() > 0) {
                        SettlementRow("Bank Transfer", CurrencyFormatter.formatWhole(record.bankAmount, currency, useIndianGrouping))
                    }
                    HorizontalDivider(color = palette.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Shift Grand Total",
                            style = ExpressiveTheme.typography.titleSmallEmphasized,
                            color = cs.onSurface,
                        )
                        Text(
                            text = CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping),
                            style = ExpressiveTheme.typography.numericBody,
                            color = if (palette.isDark) cs.primary else palette.accent,
                        )
                    }
                }
            }
        }

        // Visual Denomination Breakdown Card
        Surface(
            shape = BreakdownCardShape,
            color = cs.surfaceContainerLowest,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "DENOMINATION BREAKDOWN",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                activeDenoms.forEachIndexed { idx, (spec, qty) ->
                    val subtotalMinor = spec.subtotalMinor(qty)
                    val accent = denominationAccentColor(
                        value = if (spec.isSubUnit) spec.minorUnitValue else spec.value,
                        isCoin = spec.isCoin,
                        isSubUnit = spec.isSubUnit,
                    )
                    if (idx > 0) {
                        HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = ChipShape4,
                            color = accent,
                            modifier = Modifier.defaultMinSize(minWidth = 64.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = spec.formattedBadgeLabel(currency.symbol),
                                    style = ExpressiveTheme.typography.numericLabel,
                                    color = Color.White,
                                )
                            }
                        }
                        Text(
                            text = "× ${CurrencyFormatter.formatDigits(qty, useIndianGrouping)}",
                            style = ExpressiveTheme.typography.numericBody.copy(fontFamily = GoogleSansFlexNumeric),
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        AutoSizeAmountText(
                            text = CurrencyFormatter.formatMinorUnits(subtotalMinor, currency, useIndianGrouping),
                            color = cs.onSurface,
                            maxFontSize = 15.sp,
                            minFontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }

        // Thumb-Zone Action Dock: Load in Counter + Compare side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveMorphButton(
                onClick = onReload,
                hapticStyle = HapticStyle.CONFIRM,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("history_reload_button"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Load in Counter", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
            ExpressiveMorphButton(
                onClick = onCompare,
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                modifier = Modifier
                    .weight(0.75f)
                    .testTag("history_compare_button"),
            ) {
                Icon(CaisseIcons.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Compare", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
        }

        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Copy",
                    icon = CaisseIcons.ContentCopy,
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    onClick = onCopy,
                ),
                ConnectedActionItem(
                    label = "Share",
                    icon = Icons.Filled.Share,
                    containerColor = cs.tertiaryContainer,
                    contentColor = cs.onTertiaryContainer,
                    onClick = onShare,
                ),
                ConnectedActionItem(
                    label = "Card",
                    icon = CaisseIcons.Image,
                    containerColor = palette.notesBadgeBg,
                    contentColor = palette.notesBadgeFg,
                    testTag = "history_detail_image_button",
                    onClick = onShareImage,
                ),
                ConnectedActionItem(
                    label = "PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    testTag = "history_detail_pdf_button",
                    onClick = onExportPdf,
                ),
            ),
        )

        ExpressiveMorphButton(
            onClick = onDelete,
            containerColor = palette.debitContainer,
            contentColor = palette.onDebitContainer,
            hapticStyle = HapticStyle.HEAVY_CLEAR,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_delete_button"),
        ) {
            Icon(CaisseIcons.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete Slip", style = ExpressiveTheme.typography.labelLargeEmphasized)
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun SettlementRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = ExpressiveTheme.typography.numericLabel,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
