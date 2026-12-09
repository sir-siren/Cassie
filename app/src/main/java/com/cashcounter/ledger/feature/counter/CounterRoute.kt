package com.cashcounter.ledger.feature.counter

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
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
import com.cashcounter.ledger.feature.counter.components.CounterFloatTemplatesSheet
import com.cashcounter.ledger.feature.counter.components.NoteSplitterSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger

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
    var showFloatsSheet by rememberSaveable { mutableStateOf(false) }
    var showSplitterSheet by rememberSaveable { mutableStateOf(false) }
    var showConfirmClearDialog by rememberSaveable { mutableStateOf(false) }

    // Keep Screen Awake strictly while the Counter screen is active and the setting is enabled.
    DisposableEffect(context, state.settings.keepScreenAwake) {
        val window = context.findActivity()?.window
        if (state.settings.keepScreenAwake && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (state.settings.keepScreenAwake && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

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
            val shopName = state.settings.shopName
            val ok = SafePlatformActions.safeWriteStagedToUri(context, uri, ".pdf") { stream ->
                CashSlipPdfExporter.exportSingleSlipToPdf(record, lang, stream, shopName = shopName)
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
        state.settings.shopName,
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
                    val shopName = state.settings.shopName
                    pickerGuard()
                    val ok = withContext(Dispatchers.IO) {
                        runSuspendCatching {
                            CashSlipImageExporter.shareSlipImage(context, record, lang, shopName = shopName)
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
        state.settings.shopName,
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
                        val shopName = state.settings.shopName
                        val bytes = withContext(Dispatchers.IO) {
                            runSuspendCatching {
                                CashSlipPdfExporter.renderSingleSlipPdfBytes(record, lang, shopName = shopName)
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
    val onUndo: () -> Unit = remember(viewModel, view, hapticsEnabled) {
        {
            if (viewModel.undo()) {
                CaisseHaptics.tick(view, hapticsEnabled)
            }
        }
    }
    val onRedo: () -> Unit = remember(viewModel, view, hapticsEnabled) {
        {
            if (viewModel.redo()) {
                CaisseHaptics.tick(view, hapticsEnabled)
            }
        }
    }
    val onClearAllRequest: () -> Unit = remember(
        viewModel,
        view,
        hapticsEnabled,
        state.settings.confirmBeforeClear,
        state.hasData,
    ) {
        {
            if (state.settings.confirmBeforeClear && state.hasData) {
                CaisseHaptics.tick(view, hapticsEnabled)
                showConfirmClearDialog = true
            } else {
                CaisseHaptics.heavyClear(view, hapticsEnabled)
                viewModel.clearAll()
            }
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
        onUndo = onUndo,
        onRedo = onRedo,
        onClearAll = onClearAllRequest,
        onOpenFloatsSheet = { showFloatsSheet = true },
        onOpenNoteSplitter = { showSplitterSheet = true },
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
        onUpiChange = viewModel::setUpiAmount,
        onCardChange = viewModel::setCardAmount,
        onBankChange = viewModel::setBankAmount,
        onClearDigital = viewModel::clearDigitalSettlement,
        onSave = onSave,
        onCopy = onCopy,
        onShare = onShare,
        onShareImage = onShareImage,
        onExportPdf = onExportPdf,
        modifier = modifier,
    )

    if (showConfirmClearDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmClearDialog = false },
            title = { Text("Clear current cash count?") },
            text = {
                Text("This will reset all denomination counts, digital entries, and notes. You can still Undo right after.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClearDialog = false
                        CaisseHaptics.heavyClear(view, hapticsEnabled)
                        viewModel.clearAll()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_clear_accept"),
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmClearDialog = false },
                    modifier = Modifier.testTag("confirm_clear_cancel"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showFloatsSheet) {
        CounterFloatTemplatesSheet(
            currentDrawerName = state.drawerName,
            currentCashTotal = state.grandTotal,
            templates = state.drawerTemplates,
            useIndianGrouping = state.settings.wordsLanguage.usesIndianGrouping,
            onSelectDrawerName = viewModel::setDrawerName,
            onSaveTemplate = { name, drawer ->
                viewModel.saveDrawerTemplate(name, drawer) { saved ->
                    SafePlatformActions.safeToast(
                        context,
                        if (saved) "Float preset saved" else "Enter counts and a preset name first",
                    )
                }
            },
            onLoadTemplate = { template ->
                viewModel.loadDrawerTemplate(template)
                SafePlatformActions.safeToast(context, "Loaded ${template.name}")
            },
            onDeductTemplate = { template ->
                viewModel.deductDrawerTemplate(template)
                SafePlatformActions.safeToast(context, "Deducted ${template.name}")
            },
            onDeleteTemplate = viewModel::deleteDrawerTemplate,
            onDismiss = { showFloatsSheet = false },
        )
    }

    if (showSplitterSheet) {
        val availableCounts = remember(state.noteRows, state.coinRows) {
            LinkedHashMap<String, BigInteger>().apply {
                for (row in state.noteRows) if (row.isActive) put(row.spec.id, row.count)
                for (row in state.coinRows) if (row.isActive) put(row.spec.id, row.count)
            }
        }
        NoteSplitterSheet(
            initialAmount = if (availableCounts.isEmpty()) BigInteger.ZERO else state.grandTotal,
            availableDrawerCounts = availableCounts,
            useIndianGrouping = state.settings.wordsLanguage.usesIndianGrouping,
            onLoadToCounter = { counts ->
                viewModel.loadFromNoteSplitter(counts)
                SafePlatformActions.safeToast(context, "Loaded split into Counter")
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
