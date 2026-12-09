package com.cashcounter.ledger.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesCard
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignCard
import com.cashcounter.ledger.core.designsystem.LightChangelogIconBg
import com.cashcounter.ledger.core.designsystem.LightChangelogNewAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogNewBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogNewBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogNewCard
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedBullet
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedCard
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.domain.update.ChangelogCategory
import com.cashcounter.ledger.domain.update.ChangelogRelease

private val SheetShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
private val LightSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val CardShape = RoundedCornerShape(10.dp)
private val LightCardShape = RoundedCornerShape(20.dp)
private val BadgeShape = RoundedCornerShape(4.dp)
private val LightHeaderIconShape = RoundedCornerShape(14.dp)
private val LightHeaderCloseShape = RoundedCornerShape(10.dp)

private data class LightSectionVisuals(
    val cardBg: Color,
    val cardBorder: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val bulletColor: Color,
)

/**
 * GitHub-style structured release notes bottom sheet used both offline ("What's New")
 * and online ("View Changelog" on an available GitHub release).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogSheet(
    release: ChangelogRelease,
    onDismiss: () -> Unit,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isLight) cs.surface else cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        shape = if (isLight) LightSheetShape else SheetShape,
        dragHandle = {
            if (isLight) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 4.dp)
                            .background(cs.onSurface, CircleShape),
                    )
                }
            } else {
                BottomSheetDefaults.DragHandle()
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("settings_changelog_sheet"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = if (isLight) 10.dp else 16.dp,
                        top = if (isLight) 2.dp else 4.dp,
                        bottom = if (isLight) 14.dp else 12.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = if (isLight) LightHeaderIconShape else RoundedCornerShape(8.dp),
                    color = if (isLight) LightChangelogIconBg else cs.primaryContainer,
                    modifier = Modifier.size(if (isLight) 48.dp else 40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = CaisseIcons.NewReleases,
                            contentDescription = null,
                            tint = if (isLight) palette.accent else cs.onPrimaryContainer,
                            modifier = Modifier.size(if (isLight) 24.dp else 20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = styledNumericText(
                            if (isLight && primaryActionLabel == null) {
                                "What's New"
                            } else {
                                "What's New in v${release.version}"
                            },
                        ),
                        style = if (isLight) {
                            ExpressiveTheme.typography.screenHeader.copy(
                                fontSize = 31.sp,
                                lineHeight = 36.sp,
                            )
                        } else {
                            ExpressiveTheme.typography.editorialHeadline
                        },
                        color = cs.onSurface,
                    )
                    if (!isLight || primaryActionLabel != null) {
                        val metaLine = buildString {
                            if (release.subtitle.isNotBlank()) append(release.subtitle)
                            if (release.publishedAt.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(release.publishedAt)
                            }
                        }
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = styledNumericText(metaLine),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (isLight) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(LightHeaderCloseShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Close",
                                onClick = onDismiss,
                            )
                            .testTag("settings_changelog_close"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = LightHeaderCloseShape,
                            color = palette.calc.equalsFill,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = palette.calc.equalsContent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLight) 16.dp else 12.dp),
            ) {
                if (release.sections.isEmpty()) {
                    Surface(
                        shape = if (isLight) LightCardShape else CardShape,
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No release notes published for this version.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    release.sections.forEach { section ->
                        if (isLight) {
                            val visuals = when (section.category) {
                                ChangelogCategory.NEW_FEATURES -> LightSectionVisuals(
                                    cardBg = LightChangelogNewCard,
                                    cardBorder = LightChangelogNewBorder,
                                    badgeBg = LightChangelogNewBadge,
                                    badgeFg = LightChangelogNewAccent,
                                    bulletColor = LightChangelogNewAccent,
                                )
                                ChangelogCategory.VISUAL_UPGRADES -> LightSectionVisuals(
                                    cardBg = LightChangelogDesignCard,
                                    cardBorder = LightChangelogDesignBorder,
                                    badgeBg = LightChangelogDesignBadge,
                                    badgeFg = LightChangelogDesignAccent,
                                    bulletColor = LightChangelogDesignAccent,
                                )
                                ChangelogCategory.PERFORMANCE_SECURITY -> LightSectionVisuals(
                                    cardBg = LightChangelogSpeedCard,
                                    cardBorder = LightChangelogSpeedBorder,
                                    badgeBg = LightChangelogSpeedBadge,
                                    badgeFg = LightChangelogSpeedAccent,
                                    bulletColor = LightChangelogSpeedBullet,
                                )
                                ChangelogCategory.FIXES_REMOVALS -> LightSectionVisuals(
                                    cardBg = LightChangelogChangesCard,
                                    cardBorder = LightChangelogChangesBorder,
                                    badgeBg = LightChangelogChangesBadge,
                                    badgeFg = LightChangelogChangesAccent,
                                    bulletColor = LightChangelogChangesAccent,
                                )
                            }
                            Surface(
                                shape = LightCardShape,
                                color = visuals.cardBg,
                                border = BorderStroke(1.dp, visuals.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 18.dp),
                                ) {
                                    Surface(shape = CircleShape, color = visuals.badgeBg) {
                                        Text(
                                            text = section.category.badgeLabel,
                                            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = visuals.badgeFg,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = section.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 19.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = cs.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        section.items.forEach { bullet ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Text(
                                                    text = "•",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = 15.sp,
                                                        lineHeight = 21.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = visuals.bulletColor,
                                                )
                                                Text(
                                                    text = styledNumericText(bullet),
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 21.sp,
                                                        fontWeight = FontWeight.Normal,
                                                    ),
                                                    color = cs.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val (badgeBg, badgeFg) = when (section.category) {
                                ChangelogCategory.NEW_FEATURES -> cs.primaryContainer to cs.onPrimaryContainer
                                ChangelogCategory.VISUAL_UPGRADES -> cs.secondaryContainer to cs.onSecondaryContainer
                                ChangelogCategory.PERFORMANCE_SECURITY -> palette.creditContainer to palette.onCreditContainer
                                ChangelogCategory.FIXES_REMOVALS -> cs.tertiaryContainer to cs.onTertiaryContainer
                            }
                            Surface(
                                shape = CardShape,
                                color = cs.surfaceContainerLowest,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(shape = BadgeShape, color = badgeBg) {
                                            Text(
                                                text = section.category.badgeLabel,
                                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                                color = badgeFg,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text(
                                            text = section.title,
                                            style = ExpressiveTheme.typography.titleSmallEmphasized,
                                            color = cs.onSurface,
                                        )
                                    }
                                    section.items.forEach { bullet ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Text(
                                                text = "•",
                                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                                color = cs.primary,
                                            )
                                            Text(
                                                text = styledNumericText(bullet),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (primaryActionLabel != null && onPrimaryAction != null) {
                    ExpressiveMorphButton(
                        onClick = onPrimaryAction,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_changelog_primary_action"),
                    ) {
                        Text(primaryActionLabel, style = ExpressiveTheme.typography.labelLargeEmphasized)
                    }
                }

                if (!isLight) {
                    ExpressiveMorphButton(
                        onClick = onDismiss,
                        containerColor = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_changelog_close"),
                    ) {
                        Text("Close", style = ExpressiveTheme.typography.labelLargeEmphasized)
                    }
                }

                Spacer(modifier = Modifier.height(if (isLight) 20.dp else 14.dp))
            }
        }
    }
}
