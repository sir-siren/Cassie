package com.cashcounter.ledger.feature.history

import android.net.Uri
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
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.designsystem.LocalAutoClearClipboard
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Stateful History feature entry point binding [HistoryViewModel] and crash-proof platform
 * launchers (SAF PDF export with FileProvider fallback, PNG slip sharing, Clipboard, Share)
 * to the stateless [HistoryScreen].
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
    val autoClearClipboard = LocalAutoClearClipboard.current
    val pickerGuard = LocalExternalPickerGuard.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler {
            SafePlatformActions.safeToast(context, "Action could not be completed safely")
        }
    }
    var pendingPdfRecord by remember { mutableStateOf<CashCountRecord?>(null) }

    val slipPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        val record = pendingPdfRecord
        pendingPdfRecord = null
        if (uri == null || record == null) return@rememberLauncherForActivityResult
        scope.launch(safeHandler) {
            val lang = state.wordsLanguage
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
                context = context,
                label = "Caisse Cash Slip",
                text = ReceiptFormatter.formatCashSlip(record, state.wordsLanguage),
                toastMessage = "Cash slip copied",
                autoClearClipboard = autoClearClipboard,
            )
        },
        onShareRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            pickerGuard()
            ShareUtils.shareText(
                context = context,
                subject = "Caisse Cash Slip",
                text = ReceiptFormatter.formatCashSlip(record, state.wordsLanguage),
            )
        },
        onShareSlipImage = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            scope.launch(safeHandler) {
                pickerGuard()
                val ok = withContext(Dispatchers.IO) {
                    runSuspendCatching {
                        CashSlipImageExporter.shareSlipImage(context, record, state.wordsLanguage)
                    }.getOrDefault(false)
                }
                if (!ok) {
                    SafePlatformActions.safeToast(context, "Could not share slip image")
                }
            }
        },
        onExportSlipPdf = { record ->
            val fileName = CashSlipPdfExporter.suggestedSlipFileName(record.timestamp)
            pendingPdfRecord = record
            val launched = SafePlatformActions.safeLaunchCreateDocument(
                launcher = slipPdfLauncher,
                suggestedFileName = fileName,
                onBeforeLaunch = pickerGuard,
            )
            if (!launched) {
                pendingPdfRecord = null
                scope.launch(safeHandler) {
                    val bytes = withContext(Dispatchers.IO) {
                        runSuspendCatching {
                            CashSlipPdfExporter.renderSingleSlipPdfBytes(record, state.wordsLanguage)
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
        },
        onDeleteRecord = { record ->
            CaisseHaptics.heavyClear(view, hapticsEnabled)
            viewModel.deleteRecord(record.id)
        },
        modifier = modifier,
    )
}
