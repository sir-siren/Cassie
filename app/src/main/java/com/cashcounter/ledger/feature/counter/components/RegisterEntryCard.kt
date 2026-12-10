package com.cashcounter.ledger.feature.counter.components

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.DarkDisabledButtonBg
import com.cashcounter.ledger.core.designsystem.DarkDisabledButtonFg
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.designsystem.LightDisabledButtonBg
import com.cashcounter.ledger.core.designsystem.LightDisabledButtonFg
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.caisseTextFieldColors
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState

private val RegisterCardShape = RoundedCornerShape(16.dp)
private val LightFieldShape = RoundedCornerShape(10.dp)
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
    editingRecordId: Long,
    hasData: Boolean,
    onFlowTypeChange: (CashFlowType) -> Unit,
    onShiftTagChange: (ShiftTag) -> Unit,
    onPartyChange: (String) -> Unit,
    onRemarkChange: (String) -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val fieldColors = caisseTextFieldColors()
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val remarkFocusRequester = remember { FocusRequester() }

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

    val isDark = palette.isDark
    val effectiveFieldShape = LightFieldShape
    val effectiveChipShape = LightTagChipShape

    LedgerCard(
        containerColor = palette.registerContainerBg,
        borderColor = palette.strongBorder,
        shape = RegisterCardShape,
        contentPadding = 14.dp,
        modifier = Modifier.testTag("register_entry_card"),
    ) {
        Text(
            text = "REGISTER ENTRY",
            style = ExpressiveTheme.typography.labelMediumEmphasized,
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Tag shift, party & save to history",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))

        ExpressiveConnectedButtonGroup(
            options = CashFlowType.entries,
            selected = flowType,
            labelOf = { it.label },
            onSelect = onFlowTypeChange,
            selectedContainerColor = palette.calc.limeFill,
            selectedContentColor = palette.heroCardFg,
            selectedBorderColor = palette.calc.limeBorder,
            unselectedContainerColor = cs.surface,
            unselectedContentColor = cs.onSurface,
            itemTestTag = { "flow_type_${it.name.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "SHIFT / REGISTER TAG (OPTIONAL)",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurface,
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
                    color = if (selected) palette.calc.limeFill else cs.surfaceContainerHigh,
                    contentColor = if (selected) palette.heroCardFg else cs.onSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) palette.calc.limeBorder else palette.strongBorder,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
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
                        color = if (selected) palette.calc.limeFill else cs.surfaceContainerHigh,
                        contentColor = if (selected) palette.heroCardFg else cs.onSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) palette.calc.limeBorder else palette.strongBorder,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .testTag("frequent_party_chip_${party.lowercase().replace(' ', '_')}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = party,
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                maxLines = 1,
                            )
                        }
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

        Spacer(modifier = Modifier.height(14.dp))
        ExpressiveMorphButton(
            onClick = onSave,
            enabled = hasData,
            containerColor = palette.calc.limeFill,
            contentColor = palette.heroCardFg,
            disabledContainerColor = if (isDark) DarkDisabledButtonBg else LightDisabledButtonBg,
            disabledContentColor = if (isDark) DarkDisabledButtonFg else LightDisabledButtonFg,
            border = BorderStroke(1.dp, if (hasData) palette.calc.limeBorder else palette.strongBorder),
            shape = LightSaveButtonShape,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpressiveMorphButton(
                onClick = onCopy,
                enabled = hasData,
                containerColor = palette.calc.limeFill,
                contentColor = palette.heroCardFg,
                disabledContainerColor = if (isDark) DarkDisabledButtonBg else LightDisabledButtonBg,
                disabledContentColor = if (isDark) DarkDisabledButtonFg else LightDisabledButtonFg,
                border = BorderStroke(1.dp, if (hasData) palette.calc.limeBorder else palette.strongBorder),
                shape = LightSaveButtonShape,
                hapticStyle = HapticStyle.CLICK,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("counter_copy_button"),
            ) {
                Icon(CaisseIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Copy",
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                )
            }

            ExpressiveMorphButton(
                onClick = onShare,
                enabled = hasData,
                containerColor = palette.calc.equalsFill,
                contentColor = palette.calc.equalsContent,
                disabledContainerColor = if (isDark) DarkDisabledButtonBg else LightDisabledButtonBg,
                disabledContentColor = if (isDark) DarkDisabledButtonFg else LightDisabledButtonFg,
                border = BorderStroke(1.dp, if (hasData) palette.calc.equalsBorder else palette.strongBorder),
                shape = LightSaveButtonShape,
                hapticStyle = HapticStyle.CLICK,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("counter_share_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share",
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                )
            }
        }
    }
}
