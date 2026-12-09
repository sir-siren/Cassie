package com.cashcounter.ledger.feature.counter.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ConnectedActionItem
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedActionBar
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.designsystem.LightDisabledButtonBg
import com.cashcounter.ledger.core.designsystem.LightDisabledButtonFg
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.caisseTextFieldColors
import com.cashcounter.ledger.core.ui.filterAsciiDigits
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState

private val RegisterCardShape = RoundedCornerShape(16.dp)
private val FieldShape = RoundedCornerShape(8.dp)
private val LightFieldShape = RoundedCornerShape(10.dp)
private val TagChipShape = RoundedCornerShape(4.dp)
private val LightTagChipShape = RoundedCornerShape(10.dp)
private val LightSaveButtonShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterEntryCard(
    flowType: CashFlowType,
    shiftTag: ShiftTag,
    partyName: String,
    remark: String,
    frequentParties: List<String>,
    upiAmountText: String,
    cardAmountText: String,
    bankAmountText: String,
    formattedDigitalTotal: String,
    formattedShiftGrandTotal: String,
    hasDigitalSettlement: Boolean,
    editingRecordId: Long,
    hasData: Boolean,
    onFlowTypeChange: (CashFlowType) -> Unit,
    onShiftTagChange: (ShiftTag) -> Unit,
    onPartyChange: (String) -> Unit,
    onRemarkChange: (String) -> Unit,
    onUpiChange: (String) -> Unit,
    onCardChange: (String) -> Unit,
    onBankChange: (String) -> Unit,
    onClearDigital: () -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareImage: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val fieldColors = caisseTextFieldColors()
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val remarkFocusRequester = remember { FocusRequester() }
    var showDigitalPanel by rememberSaveable { mutableStateOf(hasDigitalSettlement) }

    val partyField = rememberCursorSafeTextFieldState(
        externalValue = partyName,
        key = "counter_party",
        sanitize = { it.take(60) },
        onValueChange = onPartyChange,
    )
    val remarkField = rememberCursorSafeTextFieldState(
        externalValue = remark,
        key = "counter_remark",
        sanitize = { it.take(120) },
        onValueChange = onRemarkChange,
    )

    val isLight = !palette.isDark
    val effectiveFieldShape = if (isLight) LightFieldShape else FieldShape
    val effectiveChipShape = if (isLight) LightTagChipShape else TagChipShape

    LedgerCard(
        containerColor = palette.registerContainerBg,
        borderColor = if (isLight) palette.strongBorder else palette.registerContainerBorder,
        shape = RegisterCardShape,
        contentPadding = if (isLight) 14.dp else 12.dp,
        modifier = Modifier.testTag("register_entry_card"),
    ) {
        Text(
            text = "REGISTER ENTRY",
            style = ExpressiveTheme.typography.labelMediumEmphasized,
            color = if (isLight) palette.strongBorder else cs.tertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Tag shift, party, digital channels & save to history",
            style = if (isLight) {
                MaterialTheme.typography.bodySmall
            } else {
                ExpressiveTheme.typography.editorialSubtitleItalic
            },
            color = if (isLight) cs.onSurface.copy(alpha = 0.80f) else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))

        ExpressiveConnectedButtonGroup(
            options = CashFlowType.entries,
            selected = flowType,
            labelOf = { it.label },
            onSelect = onFlowTypeChange,
            selectedContainerColor = if (isLight) palette.calc.limeFill else cs.tertiaryContainer,
            selectedContentColor = if (isLight) palette.strongBorder else cs.onTertiaryContainer,
            selectedBorderColor = if (isLight) palette.calc.limeBorder else null,
            unselectedContainerColor = if (isLight) cs.surface else cs.surfaceContainerLow,
            unselectedContentColor = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
            itemTestTag = { "flow_type_${it.name.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "SHIFT / REGISTER TAG (OPTIONAL)",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShiftTag.selectable.forEach { tag ->
                val selected = shiftTag == tag
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onShiftTagChange(tag)
                    },
                    shape = effectiveChipShape,
                    color = when {
                        selected && isLight -> palette.calc.limeFill
                        selected -> cs.primaryContainer
                        else -> cs.surfaceContainerHigh
                    },
                    contentColor = when {
                        selected && isLight -> palette.strongBorder
                        selected -> cs.onPrimaryContainer
                        isLight -> palette.strongBorder
                        else -> cs.onSurfaceVariant
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            selected && isLight -> palette.calc.limeBorder
                            selected -> cs.primary.copy(alpha = 0.35f)
                            isLight -> palette.strongBorder
                            else -> palette.border
                        },
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = if (isLight) 40.dp else 36.dp)
                        .testTag("shift_tag_${tag.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tag.label,
                            style = if (selected) {
                                ExpressiveTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (frequentParties.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "FREQUENT PARTIES",
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                color = cs.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                frequentParties.forEach { party ->
                    val selected = partyName.equals(party, ignoreCase = true)
                    Surface(
                        onClick = {
                            CaisseHaptics.tick(view, hapticsEnabled)
                            onPartyChange(party)
                        },
                        shape = effectiveChipShape,
                        color = if (selected) {
                            if (isLight) palette.calc.limeFill else cs.primaryContainer
                        } else {
                            cs.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            if (isLight) palette.strongBorder else cs.onPrimaryContainer
                        } else {
                            cs.onSurface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                selected && isLight -> palette.calc.limeBorder
                                selected -> cs.primary.copy(alpha = 0.38f)
                                isLight -> palette.strongBorder
                                else -> palette.border
                            },
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .testTag("frequent_party_chip_${party.lowercase().replace(' ', '_')}"),
                    ) {
                        Text(
                            text = party,
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = partyField.value,
            onValueChange = partyField.onValueChange,
            label = { Text("Party / Customer (Optional)") },
            singleLine = true,
            trailingIcon = if (partyField.value.text.isNotEmpty()) {
                {
                    IconButton(onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        partyField.clear()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear party name",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = { runCatching { remarkFocusRequester.requestFocus() } },
            ),
            shape = effectiveFieldShape,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("counter_party_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = remarkField.value,
            onValueChange = remarkField.onValueChange,
            label = { Text("Remark / Shift Note (Optional)") },
            singleLine = true,
            trailingIcon = if (remarkField.value.text.isNotEmpty()) {
                {
                    IconButton(onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        remarkField.clear()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear remark",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() },
            ),
            shape = effectiveFieldShape,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(remarkFocusRequester)
                .testTag("counter_remark_input"),
        )

        // Collapsible Shift Closing Z-Report (UPI / Card / Bank Transfer)
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            onClick = {
                CaisseHaptics.tick(view, hapticsEnabled)
                showDigitalPanel = !showDigitalPanel
            },
            shape = effectiveFieldShape,
            color = when {
                hasDigitalSettlement && isLight -> palette.calc.limeFill.copy(alpha = 0.45f)
                hasDigitalSettlement -> cs.primaryContainer.copy(alpha = 0.55f)
                isLight -> cs.surfaceContainerHigh
                else -> cs.surfaceContainerHigh
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    hasDigitalSettlement && isLight -> palette.calc.limeBorder
                    hasDigitalSettlement -> cs.primary.copy(alpha = 0.35f)
                    isLight -> palette.strongBorder
                    else -> palette.border
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 42.dp)
                .testTag("counter_digital_toggle"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Digital Settlement (UPI / Card / Bank)",
                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                        color = cs.onSurface,
                    )
                    if (hasDigitalSettlement) {
                        Text(
                            text = styledNumericText("Digital $formattedDigitalTotal • Shift Grand Total $formattedShiftGrandTotal"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight) palette.accent else cs.primary,
                        )
                    }
                }
                Text(
                    text = if (showDigitalPanel) "Hide" else if (hasDigitalSettlement) "Edit" else "+ Add",
                    style = ExpressiveTheme.typography.labelMediumEmphasized,
                    color = if (isLight) palette.accent else cs.primary,
                )
            }
        }

        AnimatedVisibility(visible = showDigitalPanel || hasDigitalSettlement) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = upiAmountText,
                        onValueChange = { onUpiChange(filterAsciiDigits(it).take(15)) },
                        label = { Text("UPI ₹") },
                        singleLine = true,
                        textStyle = ExpressiveTheme.typography.numericBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        shape = FieldShape,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("counter_upi_input"),
                    )
                    OutlinedTextField(
                        value = cardAmountText,
                        onValueChange = { onCardChange(filterAsciiDigits(it).take(15)) },
                        label = { Text("Card ₹") },
                        singleLine = true,
                        textStyle = ExpressiveTheme.typography.numericBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        shape = FieldShape,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("counter_card_input"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = bankAmountText,
                        onValueChange = { onBankChange(filterAsciiDigits(it).take(15)) },
                        label = { Text("Bank Transfer ₹") },
                        singleLine = true,
                        textStyle = ExpressiveTheme.typography.numericBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = FieldShape,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("counter_bank_input"),
                    )
                    if (hasDigitalSettlement) {
                        Surface(
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                onClearDigital()
                            },
                            shape = FieldShape,
                            color = palette.debitContainer,
                            contentColor = palette.onDebitContainer,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("counter_digital_clear"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Clear", style = ExpressiveTheme.typography.labelMediumEmphasized)
                            }
                        }
                    }
                }
                if (hasDigitalSettlement) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = styledNumericText("Digital Total: $formattedDigitalTotal"),
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = cs.onSurfaceVariant,
                        )
                        Text(
                            text = styledNumericText("Shift Total: $formattedShiftGrandTotal"),
                            style = ExpressiveTheme.typography.labelMediumEmphasized.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isLight) palette.accent else cs.primary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        ExpressiveMorphButton(
            onClick = onSave,
            enabled = hasData,
            containerColor = if (isLight) palette.calc.limeFill else cs.primary,
            contentColor = if (isLight) palette.strongBorder else cs.onPrimary,
            disabledContainerColor = if (isLight) LightDisabledButtonBg else cs.surfaceContainerHighest,
            disabledContentColor = if (isLight) LightDisabledButtonFg else cs.onSurfaceVariant.copy(alpha = 0.55f),
            border = if (isLight) {
                BorderStroke(1.dp, if (hasData) palette.calc.limeBorder else palette.strongBorder)
            } else {
                null
            },
            shape = if (isLight) LightSaveButtonShape else RoundedCornerShape(8.dp),
            hapticStyle = HapticStyle.CONFIRM,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("counter_save_button"),
        ) {
            Icon(CaisseIcons.Save, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (editingRecordId > 0L) "Update Saved Slip" else "Save to History",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Copy",
                    icon = CaisseIcons.ContentCopy,
                    containerColor = if (isLight) cs.surface else cs.secondaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onSecondaryContainer,
                    testTag = "counter_copy_button",
                    enabled = hasData,
                    onClick = onCopy,
                ),
                ConnectedActionItem(
                    label = "Share",
                    icon = Icons.Filled.Share,
                    containerColor = if (isLight) cs.surface else cs.tertiaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onTertiaryContainer,
                    testTag = "counter_share_button",
                    enabled = hasData,
                    onClick = onShare,
                ),
                ConnectedActionItem(
                    label = "Card",
                    icon = CaisseIcons.Image,
                    containerColor = if (isLight) cs.surface else palette.notesBadgeBg,
                    contentColor = if (isLight) palette.strongBorder else palette.notesBadgeFg,
                    testTag = "counter_share_image_button",
                    enabled = hasData,
                    onClick = onShareImage,
                ),
                ConnectedActionItem(
                    label = "PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = if (isLight) cs.surface else cs.primaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
                    testTag = "counter_export_pdf_button",
                    enabled = hasData,
                    onClick = onExportPdf,
                ),
            ),
        )
    }
}
