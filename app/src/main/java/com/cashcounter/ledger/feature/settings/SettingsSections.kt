package com.cashcounter.ledger.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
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
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.UpdateState

private val HeroCardShape = RoundedCornerShape(10.dp)
private val LightHeroCardShape = RoundedCornerShape(22.dp)
private val SectionCardShape = RoundedCornerShape(10.dp)
private val LightSectionCardShape = RoundedCornerShape(22.dp)
private val BentoTileShape = RoundedCornerShape(8.dp)
private val LightBentoTileShape = RoundedCornerShape(16.dp)
private val LightInputShape = RoundedCornerShape(14.dp)
private val LightLogoShape = RoundedCornerShape(14.dp)
private val IconTileShape = RoundedCornerShape(6.dp)
private val LightIconTileShape = RoundedCornerShape(12.dp)
private val LightMiniIconTileShape = RoundedCornerShape(10.dp)
private val ChipShape = RoundedCornerShape(6.dp)
private val LightChipShape = RoundedCornerShape(12.dp)
private val LightVersionChipShape = RoundedCornerShape(10.dp)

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
    val isLight = !palette.isDark
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        shape = if (isLight) LightHeroCardShape else HeroCardShape,
        color = palette.heroCardBg,
        border = BorderStroke(1.dp, if (isLight) palette.strongBorder else palette.border),
        modifier = modifier.testTag("settings_updates_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isLight) 16.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isLight) 14.dp else 10.dp),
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
                    if (isLight) {
                        Surface(
                            shape = LightLogoShape,
                            color = cs.surface,
                            border = BorderStroke(1.dp, palette.strongBorder),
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
                    } else {
                        ExpressiveCookieBadge(
                            containerColor = CaisseBrandMint,
                            shape = ExpressiveTheme.shapes.cookie12,
                            modifier = Modifier.size(50.dp),
                        ) {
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
                            style = if (isLight) {
                                ExpressiveTheme.typography.editorialBrand.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                ExpressiveTheme.typography.editorialBrand
                            },
                            color = palette.heroAmountColor,
                        )
                        Text(
                            text = "Cash Register & Calculator",
                            style = if (isLight) {
                                MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = if (isLight) palette.strongBorder else palette.heroCardFg.copy(alpha = 0.78f),
                        )
                    }
                }

                if (isLight) {
                    Surface(
                        onClick = {
                            CaisseHaptics.click(view, hapticsEnabled)
                            onOpenWhatsNew()
                        },
                        shape = LightVersionChipShape,
                        color = palette.heroPillBg,
                        modifier = Modifier.testTag("settings_version_chip"),
                    ) {
                        Text(
                            text = styledNumericText("v${BuildConfig.VERSION_NAME}"),
                            style = ExpressiveTheme.typography.labelMediumEmphasized.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.heroPillFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                } else {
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
                                text = styledNumericText("v${BuildConfig.VERSION_NAME}"),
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
            }

            if (!isLight) {
                HorizontalDivider(color = palette.border)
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
                                style = if (isLight) {
                                    ExpressiveTheme.typography.titleMediumEmphasized.copy(fontSize = 16.5.sp)
                                } else {
                                    ExpressiveTheme.typography.titleSmallEmphasized
                                },
                                color = palette.heroAmountColor,
                            )
                            Text(
                                text = "Check GitHub Releases for newer builds",
                                style = if (isLight) {
                                    MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = if (isLight) palette.strongBorder.copy(alpha = 0.85f) else palette.heroCardFg.copy(alpha = 0.76f),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ExpressiveMorphButton(
                            onClick = onCheckForUpdates,
                            containerColor = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            shape = if (isLight) LightChipShape else RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(
                                horizontal = if (isLight) 20.dp else 14.dp,
                                vertical = if (isLight) 12.dp else 10.dp,
                            ),
                            modifier = Modifier.testTag("settings_check_updates_button"),
                        ) {
                            Icon(
                                CaisseIcons.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(if (isLight) 18.dp else 16.dp),
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                "Check",
                                style = if (isLight) {
                                    ExpressiveTheme.typography.labelLargeEmphasized.copy(fontSize = 15.sp)
                                } else {
                                    ExpressiveTheme.typography.labelMediumEmphasized
                                },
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

            if (isLight) {
                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onOpenWhatsNew()
                    },
                    shape = LightChipShape,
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
}

@Composable
internal fun SettingsAppearanceSection(
    state: SettingsUiState,
    onThemeModeChange: (String) -> Unit,
    onCompactDensityChange: (Boolean) -> Unit,
    onShopNameChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark
    val focusManager = LocalFocusManager.current
    val shopNameField = rememberCursorSafeTextFieldState(
        externalValue = state.settings.shopName,
        key = "settings_shop_name",
        onValueChange = onShopNameChange,
    )

    LedgerCard(
        modifier = modifier,
        shape = if (isLight) LightSectionCardShape else SectionCardShape,
        containerColor = if (isLight) cs.surface else cs.surfaceContainerLowest,
        borderColor = if (isLight) palette.strongBorder else palette.border,
        contentPadding = if (isLight) 16.dp else 12.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.Palette,
            title = "Appearance & Shop Header",
            subtitle = "Theme, row density & business title",
            badgeContainerColor = if (isLight) cs.surface else cs.primaryContainer,
            badgeContentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
        )
        Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))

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
            selectedContainerColor = if (isLight) palette.calc.limeFill else cs.primaryContainer,
            selectedContentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
            itemTestTag = { "settings_theme_${it.lowercase()}" },
        )

        Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))
        Text(
            text = "ROW DENSITY",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                fontSize = if (isLight) 11.5.sp else 11.sp,
            ),
            color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(if (isLight) 8.dp else 6.dp))
        ExpressiveConnectedButtonGroup(
            options = listOf(false, true),
            selected = state.settings.compactDensity,
            labelOf = { if (it) "Compact" else "Comfortable" },
            onSelect = onCompactDensityChange,
            selectedContainerColor = if (isLight) palette.calc.limeFill else cs.primaryContainer,
            selectedContentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
            itemTestTag = { if (it) "settings_density_compact" else "settings_density_comfortable" },
        )

        Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))
        Text(
            text = "SHOP / BUSINESS HEADER (ON EXPORTS & PDFS)",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                fontSize = if (isLight) 11.5.sp else 11.sp,
            ),
            color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(if (isLight) 8.dp else 6.dp))
        Surface(
            shape = if (isLight) LightInputShape else BentoTileShape,
            color = if (isLight) cs.surface else cs.surfaceContainerLow,
            border = BorderStroke(1.dp, if (isLight) palette.strongBorder else palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLight) 50.dp else 44.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isLight) 14.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = CaisseIcons.Storefront,
                    contentDescription = null,
                    tint = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                BasicTextField(
                    value = shopNameField.value,
                    onValueChange = shopNameField.onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (isLight) 15.sp else 14.sp,
                        color = cs.onSurface,
                    ),
                    cursorBrush = SolidColor(if (palette.isDark) cs.primary else palette.strongBorder),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_shop_name_input"),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (shopNameField.value.text.isEmpty()) {
                                Text(
                                    text = if (isLight) "Optional shop or counter name..." else "Optional shop or counter name…",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = if (isLight) 15.sp else 14.sp,
                                    ),
                                    color = cs.onSurfaceVariant.copy(alpha = 0.78f),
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
    onWordsLanguageChange: (WordsLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (isLight) 14.dp else 0.dp),
    ) {
        LedgerCard(
            modifier = Modifier.fillMaxWidth(),
            shape = if (isLight) LightSectionCardShape else SectionCardShape,
            containerColor = if (isLight) cs.surface else cs.surfaceContainerLowest,
            borderColor = if (isLight) palette.strongBorder else palette.border,
            contentPadding = if (isLight) 16.dp else 12.dp,
        ) {
            SectionHeader(
                icon = CaisseIcons.PaymentsFilled,
                title = "Counter & Calculator",
                subtitle = "Workflow safety, GST rate & language",
                badgeContainerColor = if (isLight) cs.surface else palette.coinsTotalBg,
                badgeContentColor = if (isLight) palette.strongBorder else palette.coinsTotalFg,
            )
            Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isLight) 10.dp else 8.dp),
            ) {
                SettingsBentoToggleTile(
                    icon = if (isLight) CaisseIcons.RupeeCoin else CaisseIcons.PaymentsFilled,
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

            Spacer(modifier = Modifier.height(if (isLight) 10.dp else 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isLight) 10.dp else 8.dp),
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

            Spacer(modifier = Modifier.height(if (isLight) 10.dp else 8.dp))
            SettingsBentoToggleTile(
                icon = CaisseIcons.History,
                title = "Auto-Detect Shift",
                subtitle = "Pre-selects Morning, Afternoon, or Evening by time of day",
                checked = state.settings.autoDetectShift,
                onCheckedChange = onAutoDetectShiftChange,
                testTag = "settings_auto_shift_switch",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))
            Text(
                text = "DEFAULT GST RATE (CALCULATOR)",
                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                    fontSize = if (isLight) 11.5.sp else 11.sp,
                ),
                color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(if (isLight) 8.dp else 6.dp))
            ExpressiveConnectedButtonGroup(
                options = SettingsViewModel.SUPPORTED_GST_RATES,
                selected = state.settings.defaultGstPercent,
                labelOf = { "$it%" },
                onSelect = onDefaultGstChange,
                selectedContainerColor = if (isLight) palette.calc.limeFill else cs.primaryContainer,
                selectedContentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
                itemTestTag = { "settings_gst_$it" },
            )

            if (!isLight) {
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

        if (isLight) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "AMOUNT IN WORDS",
                    style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                        fontSize = 11.5.sp,
                        letterSpacing = 0.5.sp,
                    ),
                    color = palette.strongBorder,
                )
                LightWordsLanguageButton(
                    lang = WordsLanguage.EN_INTL,
                    selected = state.settings.wordsLanguage == WordsLanguage.EN_INTL,
                    onClick = { onWordsLanguageChange(WordsLanguage.EN_INTL) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LightWordsLanguageButton(
                        lang = WordsLanguage.EN_IN,
                        selected = state.settings.wordsLanguage == WordsLanguage.EN_IN,
                        onClick = { onWordsLanguageChange(WordsLanguage.EN_IN) },
                        modifier = Modifier.weight(1f),
                    )
                    LightWordsLanguageButton(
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
                    LightWordsLanguageButton(
                        lang = WordsLanguage.ML,
                        selected = state.settings.wordsLanguage == WordsLanguage.ML,
                        onClick = { onWordsLanguageChange(WordsLanguage.ML) },
                        labelOverride = "മലയാളം\n(Malayalam)",
                        minHeightDp = 54,
                        modifier = Modifier.weight(1f),
                    )
                    LightWordsLanguageButton(
                        lang = WordsLanguage.TA,
                        selected = state.settings.wordsLanguage == WordsLanguage.TA,
                        onClick = { onWordsLanguageChange(WordsLanguage.TA) },
                        minHeightDp = 54,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LightWordsLanguageButton(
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
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.calc.limeBorder else palette.strongBorder,
        animationSpec = motion.fastEffectsSpec(),
        label = "words_btn_border_${lang.name}",
    )
    val pressScale by animateFloatAsState(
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
        shape = LightChipShape,
        color = bgColor,
        contentColor = palette.strongBorder,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor,
        ),
        modifier = modifier
            .defaultMinSize(minHeight = minHeightDp.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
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
    val isLight = !palette.isDark

    LedgerCard(
        modifier = modifier,
        shape = if (isLight) LightSectionCardShape else SectionCardShape,
        containerColor = if (isLight) cs.surface else cs.surfaceContainerLowest,
        borderColor = if (isLight) palette.strongBorder else palette.border,
        contentPadding = if (isLight) 16.dp else 12.dp,
    ) {
        SectionHeader(
            icon = CaisseIcons.Security,
            title = "Privacy, Backup & Exports",
            subtitle = "Screen lock, backup reminders & portable ledger files",
            badgeContainerColor = if (isLight) cs.surface else cs.tertiaryContainer,
            badgeContentColor = if (isLight) palette.strongBorder else cs.onTertiaryContainer,
        )
        Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isLight) 10.dp else 8.dp),
        ) {
            if (isLight) {
                LightPrivacyStatusTile(
                    icon = CaisseIcons.VisibilityOff,
                    title = "Privacy Screen",
                    subtitle = "Hide in Recents",
                    checked = state.settings.privacyScreenEnabled,
                    onCheckedChange = onPrivacyScreenChange,
                    testTag = "settings_privacy_screen_switch",
                    modifier = Modifier.weight(1f),
                )
                LightPrivacyStatusTile(
                    icon = CaisseIcons.Fingerprint,
                    title = "App Lock",
                    subtitle = "Biometric / PIN",
                    checked = state.settings.appLockEnabled,
                    onCheckedChange = onAppLockChange,
                    testTag = "settings_app_lock_switch",
                    modifier = Modifier.weight(1f),
                )
            } else {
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
        }

        Spacer(modifier = Modifier.height(if (isLight) 14.dp else 12.dp))
        Text(
            text = "AUTO-BACKUP REMINDER",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                fontSize = if (isLight) 11.5.sp else 11.sp,
            ),
            color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(if (isLight) 8.dp else 6.dp))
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
            selectedContainerColor = if (isLight) palette.calc.limeFill else cs.primaryContainer,
            selectedContentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
            itemTestTag = { "settings_backup_reminder_$it" },
        )

        if (state.isBackupOverdue) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = if (isLight) LightChipShape else BentoTileShape,
                color = palette.debitContainer,
                border = BorderStroke(1.dp, if (isLight) palette.calc.pinkBorder else palette.debit.copy(alpha = 0.35f)),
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
                            text = styledNumericText(detail),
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
        HorizontalDivider(color = if (isLight) palette.strongBorder else palette.border)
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
                    color = if (palette.isDark) cs.primary else palette.accent,
                )
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        Text(
            text = "EXPORT LEDGER",
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                fontSize = if (isLight) 11.5.sp else 11.sp,
            ),
            color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Cash PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = if (isLight) cs.surface else cs.primaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
                    borderColor = if (isLight) palette.strongBorder else null,
                    testTag = "settings_export_cash_pdf_button",
                    enabled = !state.isBusy,
                    onClick = onExportCashPdf,
                ),
                ConnectedActionItem(
                    label = "CSV",
                    icon = CaisseIcons.Download,
                    containerColor = if (isLight) cs.surface else cs.secondaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onSecondaryContainer,
                    borderColor = if (isLight) palette.strongBorder else null,
                    testTag = "settings_export_csv_button",
                    enabled = !state.isBusy,
                    onClick = onExportCsv,
                ),
                ConnectedActionItem(
                    label = "Calc PDF",
                    icon = CaisseIcons.PictureAsPdf,
                    containerColor = if (isLight) palette.calc.limeFill else cs.tertiaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onTertiaryContainer,
                    borderColor = if (isLight) palette.calc.limeBorder else null,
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
            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                fontSize = if (isLight) 11.5.sp else 11.sp,
            ),
            color = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExpressiveConnectedActionBar(
            items = listOf(
                ConnectedActionItem(
                    label = "Backup (.caisse)",
                    icon = CaisseIcons.SaveAlt,
                    containerColor = if (isLight) palette.calc.limeFill else cs.primaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onPrimaryContainer,
                    borderColor = if (isLight) palette.calc.limeBorder else null,
                    testTag = "settings_backup_export_button",
                    enabled = !state.isBusy,
                    onClick = onExportBackup,
                ),
                ConnectedActionItem(
                    label = "Restore Backup",
                    icon = CaisseIcons.Restore,
                    containerColor = if (isLight) cs.surface else cs.secondaryContainer,
                    contentColor = if (isLight) palette.strongBorder else cs.onSecondaryContainer,
                    borderColor = if (isLight) palette.strongBorder else null,
                    testTag = "settings_backup_restore_button",
                    enabled = !state.isBusy,
                    onClick = onRestoreBackup,
                ),
            ),
            modifier = Modifier.testTag("settings_backup_button_group"),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Includes saved slips, calculator tape, drawer templates, portable preferences, and active draft. Supports passphrase-protected and standard .caisse backups.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = if (isLight) 13.sp else 12.sp,
                lineHeight = if (isLight) 18.sp else 16.sp,
            ),
            color = cs.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(if (isLight) 14.dp else 10.dp))
        ExpressiveMorphButton(
            onClick = onRequestWipe,
            enabled = !state.isBusy,
            containerColor = if (isLight) palette.calc.pinkFill else palette.debitContainer,
            contentColor = if (isLight) palette.calc.pinkContent else palette.onDebitContainer,
            border = BorderStroke(
                width = 1.dp,
                color = if (isLight) palette.calc.pinkBorder else palette.debit.copy(alpha = 0.45f),
            ),
            shape = if (isLight) LightChipShape else RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLight) 50.dp else 48.dp)
                .testTag("settings_wipe_data_button"),
        ) {
            Icon(CaisseIcons.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Clear All Saved Data",
                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                    fontSize = if (isLight) 15.sp else 14.sp,
                ),
            )
        }
    }
}

