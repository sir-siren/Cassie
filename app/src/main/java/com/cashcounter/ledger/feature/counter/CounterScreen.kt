package com.cashcounter.ledger.feature.counter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.model.CashDrawerProfile
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.feature.counter.components.CounterTotalCard
import com.cashcounter.ledger.feature.counter.components.DenominationSectionContainer
import com.cashcounter.ledger.feature.counter.components.RegisterEntryCard
import kotlinx.coroutines.launch

@Composable
fun CounterScreen(
    state: CashCounterUiState,
    windowTier: WindowSizeTier,
    showTargetInput: Boolean,
    showFloatInput: Boolean,
    listState: LazyListState,
    onClearAll: () -> Unit,
    onSelectDrawer: (CashDrawerProfile) -> Unit,
    onToggleTargetInput: () -> Unit,
    onExpectedChange: (String) -> Unit,
    onClearExpected: () -> Unit,
    onToggleFloatInput: () -> Unit,
    onOpeningFloatChange: (String) -> Unit,
    onDeductFloatChange: (Boolean) -> Unit,
    onClearOpeningFloat: () -> Unit,
    onNoteStepSizeChange: (Int) -> Unit,
    onCountChange: (String, String) -> Unit,
    onStepCount: (String, Int) -> Unit,
    onClearDenomination: (String) -> Unit,
    onFlowTypeChange: (CashFlowType) -> Unit,
    onShiftTagChange: (ShiftTag) -> Unit,
    onPartyChange: (String) -> Unit,
    onRemarkChange: (String) -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareImage: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomClearance = LocalBottomBarClearance.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var isExpectedFocused by remember { mutableStateOf(false) }
    var isFloatFocused by remember { mutableStateOf(false) }

    val dismissKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val cycleStepSize: () -> Unit = remember(state.noteStepSize, onNoteStepSizeChange) {
        {
            val options = CashCounterUiState.BUNDLE_STEP_OPTIONS
            val currentIdx = options.indexOf(state.noteStepSize)
            val nextPreset = options[(currentIdx + 1) % options.size]
            onNoteStepSizeChange(nextPreset)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = windowTier.isDualPane || !isImeVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CounterTopBar(
                    hasValues = state.totalPieces.signum() > 0 || state.expectedAmount != null,
                    onClearAll = onClearAll,
                )
                ExpressiveConnectedButtonGroup(
                    options = CashDrawerProfile.entries,
                    selected = state.activeDrawer,
                    labelOf = { profile ->
                        val hasOtherData = profile != state.activeDrawer && state.drawerHasData[profile.id] == true
                        if (hasOtherData) "${profile.label} •" else profile.label
                    },
                    onSelect = onSelectDrawer,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    itemTestTag = { "counter_drawer_${it.id}" },
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 4.dp),
                )
            }
        }

        if (windowTier.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DenominationList(
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    listState = listState,
                    bottomPadding = 24.dp,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    footerContent = null,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                )
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CounterTotalCard(
                        state = state,
                        isExpanded = true,
                        showTargetInput = showTargetInput,
                        showFloatInput = showFloatInput,
                        onToggleTargetInput = onToggleTargetInput,
                        onExpectedChange = onExpectedChange,
                        onClearExpected = onClearExpected,
                        onToggleFloatInput = onToggleFloatInput,
                        onOpeningFloatChange = onOpeningFloatChange,
                        onDeductFloatChange = onDeductFloatChange,
                        onClearOpeningFloat = onClearOpeningFloat,
                        onDismissKeyboard = dismissKeyboard,
                    )
                    RegisterEntryCard(
                        flowType = state.flowType,
                        shiftTag = state.shiftTag,
                        partyName = state.partyName,
                        remark = state.remark,
                        editingRecordId = state.editingRecordId,
                        hasData = state.hasData,
                        onFlowTypeChange = onFlowTypeChange,
                        onShiftTagChange = onShiftTagChange,
                        onPartyChange = onPartyChange,
                        onRemarkChange = onRemarkChange,
                        onSave = onSave,
                        onCopy = onCopy,
                        onShare = onShare,
                        onShareImage = onShareImage,
                        onExportPdf = onExportPdf,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        } else {
            val useCompactHero = isImeVisible && !isExpectedFocused && !isFloatFocused
            Column(modifier = Modifier.fillMaxSize()) {
                CounterTotalCard(
                    state = state,
                    isExpanded = false,
                    showTargetInput = showTargetInput,
                    showFloatInput = showFloatInput,
                    isCompactTypingMode = useCompactHero,
                    onToggleTargetInput = onToggleTargetInput,
                    onExpectedChange = onExpectedChange,
                    onClearExpected = onClearExpected,
                    onToggleFloatInput = onToggleFloatInput,
                    onOpeningFloatChange = onOpeningFloatChange,
                    onDeductFloatChange = onDeductFloatChange,
                    onClearOpeningFloat = onClearOpeningFloat,
                    onExpectedFocusChanged = { isExpectedFocused = it },
                    onFloatFocusChanged = { isFloatFocused = it },
                    onDismissKeyboard = dismissKeyboard,
                    modifier = Modifier
                        .animateContentSize()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                )
                DenominationList(
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    listState = listState,
                    bottomPadding = bottomClearance + 16.dp,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    footerContent = {
                        Spacer(modifier = Modifier.height(6.dp))
                        RegisterEntryCard(
                            flowType = state.flowType,
                            shiftTag = state.shiftTag,
                            partyName = state.partyName,
                            remark = state.remark,
                            editingRecordId = state.editingRecordId,
                            hasData = state.hasData,
                            onFlowTypeChange = onFlowTypeChange,
                            onShiftTagChange = onShiftTagChange,
                            onPartyChange = onPartyChange,
                            onRemarkChange = onRemarkChange,
                            onSave = onSave,
                            onCopy = onCopy,
                            onShare = onShare,
                            onShareImage = onShareImage,
                            onExportPdf = onExportPdf,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                )

                // Thumb-Zone Bottom Command Dock: always reachable with one hand!
                AnimatedVisibility(
                    visible = !isImeVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    CounterThumbCommandDock(
                        stepSize = state.noteStepSize,
                        hasData = state.hasData,
                        isEditing = state.editingRecordId > 0L,
                        onCycleStep = cycleStepSize,
                        onJumpToDetails = {
                            scope.launch {
                                val footerIndex = if (state.coinRows.isNotEmpty()) 2 else 1
                                listState.animateScrollToItem(footerIndex)
                            }
                        },
                        onSave = onSave,
                    )
                }
            }
        }
    }
}

/**
 * Ergonomic Thumb-Zone Command Dock anchored directly above the bottom navigation bar.
 * Lets cashiers cycle bundle step size, jump to party/shift details, or save a slip
 * in a single thumb tap from anywhere in the denomination list.
 */
@Composable
private fun CounterThumbCommandDock(
    stepSize: Int,
    hasData: Boolean,
    isEditing: Boolean,
    onCycleStep: () -> Unit,
    onJumpToDetails: () -> Unit,
    onSave: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        color = if (palette.isDark) cs.surfaceContainerLow else cs.surfaceContainerLowest,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("counter_thumb_dock"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.55f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onCycleStep()
                    },
                    shape = ExpressiveTheme.shapes.full,
                    color = palette.notesBadgeBg,
                    contentColor = palette.notesBadgeFg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("counter_dock_step_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Cycle step size",
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (stepSize == 1) "±1" else "+$stepSize",
                            style = ExpressiveTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onJumpToDetails()
                    },
                    shape = ExpressiveTheme.shapes.full,
                    color = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    border = BorderStroke(0.75.dp, palette.border.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("counter_dock_details_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = "Add party or shift tag",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Tag",
                            style = ExpressiveTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                        )
                    }
                }

                ExpressiveMorphButton(
                    onClick = onSave,
                    enabled = hasData,
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    hapticStyle = HapticStyle.CONFIRM,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("counter_quick_save_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEditing) "Update Slip" else "Save Slip",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CounterTopBar(
    hasValues: Boolean,
    onClearAll: () -> Unit,
) {
    val palette = ExpressiveTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = ExpressiveTheme.shapes.medium,
            color = CaisseBrandMint,
            border = if (!palette.isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)) else null,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.ic_caisse_logo),
                    contentDescription = "Caisse logo",
                    modifier = Modifier.size(23.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Caisse",
            style = ExpressiveTheme.typography.editorialBrand,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = ExpressiveTheme.shapes.full,
            color = if (hasValues) palette.debitContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                width = 1.dp,
                color = if (hasValues) palette.debit.copy(alpha = 0.35f) else palette.border.copy(alpha = 0.5f),
            ),
        ) {
            IconButton(
                onClick = onClearAll,
                enabled = hasValues,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("counter_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Clear all counts",
                    modifier = Modifier.size(20.dp),
                    tint = if (hasValues) {
                        palette.onDebitContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    },
                )
            }
        }
    }
}

