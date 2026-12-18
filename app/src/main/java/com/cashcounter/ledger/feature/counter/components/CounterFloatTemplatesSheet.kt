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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.caisseTextFieldColors
import java.math.BigInteger

private val PRESET_DRAWERS = listOf("Main Till", "Drawer 2", "Counter B", "Safe")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CounterFloatTemplatesSheet(
    currentDrawerName: String,
    currentCashTotal: BigInteger,
    templates: List<DrawerTemplate>,
    useIndianGrouping: Boolean,
    onSelectDrawerName: (String) -> Unit,
    onSaveTemplate: (name: String, drawerName: String) -> Unit,
    onLoadTemplate: (DrawerTemplate) -> Unit,
    onDeductTemplate: (DrawerTemplate) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onDismiss: () -> Unit,
    currency: CurrencyConfig = Currencies.INR,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val fieldColors = caisseTextFieldColors()

    var templateName by rememberSaveable { mutableStateOf("") }
    var customDrawer by rememberSaveable(currentDrawerName) { mutableStateOf(currentDrawerName) }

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
                .testTag("float_templates_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Drawers & Float Presets",
                        style = ExpressiveTheme.typography.titleMediumEmphasized,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Switch till drawer or save/deduct opening floats",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close presets sheet")
                }
            }

            // Active Drawer quick chips
            Text(
                text = "ACTIVE DRAWER",
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                color = cs.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PRESET_DRAWERS.forEach { preset ->
                    val selected = customDrawer.equals(preset, ignoreCase = true)
                    Surface(
                        onClick = {
                            CaisseHaptics.tick(view, hapticsEnabled)
                            customDrawer = preset
                            onSelectDrawerName(preset)
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        contentColor = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) cs.primary.copy(alpha = 0.4f) else palette.border),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .testTag("drawer_preset_${preset.lowercase().replace(' ', '_')}"),
                    ) {
                        Text(
                            text = styledNumericText(preset),
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customDrawer,
                onValueChange = {
                    customDrawer = it.take(36)
                    onSelectDrawerName(customDrawer)
                },
                label = { Text("Custom Drawer Label") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("float_drawer_input"),
            )

            HorizontalDivider(color = palette.border)

            // Save current count as opening float preset
            Text(
                text = "SAVE CURRENT COUNT AS FLOAT",
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                color = cs.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it.take(48) },
                    label = { Text("Preset Name (e.g. Morning Float)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("float_template_name_input"),
                )
                ExpressiveMorphButton(
                    onClick = {
                        onSaveTemplate(templateName.trim(), customDrawer.trim())
                        templateName = ""
                    },
                    enabled = templateName.trim().isNotEmpty() && currentCashTotal.signum() > 0,
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("float_template_save_button"),
                ) {
                    Icon(CaisseIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
            }
            if (currentCashTotal.signum() <= 0) {
                Text(
                    text = "Enter note or coin counts on the Counter first to save a new float preset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = palette.border)

            Text(
                text = styledNumericText("SAVED PRESETS (${templates.size})"),
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                color = cs.onSurfaceVariant,
            )

            if (templates.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No saved float presets yet. Save your standard opening cash float to load or deduct it in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                templates.forEach { template ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("float_template_card_${template.id}"),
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
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = template.name,
                                        style = ExpressiveTheme.typography.titleSmallEmphasized,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = styledNumericText("${template.drawerName} • ${template.totalPieces} pcs"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatWhole(
                                        template.totalAmount,
                                        currency,
                                        useIndianGrouping,
                                    ),
                                    style = ExpressiveTheme.typography.numericTitle.copy(fontWeight = FontWeight.ExtraBold),
                                    color = cs.primary,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    onClick = {
                                        CaisseHaptics.confirm(view, hapticsEnabled)
                                        onLoadTemplate(template)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = cs.primaryContainer,
                                    contentColor = cs.onPrimaryContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("float_load_${template.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Load", style = ExpressiveTheme.typography.labelMediumEmphasized)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        CaisseHaptics.confirm(view, hapticsEnabled)
                                        onDeductTemplate(template)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = cs.secondaryContainer,
                                    contentColor = cs.onSecondaryContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("float_deduct_${template.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Deduct Float", style = ExpressiveTheme.typography.labelMediumEmphasized)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        CaisseHaptics.click(view, hapticsEnabled)
                                        onDeleteTemplate(template.id)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.debitContainer,
                                    contentColor = palette.onDebitContainer,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                                        .testTag("float_delete_${template.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = CaisseIcons.DeleteSweep,
                                            contentDescription = "Delete preset ${template.name}",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
