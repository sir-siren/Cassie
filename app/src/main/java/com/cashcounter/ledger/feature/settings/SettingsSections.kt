package com.cashcounter.ledger.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.CaisseToggle
import com.cashcounter.ledger.core.designsystem.ConnectedActionItem
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedActionBar
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.UpdateState

private val HeroCardShape = RoundedCornerShape(16.dp)
private val SectionCardShape = RoundedCornerShape(16.dp)
private val BentoTileShape = RoundedCornerShape(16.dp)
private val InputShape = RoundedCornerShape(14.dp)
private val LogoShape = RoundedCornerShape(14.dp)
private val IconTileShape = RoundedCornerShape(12.dp)
private val MiniIconTileShape = RoundedCornerShape(10.dp)
private val ChipShape = RoundedCornerShape(12.dp)
private val VersionChipShape = RoundedCornerShape(10.dp)
private val BrandLogoSurfaceColor = Color(0xFFF7F5EE)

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
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        shape = HeroCardShape,
        color = palette.heroCardBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (palette.isDark) palette.calc.limeBorder else palette.strongBorder,
        ),
        modifier = modifier.testTag("settings_updates_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    Surface(
                        shape = LogoShape,
                        color = BrandLogoSurfaceColor,
                        border = BorderStroke(1.dp, palette.heroCardFg),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_caisse_logo),
                                contentDescription = "Caisse brand mark",
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Caisse",
                            style = ExpressiveTheme.typography.editorialBrand.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.heroAmountColor,
                        )
                        Text(
                            text = "Cash Register & Calculator",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = palette.heroCardFg,
                        )
                    }
                }

                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onOpenWhatsNew()
                    },
                    shape = VersionChipShape,
                    color = palette.heroPillBg,
                    modifier = Modifier.testTag("settings_version_chip"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = styledNumericText("v${BuildConfig.VERSION_NAME}"),
                            style = ExpressiveTheme.typography.labelMediumEmphasized.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.heroPillFg,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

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
                                style = ExpressiveTheme.typography.titleMediumEmphasized.copy(fontSize = 16.5.sp),
                                color = palette.heroAmountColor,
                            )
                            Text(
                                text = "Check GitHub Releases for newer builds",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                ),
                                color = palette.heroCardFg.copy(alpha = 0.85f),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            shape = ChipShape,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("settings_check_updates_button"),
                        ) {
                            Icon(
                                CaisseIcons.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                "Check",
                                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(fontSize = 15.sp),
                            )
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
                            shape = ChipShape,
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
                                tint = palette.heroCardFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = styledNumericText("Up to date (v${updateState.currentVersion})"),
                                style = ExpressiveTheme.typography.bodyMediumEmphasized,
                                color = palette.heroAmountColor,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroPillBg,
                            contentColor = palette.heroPillFg,
                            shape = ChipShape,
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
                            text = styledNumericText("Caisse v${release.versionName} available$sizeMb"),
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
                                shape = ChipShape,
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
                                shape = ChipShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("settings_download_update_button"),
                            ) {
                                Icon(CaisseIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(styledNumericText("Update v${release.versionName}"), style = ExpressiveTheme.typography.labelMediumEmphasized)
                            }
                        }
                    }
                }

                is UpdateState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = styledNumericText("Downloading v${updateState.release.versionName} (${updateState.progressPercent}%)"),
                            style = ExpressiveTheme.typography.bodyMediumEmphasized,
                            color = palette.heroAmountColor,
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            color = palette.heroBadgeBg,
                            trackColor = palette.heroCardFg.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = styledNumericText(
                                if (updateState.checksumVerified) {
                                    "v${updateState.release.versionName} downloaded & verified"
                                } else {
                                    "v${updateState.release.versionName} ready to install"
                                },
                            ),
                            style = ExpressiveTheme.typography.bodyMediumEmphasized,
                            color = palette.heroAmountColor,
                        )
                        ExpressiveMorphButton(
                            onClick = { onInstallUpdate(updateState.apkFilePath) },
                            containerColor = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            shape = ChipShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_install_update_button"),
                        ) {
                            Icon(CaisseIcons.InstallMobile, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = styledNumericText("Install v${updateState.release.versionName}"),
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
                            color = palette.calc.pinkContent,
                        )
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroPillBg,
                            contentColor = palette.heroPillFg,
                            shape = ChipShape,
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

            Surface(
                onClick = {
                    CaisseHaptics.click(view, hapticsEnabled)
                    onOpenWhatsNew()
                },
                shape = ChipShape,
                color = palette.calc.equalsFill,
                contentColor = palette.calc.equalsContent,
                border = BorderStroke(1.dp, palette.calc.equalsBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("settings_whats_new_button"),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = CaisseIcons.NewReleases,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "What's New",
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

@Composable
internal fun SettingsAppearanceSection(
    state: SettingsUiState,
    onThemeModeChange: (String) -> Unit,
    onCompactDensityChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette

    LedgerCard(
        modifier = modifier,
        shape = SectionCardShape,
        containerColor = cs.surface,
        borderColor = palette.strongBorder,
        contentPadding = 16.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.Palette,
            title = "Appearance",
            subtitle = "Theme & row density",
            badgeContainerColor = cs.surface,
            badgeContentColor = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))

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
            selectedContainerColor = palette.calc.limeFill,
            selectedContentColor = palette.heroCardFg,
            itemTestTag = { "settings_theme_${it.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "ROW DENSITY",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedButtonGroup(
            options = listOf(false, true),
            selected = state.settings.compactDensity,
            labelOf = { if (it) "Compact" else "Comfortable" },
            onSelect = onCompactDensityChange,
            selectedContainerColor = palette.calc.limeFill,
            selectedContentColor = palette.heroCardFg,
            itemTestTag = { if (it) "settings_density_compact" else "settings_density_comfortable" },
        )
    }
}

@Composable
internal fun SettingsCounterAndCalcSection(
    state: SettingsUiState,
    onCurrencyChange: (String) -> Unit,
    onShowCoinsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onConfirmBeforeClearChange: (Boolean) -> Unit,
    onAutoDetectShiftChange: (Boolean) -> Unit,
    onDefaultGstChange: (Int) -> Unit,
    onWordsLanguageChange: (WordsLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val isInr = state.currency.code == Currencies.INR.code

    LedgerCard(
        modifier = modifier,
        shape = SectionCardShape,
        containerColor = cs.surface,
        borderColor = palette.strongBorder,
        contentPadding = 16.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.PaymentsFilled,
            title = "Counter & Calculator",
            subtitle = "Currency, workflow safety, GST & words",
            badgeContainerColor = cs.surface,
            badgeContentColor = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsBentoToggleTile(
                icon = CaisseIcons.RupeeCoin,
                title = "Show Coins",
                subtitle = state.currency.coinsSubtitle.ifBlank { "Coins" },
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

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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

        Spacer(modifier = Modifier.height(10.dp))
        SettingsBentoToggleTile(
            icon = CaisseIcons.History,
            title = "Auto-Detect Shift",
            subtitle = "Pre-selects Morning, Afternoon, or Evening by time of day",
            checked = state.settings.autoDetectShift,
            onCheckedChange = onAutoDetectShiftChange,
            testTag = "settings_auto_shift_switch",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "DEFAULT GST RATE (CALCULATOR)",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedButtonGroup(
            options = SettingsViewModel.SUPPORTED_GST_RATES,
            selected = state.settings.defaultGstPercent,
            labelOf = { "$it%" },
            onSelect = onDefaultGstChange,
            selectedContainerColor = palette.calc.limeFill,
            selectedContentColor = palette.heroCardFg,
            itemTestTag = { "settings_gst_$it" },
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CURRENCY",
                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
                color = cs.onSurface,
            )
            Text(
                text = "${state.currency.displayName} (${state.currency.symbol})",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedButtonGroup(
            options = Currencies.all.map { it.code },
            selected = state.currency.code,
            labelOf = { code ->
                val cfg = Currencies.byCode(code)
                "${cfg.symbol} ${cfg.code}"
            },
            onSelect = onCurrencyChange,
            selectedContainerColor = palette.calc.limeFill,
            selectedContentColor = palette.heroCardFg,
            itemTestTag = { "settings_currency_${it.lowercase()}" },
        )
        val notesSummary = remember(state.currency) {
            state.currency.notes
                .sortedBy { it.minorUnitValue }
                .joinToString(", ") { it.formattedBadgeLabel(state.currency.symbol) }
        }
        val coinsSummary = remember(state.currency) {
            state.currency.coins
                .sortedBy { it.minorUnitValue }
                .joinToString(", ") { it.formattedBadgeLabel(state.currency.symbol) }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .testTag("settings_currency_denominations_summary"),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Notes: $notesSummary",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
            Text(
                text = "Coins: $coinsSummary",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
            if (state.currency.rareNoteFootnote.isNotBlank()) {
                Text(
                    text = state.currency.rareNoteFootnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "AMOUNT IN WORDS",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (isInr) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WordsLanguageButton(
                    lang = WordsLanguage.EN_INTL,
                    selected = state.settings.wordsLanguage == WordsLanguage.EN_INTL,
                    onClick = { onWordsLanguageChange(WordsLanguage.EN_INTL) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WordsLanguageButton(
                        lang = WordsLanguage.EN_IN,
                        selected = state.settings.wordsLanguage == WordsLanguage.EN_IN,
                        onClick = { onWordsLanguageChange(WordsLanguage.EN_IN) },
                        modifier = Modifier.weight(1f),
                    )
                    WordsLanguageButton(
                        lang = WordsLanguage.HI,
                        selected = state.settings.wordsLanguage == WordsLanguage.HI,
                        onClick = { onWordsLanguageChange(WordsLanguage.HI) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WordsLanguageButton(
                        lang = WordsLanguage.ML,
                        selected = state.settings.wordsLanguage == WordsLanguage.ML,
                        onClick = { onWordsLanguageChange(WordsLanguage.ML) },
                        labelOverride = "മലയാളം\n(Malayalam)",
                        minHeightDp = 54,
                        modifier = Modifier.weight(1f),
                    )
                    WordsLanguageButton(
                        lang = WordsLanguage.TA,
                        selected = state.settings.wordsLanguage == WordsLanguage.TA,
                        onClick = { onWordsLanguageChange(WordsLanguage.TA) },
                        minHeightDp = 54,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Surface(
                shape = ChipShape,
                color = palette.calc.limeFill,
                contentColor = palette.heroCardFg,
                border = BorderStroke(1.dp, palette.calc.limeBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_words_intl_currency_note"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "English (International) · ${state.currency.unitName}",
                        style = ExpressiveTheme.typography.titleSmallEmphasized,
                        color = palette.heroCardFg,
                    )
                    Text(
                        text = "Million / Billion grouping for ${state.currency.displayName} (${state.currency.symbol}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.heroCardFg.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WordsLanguageButton(
    lang: WordsLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
    minHeightDp: Int = 48,
) {
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.calc.limeFill else cs.surface,
        animationSpec = motion.fastEffectsSpec(),
        label = "words_btn_bg_${lang.name}",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) palette.heroCardFg else cs.onSurface,
        animationSpec = motion.fastEffectsSpec(),
        label = "words_btn_fg_${lang.name}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.calc.limeBorder else palette.strongBorder,
        animationSpec = motion.fastEffectsSpec(),
        label = "words_btn_border_${lang.name}",
    )
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "words_btn_scale_${lang.name}",
    )

    Surface(
        onClick = {
            CaisseHaptics.click(view, hapticsEnabled)
            onClick()
        },
        interactionSource = interactionSource,
        shape = ChipShape,
        color = bgColor,
        contentColor = fgColor,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor,
        ),
        modifier = modifier
            .defaultMinSize(minHeight = minHeightDp.dp)
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .testTag("settings_words_${lang.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = labelOverride ?: lang.displayName,
                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
        containerColor = cs.surface,
        borderColor = palette.strongBorder,
        contentPadding = 16.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.Security,
            title = "Privacy, Backup & Exports",
            subtitle = "Screen lock, backup reminders & portable ledger files",
            badgeContainerColor = cs.surface,
            badgeContentColor = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrivacyStatusTile(
                icon = CaisseIcons.VisibilityOff,
                title = "Privacy Screen",
                subtitle = "Hide in Recents",
                checked = state.settings.privacyScreenEnabled,
                onCheckedChange = onPrivacyScreenChange,
                testTag = "settings_privacy_screen_switch",
                modifier = Modifier.weight(1f),
            )
            PrivacyStatusTile(
                icon = CaisseIcons.Fingerprint,
                title = "App Lock",
                subtitle = "Biometric / PIN",
                checked = state.settings.appLockEnabled,
                onCheckedChange = onAppLockChange,
                testTag = "settings_app_lock_switch",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "AUTO-BACKUP REMINDER",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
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
            selectedContainerColor = palette.calc.limeFill,
            selectedContentColor = palette.heroCardFg,
            itemTestTag = { "settings_backup_reminder_$it" },
        )

        if (state.isBackupOverdue) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = ChipShape,
                color = palette.calc.pinkFill,
                border = BorderStroke(1.dp, palette.calc.pinkBorder),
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
                            color = palette.calc.pinkContent,
                        )
                        val detail = state.daysSinceLastBackup?.let { "Last backup was $it days ago" }
                            ?: "No backup saved yet for your ${state.savedCountsTotal} slips"
                        Text(
                            text = styledNumericText(detail),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.calc.pinkContent.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onExportBackup,
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, palette.strongBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Back Up",
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                color = cs.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = palette.strongBorder)
        Spacer(modifier = Modifier.height(14.dp))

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
                    color = cs.onSurface,
                )
                LinearProgressIndicator(
                    color = if (palette.isDark) cs.onSurface else palette.heroBadgeBg,
                    trackColor = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Text(
            text = "EXPORT LEDGER",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Cash PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = cs.surface,
                    contentColor = cs.onSurface,
                    borderColor = palette.strongBorder,
                    testTag = "settings_export_cash_pdf_button",
                    enabled = !state.isBusy,
                    onClick = onExportCashPdf,
                ),
                ConnectedActionItem(
                    label = "CSV",
                    icon = CaisseIcons.Download,
                    containerColor = cs.surface,
                    contentColor = cs.onSurface,
                    borderColor = palette.strongBorder,
                    testTag = "settings_export_csv_button",
                    enabled = !state.isBusy,
                    onClick = onExportCsv,
                ),
                ConnectedActionItem(
                    label = "Calc PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = palette.calc.limeFill,
                    contentColor = palette.heroCardFg,
                    borderColor = palette.calc.limeBorder,
                    testTag = "settings_export_pdf_button",
                    enabled = !state.isBusy,
                    onClick = onExportCalcPdf,
                ),
            ),
            modifier = Modifier.testTag("settings_export_button_group"),
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "BACKUP & RESTORE",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.5.sp),
            color = cs.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Backup (.caisse)",
                    icon = CaisseIcons.SaveAlt,
                    containerColor = palette.calc.limeFill,
                    contentColor = palette.heroCardFg,
                    borderColor = palette.calc.limeBorder,
                    testTag = "settings_backup_export_button",
                    enabled = !state.isBusy,
                    onClick = onExportBackup,
                ),
                ConnectedActionItem(
                    label = "Restore Backup",
                    icon = CaisseIcons.Restore,
                    containerColor = cs.surface,
                    contentColor = cs.onSurface,
                    borderColor = palette.strongBorder,
                    testTag = "settings_backup_restore_button",
                    enabled = !state.isBusy,
                    onClick = onRestoreBackup,
                ),
            ),
            modifier = Modifier.testTag("settings_backup_button_group"),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Includes saved slips, calculator history, drawer templates, portable preferences, and active draft. Supports passphrase-protected and standard .caisse backups.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
            color = cs.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))
        ExpressiveMorphButton(
            onClick = onRequestWipe,
            enabled = !state.isBusy,
            containerColor = palette.calc.pinkFill,
            contentColor = palette.calc.pinkContent,
            border = BorderStroke(1.dp, palette.calc.pinkBorder),
            shape = ChipShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("settings_wipe_data_button"),
        ) {
            Icon(CaisseIcons.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Clear All Saved Data",
                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(fontSize = 15.sp),
            )
        }
    }
}

@Composable
private fun PrivacyStatusTile(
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

    val motion = ExpressiveTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val tileBg by animateColorAsState(
        targetValue = if (checked) palette.calc.limeFill else cs.surface,
        animationSpec = motion.fastEffectsSpec(),
        label = "privacy_tile_bg_$testTag",
    )
    val tileBorder by animateColorAsState(
        targetValue = if (checked) palette.calc.limeBorder else palette.strongBorder,
        animationSpec = motion.fastEffectsSpec(),
        label = "privacy_tile_border_$testTag",
    )
    val fgColor by animateColorAsState(
        targetValue = if (checked) palette.heroCardFg else cs.onSurface,
        animationSpec = motion.fastEffectsSpec(),
        label = "privacy_tile_fg_$testTag",
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (checked) palette.calc.limeContent else cs.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "privacy_tile_sub_$testTag",
    )
    val dotRadiusFractionState = animateFloatAsState(
        targetValue = if (checked) 18f / 28f else 12f / 28f,
        animationSpec = motion.toggleSpringSpec(),
        label = "privacy_dot_size_$testTag",
    )
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "privacy_tile_scale_$testTag",
    )

    Surface(
        onClick = {
            CaisseHaptics.click(view, hapticsEnabled)
            onCheckedChange(!checked)
        },
        interactionSource = interactionSource,
        shape = BentoTileShape,
        color = tileBg,
        border = BorderStroke(
            width = 1.dp,
            color = tileBorder,
        ),
        modifier = modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .semantics { role = Role.Switch }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(22.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Canvas(modifier = Modifier.size(28.dp)) {
                        val strokePx = 1.5.dp.toPx()
                        drawCircle(
                            color = fgColor,
                            radius = (size.minDimension - strokePx) * 0.5f,
                            style = Stroke(width = strokePx),
                        )
                        drawCircle(
                            color = fgColor,
                            radius = (size.minDimension * dotRadiusFractionState.value) * 0.5f,
                        )
                    }
                    Text(
                        text = if (checked) "ON" else "OFF",
                        style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = fgColor,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.titleSmallEmphasized.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeContainerColor: Color = MaterialTheme.colorScheme.surface,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val palette = ExpressiveTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = IconTileShape,
            color = badgeContainerColor,
            border = BorderStroke(1.dp, palette.strongBorder),
            modifier = Modifier.size(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = ExpressiveTheme.typography.titleMediumEmphasized.copy(
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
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
    pillTrack: Boolean = false,
) {
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val tileBg by animateColorAsState(
        targetValue = if (checked) palette.calc.limeFill else cs.surface,
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_bg_$testTag",
    )
    val tileBorder by animateColorAsState(
        targetValue = if (checked) palette.calc.limeBorder else palette.strongBorder,
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_border_$testTag",
    )
    val fgColor by animateColorAsState(
        targetValue = if (checked) palette.heroCardFg else cs.onSurface,
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_fg_$testTag",
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (checked) palette.calc.limeContent else cs.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_sub_$testTag",
    )
    val miniIconBg by animateColorAsState(
        targetValue = if (checked) palette.heroCardFg.copy(alpha = 0.12f) else cs.surface,
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_icon_bg_$testTag",
    )
    val miniIconBorder by animateColorAsState(
        targetValue = if (checked) palette.calc.limeBorder else palette.strongBorder,
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_icon_border_$testTag",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "bento_tile_scale_$testTag",
    )

    Surface(
        onClick = {
            if (vibrateOnTap) CaisseHaptics.click(view, hapticsEnabled)
            onCheckedChange(!checked)
        },
        interactionSource = interactionSource,
        shape = BentoTileShape,
        color = tileBg,
        border = BorderStroke(1.dp, tileBorder),
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MiniIconTileShape,
                    color = miniIconBg,
                    border = BorderStroke(1.dp, miniIconBorder),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                CaisseToggle(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    hapticsOverride = if (vibrateOnTap) hapticsEnabled else false,
                    pillTrack = pillTrack,
                    onAccentContainer = true,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.titleSmallEmphasized.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = styledNumericText(subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                    ),
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