@Composable
private fun DenominationList(
    noteRows: List<DenominationRowState>,
    coinRows: List<DenominationRowState>,
    formattedNotesTotal: String,
    formattedCoinsTotal: String,
    noteStepSize: Int,
    onNoteStepSizeChange: (Int) -> Unit,
    listState: LazyListState,
    bottomPadding: Dp,
    onCountChange: (String, String) -> Unit,
    onStepCount: (String, Int) -> Unit,
    onClearDenomination: (String) -> Unit,
    footerContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val totalRowCount = noteRows.size + coinRows.size
    val focusRequesters = remember(totalRowCount) {
        List(totalRowCount) { FocusRequester() }
    }
    val focusManager = LocalFocusManager.current

    LazyColumn(
        state = listState,
        modifier = modifier.testTag("counter_denomination_list"),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "notes_container", contentType = "denomination_container") {
            DenominationSectionContainer(
                title = "NOTES",
                subtitle = "Banknotes",
                isCoinsSection = false,
                icon = Icons.Filled.Payments,
                formattedSectionTotal = formattedNotesTotal,
                rows = noteRows,
                stepMagnitude = noteStepSize,
                showBundlePresets = true,
                onStepMagnitudeChange = onNoteStepSizeChange,
                focusRequesters = focusRequesters,
                focusOffset = 0,
                totalFocusCount = totalRowCount,
                onClearFocus = { focusManager.clearFocus() },
                onCountChange = onCountChange,
                onStepCount = onStepCount,
                onClearDenomination = onClearDenomination,
                modifier = Modifier.testTag("counter_notes_container"),
            )
        }

        if (coinRows.isNotEmpty()) {
            item(key = "coins_container", contentType = "denomination_container") {
                DenominationSectionContainer(
                    title = "COINS",
                    subtitle = "Metallic Coins",
                    isCoinsSection = true,
                    icon = Icons.Filled.MonetizationOn,
                    formattedSectionTotal = formattedCoinsTotal,
                    rows = coinRows,
                    stepMagnitude = 1,
                    showBundlePresets = false,
                    onStepMagnitudeChange = null,
                    focusRequesters = focusRequesters,
                    focusOffset = noteRows.size,
                    totalFocusCount = totalRowCount,
                    onClearFocus = { focusManager.clearFocus() },
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    modifier = Modifier.testTag("counter_coins_container"),
                )
            }
        }

        if (footerContent != null) {
            item(key = "counter_footer", contentType = "footer") {
                footerContent()
            }
        }
    }
}
