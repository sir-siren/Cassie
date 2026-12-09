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
import com.cashcounter.ledger.core.export.CalculationHistoryPdfExporter
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.feature.counter.components.NoteSplitterSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger
import java.math.RoundingMode

@Composable
fun CalculatorRoute(
    viewModel: CalculatorViewModel,
    windowTier: WindowSizeTier,
    onResetCounterCounts: () -> Unit,
    onApplyToCounterTarget: (BigInteger) -> Unit,
    onLoadSplitToCounter: ((Map<String, BigInteger>) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val pickerGuard = LocalExternalPickerGuard.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler {
            SafePlatformActions.safeToast(context, "Action could not be completed safely")
        }
    }
    var showTapeSheet by remember { mutableStateOf(false) }
    var showMarginSheet by remember { mutableStateOf(false) }
    var showSplitterSheet by remember { mutableStateOf(false) }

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
            val shopName = state.settings.shopName
            val exportedCount = SafePlatformActions.safeWriteStagedToUri(context, uri, ".pdf") { stream ->
                CalculationHistoryPdfExporter.exportToPdf(allHistory, stream, shopName = shopName)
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
        state.settings.shopName,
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
                        val shopName = state.settings.shopName
                        val bytes = allHistory?.let {
                            withContext(Dispatchers.IO) {
                                CalculationHistoryPdfExporter.renderToPdfBytes(it, shopName = shopName)
                            }
                        }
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

    val onCopyResult: () -> Unit = remember(state.displayResult, context) {
        {
            ShareUtils.copyToClipboard(
                context = context,
                label = "Caisse Calculation",
                text = state.displayResult,
                toastMessage = "Result copied",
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

    val defaultGstRate = state.settings.defaultGstPercent

    CalculatorScreen(
        state = state,
        windowTier = windowTier,
        showTapeSheet = showTapeSheet,
        onOpenTape = { showTapeSheet = true },
        onDismissTape = { showTapeSheet = false },
        onCopyResult = onCopyResult,
        onApplyToTarget = onSendToCounterTarget,
        onOpenSplitter = { showSplitterSheet = true },
        onResetCounts = onResetCountsAction,
        onDigit = viewModel::onDigit,
        onDecimal = viewModel::onDecimal,
        onOperator = viewModel::onOperator,
        onPercent = viewModel::onPercent,
        onBackspace = viewModel::onBackspace,
        onClearAll = viewModel::onClearAll,
        onEquals = viewModel::onEquals,
        onQuickGst = { viewModel.onQuickAddGst(defaultGstRate) },
        onReverseGst = { viewModel.onReverseGst(defaultGstRate) },
        onQuickDiscount = { viewModel.onQuickDiscount(10) },
        onOpenMargin = { showMarginSheet = true },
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

    if (showMarginSheet) {
        CalculatorMarginSheet(
            initialSellValue = state.numericValue,
            useIndianGrouping = state.settings.wordsLanguage.usesIndianGrouping,
            onApplyValue = viewModel::applyMarginValue,
            onDismiss = { showMarginSheet = false },
        )
    }

    if (showSplitterSheet) {
        val roundedAmount = remember(state.numericValue) {
            state.numericValue?.let {
                runCatching { it.setScale(0, RoundingMode.HALF_UP).toBigInteger().abs() }.getOrDefault(BigInteger.ZERO)
            } ?: BigInteger.ZERO
        }
        NoteSplitterSheet(
            initialAmount = roundedAmount,
            availableDrawerCounts = emptyMap(),
            useIndianGrouping = state.settings.wordsLanguage.usesIndianGrouping,
            onLoadToCounter = onLoadSplitToCounter?.let { callback ->
                { counts ->
                    callback(counts)
                    SafePlatformActions.safeToast(context, "Loaded split into Counter")
                }
            },
            onCopyText = { text ->
                ShareUtils.copyToClipboard(
                    context = context,
                    label = "Caisse Note Split",
                    text = text,
                    toastMessage = "Note split copied",
                )
            },
            onDismiss = { showSplitterSheet = false },
        )
    }
}
