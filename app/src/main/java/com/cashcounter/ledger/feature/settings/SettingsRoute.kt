package com.cashcounter.ledger.feature.settings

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.export.CalculationHistoryPdfExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.core.security.SensitiveBuffer
import com.cashcounter.ledger.core.ui.BiometricLockController
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.core.update.ApkInstallLaunchResult
import com.cashcounter.ledger.core.update.ApkInstaller
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.update.model.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SETTINGS_ROUTE_TAG = "CaisseSettingsRoute"

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    windowTier: WindowSizeTier,
    onDataWiped: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val pickerGuard = LocalExternalPickerGuard.current
    val scope = rememberCoroutineScope()
    val safeHandler = remember(context, viewModel) {
        safeCoroutineExceptionHandler { err ->
            SafePlatformActions.logSafeError(SETTINGS_ROUTE_TAG, "Unhandled Settings route coroutine failure", err)
            viewModel.endOperation()
            FailsafeEventBus.reportThrowable("Settings action paused", err)
        }
    }
    var showWipeConfirm by rememberSaveable { mutableStateOf(false) }
    var showBackupPassphraseDialog by rememberSaveable { mutableStateOf(false) }
    val pendingExportPassphraseRef = remember { arrayOfNulls<CharArray>(1) }

    fun consumePendingExportPassphrase(): CharArray? {
        val current = pendingExportPassphraseRef[0]
        pendingExportPassphraseRef[0] = null
        return current
    }

    fun clearPendingExportPassphrase() {
        SensitiveBuffer.wipe(pendingExportPassphraseRef[0])
        pendingExportPassphraseRef[0] = null
    }

    DisposableEffect(Unit) {
        onDispose { clearPendingExportPassphrase() }
    }

    val launchApkInstaller: (String) -> Unit = remember(context, view, hapticsEnabled, pickerGuard) {
        { apkPath ->
            CaisseHaptics.confirm(view, hapticsEnabled)
            pickerGuard()
            when (val res = ApkInstaller.installApk(context, apkPath)) {
                ApkInstallLaunchResult.LaunchedInstaller -> Unit
                ApkInstallLaunchResult.NeedsInstallPermission -> {
                    SafePlatformActions.safeToast(
                        context = context,
                        message = "Allow 'Install unknown apps' for Caisse, then tap Install again",
                        longDuration = true,
                    )
                }
                is ApkInstallLaunchResult.Error -> {
                    SafePlatformActions.safeToast(
                        context = context,
                        message = res.message,
                        longDuration = true,
                    )
                }
            }
        }
    }

    // No auto-launch: installation requires an explicit tap on the Install button
    // in the ReadyToInstall section (SettingsSections).
    val handleRestoreUri: (Uri?) -> Unit = remember(scope, safeHandler, context, viewModel) {
        { uri ->
            if (uri == null) {
                viewModel.endOperation()
            } else {
                scope.launch(safeHandler) {
                    try {
                        val readResult = SafePlatformActions.safeReadBoundedBytes(
                            context = context,
                            uri = uri,
                            maxBytes = BackupCodec.MAX_BACKUP_BYTES,
                        )
                        if (readResult == null) {
                            FailsafeEventBus.report(
                                title = "Backup file unreadable",
                                detail = "The selected file is missing or exceeds the 10 MB backup limit.",
                            )
                            return@launch
                        }

                        val validationError = viewModel.stageBackupRestore(readResult)
                        if (validationError != null) {
                            FailsafeEventBus.report(
                                title = "Backup verification failed",
                                detail = validationError,
                            )
                        }
                    } finally {
                        viewModel.endOperation()
                    }
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        if (uri == null) {
            viewModel.endOperation()
            return@rememberLauncherForActivityResult
        }
        scope.launch(safeHandler) {
            try {
                val payload = runSuspendCatching { viewModel.buildCsvExportPayload() }
                    .onFailure { SafePlatformActions.logSafeError(SETTINGS_ROUTE_TAG, "CSV export payload read failed", it) }
                    .getOrNull()
                if (payload == null) {
                    FailsafeEventBus.report(
                        title = "CSV export couldn't start",
                        detail = "Unable to prepare your cash ledger CSV export.",
                    )
                    return@launch
                }
                val written = SafePlatformActions.safeWriteStagedToUri(context, uri, "caisse_csv") { stream ->
                    stream.write(payload.csvContent.toByteArray(Charsets.UTF_8))
                    true
                }.getOrDefault(false)
                if (written) {
                    CaisseHaptics.confirm(view, hapticsEnabled)
                    SafePlatformActions.safeToast(context, "Exported ${payload.recordCount} slips to CSV")
                } else {
                    FailsafeEventBus.report(
                        title = "CSV export couldn't complete",
                        detail = "Unable to write the CSV file to the chosen folder.",
                    )
                }
            } finally {
                viewModel.endOperation()
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) {
            viewModel.endOperation()
            return@rememberLauncherForActivityResult
        }
        scope.launch(safeHandler) {
            try {
                val records = runSuspendCatching { viewModel.getAllCalculationsForPdf() }
                    .onFailure { SafePlatformActions.logSafeError(SETTINGS_ROUTE_TAG, "Calc PDF snapshot read failed", it) }
                    .getOrNull()
                if (records == null) {
                    FailsafeEventBus.report(
                        title = "PDF export couldn't start",
                        detail = "Unable to load saved calculations for PDF export.",
                    )
                    return@launch
                }
                val shopName = state.settings.shopName
                val exportedCount = SafePlatformActions.safeWriteStagedToUri(context, uri, "caisse_calcpdf") { stream ->
                    CalculationHistoryPdfExporter.exportToPdf(records, stream, shopName = shopName)
                }.getOrDefault(-1)
                if (exportedCount >= 0) {
                    CaisseHaptics.confirm(view, hapticsEnabled)
                    SafePlatformActions.safeToast(context, "Exported $exportedCount calculations to PDF")
                } else {
                    FailsafeEventBus.report(
                        title = "PDF export couldn't complete",
                        detail = "Unable to save the calculator PDF to the chosen folder.",
                    )
                }
            } finally {
                viewModel.endOperation()
            }
        }
    }

    val cashPdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) {
            viewModel.endOperation()
            return@rememberLauncherForActivityResult
        }
        scope.launch(safeHandler) {
            try {
                val records = runSuspendCatching { viewModel.getAllCashCountsForPdf() }
                    .onFailure { SafePlatformActions.logSafeError(SETTINGS_ROUTE_TAG, "Cash PDF snapshot read failed", it) }
                    .getOrNull()
                if (records == null) {
                    FailsafeEventBus.report(
                        title = "Cash PDF couldn't start",
                        detail = "Unable to load saved cash slips for PDF export.",
                    )
                    return@launch
                }
                val shopName = state.settings.shopName
                val exportedCount = SafePlatformActions.safeWriteStagedToUri(context, uri, "caisse_cashpdf") { stream ->
                    CashSlipPdfExporter.exportRegisterReportToPdf(
                        records = records,
                        outputStream = stream,
                        shopName = shopName,
                        periodLabel = "All Time",
                    )
                }.getOrDefault(-1)
                if (exportedCount >= 0) {
                    CaisseHaptics.confirm(view, hapticsEnabled)
                    SafePlatformActions.safeToast(context, "Exported $exportedCount cash slips to PDF")
                } else {
                    FailsafeEventBus.report(
                        title = "Cash PDF couldn't complete",
                        detail = "Unable to save the register PDF to the chosen folder.",
                    )
                }
            } finally {
                viewModel.endOperation()
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri: Uri? ->
        val passphrase = consumePendingExportPassphrase()
        if (uri == null) {
            SensitiveBuffer.wipe(passphrase)
            viewModel.endOperation()
            return@rememberLauncherForActivityResult
        }
        scope.launch(safeHandler) {
            try {
                val prep = viewModel.buildBackupPayloadChecked(passphrase = passphrase)
                if (prep is BackupExportPrepResult.Failed) {
                    SafePlatformActions.safeToast(context, prep.message, longDuration = true)
                    return@launch
                }
                val payload = (prep as BackupExportPrepResult.Ready).payload
                val written = SafePlatformActions.safeWriteStagedToUri(context, uri, "caisse_bak") { stream ->
                    stream.write(payload.jsonContent.toByteArray(Charsets.UTF_8))
                    true
                }.getOrDefault(false)
                if (written) {
                    viewModel.markBackupCompleted()
                    CaisseHaptics.confirm(view, hapticsEnabled)
                    val prefix = if (payload.isEncrypted) "Saved protected backup" else "Saved backup"
                    SafePlatformActions.safeToast(
                        context = context,
                        message = "$prefix (${payload.cashSlipCount} slips, ${payload.calcCount} calcs)",
                    )
                } else {
                    FailsafeEventBus.report(
                        title = "Backup couldn't save",
                        detail = "Unable to write the backup file to the chosen folder.",
                    )
                }
            } finally {
                SensitiveBuffer.wipe(passphrase)
                viewModel.endOperation()
            }
        }
    }

    val startBackupExportWithPassphrase: (CharArray?) -> Unit = { passphrase ->
        showBackupPassphraseDialog = false
        if (viewModel.tryBeginOperation(SettingsOperation.EXPORT_BACKUP)) {
            clearPendingExportPassphrase()
            val encrypted = passphrase != null && passphrase.isNotEmpty()
            pendingExportPassphraseRef[0] = passphrase
            val fileName = BackupCodec.suggestedFileName(encrypted = encrypted)
            val launched = SafePlatformActions.safeLaunchCreateDocument(
                launcher = backupExportLauncher,
                suggestedFileName = fileName,
                onBeforeLaunch = pickerGuard,
            )
            if (!launched) {
                val fallbackPass = consumePendingExportPassphrase()
                scope.launch(safeHandler) {
                    try {
                        val prep = viewModel.buildBackupPayloadChecked(passphrase = fallbackPass)
                        if (prep is BackupExportPrepResult.Failed) {
                            SafePlatformActions.safeToast(context, prep.message, longDuration = true)
                            return@launch
                        }
                        val payload = (prep as BackupExportPrepResult.Ready).payload
                        val shared = SafePlatformActions.shareCacheExportFile(
                            context = context,
                            fileName = fileName,
                            mimeType = "application/json",
                            bytes = payload.jsonContent.toByteArray(Charsets.UTF_8),
                            chooserTitle = "Export Caisse Backup",
                            onBeforeLaunch = pickerGuard,
                        )
                        if (shared) {
                            viewModel.markBackupCompleted()
                            CaisseHaptics.confirm(view, hapticsEnabled)
                        } else {
                            SafePlatformActions.safeToast(context, "Could not export backup on this device")
                        }
                    } finally {
                        SensitiveBuffer.wipe(fallbackPass)
                        viewModel.endOperation()
                    }
                }
            }
        } else {
            SensitiveBuffer.wipe(passphrase)
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleRestoreUri,
    )

    val backupRestoreGetContentFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handleRestoreUri,
    )

    SettingsScreen(
        state = state,
        windowTier = windowTier,
        listState = listState,
        showWipeConfirm = showWipeConfirm,
        showBackupPassphraseDialog = showBackupPassphraseDialog,
        onThemeModeChange = viewModel::setThemeMode,
        onCompactDensityChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setCompactDensity(it)
        },
        onShopNameChange = viewModel::setShopName,
        onShowCoinsChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setShowCoins(it)
        },
        onHapticsEnabledChange = { enabled ->
            if (enabled) CaisseHaptics.confirm(view, true)
            viewModel.setHapticsEnabled(enabled)
        },
        onKeepScreenAwakeChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setKeepScreenAwake(it)
        },
        onConfirmBeforeClearChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setConfirmBeforeClear(it)
        },
        onAutoDetectShiftChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setAutoDetectShift(it)
        },
        onDefaultGstChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setDefaultGstPercent(it)
        },
        onCurrencyChange = { code ->
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setCurrencyCode(code)
        },
        onWordsLanguageChange = { lang ->
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setWordsLanguage(lang)
        },
        onPrivacyScreenChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setPrivacyScreenEnabled(it)
        },
        onAppLockChange = { enabled ->
            val canAuth = runCatching { BiometricLockController.canAuthenticate(context) }.getOrDefault(false)
            if (enabled && !canAuth) {
                SafePlatformActions.safeToast(
                    context = context,
                    message = "Set up a screen lock or biometric in Android Settings first",
                    longDuration = true,
                )
            } else {
                CaisseHaptics.click(view, hapticsEnabled)
                viewModel.setAppLockEnabled(enabled)
            }
        },
        onBackupReminderDaysChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setBackupReminderDays(it)
        },
        onExportCashPdf = {
            if (state.savedCountsTotal == 0) {
                SafePlatformActions.safeToast(context, "No saved cash slips to export")
            } else if (viewModel.tryBeginOperation(SettingsOperation.EXPORT_CASH_PDF)) {
                val fileName = CashSlipPdfExporter.suggestedReportFileName()
                val launched = SafePlatformActions.safeLaunchCreateDocument(
                    launcher = cashPdfExportLauncher,
                    suggestedFileName = fileName,
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    scope.launch(safeHandler) {
                        try {
                            val records = runSuspendCatching { viewModel.getAllCashCountsForPdf() }.getOrNull()
                            val shopName = state.settings.shopName
                            val bytes = records?.let {
                                withContext(Dispatchers.IO) {
                                    runSuspendCatching {
                                        CashSlipPdfExporter.renderRegisterReportPdfBytes(
                                            records = it,
                                            shopName = shopName,
                                            periodLabel = "All Time",
                                        )
                                    }.getOrNull()
                                }
                            }
                            val shared = bytes != null && bytes.isNotEmpty() && SafePlatformActions.shareCacheExportFile(
                                context = context,
                                fileName = fileName,
                                mimeType = "application/pdf",
                                bytes = bytes,
                                chooserTitle = "Export Cash Register PDF",
                                onBeforeLaunch = pickerGuard,
                            )
                            if (shared) {
                                CaisseHaptics.confirm(view, hapticsEnabled)
                            } else {
                                FailsafeEventBus.report(
                                    title = "Cash PDF unavailable",
                                    detail = "Could not export or share the cash register PDF on this device.",
                                )
                            }
                        } finally {
                            viewModel.endOperation()
                        }
                    }
                }
            }
        },
        onExportCsv = {
            if (state.savedCountsTotal == 0) {
                SafePlatformActions.safeToast(context, "No saved cash slips to export")
            } else if (viewModel.tryBeginOperation(SettingsOperation.EXPORT_CSV)) {
                val fileName = HistoryCsvExporter.suggestedFileName()
                val launched = SafePlatformActions.safeLaunchCreateDocument(
                    launcher = csvExportLauncher,
                    suggestedFileName = fileName,
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    scope.launch(safeHandler) {
                        try {
                            val payload = runSuspendCatching { viewModel.buildCsvExportPayload() }.getOrNull()
                            val shared = payload != null && SafePlatformActions.shareCacheExportFile(
                                context = context,
                                fileName = fileName,
                                mimeType = "text/csv",
                                bytes = payload.csvContent.toByteArray(Charsets.UTF_8),
                                chooserTitle = "Export Cash Ledger CSV",
                                onBeforeLaunch = pickerGuard,
                            )
                            if (shared) {
                                CaisseHaptics.confirm(view, hapticsEnabled)
                            } else {
                                SafePlatformActions.safeToast(context, "Could not export CSV on this device")
                            }
                        } finally {
                            viewModel.endOperation()
                        }
                    }
                }
            }
        },
        onExportCalcPdf = {
            if (state.savedCalculationsTotal == 0) {
                SafePlatformActions.safeToast(context, "No saved calculations to export")
            } else if (viewModel.tryBeginOperation(SettingsOperation.EXPORT_CALC_PDF)) {
                val fileName = CalculationHistoryPdfExporter.suggestedFileName()
                val launched = SafePlatformActions.safeLaunchCreateDocument(
                    launcher = pdfExportLauncher,
                    suggestedFileName = fileName,
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    scope.launch(safeHandler) {
                        try {
                            val records = runSuspendCatching { viewModel.getAllCalculationsForPdf() }.getOrNull()
                            val shopName = state.settings.shopName
                            val bytes = records?.let {
                                withContext(Dispatchers.IO) {
                                    runSuspendCatching {
                                        CalculationHistoryPdfExporter.renderToPdfBytes(it, shopName = shopName)
                                    }.getOrNull()
                                }
                            }
                            val shared = bytes != null && bytes.isNotEmpty() && SafePlatformActions.shareCacheExportFile(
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
                                    title = "Calculator PDF unavailable",
                                    detail = "Could not export or share the calculator PDF on this device.",
                                )
                            }
                        } finally {
                            viewModel.endOperation()
                        }
                    }
                }
            }
        },
        onExportBackup = {
            if (state.savedCountsTotal == 0 && state.savedCalculationsTotal == 0 && state.savedTemplatesTotal == 0) {
                SafePlatformActions.safeToast(context, "No saved records to back up")
            } else {
                CaisseHaptics.click(view, hapticsEnabled)
                showBackupPassphraseDialog = true
            }
        },
        onDismissBackupPassphrase = { showBackupPassphraseDialog = false },
        onConfirmBackupExportPlain = { startBackupExportWithPassphrase(null) },
        onConfirmBackupExportEncrypted = { passphrase -> startBackupExportWithPassphrase(passphrase) },
        onRestoreBackup = {
            if (viewModel.tryBeginOperation(SettingsOperation.RESTORE_BACKUP)) {
                val launched = SafePlatformActions.safeLaunchOpenDocument(
                    context = context,
                    openDocumentLauncher = backupRestoreLauncher,
                    getContentFallbackLauncher = backupRestoreGetContentFallback,
                    mimeTypes = arrayOf("*/*"),
                    onBeforeLaunch = pickerGuard,
                )
                if (!launched) {
                    viewModel.endOperation()
                }
            }
        },
        onUnlockEncryptedRestore = { passphrase ->
            if (viewModel.tryBeginOperation(SettingsOperation.RESTORE_BACKUP)) {
                scope.launch(safeHandler) {
                    try {
                        val err = viewModel.unlockPendingEncryptedRestore(passphrase)
                        if (err == null) {
                            CaisseHaptics.confirm(view, hapticsEnabled)
                        }
                    } finally {
                        viewModel.endOperation()
                    }
                }
            } else {
                SensitiveBuffer.wipe(passphrase)
            }
        },
        onDismissEncryptedRestore = viewModel::dismissPendingEncryptedRestore,
        onConfirmPendingRestore = {
            if (viewModel.tryBeginOperation(SettingsOperation.RESTORE_BACKUP)) {
                scope.launch(safeHandler) {
                    try {
                        when (val summary = viewModel.commitPendingRestore()) {
                            is BackupRestoreSummary.Restored -> {
                                CaisseHaptics.confirm(view, hapticsEnabled)
                                val msg = if (summary.cashSlipsAdded == 0 && summary.calculationsAdded == 0 &&
                                    summary.templatesAdded == 0 && !summary.settingsRestored && !summary.draftRestored
                                ) {
                                    "All records in this backup are already present"
                                } else {
                                    "Restored ${summary.cashSlipsAdded} slips & ${summary.calculationsAdded} calcs"
                                }
                                SafePlatformActions.safeToast(context, msg, longDuration = true)
                            }
                            is BackupRestoreSummary.Failed -> {
                                FailsafeEventBus.report(
                                    title = "Restore couldn't finish",
                                    detail = summary.message,
                                )
                            }
                        }
                    } finally {
                        viewModel.endOperation()
                    }
                }
            }
        },
        onDismissPendingRestore = viewModel::dismissPendingRestore,
        onRequestWipe = {
            CaisseHaptics.click(view, hapticsEnabled)
            showWipeConfirm = true
        },
        onDismissWipe = { showWipeConfirm = false },
        onConfirmWipe = {
            showWipeConfirm = false
            CaisseHaptics.heavyClear(view, hapticsEnabled)
            viewModel.wipeAllData {
                onDataWiped()
                SafePlatformActions.safeToast(context, "All saved data cleared")
            }
        },
        onCheckForUpdates = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.checkForUpdates()
        },
        onDownloadUpdate = { release ->
            CaisseHaptics.confirm(view, hapticsEnabled)
            viewModel.downloadUpdate(release)
        },
        onInstallUpdate = launchApkInstaller,
        modifier = modifier,
    )
}
