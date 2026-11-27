package com.example.feature.counter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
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
import com.example.core.designsystem.ExpressiveConnectedButtonGroup
import com.example.core.designsystem.ExpressiveMorphButton
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.designsystem.HapticStyle
import com.example.core.model.CashFlowType
import com.example.core.model.ShiftTag
import com.example.core.ui.CaisseHaptics
import com.example.core.ui.LedgerCard
import com.example.core.ui.LocalHapticsEnabled
import com.example.core.ui.caisseTextFieldColors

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
    onExportPdf: () -> Unit,
) {
    val fieldColors = caisseTextFieldColors()
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = ExpressiveTheme.palette
    val focusManager = LocalFocusManager.current
    val remarkFocusRequester = remember { FocusRequester() }

    LedgerCard(
        containerColor = palette.registerContainerBg,
        borderColor = palette.registerContainerBorder,
        shape = ExpressiveTheme.shapes.extraLarge,
        contentPadding = 16.dp,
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
                    shape = ExpressiveTheme.shapes.full,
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
                    border = if (!selected) BorderStroke(0.75.dp, palette.border.copy(alpha = 0.6f)) else null,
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
            value = partyName,
            onValueChange = onPartyChange,
            label = { Text("Party / Customer (Optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = { runCatching { remarkFocusRequester.requestFocus() } },
            ),
            shape = ExpressiveTheme.shapes.large,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("counter_party_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = remark,
            onValueChange = onRemarkChange,
            label = { Text("Remark / Shift Note (Optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() },
            ),
            shape = ExpressiveTheme.shapes.large,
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
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (editingRecordId > 0L) "Update Saved Slip" else "Save to History",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveMorphButton(
                onClick = onCopy,
                enabled = hasData,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("counter_copy_button"),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
            ExpressiveMorphButton(
                onClick = onShare,
                enabled = hasData,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("counter_share_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
            ExpressiveMorphButton(
                onClick = onExportPdf,
                enabled = hasData,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("counter_export_pdf_button"),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
        }
    }
}
