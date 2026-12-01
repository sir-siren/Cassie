package com.cashcounter.ledger.feature.history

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Stateful History feature entry point binding [HistoryViewModel] and platform launchers
 * (SAF PDF export, PNG slip sharing, Clipboard, Share, Toast) to the stateless [HistoryScreen].
 */
@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    windowTier: WindowSizeTier,
    onReloadInCounter: (CashCountRecord) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scope = rememberCoroutineScope()
    var pendingPdfRecord by remember { mutableStateOf<CashCountRecord?>(null) }

    val slipPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        val record = pendingPdfRecord
        pendingPdfRecord = null
        if (uri == null || record == null) return@rememberLauncherForActivityResult
        scope.launch {
            val lang = state.wordsLanguage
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

    HistoryScreen(
        state = state,
        windowTier = windowTier,
        listState = listState,
        onSelectWindow = viewModel::setSummaryWindow,
        onSearchChange = viewModel::setSearchQuery,
        onFlowFilterChange = viewModel::setFlowFilter,
        onSelectRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.selectRecord(record.id)
        },
        onDismissDetail = { viewModel.selectRecord(null) },
        onLoadMore = viewModel::loadMore,
        onReloadRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.selectRecord(null)
            onReloadInCounter(record)
        },
        onCopyRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            ShareUtils.copyToClipboard(
                context,
                "Caisse Cash Slip",
                ReceiptFormatter.formatCashSlip(record, state.wordsLanguage),
                "Cash slip copied",
            )
        },
        onShareRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            ShareUtils.shareText(
                context,
                "Caisse Cash Slip",
                ReceiptFormatter.formatCashSlip(record, state.wordsLanguage),
            )
        },
        onShareSlipImage = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    CashSlipImageExporter.shareSlipImage(context, record, state.wordsLanguage)
                }
                if (!ok) {
                    Toast.makeText(context, "Could not share slip image", Toast.LENGTH_SHORT).show()
                }
            }
        },
        onExportSlipPdf = { record ->
            pendingPdfRecord = record
            slipPdfLauncher.launch(CashSlipPdfExporter.suggestedSlipFileName(record.timestamp))
        },
        onDeleteRecord = { record ->
            CaisseHaptics.heavyClear(view, hapticsEnabled)
            viewModel.deleteRecord(record.id)
        },
        modifier = modifier,
    )
}
