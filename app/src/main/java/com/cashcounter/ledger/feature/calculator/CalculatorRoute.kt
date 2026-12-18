package com.cashcounter.ledger.feature.calculator

import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.export.CalculationHistoryPdfExporter
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.feature.counter.components.NoteSplitterSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger
import java.math.RoundingMode

private val ClearCalcDialogShape = RoundedCornerShape(22.dp)
private val ClearCalcDialogIconShape = RoundedCornerShape(14.dp)
private val ClearCalcDialogActionShape = RoundedCornerShape(14.dp)

@Composable
fun CalculatorRoute(
    viewModel: CalculatorViewModel,
    windowTier: WindowSizeTier,
    onResetCounterCounts: () -> Unit,
    onApplyToCounterTarget: (BigInteger) -> Unit,
    modifier: Modifier = Modifier,
    onLoadSplitToCounter: ((Map<String, BigInteger>) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val pickerGuard = LocalExternalPickerGuard.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context) {
        safeCoroutineExceptionHandler { err ->
            FailsafeEventBus.reportThrowable("Calculator action paused", err)
        }
    }
    var showTapeSheet by rememberSaveable { mutableStateOf(false) }
    var showMarginSheet by rememberSaveable { mutableStateOf(false) }
    var showSplitterSheet by rememberSaveable { mutableStateOf(false) }
    var showClearHistoryConfirm by rememberSaveable { mutableStateOf(false) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(safeHandler) {
            val allHistory = runSuspendCatching { viewModel.getAllHistoryForPdf() }.getOrNull()
            if (allHistory == null) {
                FailsafeEventBus.report(
                    title = "PDF export couldn't start",
                    detail = "Unable to load saved calculations for PDF export.",
                )
                return@launch
            }
            val shopName = state.settings.shopName
            val exportedCount = SafePlatformActions.safeWriteStagedToUri(context, uri, "calcpdf") { stream ->
                CalculationHistoryPdfExporter.exportToPdf(allHistory, stream, shopName = shopName)
            }.getOrDefault(-1)
            if (exportedCount >= 0) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                SafePlatformActions.safeToast(context, "Exported $exportedCount calculations to PDF")
            } else {
                FailsafeEventBus.report(
                    title = "PDF export couldn't complete",
                    detail = "Unable to save the calculator history PDF to the selected location.",
                )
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
                            chooserTitle = "Export Calculator History PDF",
                            onBeforeLaunch = pickerGuard,
                        )
                        if (shared) {
                            CaisseHaptics.confirm(view, hapticsEnabled)
                        } else {
                            FailsafeEventBus.report(
                                title = "PDF export unavailable",
                                detail = "Could not export or share the calculator PDF on this device.",
                            )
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
        onClearHistory = {
            if (state.settings.confirmBeforeClear && state.history.isNotEmpty()) {
                showClearHistoryConfirm = true
            } else {
                viewModel.clearHistory()
            }
        },
        onExportPdf = onExportPdf,
        modifier = modifier,
    )

    if (showClearHistoryConfirm) {
        ClearCalcHistoryConfirmDialog(
            count = state.history.size,
            onConfirm = {
                showClearHistoryConfirm = false
                viewModel.clearHistory()
            },
            onDismiss = { showClearHistoryConfirm = false },
        )
    }

    if (showMarginSheet) {
        CalculatorMarginSheet(
            initialSellValue = state.numericValue,
            useIndianGrouping = state.settings.effectiveUseIndianGrouping,
            currencySymbol = state.settings.currency.symbol,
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
            useIndianGrouping = state.settings.effectiveUseIndianGrouping,
            currency = state.settings.currency,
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

@Composable
private fun ClearCalcHistoryConfirmDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val isDark = palette.isDark

    RegisterBackdropBlurEffect()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ApplyWindowBlurBehind()
        Surface(
            shape = ClearCalcDialogShape,
            color = cs.surface,
            border = BorderStroke(1.dp, palette.strongBorder),
            shadowElevation = if (isDark) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .testTag("calc_clear_history_dialog"),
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
                        shape = ClearCalcDialogIconShape,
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
                            text = "CLEAR HISTORY",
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
                    text = "Clear Calculation History?",
                    style = ExpressiveTheme.typography.screenHeader.copy(
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                    ),
                    color = cs.onSurface,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This permanently removes all $count saved ${if (count == 1) "calculation" else "calculations"} from your calculator history.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = cs.onSurfaceVariant,
                )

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
                        shape = ClearCalcDialogActionShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        hapticStyle = HapticStyle.HEAVY_CLEAR,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_clear_history_confirm_button"),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Clear History",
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
                        shape = ClearCalcDialogActionShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        hapticStyle = HapticStyle.CLICK,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_clear_history_cancel_button"),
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
