package com.cashcounter.ledger.feature.counter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.caisseTextFieldColors
import com.cashcounter.ledger.core.ui.filterAsciiDigits
import com.cashcounter.ledger.domain.counter.math.NoteSplitterEngine
import java.math.BigInteger

private enum class SplitterMode(val label: String) {
    EXACT_CHANGE("Exact Change"),
    BANK_DEPOSIT("Bank Deposit"),
}

private val KEEP_TARGET_PRESETS = listOf(2_000L, 5_000L, 10_000L)

private val StringSetSaver = Saver<Set<String>, List<String>>(
    save = { it.toList() },
    restore = { it.toSet() },
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteSplitterSheet(
    initialAmount: BigInteger,
    availableDrawerCounts: Map<String, BigInteger>,
    useIndianGrouping: Boolean,
    onLoadToCounter: ((Map<String, BigInteger>) -> Unit)?,
    onCopyText: (String) -> Unit,
    onDismiss: () -> Unit,
    currency: CurrencyConfig = Currencies.INR,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val fieldColors = caisseTextFieldColors()

    val hasDrawerInventory = remember(availableDrawerCounts) {
        availableDrawerCounts.values.any { it.signum() > 0 }
    }
    var mode by rememberSaveable {
        mutableStateOf(if (initialAmount.signum() > 0) SplitterMode.EXACT_CHANGE else if (hasDrawerInventory) SplitterMode.BANK_DEPOSIT else SplitterMode.EXACT_CHANGE)
    }
    var targetText by rememberSaveable(initialAmount) {
        mutableStateOf(if (initialAmount.signum() > 0) initialAmount.toString() else "")
    }
    var notesOnly by rememberSaveable { mutableStateOf(false) }
    var excludedIds by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var keepTargetText by rememberSaveable { mutableStateOf("5000") }

    val targetBig = remember(targetText) {
        if (targetText.isBlank()) BigInteger.ZERO else runCatching { BigInteger(targetText) }.getOrDefault(BigInteger.ZERO)
    }
    val exactPlan = remember(targetBig, excludedIds, notesOnly, currency) {
        NoteSplitterEngine.splitExactChange(
            targetAmount = targetBig,
            excludedDenomIds = excludedIds,
            notesOnly = notesOnly,
            currency = currency,
        )
    }
    val keepBig = remember(keepTargetText) {
        if (keepTargetText.isBlank()) BigInteger.ZERO else runCatching { BigInteger(keepTargetText) }.getOrDefault(BigInteger.ZERO)
    }
    val depositPlan = remember(availableDrawerCounts, keepBig, currency) {
        NoteSplitterEngine.splitBankDeposit(
            availableCounts = availableDrawerCounts,
            keepInTillTarget = keepBig,
            currency = currency,
        )
    }

    RegisterBackdropBlurEffect()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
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
                .testTag("note_splitter_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Change & Bank Deposit Splitter",
                        style = ExpressiveTheme.typography.titleMediumEmphasized,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Break exact change or split drawer for bank deposit",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close note splitter")
                }
            }

            if (hasDrawerInventory) {
                ExpressiveConnectedButtonGroup(
                    options = SplitterMode.entries,
                    selected = mode,
                    labelOf = { it.label },
                    onSelect = { mode = it },
                    selectedContainerColor = cs.primaryContainer,
                    selectedContentColor = cs.onPrimaryContainer,
                    itemTestTag = { "splitter_mode_${it.name.lowercase()}" },
                )
            }

            if (mode == SplitterMode.EXACT_CHANGE) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = filterAsciiDigits(it).take(14) },
                    label = { Text("Target Amount (${currency.symbol})") },
                    singleLine = true,
                    textStyle = ExpressiveTheme.typography.numericBody,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("splitter_target_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Notes Only (Exclude Coins)",
                        style = ExpressiveTheme.typography.bodyMediumEmphasized,
                        color = cs.onSurface,
                    )
                    Switch(
                        checked = notesOnly,
                        onCheckedChange = { notesOnly = it },
                        modifier = Modifier.testTag("splitter_notes_only_switch"),
                    )
                }

                Text(
                    text = "TAP TO EXCLUDE UNAVAILABLE NOTES",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    currency.notes.forEach { spec ->
                        val isExcluded = spec.id in excludedIds
                        Surface(
                            onClick = {
                                CaisseHaptics.tick(view, hapticsEnabled)
                                excludedIds = if (isExcluded) excludedIds - spec.id else excludedIds + spec.id
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isExcluded) palette.debitContainer else cs.surfaceContainerHigh,
                            contentColor = if (isExcluded) palette.onDebitContainer else cs.onSurface,
                            border = BorderStroke(1.dp, if (isExcluded) palette.debit.copy(alpha = 0.45f) else palette.border),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("splitter_exclude_${spec.id}"),
                        ) {
                            Text(
                                text = styledNumericText(
                                    if (isExcluded) {
                                        "✕ ${spec.formattedBadgeLabel(currency.symbol)}"
                                    } else {
                                        spec.formattedBadgeLabel(currency.symbol)
                                    },
                                ),
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.border)

                if (exactPlan.breakdown.isEmpty()) {
                    Text(
                        text = "Enter an amount above to compute minimum notes and coins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            exactPlan.breakdown.forEach { (id, qty) ->
                                val spec = currency.denominations.firstOrNull { it.id == id } ?: return@forEach
                                val subMinor = spec.subtotalMinor(qty)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = styledNumericText("${spec.formattedBadgeLabel(currency.symbol)} ${spec.displayKind} × $qty"),
                                        style = ExpressiveTheme.typography.bodyMediumEmphasized,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatMinorUnits(subMinor, currency, useIndianGrouping),
                                        style = ExpressiveTheme.typography.numericBody.copy(fontWeight = FontWeight.Bold),
                                        color = cs.primary,
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.border)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = styledNumericText("Allocated (${exactPlan.totalPieces} pcs)"),
                                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = CurrencyFormatter.formatWhole(exactPlan.allocatedAmount, currency, useIndianGrouping),
                                    style = ExpressiveTheme.typography.numericTitle.copy(fontWeight = FontWeight.ExtraBold),
                                    color = cs.onSurface,
                                )
                            }
                            if (!exactPlan.isExact) {
                                Text(
                                    text = styledNumericText("Remainder: ${CurrencyFormatter.formatWhole(exactPlan.remainder, currency, useIndianGrouping)}"),
                                    style = ExpressiveTheme.typography.labelMediumEmphasized,
                                    color = palette.debit,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onLoadToCounter != null) {
                            ExpressiveMorphButton(
                                onClick = {
                                    onLoadToCounter(exactPlan.breakdown)
                                    onDismiss()
                                },
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("splitter_load_counter"),
                            ) {
                                Text("Load to Counter", style = ExpressiveTheme.typography.labelLargeEmphasized)
                            }
                        }
                        ExpressiveMorphButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("EXACT CHANGE SPLIT — ${CurrencyFormatter.formatWhole(exactPlan.targetAmount, currency, useIndianGrouping)}")
                                    exactPlan.breakdown.forEach { (id, qty) ->
                                        val spec = currency.denominations.firstOrNull { it.id == id } ?: return@forEach
                                        val subMinor = spec.subtotalMinor(qty)
                                        appendLine("${spec.formattedBadgeLabel(currency.symbol)} ${spec.displayKind} × $qty = ${CurrencyFormatter.formatMinorUnits(subMinor, currency, useIndianGrouping)}")
                                    }
                                    if (!exactPlan.isExact) {
                                        appendLine("Remainder: ${CurrencyFormatter.formatWhole(exactPlan.remainder, currency, useIndianGrouping)}")
                                    }
                                }
                                onCopyText(text.trimEnd())
                            },
                            containerColor = cs.secondaryContainer,
                            contentColor = cs.onSecondaryContainer,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("splitter_copy_button"),
                        ) {
                            Icon(CaisseIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Split", style = ExpressiveTheme.typography.labelLargeEmphasized)
                        }
                    }
                }
            } else {
                // Bank Deposit partitioning mode
                OutlinedTextField(
                    value = keepTargetText,
                    onValueChange = { keepTargetText = filterAsciiDigits(it).take(14) },
                    label = { Text("Keep in Till Float (${currency.symbol})") },
                    singleLine = true,
                    textStyle = ExpressiveTheme.typography.numericBody,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("splitter_keep_input"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KEEP_TARGET_PRESETS.forEach { amount ->
                        Surface(
                            onClick = {
                                CaisseHaptics.tick(view, hapticsEnabled)
                                keepTargetText = amount.toString()
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = cs.surfaceContainerHigh,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.defaultMinSize(minHeight = 34.dp),
                        ) {
                            Text(
                                text = styledNumericText("Keep ${CurrencyFormatter.formatWhole(BigInteger.valueOf(amount), currency, useIndianGrouping)}"),
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                // Bank Deposit & Keep in Till breakdown cards
                PartitionSummaryCard(
                    title = "BANK DEPOSIT (HIGH BILLS)",
                    totalText = CurrencyFormatter.formatWhole(depositPlan.depositTotal, currency, useIndianGrouping),
                    counts = depositPlan.depositCounts,
                    currency = currency,
                    useIndianGrouping = useIndianGrouping,
                    accentColor = cs.primary,
                )
                PartitionSummaryCard(
                    title = "KEEP IN TILL (CHANGE FLOAT)",
                    totalText = CurrencyFormatter.formatWhole(depositPlan.keepTotal, currency, useIndianGrouping),
                    counts = depositPlan.keepCounts,
                    currency = currency,
                    useIndianGrouping = useIndianGrouping,
                    accentColor = cs.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onLoadToCounter != null && depositPlan.depositCounts.isNotEmpty()) {
                        ExpressiveMorphButton(
                            onClick = {
                                onLoadToCounter(depositPlan.depositCounts)
                                onDismiss()
                            },
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("splitter_load_deposit"),
                        ) {
                            Text("Load Deposit", style = ExpressiveTheme.typography.labelLargeEmphasized)
                        }
                    }
                    ExpressiveMorphButton(
                        onClick = {
                            val text = buildString {
                                appendLine("BANK DEPOSIT SPLIT")
                                appendLine("Drawer Total: ${CurrencyFormatter.formatWhole(depositPlan.drawerTotal, currency, useIndianGrouping)}")
                                appendLine("--- BANK DEPOSIT: ${CurrencyFormatter.formatWhole(depositPlan.depositTotal, currency, useIndianGrouping)} ---")
                                depositPlan.depositCounts.forEach { (id, qty) ->
                                    val spec = currency.denominations.firstOrNull { it.id == id } ?: return@forEach
                                    appendLine("${spec.formattedBadgeLabel(currency.symbol)} ${spec.displayKind} × $qty")
                                }
                                appendLine("--- KEEP IN TILL: ${CurrencyFormatter.formatWhole(depositPlan.keepTotal, currency, useIndianGrouping)} ---")
                                depositPlan.keepCounts.forEach { (id, qty) ->
                                    val spec = currency.denominations.firstOrNull { it.id == id } ?: return@forEach
                                    appendLine("${spec.formattedBadgeLabel(currency.symbol)} ${spec.displayKind} × $qty")
                                }
                            }
                            onCopyText(text.trimEnd())
                        },
                        containerColor = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("splitter_copy_deposit"),
                    ) {
                        Icon(CaisseIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Slip", style = ExpressiveTheme.typography.labelLargeEmphasized)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PartitionSummaryCard(
    title: String,
    totalText: String,
    counts: Map<String, BigInteger>,
    currency: CurrencyConfig,
    useIndianGrouping: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                Text(
                    text = totalText,
                    style = ExpressiveTheme.typography.numericTitle.copy(fontWeight = FontWeight.ExtraBold),
                    color = accentColor,
                )
            }
            if (counts.isEmpty()) {
                Text(
                    text = "None",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            } else {
                counts.forEach { (id, qty) ->
                    val spec = currency.denominations.firstOrNull { it.id == id } ?: return@forEach
                    val subMinor = spec.subtotalMinor(qty)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = styledNumericText("${spec.formattedBadgeLabel(currency.symbol)} ${spec.displayKind} × $qty"),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                        )
                        Text(
                            text = CurrencyFormatter.formatMinorUnits(subMinor, currency, useIndianGrouping),
                            style = ExpressiveTheme.typography.numericBody,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
