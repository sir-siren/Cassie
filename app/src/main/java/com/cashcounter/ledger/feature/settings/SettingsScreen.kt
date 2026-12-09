package com.cashcounter.ledger.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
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
private val LightWipeDialogShape = RoundedCornerShape(22.dp)
private val DarkWipeDialogShape = RoundedCornerShape(16.dp)
private val LightWipeIconShape = RoundedCornerShape(14.dp)
private val DarkWipeIconShape = RoundedCornerShape(10.dp)
private val LightWipeTipShape = RoundedCornerShape(14.dp)
private val DarkWipeTipShape = RoundedCornerShape(10.dp)
private val LightWipeActionShape = RoundedCornerShape(14.dp)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    windowTier: WindowSizeTier,
    listState: LazyListState,
    showWipeConfirm: Boolean,
    onThemeModeChange: (String) -> Unit,
    onCompactDensityChange: (Boolean) -> Unit,
    onShopNameChange: (String) -> Unit,
    onShowCoinsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onConfirmBeforeClearChange: (Boolean) -> Unit,
    onAutoDetectShiftChange: (Boolean) -> Unit,
    onDefaultGstChange: (Int) -> Unit,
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
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    var activeChangelog by remember { mutableStateOf<Pair<ChangelogRelease, ReleaseInfo?>?>(null) }

    val isLight = !palette.isDark

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = ExpressiveTheme.typography.screenHeader,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(
                start = if (isLight) 16.dp else 8.dp,
                end = if (isLight) 16.dp else 8.dp,
                top = if (isLight) 10.dp else 6.dp,
                bottom = if (isLight) 8.dp else 4.dp,
            ),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (windowTier.isDualPane || isLight) 16.dp else 8.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(top = 2.dp, bottom = bottomClearance + 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (isLight) 16.dp else 10.dp),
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
                    onCompactDensityChange = onCompactDensityChange,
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
        ClearAllDataConfirmDialog(
            onDismiss = onDismissWipe,
            onConfirm = onConfirmWipe,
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
                        color = if (palette.isDark) MaterialTheme.colorScheme.primary else palette.accent,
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

@Composable
private fun ClearAllDataConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = if (isLight) LightWipeDialogShape else DarkWipeDialogShape,
            color = if (isLight) cs.surface else cs.surfaceContainerLow,
            contentColor = cs.onSurface,
            border = BorderStroke(1.dp, if (isLight) palette.strongBorder else palette.strongBorder),
            tonalElevation = 0.dp,
            shadowElevation = if (isLight) 8.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .testTag("settings_wipe_confirm_dialog"),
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
                        shape = if (isLight) LightWipeIconShape else DarkWipeIconShape,
                        color = cs.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isLight) cs.onErrorContainer else cs.error.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.size(if (isLight) 48.dp else 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CaisseIcons.DeleteForever,
                                contentDescription = null,
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = cs.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isLight) cs.onErrorContainer else cs.error.copy(alpha = 0.4f),
                        ),
                    ) {
                        Text(
                            text = "PERMANENT ACTION",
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
                    text = "Clear All Saved Data?",
                    style = if (isLight) {
                        ExpressiveTheme.typography.screenHeader.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                        )
                    } else {
                        ExpressiveTheme.typography.titleLargeEmphasized
                    },
                    color = cs.onSurface,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This permanently deletes all saved cash slips, drawer templates, active counter drafts, and calculation tape history from this device.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = cs.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = if (isLight) LightWipeTipShape else DarkWipeTipShape,
                    color = if (isLight) cs.errorContainer.copy(alpha = 0.25f) else cs.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isLight) cs.onErrorContainer.copy(alpha = 0.35f) else palette.border,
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
                            imageVector = CaisseIcons.SaveAlt,
                            contentDescription = null,
                            tint = if (isLight) cs.onErrorContainer else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Export a Backup (.caisse) first if you want a copy of your records.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = if (isLight) cs.onErrorContainer else cs.onSurfaceVariant,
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
                        border = BorderStroke(
                            1.dp,
                            if (isLight) cs.onErrorContainer else cs.error.copy(alpha = 0.55f),
                        ),
                        shape = if (isLight) LightWipeActionShape else DialogButtonShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        hapticStyle = HapticStyle.HEAVY_CLEAR,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_wipe_confirm_button"),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Clear Permanently",
                            style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }

                    ExpressiveMorphButton(
                        onClick = onDismiss,
                        containerColor = if (isLight) cs.surface else cs.surfaceContainerHigh,
                        contentColor = if (isLight) palette.strongBorder else cs.onSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isLight) palette.strongBorder else palette.border,
                        ),
                        shape = if (isLight) LightWipeActionShape else DialogButtonShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        hapticStyle = HapticStyle.CLICK,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_wipe_cancel_button"),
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
