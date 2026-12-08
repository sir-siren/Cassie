package com.cashcounter.ledger.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.CaisseToggle
import com.cashcounter.ledger.core.designsystem.ConnectedActionItem
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedActionBar
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.HapticIntensity
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.UpdateState

private val HeroCardShape = RoundedCornerShape(8.dp)
private val SectionCardShape = RoundedCornerShape(8.dp)
private val BentoTileShape = RoundedCornerShape(8.dp)
private val IconTileShape = RoundedCornerShape(4.dp)
private val DialogShape = RoundedCornerShape(8.dp)
private val DialogButtonShape = RoundedCornerShape(8.dp)
private val ChipShape4 = RoundedCornerShape(4.dp)

/**
 * Green Material 3 Expressive Settings Screen:
 * - Top Caisse hero container (8dp) houses the brand emblem, 4dp version chip, and App Updates.
 * - 2-column ergonomic Bento toggle tiles (8dp) with crisp 8dp/4dp CaisseToggle switches.
 * - Wrapped 4dp language selector chips and connected 8dp/4dp export & backup bars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    windowTier: WindowSizeTier,
    listState: LazyListState,
    showWipeConfirm: Boolean,
    onThemeModeChange: (String) -> Unit,
    onShowCoinsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onWordsLanguageChange: (WordsLanguage) -> Unit,
    onPrivacyScreenChange: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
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
    onHapticIntensityChange: (HapticIntensity) -> Unit = {},
    onAutoClearClipboardChange: (Boolean) -> Unit = {},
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
            // 1. Top Caisse Brand & Embedded App Updates Container (with version chip in top-right)
            item(key = "settings_brand_hero", contentType = "settings_hero") {
                CaisseBrandAndUpdateCard(
                    updateState = state.updateState,
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadUpdate = onDownloadUpdate,
                    onInstallUpdate = onInstallUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                )
            }

            // 2. Appearance & Theme Card
            item(key = "settings_appearance", contentType = "settings_card") {
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = SectionCardShape,
                    contentPadding = 12.dp,
                ) {
                    SectionHeader(
                        icon = CaisseIcons.Palette,
                        title = "Appearance",
                        subtitle = "Light, Dark, or System theme",
                        badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpressiveConnectedButtonGroup(
                        options = listOf("SYSTEM", "LIGHT", "DARK"),
                        selected = state.settings.themeMode,
                        labelOf = {
                            when (it) {
                                "LIGHT" -> "Light"
                                "DARK" -> "Dark"
                                else -> "System"
                            }
                        },
                        onSelect = onThemeModeChange,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        itemTestTag = { "settings_theme_${it.lowercase()}" },
                    )
                }
            }

            // 3. Counting & Language Card
            item(key = "settings_currency", contentType = "settings_card") {
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = SectionCardShape,
                    contentPadding = 12.dp,
                ) {
                    val palette = ExpressiveTheme.palette
                    SectionHeader(
                        icon = CaisseIcons.PaymentsFilled,
                        title = "Counting & Language",
                        subtitle = "Coins, haptics & amount-in-words",
                        badgeContainerColor = palette.coinsTotalBg,
                        badgeContentColor = palette.coinsTotalFg,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsBentoToggleTile(
                            icon = CaisseIcons.PaymentsFilled,
                            title = "Show Coins",
                            subtitle = "₹20 down to ₹1",
                            checked = state.settings.showCoins,
                            onCheckedChange = onShowCoinsChange,
                            testTag = "settings_show_coins_switch",
                            modifier = Modifier.weight(1f),
                        )
                        SettingsBentoToggleTile(
                            icon = CaisseIcons.Vibration,
                            title = "Haptics",
                            subtitle = "Wave keys & buttons",
                            checked = state.settings.hapticsEnabled,
                            onCheckedChange = onHapticsEnabledChange,
                            testTag = "settings_haptics_switch",
                            vibrateOnTap = false,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HapticsCalibratorPanel(
                        hapticsEnabled = state.settings.hapticsEnabled,
                        intensity = state.settings.hapticIntensity,
                        onIntensityChange = onHapticIntensityChange,
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "AMOUNT IN WORDS",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WordsLanguage.entries.forEach { lang ->
                            val selected = state.settings.wordsLanguage == lang
                            Surface(
                                onClick = {
                                    CaisseHaptics.click(view, hapticsEnabled)
                                    onWordsLanguageChange(lang)
                                },
                                shape = ChipShape4,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.25.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        palette.border
                                    },
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("settings_words_${lang.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Text(
                                        text = lang.displayName,
                                        style = if (selected) {
                                            ExpressiveTheme.typography.labelMediumEmphasized
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Security & Exports Card
            item(key = "settings_privacy", contentType = "settings_card") {
                val palette = ExpressiveTheme.palette
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = SectionCardShape,
                    contentPadding = 12.dp,
                ) {
                    SectionHeader(
                        icon = CaisseIcons.Security,
                        title = "Security & Exports",
                        subtitle = "Screen protection, lock & ledger exports",
                        badgeContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsBentoToggleTile(
                            icon = CaisseIcons.VisibilityOff,
                            title = "Privacy Screen",
                            subtitle = "Hide in Recents",
                            checked = state.settings.privacyScreenEnabled,
                            onCheckedChange = onPrivacyScreenChange,
                            testTag = "settings_privacy_screen_switch",
                            modifier = Modifier.weight(1f),
                        )
                        SettingsBentoToggleTile(
                            icon = CaisseIcons.Fingerprint,
                            title = "App Lock",
                            subtitle = "Biometric / PIN",
                            checked = state.settings.appLockEnabled,
                            onCheckedChange = onAppLockChange,
                            testTag = "settings_app_lock_switch",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsBentoToggleTile(
                        icon = CaisseIcons.Security,
                        title = "Auto-Clear Clipboard (45s)",
                        subtitle = "Wipes copied amounts & receipts after 45 seconds",
                        checked = state.settings.autoClearClipboard,
                        onCheckedChange = onAutoClearClipboardChange,
                        testTag = "settings_clipboard_clear_switch",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.border)
                    Spacer(modifier = Modifier.height(12.dp))

                    val activeOp = state.activeOperation
                    if (activeOp != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("settings_operation_progress"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = activeOp.label,
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    Text(
                        text = "EXPORT LEDGER",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ExportHistoryButtonGroup(
                        enabled = !state.isBusy,
                        onExportCashPdf = onExportCashPdf,
                        onExportCsv = onExportCsv,
                        onExportCalcPdf = onExportCalcPdf,
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "BACKUP & RESTORE",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveConnectedActionBar(
                        items = listOf(
                            ConnectedActionItem(
                                label = "Backup (.caisse)",
                                icon = CaisseIcons.SaveAlt,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                testTag = "settings_backup_export_button",
                                enabled = !state.isBusy,
                                onClick = onExportBackup,
                            ),
                            ConnectedActionItem(
                                label = "Restore Backup",
                                icon = CaisseIcons.Restore,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                testTag = "settings_backup_restore_button",
                                enabled = !state.isBusy,
                                onClick = onRestoreBackup,
                            ),
                        ),
                        modifier = Modifier.testTag("settings_backup_button_group"),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Includes saved slips, calculator tape, portable preferences, and active draft (excludes App Lock & device keys). Supports passphrase-protected and standard .caisse backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    ExpressiveMorphButton(
                        onClick = onRequestWipe,
                        enabled = !state.isBusy,
                        containerColor = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
                        border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.58f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_wipe_data_button"),
                    ) {
                        Icon(CaisseIcons.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Clear All Saved Data",
                            style = ExpressiveTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }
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
                    text = "This permanently deletes all saved cash slips, active counter drafts, and calculation tape history from this device.",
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
                        appendLine("Protected backup schema v${pendingPreview.schemaVersion} unlocked and verified.")
                    } else {
                        appendLine("Backup schema v${pendingPreview.schemaVersion} passed SHA-256 integrity verification.")
                    }
                    appendLine()
                    appendLine("• New cash slips to import: ${pendingPreview.cashSlipsToAdd}")
                    appendLine("• New calculations to import: ${pendingPreview.calculationsToAdd}")
                    if (pendingPreview.duplicatesSkipped > 0) {
                        appendLine("• Duplicate records skipped: ${pendingPreview.duplicatesSkipped}")
                    }
                    if (pendingPreview.includesPortableSettings) {
                        appendLine("• Restores portable preferences (coins, language, theme, haptics)")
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

/**
 * Top Caisse Brand & Embedded App Updates Container:
 * - Displays Caisse logo + name cleanly on the left, version chip in top-right,
 *   and embeds App Update checking/downloading/installing directly inside the card.
 */
