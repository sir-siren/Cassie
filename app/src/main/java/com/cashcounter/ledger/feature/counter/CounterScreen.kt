package com.cashcounter.ledger.feature.counter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.DarkRedoContainer
import com.cashcounter.ledger.core.designsystem.DarkRedoIcon
import com.cashcounter.ledger.core.designsystem.DarkUndoContainer
import com.cashcounter.ledger.core.designsystem.DarkUndoIcon
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.LightRedoContainer
import com.cashcounter.ledger.core.designsystem.LightRedoIcon
import com.cashcounter.ledger.core.designsystem.LightUndoContainer
import com.cashcounter.ledger.core.designsystem.LightUndoIcon
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.feature.counter.components.CounterTotalCard
import com.cashcounter.ledger.feature.counter.components.DenominationSectionContainer
import com.cashcounter.ledger.feature.counter.components.RegisterEntryCard

@Composable
fun CounterScreen(
    state: CashCounterUiState,
    windowTier: WindowSizeTier,
    showTargetInput: Boolean,
    listState: LazyListState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearAll: () -> Unit,
    onToggleTargetInput: () -> Unit,
    onExpectedChange: (String) -> Unit,
    onClearExpected: () -> Unit,
    onNoteStepSizeChange: (Int) -> Unit,
    onCoinStepSizeChange: (Int) -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val bottomClearance = LocalBottomBarClearance.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isExpectedFocused by remember { mutableStateOf(false) }

    LaunchedEffect(showTargetInput) {
        if (!showTargetInput) {
            isExpectedFocused = false
        }
    }

    val dismissKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    val handleToggleTargetInput: () -> Unit = remember(showTargetInput, dismissKeyboard, onToggleTargetInput) {
        {
            if (showTargetInput) {
                isExpectedFocused = false
                dismissKeyboard()
            }
            onToggleTargetInput()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (windowTier.isDualPane || !isImeVisible) {
            CounterTopBar(
                hasValues = state.hasData || state.expectedAmount != null,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onUndo = onUndo,
                onRedo = onRedo,
                onClearAll = onClearAll,
            )
        }

        if (windowTier.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DenominationList(
                    currencySymbol = state.currency.symbol,
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    coinStepSize = state.coinStepSize,
                    onCoinStepSizeChange = onCoinStepSizeChange,
                    listState = listState,
                    bottomPadding = 24.dp,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    rareNoteFootnote = state.currency.rareNoteFootnote,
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
                        onToggleTargetInput = handleToggleTargetInput,
                        onExpectedChange = onExpectedChange,
                        onClearExpected = onClearExpected,
                        onDismissKeyboard = dismissKeyboard,
                    )
                    RegisterEntryCard(
                        flowType = state.flowType,
                        shiftTag = state.shiftTag,
                        partyName = state.partyName,
                        remark = state.remark,
                        frequentParties = state.frequentParties,
                        editingRecordId = state.editingRecordId,
                        hasData = state.hasData,
                        onFlowTypeChange = onFlowTypeChange,
                        onShiftTagChange = onShiftTagChange,
                        onPartyChange = onPartyChange,
                        onRemarkChange = onRemarkChange,
                        onSave = onSave,
                        onCopy = onCopy,
                        onShare = onShare,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        } else {
            val useCompactHero = isImeVisible && !isExpectedFocused
            Column(modifier = Modifier.fillMaxSize()) {
                CounterTotalCard(
                    state = state,
                    isExpanded = false,
                    showTargetInput = showTargetInput,
                    isCompactTypingMode = useCompactHero,
                    onToggleTargetInput = handleToggleTargetInput,
                    onExpectedChange = onExpectedChange,
                    onClearExpected = onClearExpected,
                    onExpectedFocusChanged = { isExpectedFocused = it },
                    onDismissKeyboard = dismissKeyboard,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                )
                DenominationList(
                    currencySymbol = state.currency.symbol,
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    coinStepSize = state.coinStepSize,
                    onCoinStepSizeChange = onCoinStepSizeChange,
                    listState = listState,
                    bottomPadding = bottomClearance + 14.dp,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    rareNoteFootnote = state.currency.rareNoteFootnote,
                    footerContent = {
                        Spacer(modifier = Modifier.height(4.dp))
                        RegisterEntryCard(
                            flowType = state.flowType,
                            shiftTag = state.shiftTag,
                            partyName = state.partyName,
                            remark = state.remark,
                            frequentParties = state.frequentParties,
                            editingRecordId = state.editingRecordId,
                            hasData = state.hasData,
                            onFlowTypeChange = onFlowTypeChange,
                            onShiftTagChange = onShiftTagChange,
                            onPartyChange = onPartyChange,
                            onRemarkChange = onRemarkChange,
                            onSave = onSave,
                            onCopy = onCopy,
                            onShare = onShare,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CounterTopBar(
    hasValues: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearAll: () -> Unit,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val isDark = palette.isDark
    val undoBg = if (isDark) DarkUndoContainer else LightUndoContainer
    val undoFg = if (isDark) DarkUndoIcon else LightUndoIcon
    val redoBg = if (isDark) DarkRedoContainer else LightRedoContainer
    val redoFg = if (isDark) DarkRedoIcon else LightRedoIcon

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.caisse),
            style = ExpressiveTheme.typography.screenHeader,
            color = cs.onBackground,
            modifier = Modifier.weight(1f),
        )
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = undoBg,
                border = if (isDark) BorderStroke(1.dp, undoFg.copy(alpha = 0.25f)) else null,
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("counter_undo_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.Undo,
                        contentDescription = "Undo last count change",
                        modifier = Modifier.size(18.dp),
                        tint = if (canUndo) undoFg else undoFg.copy(alpha = 0.55f),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = redoBg,
                border = if (isDark) BorderStroke(1.dp, redoFg.copy(alpha = 0.25f)) else null,
            ) {
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("counter_redo_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.Redo,
                        contentDescription = "Redo count change",
                        modifier = Modifier.size(18.dp),
                        tint = if (canRedo) redoFg else redoFg.copy(alpha = 0.55f),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (hasValues) palette.debitContainer else cs.surface,
                border = BorderStroke(
                    width = 1.25.dp,
                    color = if (hasValues) palette.calc.pinkBorder else palette.strongBorder,
                ),
            ) {
                IconButton(
                    onClick = onClearAll,
                    enabled = hasValues,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("counter_clear_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.DeleteSweep,
                        contentDescription = "Clear all counts",
                        modifier = Modifier.size(18.dp),
                        tint = if (hasValues) palette.onDebitContainer else cs.onSurface.copy(alpha = 0.6f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DenominationList(
    currencySymbol: String,
    noteRows: List<DenominationRowState>,
    coinRows: List<DenominationRowState>,
    formattedNotesTotal: String,
    formattedCoinsTotal: String,
    noteStepSize: Int,
    onNoteStepSizeChange: (Int) -> Unit,
    coinStepSize: Int,
    onCoinStepSizeChange: (Int) -> Unit,
    listState: LazyListState,
    bottomPadding: Dp,
    onCountChange: (String, String) -> Unit,
    onStepCount: (String, Int) -> Unit,
    onClearDenomination: (String) -> Unit,
    rareNoteFootnote: String,
    footerContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val totalRowCount = noteRows.size + coinRows.size
    val focusRequesters = remember(totalRowCount) {
        List(totalRowCount) { FocusRequester() }
    }
    val focusManager = LocalFocusManager.current
    val onClearFocus: () -> Unit = remember(focusManager) { { focusManager.clearFocus() } }
    val compact = ExpressiveTheme.compactDensity

    LazyColumn(
        state = listState,
        modifier = modifier.testTag("counter_denomination_list"),
        contentPadding = PaddingValues(top = if (compact) 7.dp else 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 14.dp),
    ) {
        if (noteRows.isNotEmpty()) {
            item(key = "notes_container", contentType = "denomination_container") {
                DenominationSectionContainer(
                    title = "NOTES",
                    subtitle = "Banknotes",
                    isCoinsSection = false,
                    icon = CaisseIcons.PaymentsFilled,
                    formattedSectionTotal = formattedNotesTotal,
                    rows = noteRows,
                    stepMagnitude = noteStepSize,
                    showBundlePresets = true,
                    onStepMagnitudeChange = onNoteStepSizeChange,
                    focusRequesters = focusRequesters,
                    focusOffset = 0,
                    totalFocusCount = totalRowCount,
                    onClearFocus = onClearFocus,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    currencySymbol = currencySymbol,
                    modifier = Modifier.testTag("counter_notes_container"),
                )
            }
        }

        if (coinRows.isNotEmpty()) {
            item(key = "coins_container", contentType = "denomination_container") {
                DenominationSectionContainer(
                    title = "COINS",
                    subtitle = "Metallic Coins",
                    isCoinsSection = true,
                    icon = CaisseIcons.MonetizationOn,
                    formattedSectionTotal = formattedCoinsTotal,
                    rows = coinRows,
                    stepMagnitude = coinStepSize,
                    showBundlePresets = true,
                    onStepMagnitudeChange = onCoinStepSizeChange,
                    focusRequesters = focusRequesters,
                    focusOffset = noteRows.size,
                    totalFocusCount = totalRowCount,
                    onClearFocus = onClearFocus,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    currencySymbol = currencySymbol,
                    modifier = Modifier.testTag("counter_coins_container"),
                )
            }
        }

        if (rareNoteFootnote.isNotBlank()) {
            item(key = "rare_note_footnote", contentType = "footnote") {
                Text(
                    text = rareNoteFootnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .testTag("counter_rare_note_footnote"),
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
