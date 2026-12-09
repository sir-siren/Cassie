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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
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
import com.cashcounter.ledger.core.designsystem.accentSpecFor
import com.cashcounter.ledger.core.model.AccentColor
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.StartupTab
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.UpdateState

private val HeroCardShape = RoundedCornerShape(10.dp)
private val SectionCardShape = RoundedCornerShape(10.dp)
private val BentoTileShape = RoundedCornerShape(8.dp)
private val IconTileShape = RoundedCornerShape(6.dp)
private val ChipShape = RoundedCornerShape(6.dp)

@Composable
internal fun CaisseBrandAndUpdateCard(
    updateState: UpdateState,
    onOpenWhatsNew: () -> Unit,
    onViewReleaseChangelog: (ReleaseInfo) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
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
                        modifier = Modifier.size(50.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_caisse_logo),
                            contentDescription = "Caisse brand mark",
                            modifier = Modifier.size(28.dp),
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
                            color = palette.heroCardFg.copy(alpha = 0.78f),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Surface(
                        onClick = {
                            CaisseHaptics.click(view, hapticsEnabled)
                            onOpenWhatsNew()
                        },
                        shape = ChipShape,
                        color = palette.heroPillBg,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.testTag("settings_version_chip"),
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            color = palette.heroPillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        onClick = {
                            CaisseHaptics.click(view, hapticsEnabled)
                            onOpenWhatsNew()
                        },
                        shape = ChipShape,
                        color = cs.primaryContainer,
                        contentColor = cs.onPrimaryContainer,
                        modifier = Modifier.testTag("settings_whats_new_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = CaisseIcons.NewReleases,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "What's New",
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border)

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
                                color = palette.heroCardFg.copy(alpha = 0.76f),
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
                            border = BorderStroke(1.dp, palette.border),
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
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExpressiveMorphButton(
                                onClick = { onViewReleaseChangelog(release) },
                                containerColor = palette.heroPillBg,
                                contentColor = palette.heroPillFg,
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("settings_view_changelog_button"),
                            ) {
                                Text("Changelog", style = ExpressiveTheme.typography.labelMediumEmphasized)
                            }
                            ExpressiveMorphButton(
                                onClick = { onDownloadUpdate(release) },
                                containerColor = palette.heroBadgeBg,
                                contentColor = palette.heroBadgeFg,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("settings_download_update_button"),
                            ) {
                                Icon(CaisseIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update v${release.versionName}", style = ExpressiveTheme.typography.labelMediumEmphasized)
                            }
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
                                "v${updateState.release.versionName} downloaded & verified"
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
internal fun SettingsAppearanceSection(
    state: SettingsUiState,
    onThemeModeChange: (String) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onCompactDensityChange: (Boolean) -> Unit,
    onStartupTabChange: (StartupTab) -> Unit,
    onShopNameChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val focusManager = LocalFocusManager.current
    val shopNameField = rememberCursorSafeTextFieldState(
        externalValue = state.settings.shopName,
        key = "settings_shop_name",
        onValueChange = onShopNameChange,
    )

    LedgerCard(
        modifier = modifier,
        shape = SectionCardShape,
        contentPadding = 12.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.Palette,
            title = "Appearance & Shop Header",
            subtitle = "Theme, accent color, density, startup tab & business title",
            badgeContainerColor = cs.primaryContainer,
            badgeContentColor = cs.onPrimaryContainer,
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Theme Mode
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
            selectedContainerColor = cs.primaryContainer,
            selectedContentColor = cs.onPrimaryContainer,
            itemTestTag = { "settings_theme_${it.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "ACCENT COLOR",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AccentColor.entries.forEach { accent ->
                val selected = state.settings.accentColor == accent
                val spec = accentSpecFor(accent)
                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onAccentColorChange(accent)
                    },
                    shape = BentoTileShape,
                    color = if (selected) cs.primaryContainer else cs.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) cs.primary else palette.border,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("settings_accent_${accent.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = spec.swatchPreview,
                            modifier = Modifier.size(20.dp),
                        ) {
                            if (selected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = accent.label,
                            style = if (selected) {
                                ExpressiveTheme.typography.labelSmallEmphasized
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "ROW DENSITY",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        ExpressiveConnectedButtonGroup(
            options = listOf(false, true),
            selected = state.settings.compactDensity,
            labelOf = { if (it) "Compact" else "Comfortable" },
            onSelect = onCompactDensityChange,
            selectedContainerColor = cs.primaryContainer,
            selectedContentColor = cs.onPrimaryContainer,
            itemTestTag = { if (it) "settings_density_compact" else "settings_density_comfortable" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "DEFAULT STARTUP TAB",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        ExpressiveConnectedButtonGroup(
            options = StartupTab.entries,
            selected = state.settings.defaultStartupTab,
            labelOf = { it.label },
            onSelect = onStartupTabChange,
            selectedContainerColor = cs.primaryContainer,
            selectedContentColor = cs.onPrimaryContainer,
            itemTestTag = { "settings_startup_${it.name.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "SHOP / BUSINESS HEADER (ON EXPORTS & PDFS)",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = BentoTileShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = CaisseIcons.Storefront,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                BasicTextField(
                    value = shopNameField.value,
                    onValueChange = shopNameField.onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_shop_name_input"),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (shopNameField.value.text.isEmpty()) {
                                Text(
                                    text = "Optional shop or counter name…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.70f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsCounterAndCalcSection(
    state: SettingsUiState,
    onShowCoinsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onConfirmBeforeClearChange: (Boolean) -> Unit,
    onAutoDetectShiftChange: (Boolean) -> Unit,
    onDefaultGstChange: (Int) -> Unit,
    onToggleHiddenDenomination: (String) -> Unit,
    onWordsLanguageChange: (WordsLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    LedgerCard(
        modifier = modifier,
        shape = SectionCardShape,
        contentPadding = 12.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.PaymentsFilled,
            title = "Counter & Calculator",
            subtitle = "Workflow safety, GST rate, denominations & language",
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
                subtitle = "Tactile key feedback",
                checked = state.settings.hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange,
                testTag = "settings_haptics_switch",
                vibrateOnTap = false,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsBentoToggleTile(
                icon = CaisseIcons.WbSunny,
                title = "Keep Awake",
                subtitle = "While on Counter",
                checked = state.settings.keepScreenAwake,
                onCheckedChange = onKeepScreenAwakeChange,
                testTag = "settings_keep_awake_switch",
                modifier = Modifier.weight(1f),
            )
            SettingsBentoToggleTile(
                icon = CaisseIcons.Security,
                title = "Confirm Clear",
                subtitle = "Protect tally reset",
                checked = state.settings.confirmBeforeClear,
                onCheckedChange = onConfirmBeforeClearChange,
                testTag = "settings_confirm_clear_switch",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        SettingsBentoToggleTile(
            icon = CaisseIcons.History,
            title = "Auto-Detect Shift",
            subtitle = "Pre-selects Morning, Afternoon, or Evening by time of day",
            checked = state.settings.autoDetectShift,
            onCheckedChange = onAutoDetectShiftChange,
            testTag = "settings_auto_shift_switch",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "DEFAULT GST RATE (CALCULATOR)",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        ExpressiveConnectedButtonGroup(
            options = SettingsViewModel.SUPPORTED_GST_RATES,
            selected = state.settings.defaultGstPercent,
            labelOf = { "$it%" },
            onSelect = onDefaultGstChange,
            selectedContainerColor = cs.primaryContainer,
            selectedContentColor = cs.onPrimaryContainer,
            itemTestTag = { "settings_gst_$it" },
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "VISIBLE DENOMINATIONS (TAP TO HIDE UNUSED)",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Currencies.INR.denominations.forEach { spec ->
                val visible = spec.id !in state.settings.hiddenDenominationIds
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onToggleHiddenDenomination(spec.id)
                    },
                    shape = ChipShape,
                    color = if (visible) cs.primaryContainer else cs.surfaceContainerLow,
                    contentColor = if (visible) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (visible) cs.primary.copy(alpha = 0.45f) else palette.border,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("settings_denom_filter_${spec.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (visible) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = if (spec.isCoin) "₹${spec.label}c" else "₹${spec.label}",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "AMOUNT IN WORDS",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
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
                    shape = ChipShape,
                    color = if (selected) cs.primaryContainer else cs.surfaceContainerLow,
                    contentColor = if (selected) cs.onPrimaryContainer else cs.onSurface,
                    border = BorderStroke(
                        width = if (selected) 1.25.dp else 1.dp,
                        color = if (selected) cs.primary else palette.border,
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
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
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

@Composable
internal fun SettingsPrivacyAndDataSection(
    state: SettingsUiState,
    onPrivacyScreenChange: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onBackupReminderDaysChange: (Int) -> Unit,
    onExportCashPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onExportCalcPdf: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onRequestWipe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette

    LedgerCard(
        modifier = modifier,
        shape = SectionCardShape,
        contentPadding = 12.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.Security,
            title = "Privacy, Backup & Exports",
            subtitle = "Screen lock, backup reminders & portable ledger files",
            badgeContainerColor = cs.tertiaryContainer,
            badgeContentColor = cs.onTertiaryContainer,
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

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "AUTO-BACKUP REMINDER",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        ExpressiveConnectedButtonGroup(
            options = listOf(0, 7, 30),
            selected = state.settings.backupReminderDays,
            labelOf = {
                when (it) {
                    7 -> "Weekly"
                    30 -> "Monthly"
                    else -> "Off"
                }
            },
            onSelect = onBackupReminderDaysChange,
            selectedContainerColor = cs.primaryContainer,
            selectedContentColor = cs.onPrimaryContainer,
            itemTestTag = { "settings_backup_reminder_$it" },
        )

        if (state.isBackupOverdue) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = BentoTileShape,
                color = palette.debitContainer,
                border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_backup_overdue_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Backup Reminder Due",
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            color = palette.onDebitContainer,
                        )
                        val detail = state.daysSinceLastBackup?.let { "Last backup was $it days ago" }
                            ?: "No backup saved yet for your ${state.savedCountsTotal} slips"
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onDebitContainer.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onExportBackup,
                        shape = ChipShape,
                        color = cs.surfaceContainerLowest,
                    ) {
                        Text(
                            text = "Back Up",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = cs.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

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
                    color = cs.primary,
                )
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        Text(
            text = "EXPORT LEDGER",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Cash PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    testTag = "settings_export_cash_pdf_button",
                    enabled = !state.isBusy,
                    onClick = onExportCashPdf,
                ),
                ConnectedActionItem(
                    label = "CSV",
                    icon = CaisseIcons.Download,
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    testTag = "settings_export_csv_button",
                    enabled = !state.isBusy,
                    onClick = onExportCsv,
                ),
                ConnectedActionItem(
                    label = "Calc PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = cs.tertiaryContainer,
                    contentColor = cs.onTertiaryContainer,
                    testTag = "settings_export_pdf_button",
                    enabled = !state.isBusy,
                    onClick = onExportCalcPdf,
                ),
            ),
            modifier = Modifier.testTag("settings_export_button_group"),
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "BACKUP & RESTORE",
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Backup (.caisse)",
                    icon = CaisseIcons.SaveAlt,
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    testTag = "settings_backup_export_button",
                    enabled = !state.isBusy,
                    onClick = onExportBackup,
                ),
                ConnectedActionItem(
                    label = "Restore Backup",
                    icon = CaisseIcons.Restore,
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    testTag = "settings_backup_restore_button",
                    enabled = !state.isBusy,
                    onClick = onRestoreBackup,
                ),
            ),
            modifier = Modifier.testTag("settings_backup_button_group"),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Includes saved slips, calculator tape, drawer templates, portable preferences, and active draft. Supports passphrase-protected and standard .caisse backups.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(10.dp))
        ExpressiveMorphButton(
            onClick = onRequestWipe,
            enabled = !state.isBusy,
            containerColor = palette.debitContainer,
            contentColor = palette.onDebitContainer,
            border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_wipe_data_button"),
        ) {
            Icon(CaisseIcons.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Clear All Saved Data", style = ExpressiveTheme.typography.labelLargeEmphasized)
        }
    }
}

@Composable
internal fun SectionHeader(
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

@Composable
internal fun SettingsBentoToggleTile(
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
        color = if (checked) cs.primaryContainer.copy(alpha = 0.25f) else cs.surfaceContainerLow,
        border = BorderStroke(1.dp, if (checked) cs.primary.copy(alpha = 0.35f) else palette.border),
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                CaisseToggle(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    hapticsOverride = if (vibrateOnTap) hapticsEnabled else false,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