@Composable
private fun CaisseBrandAndUpdateCard(
    updateState: UpdateState,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = HeroCardShape,
        color = palette.heroCardBg,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.testTag("settings_updates_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Row: Caisse Cookie Brand Mark + Name on left, Pill Version Chip in top-right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ExpressiveCookieBadge(
                        containerColor = if (palette.isDark) CaisseBrandMint else palette.heroPillBg,
                        shape = ExpressiveTheme.shapes.cookie12,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_caisse_logo),
                            contentDescription = "Caisse brand mark",
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Caisse",
                            style = ExpressiveTheme.typography.editorialBrand,
                            color = palette.heroAmountColor,
                        )
                        Text(
                            text = "Cash Register & Calculator",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.heroCardFg.copy(alpha = 0.80f),
                        )
                    }
                }

                // Crisp 4dp Version Chip in top-right corner
                Surface(
                    shape = ChipShape4,
                    color = palette.heroPillBg,
                    border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.14f)),
                    modifier = Modifier.testTag("settings_version_chip"),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                        color = palette.heroPillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            HorizontalDivider(color = palette.heroCardFg.copy(alpha = 0.14f))

            // Embedded App Update Section inside the Caisse container
            when (updateState) {
                UpdateState.Idle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Updates",
                                style = ExpressiveTheme.typography.titleSmallEmphasized,
                                color = palette.heroAmountColor,
                            )
                            Text(
                                text = "Check GitHub Releases for newer builds",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.heroCardFg.copy(alpha = 0.78f),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("settings_check_updates_button"),
                        ) {
                            Icon(CaisseIcons.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check", style = ExpressiveTheme.typography.labelMediumEmphasized)
                        }
                    }
                }

                UpdateState.NotConfigured -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Build with the GitHub Actions release workflow (or set GITHUB_REPO=owner/repo) to enable one-tap updates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.heroCardFg.copy(alpha = 0.85f),
                        )
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroPillBg,
                            contentColor = palette.heroPillFg,
                            border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_check_updates_button"),
                        ) {
                            Icon(CaisseIcons.SystemUpdate, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Again", style = ExpressiveTheme.typography.labelLargeEmphasized)
                        }
                    }
                }

                UpdateState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.heroAmountColor,
                        )
                        Text(
                            text = "Checking GitHub Releases…",
                            style = ExpressiveTheme.typography.bodyMediumEmphasized,
                            color = palette.heroAmountColor,
                        )
                    }
                }

                is UpdateState.UpToDate -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = palette.credit,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Up to date (v${updateState.currentVersion})",
                                style = ExpressiveTheme.typography.bodyMediumEmphasized,
                                color = palette.heroAmountColor,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroPillBg,
                            contentColor = palette.heroPillFg,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("settings_check_updates_button"),
                        ) {
                            Text("Recheck", style = ExpressiveTheme.typography.labelMediumEmphasized)
                        }
                    }
                }

                is UpdateState.UpdateAvailable -> {
                    val release = updateState.release
                    val sizeMb = if (release.apkSizeBytes > 0L) {
                        " • %.1f MB".format(release.apkSizeBytes / (1024.0 * 1024.0))
                    } else {
                        ""
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Caisse v${release.versionName} available$sizeMb",
                            style = ExpressiveTheme.typography.titleSmallEmphasized,
                            color = palette.heroAmountColor,
                        )
                        if (release.releaseNotes.isNotBlank()) {
                            Text(
                                text = release.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.heroCardFg.copy(alpha = 0.85f),
                                maxLines = 4,
                            )
                        }
                        ExpressiveMorphButton(
                            onClick = { onDownloadUpdate(release) },
                            containerColor = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_download_update_button"),
                        ) {
                            Icon(CaisseIcons.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Download & Update to v${release.versionName}",
                                style = ExpressiveTheme.typography.labelLargeEmphasized,
                            )
                        }
                    }
                }

                is UpdateState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Downloading v${updateState.release.versionName} (${updateState.progressPercent}%)",
                            style = ExpressiveTheme.typography.bodyMediumEmphasized,
                            color = palette.heroAmountColor,
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (updateState.checksumVerified) {
                                "v${updateState.release.versionName} downloaded & SHA-256 verified"
                            } else {
                                "v${updateState.release.versionName} ready to install"
                            },
                            style = ExpressiveTheme.typography.bodyMediumEmphasized,
                            color = palette.heroAmountColor,
                        )
                        ExpressiveMorphButton(
                            onClick = { onInstallUpdate(updateState.apkFilePath) },
                            containerColor = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_install_update_button"),
                        ) {
                            Icon(CaisseIcons.InstallMobile, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Install v${updateState.release.versionName}",
                                style = ExpressiveTheme.typography.labelLargeEmphasized,
                            )
                        }
                    }
                }

                is UpdateState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.debit,
                        )
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroPillBg,
                            contentColor = palette.heroPillFg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_check_updates_button"),
                        ) {
                            Icon(CaisseIcons.SystemUpdate, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retry Update Check", style = ExpressiveTheme.typography.labelLargeEmphasized)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = IconTileShape,
            color = badgeContainerColor,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = ExpressiveTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Ergonomic 8dp 2-Column Tactile Bento Toggle Tile with crisp 8dp CaisseToggle.
 */
@Composable
private fun SettingsBentoToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    vibrateOnTap: Boolean = true,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        onClick = {
            if (vibrateOnTap) CaisseHaptics.click(view, hapticsEnabled)
            onCheckedChange(!checked)
        },
        shape = BentoTileShape,
        color = if (checked) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (checked) 1.25.dp else 1.dp,
            color = if (checked) cs.primary.copy(alpha = 0.78f) else palette.border,
        ),
        modifier = modifier.defaultMinSize(minHeight = 92.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = IconTileShape,
                    color = if (checked) cs.primaryContainer else cs.surfaceContainerHigh,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (checked) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                CaisseToggle(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    hapticsOverride = if (vibrateOnTap) null else false,
                    modifier = Modifier.testTag(testTag),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ExportHistoryButtonGroup(
    enabled: Boolean,
    onExportCashPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onExportCalcPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    ExpressiveConnectedActionBar(
        items = listOf(
            ConnectedActionItem(
                label = "Cash PDF",
                icon = CaisseIcons.PictureAsPdf,
                containerColor = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
                testTag = "settings_export_cash_pdf_button",
                enabled = enabled,
                onClick = onExportCashPdf,
            ),
            ConnectedActionItem(
                label = "Cash CSV",
                icon = CaisseIcons.Download,
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
                testTag = "settings_export_csv_button",
                enabled = enabled,
                onClick = onExportCsv,
            ),
            ConnectedActionItem(
                label = "Calc PDF",
                icon = CaisseIcons.PictureAsPdf,
                containerColor = cs.tertiaryContainer,
                contentColor = cs.onTertiaryContainer,
                testTag = "settings_export_pdf_button",
                enabled = enabled,
                onClick = onExportCalcPdf,
            ),
        ),
        modifier = modifier.testTag("settings_export_button_group"),
    )
}
