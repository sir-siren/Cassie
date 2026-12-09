package com.cashcounter.ledger.feature.counter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.LightRedoContainer
import com.cashcounter.ledger.core.designsystem.LightRedoIcon
import com.cashcounter.ledger.core.designsystem.LightUndoContainer
import com.cashcounter.ledger.core.designsystem.LightUndoIcon
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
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
    onOpenFloatsSheet: () -> Unit,
    onOpenNoteSplitter: () -> Unit,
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
    onUpiChange: (String) -> Unit,
    onCardChange: (String) -> Unit,
    onBankChange: (String) -> Unit,
    onClearDigital: () -> Unit,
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
    var isExpectedFocused by remember { mutableStateOf(false) }

    val dismissKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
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
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    coinStepSize = state.coinStepSize,
                    onCoinStepSizeChange = onCoinStepSizeChange,
                    drawerName = state.drawerName,
                    templateCount = state.drawerTemplates.size,
                    onOpenFloatsSheet = onOpenFloatsSheet,
                    onOpenNoteSplitter = onOpenNoteSplitter,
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
                        onToggleTargetInput = onToggleTargetInput,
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
                        upiAmountText = state.upiAmountText,
                        cardAmountText = state.cardAmountText,
                        bankAmountText = state.bankAmountText,
                        formattedDigitalTotal = state.formattedDigitalTotal,
                        formattedShiftGrandTotal = state.formattedShiftGrandTotal,
                        hasDigitalSettlement = state.hasDigitalSettlement,
                        editingRecordId = state.editingRecordId,
                        hasData = state.hasData,
                        onFlowTypeChange = onFlowTypeChange,
                        onShiftTagChange = onShiftTagChange,
                        onPartyChange = onPartyChange,
                        onRemarkChange = onRemarkChange,
                        onUpiChange = onUpiChange,
                        onCardChange = onCardChange,
                        onBankChange = onBankChange,
                        onClearDigital = onClearDigital,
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
            val useCompactHero = isImeVisible && !isExpectedFocused
            Column(modifier = Modifier.fillMaxSize()) {
                CounterTotalCard(
                    state = state,
                    isExpanded = false,
                    showTargetInput = showTargetInput,
                    isCompactTypingMode = useCompactHero,
                    onToggleTargetInput = onToggleTargetInput,
                    onExpectedChange = onExpectedChange,
                    onClearExpected = onClearExpected,
                    onExpectedFocusChanged = { isExpectedFocused = it },
                    onDismissKeyboard = dismissKeyboard,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
                DenominationList(
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    coinStepSize = state.coinStepSize,
                    onCoinStepSizeChange = onCoinStepSizeChange,
                    drawerName = state.drawerName,
                    templateCount = state.drawerTemplates.size,
                    onOpenFloatsSheet = onOpenFloatsSheet,
                    onOpenNoteSplitter = onOpenNoteSplitter,
                    listState = listState,
                    bottomPadding = bottomClearance + 14.dp,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    footerContent = {
                        Spacer(modifier = Modifier.height(4.dp))
                        RegisterEntryCard(
                            flowType = state.flowType,
                            shiftTag = state.shiftTag,
                            partyName = state.partyName,
                            remark = state.remark,
                            frequentParties = state.frequentParties,
                            upiAmountText = state.upiAmountText,
                            cardAmountText = state.cardAmountText,
                            bankAmountText = state.bankAmountText,
                            formattedDigitalTotal = state.formattedDigitalTotal,
                            formattedShiftGrandTotal = state.formattedShiftGrandTotal,
                            hasDigitalSettlement = state.hasDigitalSettlement,
                            editingRecordId = state.editingRecordId,
                            hasData = state.hasData,
                            onFlowTypeChange = onFlowTypeChange,
                            onShiftTagChange = onShiftTagChange,
                            onPartyChange = onPartyChange,
                            onRemarkChange = onRemarkChange,
                            onUpiChange = onUpiChange,
                            onCardChange = onCardChange,
                            onBankChange = onBankChange,
                            onClearDigital = onClearDigital,
                            onSave = onSave,
                            onCopy = onCopy,
                            onShare = onShare,
                            onShareImage = onShareImage,
                            onExportPdf = onExportPdf,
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
    val isLight = !palette.isDark

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isLight) 8.dp else 6.dp),
    ) {
        if (isLight) {
            Text(
                text = stringResource(R.string.caisse),
                style = ExpressiveTheme.typography.screenHeader,
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LightUndoContainer,
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("counter_undo_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.Undo,
                        contentDescription = "Undo last count change",
                        modifier = Modifier.size(19.dp),
                        tint = if (canUndo) LightUndoIcon else LightUndoIcon.copy(alpha = 0.72f),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LightRedoContainer,
            ) {
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("counter_redo_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.Redo,
                        contentDescription = "Redo count change",
                        modifier = Modifier.size(19.dp),
                        tint = if (canRedo) LightRedoIcon else LightRedoIcon.copy(alpha = 0.72f),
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
                        .size(40.dp)
                        .testTag("counter_clear_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.DeleteSweep,
                        contentDescription = "Clear all counts",
                        modifier = Modifier.size(19.dp),
                        tint = if (hasValues) palette.onDebitContainer else palette.strongBorder,
                    )
                }
            }
        } else {
            ExpressiveCookieBadge(
                containerColor = CaisseBrandMint,
                shape = ExpressiveTheme.shapes.cookie12,
                modifier = Modifier.size(40.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_caisse_logo),
                    contentDescription = "Caisse logo",
                    modifier = Modifier.size(23.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Caisse",
                style = ExpressiveTheme.typography.screenHeader,
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("counter_undo_button"),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.Undo,
                            contentDescription = "Undo last count change",
                            modifier = Modifier.size(18.dp),
                            tint = if (canUndo) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.35f),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("counter_redo_button"),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.Redo,
                            contentDescription = "Redo count change",
                            modifier = Modifier.size(18.dp),
                            tint = if (canRedo) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.35f),
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (hasValues) palette.debitContainer else cs.surfaceContainerHigh,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasValues) palette.debit.copy(alpha = 0.55f) else palette.border,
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
                        imageVector = CaisseIcons.DeleteSweep,
                        contentDescription = "Clear all counts",
                        modifier = Modifier.size(19.dp),
                        tint = if (hasValues) {
                            palette.onDebitContainer
                        } else {
                            cs.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                    )
                }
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
    coinStepSize: Int,
    onCoinStepSizeChange: (Int) -> Unit,
    drawerName: String,
    templateCount: Int,
    onOpenFloatsSheet: () -> Unit,
    onOpenNoteSplitter: () -> Unit,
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
    val onClearFocus: () -> Unit = remember(focusManager) { { focusManager.clearFocus() } }
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    LazyColumn(
        state = listState,
        modifier = modifier.testTag("counter_denomination_list"),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "counter_tools_strip", contentType = "tools_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val toolShape = RoundedCornerShape(if (!palette.isDark) 10.dp else 8.dp)
                val toolBg = if (!palette.isDark) cs.surface else cs.surfaceContainerLow
                val toolBorder = if (!palette.isDark) palette.strongBorder else palette.border
                val toolIconTint = if (!palette.isDark) palette.accent else cs.primary
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onOpenFloatsSheet()
                    },
                    shape = toolShape,
                    color = toolBg,
                    border = BorderStroke(1.dp, toolBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 38.dp)
                        .testTag("counter_floats_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.Layers,
                            contentDescription = null,
                            tint = toolIconTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = styledNumericText(if (templateCount > 0) "$drawerName ($templateCount)" else "$drawerName • Floats"),
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onOpenNoteSplitter()
                    },
                    shape = toolShape,
                    color = toolBg,
                    border = BorderStroke(1.dp, toolBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 38.dp)
                        .testTag("counter_splitter_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.CallSplit,
                            contentDescription = null,
                            tint = toolIconTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Split & Deposit",
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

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
