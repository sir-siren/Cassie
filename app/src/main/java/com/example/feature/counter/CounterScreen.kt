package com.example.feature.counter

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
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.CaisseBrandMint
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.model.CashFlowType
import com.example.core.model.ShiftTag
import com.example.core.ui.LocalBottomBarClearance
import com.example.core.ui.WindowSizeTier
import com.example.feature.counter.components.CounterTotalCard
import com.example.feature.counter.components.DenominationSectionContainer
import com.example.feature.counter.components.RegisterEntryCard

@Composable
fun CounterScreen(
    state: CashCounterUiState,
    windowTier: WindowSizeTier,
    showTargetInput: Boolean,
    listState: LazyListState,
    onClearAll: () -> Unit,
    onToggleTargetInput: () -> Unit,
    onExpectedChange: (String) -> Unit,
    onClearExpected: () -> Unit,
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
        AnimatedVisibility(
            visible = windowTier.isDualPane || !isImeVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            CounterTopBar(
                hasValues = state.totalPieces.signum() > 0 || state.expectedAmount != null,
                onClearAll = onClearAll,
            )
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
                        editingRecordId = state.editingRecordId,
                        hasData = state.hasData,
                        onFlowTypeChange = onFlowTypeChange,
                        onShiftTagChange = onShiftTagChange,
                        onPartyChange = onPartyChange,
                        onRemarkChange = onRemarkChange,
                        onSave = onSave,
                        onCopy = onCopy,
                        onShare = onShare,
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
                    modifier = Modifier
                        .animateContentSize()
                        .padding(
                            horizontal = 14.dp,
                            vertical = if (useCompactHero) 4.dp else 6.dp,
                        ),
                )
                DenominationList(
                    noteRows = state.noteRows,
                    coinRows = state.coinRows,
                    formattedNotesTotal = state.formattedNotesTotal,
                    formattedCoinsTotal = state.formattedCoinsTotal,
                    noteStepSize = state.noteStepSize,
                    onNoteStepSizeChange = onNoteStepSizeChange,
                    listState = listState,
                    bottomPadding = bottomClearance + 20.dp,
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClearDenomination = onClearDenomination,
                    footerContent = {
                        Spacer(modifier = Modifier.height(8.dp))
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
                            onExportPdf = onExportPdf,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                )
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
            .padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = ExpressiveTheme.shapes.medium,
            color = CaisseBrandMint,
            border = if (!palette.isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)) else null,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.ic_caisse_logo),
                    contentDescription = "Caisse logo",
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Caisse",
                style = ExpressiveTheme.typography.editorialBrand,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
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
                modifier = Modifier.testTag("counter_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Clear all counts",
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

/**
 * Renders Banknotes and Coins in two distinct Material 3 Expressive rounded containers
 * with independent live section totals, Cash Bundle step presets (+1/+10/+50/+100),
 * and smooth IME `Next` keyboard focus traversal across rows.
 */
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
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
