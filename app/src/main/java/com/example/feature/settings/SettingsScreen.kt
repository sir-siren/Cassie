package com.example.feature.settings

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
import androidx.compose.material3.Switch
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
import com.example.BuildConfig
import com.example.R
import com.example.core.designsystem.CaisseBrandMint
import com.example.core.designsystem.ConnectedActionItem
import com.example.core.designsystem.ExpressiveConnectedActionBar
import com.example.core.designsystem.ExpressiveConnectedButtonGroup
import com.example.core.designsystem.ExpressiveCookieBadge
import com.example.core.designsystem.ExpressiveMorphButton
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.model.WordsLanguage
import com.example.core.ui.CaisseHaptics
import com.example.core.ui.LedgerCard
import com.example.core.ui.LocalBottomBarClearance
import com.example.core.ui.LocalHapticsEnabled
import com.example.core.ui.WindowSizeTier
import com.example.domain.update.model.ReleaseInfo
import com.example.domain.update.model.UpdateState

/**
 * Ergonomic Bento-Grid Settings Screen:
 * - Compact brand identity card with live slip & tape counts.
 * - Side-by-side 2-column tactile toggle Bento tiles (large thumb targets, half the scroll height).
 * - Compact FlowRow chip grid for the 5 Amount-in-Words languages.
 * - Unified connected export dock + clean App Updates section + intentionally separated Danger Zone.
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
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (windowTier.isDualPane) 24.dp else 14.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = bottomClearance + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Compact Caisse Brand Identity Card
            item(key = "settings_brand_hero", contentType = "settings_hero") {
                val palette = ExpressiveTheme.palette
                Surface(
                    shape = ExpressiveTheme.shapes.asymmetricHero,
                    color = palette.heroCardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveCookieBadge(
                                containerColor = CaisseBrandMint,
                                shape = ExpressiveTheme.shapes.cookie12,
                                modifier = Modifier.size(52.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_caisse_logo),
                                    contentDescription = "Caisse brand mark",
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Caisse",
                                    style = ExpressiveTheme.typography.editorialBrand,
                                    color = palette.heroAmountColor,
                                )
                                Text(
                                    text = "Private Offline Register • v${BuildConfig.VERSION_NAME}",
                                    style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(fontSize = 12.sp),
                                    color = palette.heroCardFg.copy(alpha = 0.86f),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = ExpressiveTheme.shapes.full,
                                color = palette.heroBadgeBg,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${state.savedCountsTotal} CASH SLIPS",
                                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                                        color = palette.heroBadgeFg,
                                    )
                                }
                            }
                            Surface(
                                shape = ExpressiveTheme.shapes.full,
                                color = palette.heroCardFg.copy(alpha = 0.16f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${state.savedCalculationsTotal} TAPE ITEMS",
                                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                                        color = palette.heroCardFg,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Appearance & Theme Card
            item(key = "settings_appearance", contentType = "settings_card") {
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = ExpressiveTheme.shapes.extraLarge,
                    contentPadding = 14.dp,
                ) {
                    SectionHeader(
                        icon = Icons.Filled.Palette,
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

            // 3. Counting & Language Card (2-Column Bento Toggle Tiles + Compact Language Chips)
            item(key = "settings_currency", contentType = "settings_card") {
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = ExpressiveTheme.shapes.extraLarge,
                    contentPadding = 14.dp,
                ) {
                    val palette = ExpressiveTheme.palette
                    SectionHeader(
                        icon = Icons.Filled.Payments,
                        title = "Counting & Language",
                        subtitle = "Coins, tactile feel & amount-in-words",
                        badgeContainerColor = palette.coinsTotalBg,
                        badgeContentColor = palette.coinsTotalFg,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // 2-Column Tactile Bento Toggle Tiles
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
                            subtitle = "Stepper & key clicks",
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

                    // Ergonomic Multi-Chip Language Picker (saves ~140dp vertical scroll!)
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
                                shape = ExpressiveTheme.shapes.full,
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
                                        palette.border.copy(alpha = 0.6f)
                                    },
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("settings_words_${lang.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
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

            // 4. Privacy & Exports Card (2-Column Security Bento + Connected Export Bar)
            item(key = "settings_privacy", contentType = "settings_card") {
                val palette = ExpressiveTheme.palette
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = ExpressiveTheme.shapes.extraLarge,
                    contentPadding = 14.dp,
                ) {
                    SectionHeader(
                        icon = Icons.Filled.Security,
                        title = "Privacy & Exports",
                        subtitle = "100% offline • Stored privately on device",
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
                    HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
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

                    Spacer(modifier = Modifier.height(10.dp))

                    ExpressiveMorphButton(
                        onClick = onRequestWipe,
                        containerColor = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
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

            // 5. App Updates Card (GitHub Releases in-place updater)
            item(key = "settings_updates", contentType = "settings_card") {
                AppUpdatesCard(
                    updateState = state.updateState,
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadUpdate = onDownloadUpdate,
                    onInstallUpdate = onInstallUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                )
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = onDismissWipe,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                TextButton(onClick = onDismissWipe) {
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
            shape = RoundedCornerShape(12.dp),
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
                style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Ergonomic 2-Column Tactile Bento Toggle Tile:
 * Entire card is tappable with crisp haptics, highlighted icon badge when active,
 * and Switch retaining the exact accessibility/test tag.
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
        shape = RoundedCornerShape(18.dp),
        color = if (checked) cs.primaryContainer.copy(alpha = 0.28f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (checked) 1.25.dp else 1.dp,
            color = if (checked) cs.primary.copy(alpha = 0.45f) else palette.border.copy(alpha = 0.55f),
        ),
        modifier = modifier.defaultMinSize(minHeight = 96.dp),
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
                    shape = RoundedCornerShape(11.dp),
                    color = if (checked) cs.primaryContainer else cs.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (checked) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = { next ->
                        CaisseHaptics.click(view, hapticsEnabled)
                        onCheckedChange(next)
                    },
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

@Composable
private fun AppUpdatesCard(
    updateState: UpdateState,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    LedgerCard(
        modifier = modifier.testTag("settings_updates_card"),
        shape = ExpressiveTheme.shapes.extraLarge,
        contentPadding = 14.dp,
    ) {
        SectionHeader(
            icon = Icons.Filled.SystemUpdate,
            title = "App Updates",
            subtitle = "Installed v${BuildConfig.VERSION_NAME} • GitHub Releases",
            badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
            badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (updateState) {
            UpdateState.Idle -> {
                Text(
                    text = "Check for a newer release to update Caisse in place while keeping all saved slips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveMorphButton(
                    onClick = onCheckForUpdates,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_check_updates_button"),
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check for Updates", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
            }

            UpdateState.NotConfigured -> {
                Text(
                    text = "Build with the GitHub Actions release workflow (or set GITHUB_REPO=owner/repo) to enable one-tap updates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveMorphButton(
                    onClick = onCheckForUpdates,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_check_updates_button"),
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check Again", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
            }

            UpdateState.Checking -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                    )
                    Text(
                        text = "Checking GitHub Releases…",
                        style = ExpressiveTheme.typography.bodyMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            is UpdateState.UpToDate -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = palette.credit,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "You're up to date (v${updateState.currentVersion})",
                        style = ExpressiveTheme.typography.bodyMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveMorphButton(
                    onClick = onCheckForUpdates,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_check_updates_button"),
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check Again", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
            }

            is UpdateState.UpdateAvailable -> {
                val release = updateState.release
                val sizeMb = if (release.apkSizeBytes > 0L) {
                    " • %.1f MB".format(release.apkSizeBytes / (1024.0 * 1024.0))
                } else {
                    ""
                }
                Text(
                    text = "Caisse v${release.versionName} is available$sizeMb",
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (release.releaseNotes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveMorphButton(
                    onClick = { onDownloadUpdate(release) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_download_update_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Download & Update to v${release.versionName}",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            }

            is UpdateState.Downloading -> {
                Text(
                    text = "Downloading v${updateState.release.versionName} (${updateState.progressPercent}%)",
                    style = ExpressiveTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { updateState.progressPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            is UpdateState.ReadyToInstall -> {
                Text(
                    text = if (updateState.checksumVerified) {
                        "v${updateState.release.versionName} downloaded & SHA-256 verified"
                    } else {
                        "v${updateState.release.versionName} ready to install"
                    },
                    style = ExpressiveTheme.typography.bodyMediumEmphasized,
                    color = palette.credit,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveMorphButton(
                    onClick = { onInstallUpdate(updateState.apkFilePath) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_install_update_button"),
                ) {
                    Icon(Icons.Filled.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Install v${updateState.release.versionName}",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            }

            is UpdateState.Error -> {
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.debit,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveMorphButton(
                    onClick = onCheckForUpdates,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_check_updates_button"),
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry Update Check", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }
}
