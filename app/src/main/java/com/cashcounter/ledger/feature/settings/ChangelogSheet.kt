package com.cashcounter.ledger.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.domain.update.ChangelogCategory
import com.cashcounter.ledger.domain.update.ChangelogRelease

private val SheetShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
private val CardShape = RoundedCornerShape(10.dp)
private val BadgeShape = RoundedCornerShape(4.dp)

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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        shape = SheetShape,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("settings_changelog_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = CaisseIcons.NewReleases,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.padding(9.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = styledNumericText("What's New in v${release.version}"),
                        style = ExpressiveTheme.typography.editorialHeadline,
                        color = cs.onSurface,
                    )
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

            if (release.sections.isEmpty()) {
                Surface(
                    shape = CardShape,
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
                                        text = bullet,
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

            ExpressiveMorphButton(
                onClick = onDismiss,
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_changelog_close"),
            ) {
                Text("Close", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
