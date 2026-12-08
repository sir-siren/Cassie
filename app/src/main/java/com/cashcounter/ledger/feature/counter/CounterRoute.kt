package com.cashcounter.ledger.feature.counter

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Stateful Counter feature entry point that binds [CashCounterViewModel] and crash-proof platform
 * launchers (SAF PDF export with FileProvider Share fallback, PNG slip sharing, Clipboard, Share)
 * to the pure stateless [CounterScreen].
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
    val pickerGuard = LocalExternalPickerGuard.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler {
            SafePlatformActions.safeToast(context, "Action could not be completed safely")
        }
    }
    var showTargetInput by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.flushPendingDraft()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val slipPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(safeHandler) {
            val record = viewModel.buildCurrentRecord()
            val lang = state.settings.wordsLanguage
            val ok = SafePlatformActions.safeWriteStagedToUri(context, uri, ".pdf") { stream ->
                CashSlipPdfExporter.exportSingleSlipToPdf(record, lang, stream)
            }.getOrDefault(false)
            if (ok) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "Cash slip saved as PDF")
            } else {
                SafePlatformActions.safeToast(context, "Could not save PDF file")
            }
        }
    }

    val onSave: () -> Unit = remember(viewModel, context) {
        {
            viewModel.saveCurrentCount {
                SafePlatformActions.safeToast(context, "Saved to history")
            }
        }
    }
    val onCopy: () -> Unit = remember(viewModel, context, state.settings.autoClearClipboard) {
        {
            ShareUtils.copyToClipboard(
                context = context,
                label = "Caisse Cash Count",
                text = viewModel.buildFormattedSlip(),
                toastMessage = "Cash breakdown copied",
                autoClearClipboard = state.settings.autoClearClipboard,
            )
        }
    }
    val onShare: () -> Unit = remember(viewModel, context, pickerGuard) {
        {
            pickerGuard()
            ShareUtils.shareText(
                context = context,
                subject = "Caisse Cash Slip",
                text = viewModel.buildFormattedSlip(),
            )
        }
    }
    val onShareImage: () -> Unit = remember(
        state.hasData,
        state.settings.wordsLanguage,
        viewModel,
        context,
        scope,
        safeHandler,
        pickerGuard,
    ) {
        {
            if (!state.hasData) {
                SafePlatformActions.safeToast(context, "Enter counts first to share image")
            } else {
                scope.launch(safeHandler) {
                    val record = viewModel.buildCurrentRecord()
                    val lang = state.settings.wordsLanguage
                    pickerGuard()
                    val ok = withContext(Dispatchers.IO) {
                        runSuspendCatching {
                            CashSlipImageExporter.shareSlipImage(context, record, lang)
                        }.getOrDefault(false)
                    }
                    if (!ok) {
                        SafePlatformActions.safeToast(context, "Could not share slip image")
                    }
                }
            }
        }
    }
    val onExportPdf: () -> Unit = remember(
        state.hasData,
        state.settings.wordsLanguage,
        viewModel,
        context,
        view,
        hapticsEnabled,
        slipPdfLauncher,
        pickerGuard,
        scope,
        safeHandler,
    ) {
        {
            if (!state.hasData) {
                SafePlatformActions.safeToast(context, "Enter counts first to export PDF")
            } else {
                val fileName = CashSlipPdfExporter.suggestedSlipFileName()
                val launched = SafePlatformActions.safeLaunchCreateDocument(
                    launcher = slipPdfLauncher,
                    suggestedFileName = fileName,
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    scope.launch(safeHandler) {
                        val record = viewModel.buildCurrentRecord()
                        val lang = state.settings.wordsLanguage
                        val bytes = withContext(Dispatchers.IO) {
                            runSuspendCatching {
                                CashSlipPdfExporter.renderSingleSlipPdfBytes(record, lang)
                            }.getOrNull()
                        }
                        val shared = bytes != null && bytes.isNotEmpty() && SafePlatformActions.shareCacheExportFile(
                            context = context,
                            fileName = fileName,
                            mimeType = "application/pdf",
                            bytes = bytes,
                            chooserTitle = "Export Cash Slip PDF",
                            onBeforeLaunch = pickerGuard,
                        )
                        if (shared) {
                            CaisseHaptics.confirm(view, hapticsEnabled)
                        } else {
                            SafePlatformActions.safeToast(context, "Could not export PDF on this device")
                        }
                    }
                }
            }
        }
    }
    val onClearAll: () -> Unit = remember(viewModel, view, hapticsEnabled) {
        {
            CaisseHaptics.heavyClear(view, hapticsEnabled)
            viewModel.clearAll()
        }
    }
    val onToggleTargetInput: () -> Unit = remember(view, hapticsEnabled) {
        {
            CaisseHaptics.tick(view, hapticsEnabled)
            showTargetInput = !showTargetInput
        }
    }
    val onClearExpected: () -> Unit = remember(viewModel, view, hapticsEnabled) {
        {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.clearExpectedAmount()
            showTargetInput = false
        }
    }

    CounterScreen(
        state = state,
        windowTier = windowTier,
        showTargetInput = showTargetInput || state.expectedAmount != null,
        listState = listState,
        onClearAll = onClearAll,
        onToggleTargetInput = onToggleTargetInput,
        onExpectedChange = viewModel::setExpectedAmount,
        onClearExpected = onClearExpected,
        onNoteStepSizeChange = viewModel::setNoteStepSize,
        onCoinStepSizeChange = viewModel::setCoinStepSize,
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
