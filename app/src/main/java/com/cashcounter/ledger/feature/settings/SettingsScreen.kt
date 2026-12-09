package com.cashcounter.ledger.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.AccentColor
import com.cashcounter.ledger.core.model.StartupTab
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.update.ChangelogParser
import com.cashcounter.ledger.domain.update.ChangelogRelease
import com.cashcounter.ledger.domain.update.model.ReleaseInfo

private val DialogShape = RoundedCornerShape(10.dp)
private val DialogButtonShape = RoundedCornerShape(8.dp)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    windowTier: WindowSizeTier,
    listState: LazyListState,
    showWipeConfirm: Boolean,
    onThemeModeChange: (String) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onCompactDensityChange: (Boolean) -> Unit,
    onStartupTabChange: (StartupTab) -> Unit,
    onShopNameChange: (String) -> Unit,
    onShowCoinsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onConfirmBeforeClearChange: (Boolean) -> Unit,
    onAutoDetectShiftChange: (Boolean) -> Unit,
    onDefaultGstChange: (Int) -> Unit,
    onToggleHiddenDenomination: (String) -> Unit,
    onWordsLanguageChange: (WordsLanguage) -> Unit,
    onPrivacyScreenChange: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onBackupReminderDaysChange: (Int) -> Unit,
    onExportCashPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onExportCalcPdf: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onRequestWipe: () -> Unit,
    onDismissWipe: () -> Unit,
    onConfirmWipe: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (String) -> Unit,
    modifier: Modifier = Modifier,
    showBackupPassphraseDialog: Boolean = false,
    onDismissBackupPassphrase: () -> Unit = {},
    onConfirmBackupExportPlain: () -> Unit = {},
    onConfirmBackupExportEncrypted: (CharArray) -> Unit = {},
    onUnlockEncryptedRestore: (CharArray) -> Unit = {},
    onDismissEncryptedRestore: () -> Unit = {},
    onConfirmPendingRestore: () -> Unit = {},
    onDismissPendingRestore: () -> Unit = {},
) {
    val bottomClearance = LocalBottomBarClearance.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    var activeChangelog by remember { mutableStateOf<Pair<ChangelogRelease, ReleaseInfo?>?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Settings",
            style = ExpressiveTheme.typography.editorialHeadline,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (windowTier.isDualPane) 16.dp else 8.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(top = 2.dp, bottom = bottomClearance + 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "settings_brand_hero", contentType = "settings_hero") {
                CaisseBrandAndUpdateCard(
                    updateState = state.updateState,
                    onOpenWhatsNew = {
                        activeChangelog = ChangelogParser.bundledRelease(BuildConfig.VERSION_NAME) to null
                    },
                    onViewReleaseChangelog = { release ->
                        val parsed = ChangelogParser.parse(
                            markdown = release.releaseNotes,
                            version = release.versionName,
                            subtitle = "Available GitHub Release",
                            publishedAt = release.publishedAt,
                        )
                        activeChangelog = parsed to release
                    },
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadUpdate = onDownloadUpdate,
                    onInstallUpdate = onInstallUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                )
            }

            item(key = "settings_appearance", contentType = "settings_card") {
                SettingsAppearanceSection(
                    state = state,
                    onThemeModeChange = onThemeModeChange,
                    onAccentColorChange = onAccentColorChange,
                    onCompactDensityChange = onCompactDensityChange,
                    onStartupTabChange = onStartupTabChange,
                    onShopNameChange = onShopNameChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                )
            }

            item(key = "settings_counter_calc", contentType = "settings_card") {
                SettingsCounterAndCalcSection(
                    state = state,
                    onShowCoinsChange = onShowCoinsChange,
                    onHapticsEnabledChange = onHapticsEnabledChange,
                    onKeepScreenAwakeChange = onKeepScreenAwakeChange,
                    onConfirmBeforeClearChange = onConfirmBeforeClearChange,
                    onAutoDetectShiftChange = onAutoDetectShiftChange,
                    onDefaultGstChange = onDefaultGstChange,
                    onToggleHiddenDenomination = onToggleHiddenDenomination,
                    onWordsLanguageChange = onWordsLanguageChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                )
            }

            item(key = "settings_privacy", contentType = "settings_card") {
                SettingsPrivacyAndDataSection(
                    state = state,
                    onPrivacyScreenChange = onPrivacyScreenChange,
                    onAppLockChange = onAppLockChange,
                    onBackupReminderDaysChange = onBackupReminderDaysChange,
                    onExportCashPdf = onExportCashPdf,
                    onExportCsv = onExportCsv,
                    onExportCalcPdf = onExportCalcPdf,
                    onExportBackup = onExportBackup,
                    onRestoreBackup = onRestoreBackup,
                    onRequestWipe = onRequestWipe,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                )
            }
        }
    }

    val changelogPair = activeChangelog
    if (changelogPair != null) {
        val (releaseDoc, downloadable) = changelogPair
        ChangelogSheet(
            release = releaseDoc,
            onDismiss = { activeChangelog = null },
            primaryActionLabel = downloadable?.let { "Download & Update to v${it.versionName}" },
            onPrimaryAction = downloadable?.let { rel ->
                {
                    activeChangelog = null
                    onDownloadUpdate(rel)
                }
            },
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = onDismissWipe,
            shape = DialogShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = {
                Icon(
                    imageVector = CaisseIcons.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = {
                Text(
                    text = "Clear All Saved Data?",
                    style = ExpressiveTheme.typography.titleLargeEmphasized,
                )
            },
            text = {
                Text(
                    text = "This permanently deletes all saved cash slips, drawer templates, active counter drafts, and calculation tape history from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmWipe,
                    shape = DialogButtonShape,
                    modifier = Modifier.testTag("settings_wipe_confirm_button"),
                ) {
                    Text(
                        text = "Clear Permanently",
                        color = MaterialTheme.colorScheme.error,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onDismissWipe()
                    },
                    shape = DialogButtonShape,
                ) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.primary,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            },
        )
    }

    val pendingPreview = state.pendingRestorePreview
    if (pendingPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissPendingRestore,
            shape = DialogShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("settings_restore_preview_dialog"),
            icon = {
                Icon(
                    imageVector = CaisseIcons.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            },
            title = {
                Text(
                    text = "Restore Backup?",
                    style = ExpressiveTheme.typography.titleLargeEmphasized,
                )
            },
            text = {
                val summaryLines = buildString {
                    if (pendingPreview.isEncrypted) {
                        appendLine("Protected backup v${pendingPreview.schemaVersion} unlocked and verified.")
                    } else {
                        appendLine("Standard backup v${pendingPreview.schemaVersion} verified cleanly.")
                    }
                    appendLine()
                    appendLine("• New cash slips to import: ${pendingPreview.cashSlipsToAdd}")
                    appendLine("• New calculations to import: ${pendingPreview.calculationsToAdd}")
                    if (pendingPreview.drawerTemplatesToAdd > 0) {
                        appendLine("• New drawer templates to import: ${pendingPreview.drawerTemplatesToAdd}")
                    }
                    if (pendingPreview.duplicatesSkipped > 0) {
                        appendLine("• Duplicate records skipped: ${pendingPreview.duplicatesSkipped}")
                    }
                    if (pendingPreview.includesPortableSettings) {
                        appendLine("• Restores portable preferences & shop header")
                    }
                    if (pendingPreview.includesDraft) {
                        append("• Restores saved draft when your current counter is empty")
                    }
                }.trimEnd()
                Text(
                    text = summaryLines,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        CaisseHaptics.confirm(view, hapticsEnabled)
                        onConfirmPendingRestore()
                    },
                    shape = DialogButtonShape,
                    modifier = Modifier.testTag("settings_restore_confirm_button"),
                ) {
                    Text(
                        text = "Restore Now",
                        color = MaterialTheme.colorScheme.primary,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onDismissPendingRestore()
                    },
                    shape = DialogButtonShape,
                    modifier = Modifier.testTag("settings_restore_cancel_button"),
                ) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            },
        )
    }

    if (showBackupPassphraseDialog) {
        BackupExportPassphraseDialog(
            onDismiss = onDismissBackupPassphrase,
            onExportPlain = onConfirmBackupExportPlain,
            onExportEncrypted = onConfirmBackupExportEncrypted,
        )
    }

    if (state.awaitingRestorePassphrase) {
        BackupRestorePassphraseDialog(
            errorMessage = state.restorePassphraseError,
            onDismiss = onDismissEncryptedRestore,
            onUnlock = onUnlockEncryptedRestore,
        )
    }
}
