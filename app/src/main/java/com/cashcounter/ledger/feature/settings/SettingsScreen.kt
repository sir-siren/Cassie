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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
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
import com.cashcounter.ledger.core.designsystem.CaisseToggle
import com.cashcounter.ledger.core.designsystem.ConnectedActionItem
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedActionBar
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.UpdateState

private val Radius8 = RoundedCornerShape(8.dp)

/**
 * Pure Pastel 8dp Ergonomic Settings Screen:
 * - Top Caisse hero container houses the brand mark, top-right version chip, and embedded App Updates.
 * - 2-column ergonomic Bento toggle tiles with crisp 8dp CaisseToggle switches.
 * - Wrapped 8dp language selector chips and unified 8dp export bar.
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
) {
    val bottomClearance = LocalBottomBarClearance.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Settings",
            style = ExpressiveTheme.typography.editorialHeadline,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (windowTier.isDualPane) 24.dp else 14.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(top = 2.dp, bottom = bottomClearance + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    shape = Radius8,
                    contentPadding = 14.dp,
                ) {
                    SectionHeader(
                        icon = Icons.Filled.Palette,
                        title = "Appearance",
                        subtitle = "Light, Dark, or System pastel theme",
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
                    shape = Radius8,
                    contentPadding = 14.dp,
                ) {
                    val palette = ExpressiveTheme.palette
                    SectionHeader(
                        icon = Icons.Filled.Payments,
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
                            icon = Icons.Filled.Payments,
                            title = "Show Coins",
                            subtitle = "₹20 down to ₹1",
                            checked = state.settings.showCoins,
                            onCheckedChange = onShowCoinsChange,
                            testTag = "settings_show_coins_switch",
                            modifier = Modifier.weight(1f),
                        )
                        SettingsBentoToggleTile(
                            icon = Icons.Filled.Vibration,
                            title = "Haptics",
                            subtitle = "Stepper & key taps",
                            checked = state.settings.hapticsEnabled,
                            onCheckedChange = onHapticsEnabledChange,
                            testTag = "settings_haptics_switch",
                            modifier = Modifier.weight(1f),
                        )
                    }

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
                                shape = Radius8,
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
                    shape = Radius8,
                    contentPadding = 14.dp,
                ) {
                    SectionHeader(
                        icon = Icons.Filled.Security,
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
                            icon = Icons.Filled.VisibilityOff,
                            title = "Privacy Screen",
                            subtitle = "Hide in Recents",
                            checked = state.settings.privacyScreenEnabled,
                            onCheckedChange = onPrivacyScreenChange,
                            testTag = "settings_privacy_screen_switch",
                            modifier = Modifier.weight(1f),
                        )
                        SettingsBentoToggleTile(
                            icon = Icons.Filled.Fingerprint,
                            title = "App Lock",
                            subtitle = "Biometric / PIN",
                            checked = state.settings.appLockEnabled,
                            onCheckedChange = onAppLockChange,
                            testTag = "settings_app_lock_switch",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.border)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "EXPORT LEDGER",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ExportHistoryButtonGroup(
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
                                icon = Icons.Filled.SaveAlt,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                testTag = "settings_backup_export_button",
                                onClick = onExportBackup,
                            ),
                            ConnectedActionItem(
                                label = "Restore Backup",
                                icon = Icons.Filled.Restore,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                testTag = "settings_backup_restore_button",
                                onClick = onRestoreBackup,
                            ),
                        ),
                        modifier = Modifier.testTag("settings_backup_button_group"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    ExpressiveMorphButton(
                        onClick = onRequestWipe,
                        containerColor = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
                        border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_wipe_data_button"),
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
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
            shape = Radius8,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = {
                Icon(
                    imageVector = Icons.Filled.DeleteForever,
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
                    shape = Radius8,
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
                TextButton(onClick = onDismissWipe, shape = Radius8) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.primary,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            },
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
        shape = Radius8,
        color = palette.heroCardBg,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = if (palette.isDark) 0.28f else 0.22f)),
        modifier = modifier.testTag("settings_updates_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Caisse Brand Mark + Name on left, Version Chip in top-right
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
                    Surface(
                        shape = Radius8,
                        color = CaisseBrandMint,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f)),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_caisse_logo),
                                contentDescription = "Caisse brand mark",
                                modifier = Modifier.size(28.dp),
                            )
                        }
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

                // Version Chip in top-right corner
                Surface(
                    shape = Radius8,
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
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(17.dp))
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
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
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
                            Icon(Icons.Filled.InstallMobile, contentDescription = null, modifier = Modifier.size(17.dp))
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
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(17.dp))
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
            shape = Radius8,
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
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        onClick = {
            CaisseHaptics.click(view, hapticsEnabled)
            onCheckedChange(!checked)
        },
        shape = Radius8,
        color = if (checked) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (checked) 1.25.dp else 1.dp,
            color = if (checked) cs.primary.copy(alpha = 0.45f) else palette.border,
        ),
        modifier = modifier.defaultMinSize(minHeight = 92.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = Radius8,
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
                icon = Icons.Filled.PictureAsPdf,
                containerColor = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
                testTag = "settings_export_cash_pdf_button",
                onClick = onExportCashPdf,
            ),
            ConnectedActionItem(
                label = "Cash CSV",
                icon = Icons.Filled.Download,
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
                testTag = "settings_export_csv_button",
                onClick = onExportCsv,
            ),
            ConnectedActionItem(
                label = "Calc PDF",
                icon = Icons.Filled.PictureAsPdf,
                containerColor = cs.tertiaryContainer,
                contentColor = cs.onTertiaryContainer,
                testTag = "settings_export_pdf_button",
                onClick = onExportCalcPdf,
            ),
        ),
        modifier = modifier.testTag("settings_export_button_group"),
    )
}
