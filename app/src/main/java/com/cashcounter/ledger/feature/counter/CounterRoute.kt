package com.cashcounter.ledger.feature.counter

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.designsystem.LocalPowerSaveMode
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.feature.counter.components.CounterShareDrawer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ClearDialogShape = RoundedCornerShape(22.dp)
private val ClearDialogIconShape = RoundedCornerShape(14.dp)
private val ClearDialogTipShape = RoundedCornerShape(12.dp)
private val ClearDialogActionShape = RoundedCornerShape(14.dp)

@Composable
fun CounterRoute(
    viewModel: CashCounterViewModel,
    windowTier: WindowSizeTier,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    isActive: Boolean = true,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val pickerGuard = LocalExternalPickerGuard.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler { err ->
            FailsafeEventBus.reportThrowable("Counter action paused", err)
        }
    }
    var showTargetInput by rememberSaveable { mutableStateOf(false) }
    var lastHandledRevealToken by rememberSaveable { mutableIntStateOf(0) }
    var showConfirmClearDialog by rememberSaveable { mutableStateOf(false) }
    var showShareDrawer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.expectedRevealToken) {
        if (state.expectedRevealToken > lastHandledRevealToken) {
            lastHandledRevealToken = state.expectedRevealToken
            showTargetInput = true
        }
    }

    val powerSaveMode = LocalPowerSaveMode.current
    // Keep Screen Awake strictly while Counter is active, enabled, and Battery Saver is off.
    DisposableEffect(context, isActive, state.settings.keepScreenAwake, powerSaveMode) {
        val window = context.findActivity()?.window
        val holdAwake = isActive && state.settings.keepScreenAwake && !powerSaveMode
        if (holdAwake && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (holdAwake && window != null) {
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
            val ok = SafePlatformActions.safeWriteStagedToUri(context, uri, "pdf") { stream ->
                CashSlipPdfExporter.exportSingleSlipToPdf(record, lang, stream, shopName = shopName)
            }.getOrDefault(false)
            if (ok) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "Cash slip saved as PDF")
            } else {
                FailsafeEventBus.report(
                    title = "PDF export couldn't complete",
                    detail = "Unable to write the cash slip PDF to the selected location.",
                )
            }
        }
    }

    val slipCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(safeHandler) {
            val record = viewModel.buildCurrentRecord()
            val csv = withContext(Dispatchers.Default) {
                HistoryCsvExporter.exportToCsv(listOf(record))
            }
            val ok = SafePlatformActions.safeWriteStagedToUri(context, uri, "csv") { stream ->
                stream.write(csv.toByteArray(Charsets.UTF_8))
                stream.flush()
                true
            }.getOrDefault(false)
            if (ok) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "Cash slip saved as CSV")
            } else {
                FailsafeEventBus.report(
                    title = "CSV export couldn't complete",
                    detail = "Unable to write the cash slip CSV to the selected location.",
                )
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
    val onOpenShareDrawer: () -> Unit = remember(state.hasData, context) {
        {
            if (!state.hasData) {
                SafePlatformActions.safeToast(context, "Enter counts first to share or export")
            } else {
                showShareDrawer = true
            }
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
                        FailsafeEventBus.report(
                            title = "Image share unavailable",
                            detail = "Could not render or share the slip image on this device.",
                        )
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
                            FailsafeEventBus.report(
                                title = "PDF export unavailable",
                                detail = "Could not export or share the cash slip PDF on this device.",
                            )
                        }
                    }
                }
            }
        }
    }
    val onExportCsv: () -> Unit = remember(
        state.hasData,
        viewModel,
        context,
        view,
        hapticsEnabled,
        slipCsvLauncher,
        pickerGuard,
        scope,
        safeHandler,
    ) {
        {
            if (!state.hasData) {
                SafePlatformActions.safeToast(context, "Enter counts first to export CSV")
            } else {
                val fileName = HistoryCsvExporter.suggestedSlipFileName()
                val launched = SafePlatformActions.safeLaunchCreateDocument(
                    launcher = slipCsvLauncher,
                    suggestedFileName = fileName,
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    scope.launch(safeHandler) {
                        val record = viewModel.buildCurrentRecord()
                        val bytes = withContext(Dispatchers.Default) {
                            HistoryCsvExporter.exportToCsv(listOf(record)).toByteArray(Charsets.UTF_8)
                        }
                        val shared = bytes.isNotEmpty() && SafePlatformActions.shareCacheExportFile(
                            context = context,
                            fileName = fileName,
                            mimeType = "text/csv",
                            bytes = bytes,
                            chooserTitle = "Export Cash Slip CSV",
                            onBeforeLaunch = pickerGuard,
                        )
                        if (shared) {
                            CaisseHaptics.confirm(view, hapticsEnabled)
                        } else {
                            FailsafeEventBus.report(
                                title = "CSV export unavailable",
                                detail = "Could not export or share the cash slip CSV on this device.",
                            )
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
                showTargetInput = false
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
        showTargetInput = showTargetInput,
        listState = listState,
        onUndo = onUndo,
        onRedo = onRedo,
        onClearAll = onClearAllRequest,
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
        onShare = onOpenShareDrawer,
        modifier = modifier,
    )

    if (showShareDrawer) {
        CounterShareDrawer(
            state = state,
            onDismiss = { showShareDrawer = false },
            onExportImage = onShareImage,
            onExportPdf = onExportPdf,
            onExportCsv = onExportCsv,
        )
    }

    if (showConfirmClearDialog) {
        ClearCounterConfirmDialog(
            onConfirm = {
                showConfirmClearDialog = false
                showTargetInput = false
                viewModel.clearAll()
            },
            onDismiss = { showConfirmClearDialog = false },
        )
    }
}

@Composable
private fun ClearCounterConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val isDark = palette.isDark

    com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind()
        Surface(
            shape = ClearDialogShape,
            color = cs.surface,
            border = BorderStroke(1.dp, palette.strongBorder),
            shadowElevation = if (isDark) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .testTag("counter_clear_confirm_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = ClearDialogIconShape,
                        color = cs.errorContainer,
                        border = BorderStroke(1.dp, cs.onErrorContainer),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CaisseIcons.DeleteSweep,
                                contentDescription = null,
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = cs.errorContainer,
                        border = BorderStroke(1.dp, cs.onErrorContainer),
                    ) {
                        Text(
                            text = "RESET COUNTER",
                            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp,
                            ),
                            color = cs.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Clear Current Count?",
                    style = ExpressiveTheme.typography.screenHeader.copy(
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                    ),
                    color = cs.onSurface,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This resets all active note and coin counts, expected cash target, party name, and remarks on the counter.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = cs.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = ClearDialogTipShape,
                    color = if (isDark) cs.surfaceContainerHigh else cs.errorContainer.copy(alpha = 0.25f),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) palette.strongBorder else cs.onErrorContainer.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = CaisseIcons.Undo,
                            contentDescription = null,
                            tint = if (isDark) cs.onSurfaceVariant else cs.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Changed your mind? You can still tap Undo right after clearing.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = if (isDark) cs.onSurfaceVariant else cs.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExpressiveMorphButton(
                        onClick = onConfirm,
                        containerColor = cs.errorContainer,
                        contentColor = cs.onErrorContainer,
                        border = BorderStroke(1.dp, cs.onErrorContainer),
                        shape = ClearDialogActionShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        hapticStyle = HapticStyle.HEAVY_CLEAR,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_clear_accept"),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Clear All",
                            style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }

                    ExpressiveMorphButton(
                        onClick = onDismiss,
                        containerColor = cs.surface,
                        contentColor = cs.onSurface,
                        border = BorderStroke(1.dp, palette.strongBorder),
                        shape = ClearDialogActionShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        hapticStyle = HapticStyle.CLICK,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_clear_cancel"),
                    ) {
                        Text(
                            text = "Cancel",
                            style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
