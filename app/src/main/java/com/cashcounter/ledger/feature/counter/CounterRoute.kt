package com.cashcounter.ledger.feature.counter

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Stateful Counter feature entry point that binds [CashCounterViewModel] and platform launchers
 * (SAF PDF export, PNG slip sharing, Clipboard, Share, Toast) to the pure stateless [CounterScreen].
 */
@Composable
fun CounterRoute(
    viewModel: CashCounterViewModel,
    windowTier: WindowSizeTier,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scope = rememberCoroutineScope()
    var showTargetInput by rememberSaveable { mutableStateOf(false) }
    var showFloatInput by rememberSaveable { mutableStateOf(false) }

    val slipPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val record = viewModel.buildCurrentRecord()
            val lang = state.settings.wordsLanguage
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        CashSlipPdfExporter.exportSingleSlipToPdf(record, lang, stream)
                    } ?: false
                }.getOrDefault(false)
            }
            if (ok) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                Toast.makeText(context, "Cash slip saved as PDF", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not save PDF file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val onSave: () -> Unit = remember(viewModel, context) {
        {
            viewModel.saveCurrentCount {
                Toast.makeText(context, "Saved to history", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val onCopy: () -> Unit = remember(viewModel, context) {
        {
            ShareUtils.copyToClipboard(
                context = context,
                label = "Caisse Cash Count",
                text = viewModel.buildFormattedSlip(),
                toastMessage = "Cash breakdown copied",
            )
        }
    }
    val onShare: () -> Unit = remember(viewModel, context) {
        {
            ShareUtils.shareText(
                context = context,
                subject = "Caisse Cash Slip",
                text = viewModel.buildFormattedSlip(),
            )
        }
    }
    val onShareImage: () -> Unit = remember(state.hasData, state.deductOpeningFloat, state.openingFloat, state.settings.wordsLanguage, viewModel, context, scope) {
        {
            if (!state.hasData) {
                Toast.makeText(context, "Enter counts first to share image", Toast.LENGTH_SHORT).show()
            } else {
                scope.launch {
                    val record = viewModel.buildCurrentRecord()
                    val lang = state.settings.wordsLanguage
                    val floatToInclude = if (state.deductOpeningFloat) state.openingFloat else null
                    val ok = withContext(Dispatchers.IO) {
                        CashSlipImageExporter.shareSlipImage(context, record, lang, floatToInclude)
                    }
                    if (!ok) {
                        Toast.makeText(context, "Could not share slip image", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    val onExportPdf: () -> Unit = remember(state.hasData, context, slipPdfLauncher) {
        {
            if (!state.hasData) {
                Toast.makeText(context, "Enter counts first to export PDF", Toast.LENGTH_SHORT).show()
            } else {
                slipPdfLauncher.launch(CashSlipPdfExporter.suggestedSlipFileName())
            }
        }
    }
    val onClearAll: () -> Unit = remember(viewModel, view, hapticsEnabled) {
        {
            CaisseHaptics.heavyClear(view, hapticsEnabled)
            viewModel.clearAll()
        }
    }

    CounterScreen(
        state = state,
        windowTier = windowTier,
        showTargetInput = showTargetInput || state.expectedAmount != null,
        showFloatInput = showFloatInput,
        listState = listState,
        onClearAll = onClearAll,
        onSelectDrawer = viewModel::selectDrawer,
        onToggleTargetInput = {
            CaisseHaptics.tick(view, hapticsEnabled)
            showTargetInput = !showTargetInput
            if (showTargetInput) showFloatInput = false
        },
        onExpectedChange = viewModel::setExpectedAmount,
        onClearExpected = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.clearExpectedAmount()
            showTargetInput = false
        },
        onToggleFloatInput = {
            CaisseHaptics.tick(view, hapticsEnabled)
            showFloatInput = !showFloatInput
            if (showFloatInput) showTargetInput = false
        },
        onOpeningFloatChange = viewModel::setOpeningFloat,
        onDeductFloatChange = viewModel::setDeductOpeningFloat,
        onClearOpeningFloat = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.clearOpeningFloat()
            showFloatInput = false
        },
        onNoteStepSizeChange = viewModel::setNoteStepSize,
        onCountChange = viewModel::setCount,
        onStepCount = viewModel::stepCount,
        onClearDenomination = viewModel::clearDenomination,
        onFlowTypeChange = viewModel::setFlowType,
        onShiftTagChange = viewModel::setShiftTag,
        onPartyChange = viewModel::setPartyName,
        onRemarkChange = viewModel::setRemark,
        onSave = onSave,
        onCopy = onCopy,
        onShare = onShare,
        onShareImage = onShareImage,
        onExportPdf = onExportPdf,
        modifier = modifier,
    )
}
