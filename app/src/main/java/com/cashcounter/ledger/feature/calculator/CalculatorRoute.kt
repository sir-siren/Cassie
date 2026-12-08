package com.cashcounter.ledger.feature.calculator

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.designsystem.LocalAutoClearClipboard
import com.cashcounter.ledger.core.export.CalculationHistoryPdfExporter
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Stateful Calculator feature entry point binding [CalculatorViewModel] and crash-proof platform
 * launchers (SAF PDF export with FileProvider fallback, Clipboard, Toast) to [CalculatorScreen].
 */
@Composable
fun CalculatorRoute(
    viewModel: CalculatorViewModel,
    windowTier: WindowSizeTier,
    onResetCounterCounts: () -> Unit,
    onApplyToCounterTarget: (BigInteger) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val autoClearClipboard = LocalAutoClearClipboard.current
    val pickerGuard = LocalExternalPickerGuard.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler {
            SafePlatformActions.safeToast(context, "Action could not be completed safely")
        }
    }
    var showTapeSheet by remember { mutableStateOf(false) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(safeHandler) {
            val allHistory = runSuspendCatching { viewModel.getAllHistoryForPdf() }.getOrNull()
            if (allHistory == null) {
                SafePlatformActions.safeToast(context, "Could not load calculations for PDF")
                return@launch
            }
            val exportedCount = SafePlatformActions.safeWriteStagedToUri(context, uri, ".pdf") { stream ->
                CalculationHistoryPdfExporter.exportToPdf(allHistory, stream)
            }.getOrDefault(-1)
            if (exportedCount >= 0) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "Exported $exportedCount calculations to PDF")
            } else {
                SafePlatformActions.safeToast(context, "Could not save PDF file")
            }
        }
    }

    val onExportPdf: () -> Unit = remember(
        state.history.size,
        context,
        view,
        hapticsEnabled,
        pdfExportLauncher,
        pickerGuard,
        scope,
        safeHandler,
        viewModel,
    ) {
        {
            if (state.history.isEmpty()) {
                SafePlatformActions.safeToast(context, "Save a calculation first to export PDF")
            } else {
                val fileName = CalculationHistoryPdfExporter.suggestedFileName()
                val launched = SafePlatformActions.safeLaunchCreateDocument(
                    launcher = pdfExportLauncher,
                    suggestedFileName = fileName,
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    scope.launch(safeHandler) {
                        val allHistory = runSuspendCatching { viewModel.getAllHistoryForPdf() }.getOrNull()
                        val bytes = allHistory?.let { CalculationHistoryPdfExporter.renderToPdfBytes(it) }
                        val shared = bytes != null && SafePlatformActions.shareCacheExportFile(
                            context = context,
                            fileName = fileName,
                            mimeType = "application/pdf",
                            bytes = bytes,
                            chooserTitle = "Export Calculator Tape PDF",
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

    val onCopyResult: () -> Unit = remember(state.displayResult, context, autoClearClipboard) {
        {
            ShareUtils.copyToClipboard(
                context = context,
                label = "Caisse Calculation",
                text = state.displayResult,
                toastMessage = "Result copied",
                autoClearClipboard = autoClearClipboard,
            )
        }
    }

    val onResetCountsAction: () -> Unit = remember(onResetCounterCounts, context) {
        {
            onResetCounterCounts()
            SafePlatformActions.safeToast(context, "Counter counts reset")
        }
    }

    val onSendToCounterTarget: () -> Unit = remember(state.numericValue, onApplyToCounterTarget, context) {
        {
            val value = state.numericValue
            if (value != null) {
                val whole = runCatching {
                    value.setScale(0, RoundingMode.HALF_UP).toBigInteger().abs()
                }.getOrNull()
                if (whole != null) {
                    onApplyToCounterTarget(whole)
                    SafePlatformActions.safeToast(context, "Applied as Counter target")
                }
            }
        }
    }

    CalculatorScreen(
        state = state,
        windowTier = windowTier,
        showTapeSheet = showTapeSheet,
        onOpenTape = { showTapeSheet = true },
        onDismissTape = { showTapeSheet = false },
        onCopyResult = onCopyResult,
        onApplyToTarget = onSendToCounterTarget,
        onResetCounts = onResetCountsAction,
        onDigit = viewModel::onDigit,
        onDecimal = viewModel::onDecimal,
        onOperator = viewModel::onOperator,
        onPercent = viewModel::onPercent,
        onBackspace = viewModel::onBackspace,
        onClearAll = viewModel::onClearAll,
        onEquals = viewModel::onEquals,
        onQuickGst = { viewModel.onQuickAddGst(18) },
        onQuickRound = viewModel::onQuickRoundWhole,
        onSelectHistory = {
            viewModel.reuseHistoryItem(it)
            showTapeSheet = false
        },
        onDeleteHistory = viewModel::deleteHistoryItem,
        onClearHistory = viewModel::clearHistory,
        onExportPdf = onExportPdf,
        modifier = modifier,
    )
}
