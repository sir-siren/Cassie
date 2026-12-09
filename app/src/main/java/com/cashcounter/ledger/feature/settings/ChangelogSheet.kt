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
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesCard
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignCard
import com.cashcounter.ledger.core.designsystem.DarkChangelogIconBg
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewCard
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedBullet
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedCard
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

private val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val CardShape = RoundedCornerShape(20.dp)
private val HeaderIconShape = RoundedCornerShape(14.dp)
private val HeaderCloseShape = RoundedCornerShape(10.dp)

private data class SectionVisuals(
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
    val isDark = palette.isDark

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) cs.background else cs.surface,
        contentColor = cs.onSurface,
        shape = SheetShape,
        dragHandle = {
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
                    .padding(start = 16.dp, end = 10.dp, top = 2.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = HeaderIconShape,
                    color = if (isDark) DarkChangelogIconBg else LightChangelogIconBg,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = CaisseIcons.NewReleases,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = styledNumericText(
                            if (primaryActionLabel == null) {
                                "What's New"
                            } else {
                                "What's New in v${release.version}"
                            },
                        ),
                        style = ExpressiveTheme.typography.screenHeader.copy(
                            fontSize = 31.sp,
                            lineHeight = 36.sp,
                        ),
                        color = cs.onSurface,
                    )
                    if (primaryActionLabel != null) {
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
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(HeaderCloseShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Close",
                            onClick = onDismiss,
                        )
                        .testTag("settings_changelog_close"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = HeaderCloseShape,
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (release.sections.isEmpty()) {
                    Surface(
                        shape = CardShape,
                        color = cs.surface,
                        border = BorderStroke(1.dp, palette.strongBorder),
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
                        val visuals = when (section.category) {
                            ChangelogCategory.NEW_FEATURES -> if (isDark) {
                                SectionVisuals(
                                    cardBg = DarkChangelogNewCard,
                                    cardBorder = DarkChangelogNewBorder,
                                    badgeBg = DarkChangelogNewBadge,
                                    badgeFg = DarkChangelogNewAccent,
                                    bulletColor = DarkChangelogNewAccent,
                                )
                            } else {
                                SectionVisuals(
                                    cardBg = LightChangelogNewCard,
                                    cardBorder = LightChangelogNewBorder,
                                    badgeBg = LightChangelogNewBadge,
                                    badgeFg = LightChangelogNewAccent,
                                    bulletColor = LightChangelogNewAccent,
                                )
                            }
                            ChangelogCategory.VISUAL_UPGRADES -> if (isDark) {
                                SectionVisuals(
                                    cardBg = DarkChangelogDesignCard,
                                    cardBorder = DarkChangelogDesignBorder,
                                    badgeBg = DarkChangelogDesignBadge,
                                    badgeFg = DarkChangelogDesignAccent,
                                    bulletColor = DarkChangelogDesignAccent,
                                )
                            } else {
                                SectionVisuals(
                                    cardBg = LightChangelogDesignCard,
                                    cardBorder = LightChangelogDesignBorder,
                                    badgeBg = LightChangelogDesignBadge,
                                    badgeFg = LightChangelogDesignAccent,
                                    bulletColor = LightChangelogDesignAccent,
                                )
                            }
                            ChangelogCategory.PERFORMANCE_SECURITY -> if (isDark) {
                                SectionVisuals(
                                    cardBg = DarkChangelogSpeedCard,
                                    cardBorder = DarkChangelogSpeedBorder,
                                    badgeBg = DarkChangelogSpeedBadge,
                                    badgeFg = DarkChangelogSpeedAccent,
                                    bulletColor = DarkChangelogSpeedBullet,
                                )
                            } else {
                                SectionVisuals(
                                    cardBg = LightChangelogSpeedCard,
                                    cardBorder = LightChangelogSpeedBorder,
                                    badgeBg = LightChangelogSpeedBadge,
                                    badgeFg = LightChangelogSpeedAccent,
                                    bulletColor = LightChangelogSpeedBullet,
                                )
                            }
                            ChangelogCategory.FIXES_REMOVALS -> if (isDark) {
                                SectionVisuals(
                                    cardBg = DarkChangelogChangesCard,
                                    cardBorder = DarkChangelogChangesBorder,
                                    badgeBg = DarkChangelogChangesBadge,
                                    badgeFg = DarkChangelogChangesAccent,
                                    bulletColor = DarkChangelogChangesAccent,
                                )
                            } else {
                                SectionVisuals(
                                    cardBg = LightChangelogChangesCard,
                                    cardBorder = LightChangelogChangesBorder,
                                    badgeBg = LightChangelogChangesBadge,
                                    badgeFg = LightChangelogChangesAccent,
                                    bulletColor = LightChangelogChangesAccent,
                                )
                            }
                        }
                        Surface(
                            shape = CardShape,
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
                    }
                }

                if (primaryActionLabel != null && onPrimaryAction != null) {
                    ExpressiveMorphButton(
                        onClick = onPrimaryAction,
                        containerColor = palette.calc.limeFill,
                        contentColor = palette.heroCardFg,
                        border = BorderStroke(1.dp, palette.calc.limeBorder),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_changelog_primary_action"),
                    ) {
                        Text(primaryActionLabel, style = ExpressiveTheme.typography.labelLargeEmphasized)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
