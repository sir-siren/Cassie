package com.cashcounter.ledger.feature.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.ui.BiometricLockController
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.core.update.ApkInstallLaunchResult
import com.cashcounter.ledger.core.update.ApkInstaller
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.update.model.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Stateful Settings feature entry point binding [SettingsViewModel] and platform launchers
 * (SAF CSV/PDF exports, SAF .caisse Backup/Restore, biometric capability check, Toast)
 * to the stateless [SettingsScreen].
 */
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
    val scope = rememberCoroutineScope()
    var showWipeConfirm by remember { mutableStateOf(false) }
    var lastAutoInstalledTag by remember { mutableStateOf<String?>(null) }

    val launchApkInstaller: (String) -> Unit = remember(context, view, hapticsEnabled) {
        { apkPath ->
            CaisseHaptics.confirm(view, hapticsEnabled)
            when (val res = ApkInstaller.installApk(context, apkPath)) {
                ApkInstallLaunchResult.LaunchedInstaller -> Unit
                ApkInstallLaunchResult.NeedsInstallPermission -> {
                    Toast.makeText(
                        context,
                        "Allow 'Install unknown apps' for Caisse, then tap Install again",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                is ApkInstallLaunchResult.Error -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val readyUpdate = state.updateState as? UpdateState.ReadyToInstall
    LaunchedEffect(readyUpdate?.release?.tagName, readyUpdate?.apkFilePath) {
        if (readyUpdate != null && lastAutoInstalledTag != readyUpdate.release.tagName) {
            lastAutoInstalledTag = readyUpdate.release.tagName
            launchApkInstaller(readyUpdate.apkFilePath)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val payload = viewModel.buildCsvExportPayload()
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.csvContent.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                    true
                }.getOrDefault(false)
            }
            if (written) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                Toast.makeText(
                    context,
                    "Exported ${payload.recordCount} slips to CSV",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(context, "Could not write CSV file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val records = viewModel.getAllCalculationsForPdf()
            val exportedCount = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        CalculationHistoryPdfExporter.exportToPdf(records, stream)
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

    val cashPdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val records = viewModel.getAllCashCountsForPdf()
            val exportedCount = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        CashSlipPdfExporter.exportRegisterReportToPdf(records, stream)
                    } ?: -1
                }.getOrDefault(-1)
            }
            if (exportedCount >= 0) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                Toast.makeText(
                    context,
                    "Exported $exportedCount cash slips to PDF",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(context, "Could not save PDF file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val payload = viewModel.buildBackupPayload()
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.jsonContent.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                    true
                }.getOrDefault(false)
            }
            if (written) {
                CaisseHaptics.confirm(view, hapticsEnabled)
                Toast.makeText(
                    context,
                    "Saved backup (${payload.cashSlipCount} slips, ${payload.calcCount} calcs)",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(context, "Could not write backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(16 * 1024)
                        var total = 0
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > BackupCodec.MAX_BACKUP_BYTES) {
                                return@use null
                            }
                            out.write(buf, 0, read)
                        }
                        out.toByteArray()
                    }
                }.getOrNull()
            }

            if (readResult == null) {
                Toast.makeText(
                    context,
                    "Could not read backup (file missing or exceeds 10 MB limit)",
                    Toast.LENGTH_LONG,
                ).show()
                return@launch
            }

            when (val summary = viewModel.restoreBackup(readResult)) {
                is BackupRestoreSummary.Restored -> {
                    CaisseHaptics.confirm(view, hapticsEnabled)
                    val msg = if (summary.cashSlipsAdded == 0 && summary.calculationsAdded == 0) {
                        "All records in this backup are already present"
                    } else {
                        "Restored ${summary.cashSlipsAdded} slips & ${summary.calculationsAdded} calcs"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
                is BackupRestoreSummary.Failed -> {
                    Toast.makeText(context, summary.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    SettingsScreen(
        state = state,
        windowTier = windowTier,
        listState = listState,
        showWipeConfirm = showWipeConfirm,
        onThemeModeChange = viewModel::setThemeMode,
        onShowCoinsChange = {
            CaisseHaptics.click(view, hapticsEnabled)
            viewModel.setShowCoins(it)
        },
        onHapticsEnabledChange = { enabled ->
            if (enabled) CaisseHaptics.confirm(view, true)
            viewModel.setHapticsEnabled(enabled)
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
            if (enabled && !BiometricLockController.canAuthenticate(context)) {
                Toast.makeText(
                    context,
                    "Set up a screen lock or biometric in Android Settings first",
                    Toast.LENGTH_LONG,
                ).show()
            } else {
                CaisseHaptics.click(view, hapticsEnabled)
                viewModel.setAppLockEnabled(enabled)
            }
        },
        onExportCashPdf = {
            if (state.savedCountsTotal == 0) {
                Toast.makeText(context, "No saved cash slips to export", Toast.LENGTH_SHORT).show()
            } else {
                cashPdfExportLauncher.launch(CashSlipPdfExporter.suggestedReportFileName())
            }
        },
        onExportCsv = {
            if (state.savedCountsTotal == 0) {
                Toast.makeText(context, "No saved cash slips to export", Toast.LENGTH_SHORT).show()
            } else {
                csvExportLauncher.launch(HistoryCsvExporter.suggestedFileName())
            }
        },
        onExportCalcPdf = {
            if (state.savedCalculationsTotal == 0) {
                Toast.makeText(context, "No saved calculations to export", Toast.LENGTH_SHORT).show()
            } else {
                pdfExportLauncher.launch(CalculationHistoryPdfExporter.suggestedFileName())
            }
        },
        onExportBackup = {
            if (state.savedCountsTotal == 0 && state.savedCalculationsTotal == 0) {
                Toast.makeText(context, "No saved records to back up", Toast.LENGTH_SHORT).show()
            } else {
                backupExportLauncher.launch(BackupCodec.suggestedFileName())
            }
        },
        onRestoreBackup = {
            backupRestoreLauncher.launch(arrayOf("*/*"))
        },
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
                Toast.makeText(context, "All saved data cleared", Toast.LENGTH_SHORT).show()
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
