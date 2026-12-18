package com.cashcounter.ledger.feature.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.caisseTextFieldColors
import com.cashcounter.ledger.domain.calculator.math.CalculatorEngine
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorMarginSheet(
    initialSellValue: BigDecimal?,
    useIndianGrouping: Boolean,
    currencySymbol: String = "₹",
    onApplyValue: (BigDecimal, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val calc = palette.calc
    val isLight = !palette.isDark
    val fieldColors = caisseTextFieldColors()

    var costText by rememberSaveable { mutableStateOf("") }
    var sellText by rememberSaveable(initialSellValue) {
        mutableStateOf(
            if (initialSellValue != null && initialSellValue.compareTo(BigDecimal.ZERO) > 0) {
                CalculatorEngine.formatPlainForReuse(initialSellValue)
            } else {
                ""
            },
        )
    }

    val cost = remember(costText) { costText.toBigDecimalOrNull() }
    val sell = remember(sellText) { sellText.toBigDecimalOrNull() }
    val marginResult = remember(cost, sell) {
        if (cost != null && sell != null) CalculatorEngine.computeMargin(cost, sell) else null
    }

    RegisterBackdropBlurEffect()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = calc.screenBg,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        ApplyWindowBlurBehind()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("calc_margin_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Margin & Markup Calculator",
                        style = ExpressiveTheme.typography.titleMediumEmphasized,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Instant profit, gross margin %, and markup %",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close margin calculator")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = filterDecimal(it) },
                    label = { Text("Cost Price $currencySymbol") },
                    singleLine = true,
                    textStyle = ExpressiveTheme.typography.numericBody,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("margin_cost_input"),
                )
                OutlinedTextField(
                    value = sellText,
                    onValueChange = { sellText = filterDecimal(it) },
                    label = { Text("Sell Price $currencySymbol") },
                    singleLine = true,
                    textStyle = ExpressiveTheme.typography.numericBody,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("margin_sell_input"),
                )
            }

            if (marginResult != null) {
                val profitColor = if (marginResult.profit.signum() >= 0) {
                    palette.accent
                } else palette.debit
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, palette.strongBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Net Profit", style = ExpressiveTheme.typography.bodyMediumEmphasized, color = cs.onSurfaceVariant)
                            Text(
                                text = "$currencySymbol${CalculatorEngine.formatResult(marginResult.profit, useIndianGrouping)}",
                                style = ExpressiveTheme.typography.numericTitle.copy(fontWeight = FontWeight.ExtraBold),
                                color = profitColor,
                            )
                        }
                        HorizontalDivider(color = palette.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("GROSS MARGIN", style = ExpressiveTheme.typography.labelSmallEmphasized, color = cs.onSurfaceVariant)
                                Text(
                                    text = "${marginResult.marginPercent.toPlainString()}%",
                                    style = ExpressiveTheme.typography.numericHeadline,
                                    color = profitColor,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("MARKUP", style = ExpressiveTheme.typography.labelSmallEmphasized, color = cs.onSurfaceVariant)
                                Text(
                                    text = "${marginResult.markupPercent.toPlainString()}%",
                                    style = ExpressiveTheme.typography.numericHeadline,
                                    color = cs.onSurface,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveMorphButton(
                        onClick = {
                            onApplyValue(
                                marginResult.profit,
                                "Profit (${marginResult.marginPercent.toPlainString()}% margin)",
                            )
                            onDismiss()
                        },
                        containerColor = calc.limeFill,
                        contentColor = calc.limeContent,
                        border = BorderStroke(1.dp, calc.limeBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("margin_load_profit"),
                    ) {
                        Text("Load Profit", style = ExpressiveTheme.typography.labelLargeEmphasized)
                    }
                    ExpressiveMorphButton(
                        onClick = {
                            onApplyValue(
                                marginResult.sellPrice,
                                "Sell (${marginResult.markupPercent.toPlainString()}% markup)",
                            )
                            onDismiss()
                        },
                        containerColor = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("margin_load_sell"),
                    ) {
                        Text("Load Sell", style = ExpressiveTheme.typography.labelLargeEmphasized)
                    }
                }
            } else {
                Text(
                    text = "Enter both Cost Price and Selling Price to view live margin and markup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun filterDecimal(raw: String): String {
    var dotSeen = false
    return buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') {
                append(ch)
            } else if (ch == '.' && !dotSeen) {
                dotSeen = true
                append(ch)
            }
        }
    }.take(14)
}
