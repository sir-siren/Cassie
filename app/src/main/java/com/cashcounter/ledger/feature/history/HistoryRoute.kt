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
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.safety.FailsafeEventBus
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
 * launchers (single-slip PDF, Period Audit PDF, PNG slip sharing, Clipboard, Share)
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
    val pickerGuard = LocalExternalPickerGuard.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler { err ->
            FailsafeEventBus.reportThrowable("History action paused", err)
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
            val shopName = state.shopName
            val ok = SafePlatformActions.safeWriteStagedToUri(context, uri, "slip_pdf") { stream ->
                CashSlipPdfExporter.exportSingleSlipToPdf(
                    record = record,
                    wordsLanguage = lang,
                    outputStream = stream,
                    shopName = shopName,
                )
            }.getOrDefault(false)
            if (ok) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "Cash slip saved as PDF")
            } else {
                FailsafeEventBus.report(
                    title = "PDF export couldn't complete",
                    detail = "Unable to write the selected cash slip PDF.",
                )
            }
        }
    }

    val auditPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(safeHandler) {
            val (periodLabel, records) = withContext(Dispatchers.IO) {
                viewModel.getPeriodRecordsForAuditPdf()
            }
            val shopName = state.shopName
            val ok = SafePlatformActions.safeWriteStagedToUri(context, uri, "audit_pdf") { stream ->
                CashSlipPdfExporter.exportRegisterReportToPdf(
                    records = records,
                    outputStream = stream,
                    shopName = shopName,
                    periodLabel = periodLabel,
                )
                true
            }.getOrDefault(false)
            if (ok) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "$periodLabel audit PDF saved (${records.size} slips)")
            } else {
                FailsafeEventBus.report(
                    title = "Audit PDF couldn't complete",
                    detail = "Unable to save the $periodLabel audit report to the chosen folder.",
                )
            }
        }
    }

    HistoryScreen(
        state = state,
        windowTier = windowTier,
        listState = listState,
        onSelectWindow = viewModel::setSummaryWindow,
        onSelectViewMode = viewModel::setViewMode,
        onExportPeriodAuditPdf = {
            val periodSlug = state.filterState.summaryWindow.name.lowercase()
            val fileName = "caisse_audit_${periodSlug}_${System.currentTimeMillis() / 1000L}.pdf"
            val launched = SafePlatformActions.safeLaunchCreateDocument(
                launcher = auditPdfLauncher,
                suggestedFileName = fileName,
                onBeforeLaunch = pickerGuard,
            )
            if (!launched) {
                scope.launch(safeHandler) {
                    val (periodLabel, records) = withContext(Dispatchers.IO) {
                        viewModel.getPeriodRecordsForAuditPdf()
                    }
                    val bytes = withContext(Dispatchers.IO) {
                        runSuspendCatching {
                            CashSlipPdfExporter.renderRegisterReportPdfBytes(
                                records = records,
                                shopName = state.shopName,
                                periodLabel = periodLabel,
                            )
                        }.getOrNull()
                    }
                    val shared = bytes != null && bytes.isNotEmpty() && SafePlatformActions.shareCacheExportFile(
                        context = context,
                        fileName = fileName,
                        mimeType = "application/pdf",
                        bytes = bytes,
                        chooserTitle = "Export $periodLabel Audit PDF",
                        onBeforeLaunch = pickerGuard,
                    )
                    if (shared) {
                        CaisseHaptics.confirm(view, hapticsEnabled)
                    } else {
                        FailsafeEventBus.report(
                            title = "Audit PDF unavailable",
                            detail = "Could not export or share the audit PDF on this device.",
                        )
                    }
                }
            }
        },
        onSearchChange = viewModel::setSearchQuery,
        onFlowFilterChange = viewModel::setFlowFilter,
        onSelectRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.selectRecord(record.id)
        },
        onDismissDetail = { viewModel.selectRecord(null) },
        onStartCompare = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.startCompare(record.id)
            SafePlatformActions.safeToast(context, "Now tap a second slip to compare")
        },
        onClearCompare = viewModel::clearCompare,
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
                text = ReceiptFormatter.formatCashSlip(record, state.wordsLanguage, state.shopName),
                toastMessage = "Cash slip copied",
            )
        },
        onShareRecord = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            pickerGuard()
            ShareUtils.shareText(
                context = context,
                subject = "Caisse Cash Slip",
                text = ReceiptFormatter.formatCashSlip(record, state.wordsLanguage, state.shopName),
            )
        },
        onShareSlipImage = { record ->
            CaisseHaptics.click(view, hapticsEnabled)
            scope.launch(safeHandler) {
                pickerGuard()
                val ok = withContext(Dispatchers.IO) {
                    runSuspendCatching {
                        CashSlipImageExporter.shareSlipImage(
                            context = context,
                            record = record,
                            wordsLanguage = state.wordsLanguage,
                            shopName = state.shopName,
                        )
                    }.getOrDefault(false)
                }
                if (!ok) {
                    FailsafeEventBus.report(
                        title = "Image share unavailable",
                        detail = "Could not render or share the slip image on this device.",
                    )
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
                            CashSlipPdfExporter.renderSingleSlipPdfBytes(
                                record = record,
                                wordsLanguage = state.wordsLanguage,
                                shopName = state.shopName,
                            )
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
                        FailsafeEventBus.report(
                            title = "PDF export unavailable",
                            detail = "Could not export or share the cash slip PDF on this device.",
                        )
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
