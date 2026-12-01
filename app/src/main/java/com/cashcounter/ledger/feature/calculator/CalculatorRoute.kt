package com.cashcounter.ledger.feature.calculator

import android.net.Uri
import android.widget.Toast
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
import com.cashcounter.ledger.core.export.CalculationHistoryPdfExporter
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Stateful Calculator feature entry point binding [CalculatorViewModel] and platform launchers
 * (SAF PDF export, Clipboard, Toast) to the stateless [CalculatorScreen].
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
    val scope = rememberCoroutineScope()
    var showTapeSheet by remember { mutableStateOf(false) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val allHistory = viewModel.getAllHistoryForPdf()
            val exportedCount = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        CalculationHistoryPdfExporter.exportToPdf(allHistory, stream)
                    } ?: -1
                }.getOrDefault(-1)
            }
            if (exportedCount >= 0) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                Toast.makeText(
                    context,
                    "Exported $exportedCount calculations to PDF",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(context, "Could not save PDF file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val onExportPdf: () -> Unit = remember(state.history.size, context, pdfExportLauncher) {
        {
            if (state.history.isEmpty()) {
                Toast.makeText(context, "Save a calculation first to export PDF", Toast.LENGTH_SHORT).show()
            } else {
                pdfExportLauncher.launch(CalculationHistoryPdfExporter.suggestedFileName())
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
            Toast.makeText(context, "Counter counts reset", Toast.LENGTH_SHORT).show()
        }
    }

    val onSendToCounterTarget: () -> Unit = remember(state.numericValue, onApplyToCounterTarget, context) {
        {
            val value = state.numericValue
            if (value != null) {
                val whole = value.setScale(0, RoundingMode.HALF_UP).toBigInteger().abs()
                onApplyToCounterTarget(whole)
                Toast.makeText(context, "Applied as Counter target", Toast.LENGTH_SHORT).show()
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
