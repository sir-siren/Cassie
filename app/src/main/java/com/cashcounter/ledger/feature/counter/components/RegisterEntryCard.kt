package com.cashcounter.ledger.feature.counter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ConnectedActionItem
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedActionBar
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.caisseTextFieldColors
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState

private val RegisterCardShape = RoundedCornerShape(24.dp)
private val FieldShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterEntryCard(
    flowType: CashFlowType,
    shiftTag: ShiftTag,
    partyName: String,
    remark: String,
    editingRecordId: Long,
    hasData: Boolean,
    onFlowTypeChange: (CashFlowType) -> Unit,
    onShiftTagChange: (ShiftTag) -> Unit,
    onPartyChange: (String) -> Unit,
    onRemarkChange: (String) -> Unit,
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

    LedgerCard(
        containerColor = palette.registerContainerBg,
        borderColor = palette.registerContainerBorder,
        shape = RegisterCardShape,
        contentPadding = 18.dp,
        modifier = Modifier.testTag("register_entry_card"),
    ) {
        Text(
            text = "REGISTER ENTRY",
            style = ExpressiveTheme.typography.labelMediumEmphasized,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(
            text = "Tag shift, party & save to history",
            style = ExpressiveTheme.typography.editorialSubtitleItalic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))

        ExpressiveConnectedButtonGroup(
            options = CashFlowType.entries,
            selected = flowType,
            labelOf = { it.label },
            onSelect = onFlowTypeChange,
            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            itemTestTag = { "flow_type_${it.name.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "SHIFT / REGISTER TAG (OPTIONAL)",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            palette.border.copy(alpha = 0.6f)
                        },
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("shift_tag_${tag.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
            shape = FieldShape,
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
            shape = FieldShape,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(remarkFocusRequester)
                .testTag("counter_remark_input"),
        )

        Spacer(modifier = Modifier.height(16.dp))
        ExpressiveMorphButton(
            onClick = onSave,
            enabled = hasData,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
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
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    testTag = "counter_copy_button",
                    enabled = hasData,
                    onClick = onCopy,
                ),
                ConnectedActionItem(
                    label = "Share",
                    icon = Icons.Filled.Share,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    testTag = "counter_share_button",
                    enabled = hasData,
                    onClick = onShare,
                ),
                ConnectedActionItem(
                    label = "Card",
                    icon = CaisseIcons.Image,
                    containerColor = palette.notesBadgeBg,
                    contentColor = palette.notesBadgeFg,
                    testTag = "counter_share_image_button",
                    enabled = hasData,
                    onClick = onShareImage,
                ),
                ConnectedActionItem(
                    label = "PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTag = "counter_export_pdf_button",
                    enabled = hasData,
                    onClick = onExportPdf,
                ),
            ),
        )
    }
}