@Composable
private fun LightPrivacyStatusTile(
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
    val subtitleColor by animateColorAsState(
        targetValue = if (checked) palette.calc.limeContent else cs.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "privacy_tile_sub_$testTag",
    )
    val dotSize by animateDpAsState(
        targetValue = if (checked) 18.dp else 12.dp,
        animationSpec = motion.toggleSpringSpec(),
        label = "privacy_dot_size_$testTag",
    )
    val pressScale by animateFloatAsState(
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
        shape = LightBentoTileShape,
        color = tileBg,
        border = BorderStroke(
            width = 1.dp,
            color = tileBorder,
        ),
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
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
                    tint = palette.strongBorder,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(22.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, palette.strongBorder),
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = palette.strongBorder,
                                modifier = Modifier.size(dotSize),
                            ) {}
                        }
                    }
                    Text(
                        text = if (checked) "ON" else "OFF",
                        style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.strongBorder,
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
                    color = palette.strongBorder,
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
    badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = if (isLight) LightIconTileShape else IconTileShape,
            color = badgeContainerColor,
            border = if (isLight) BorderStroke(1.dp, palette.strongBorder) else null,
            modifier = Modifier.size(if (isLight) 42.dp else 36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(if (isLight) 22.dp else 18.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (isLight) {
                    ExpressiveTheme.typography.titleMediumEmphasized.copy(
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    ExpressiveTheme.typography.titleMediumEmphasized
                },
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (isLight) 13.sp else 11.5.sp,
                ),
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
    val isLight = !palette.isDark
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val tileColor by animateColorAsState(
        targetValue = when {
            isLight -> cs.surface
            checked -> cs.primaryContainer.copy(alpha = 0.25f)
            else -> cs.surfaceContainerLow
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_bg_$testTag",
    )
    val tileBorderColor by animateColorAsState(
        targetValue = when {
            isLight -> palette.strongBorder
            checked -> cs.primary.copy(alpha = 0.35f)
            else -> palette.border
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "bento_tile_border_$testTag",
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
        shape = if (isLight) LightBentoTileShape else BentoTileShape,
        color = tileColor,
        border = BorderStroke(
            width = 1.dp,
            color = tileBorderColor,
        ),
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
                .padding(
                    horizontal = if (isLight) 14.dp else 10.dp,
                    vertical = if (isLight) 14.dp else 10.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (isLight) 12.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLight) {
                    Surface(
                        shape = LightMiniIconTileShape,
                        color = cs.surface,
                        border = BorderStroke(1.dp, palette.strongBorder),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.strongBorder,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                CaisseToggle(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    hapticsOverride = if (vibrateOnTap) hapticsEnabled else false,
                    pillTrack = pillTrack,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = if (isLight) {
                        ExpressiveTheme.typography.titleSmallEmphasized.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        ExpressiveTheme.typography.labelLargeEmphasized
                    },
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = styledNumericText(subtitle),
                    style = if (isLight) {
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                        )
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
