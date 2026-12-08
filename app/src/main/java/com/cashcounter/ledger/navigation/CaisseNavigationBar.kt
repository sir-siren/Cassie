package com.cashcounter.ledger.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme

private val NavTabClipShape = RoundedCornerShape(8.dp)

/**
 * Slim, icon-only bottom navigation bar sitting low above the system navigation area
 * with crisp 8dp active indicator pills, edge-to-edge insets, and >=48dp touch targets.
 */
@Composable
fun CaisseNavigationBar(
    activeTab: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion

    Surface(
        color = cs.surfaceContainerLowest,
        contentColor = cs.onSurface,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_navbar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.border.copy(alpha = 0.65f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(50.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AppDestination.entries.forEach { dest ->
                    val isSelected = activeTab == dest
                    val interactionSource = remember { MutableInteractionSource() }
                    val indicatorBg by animateColorAsState(
                        targetValue = if (isSelected) cs.primaryContainer else Color.Transparent,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "nav_indicator_${dest.name}",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (palette.isDark) cs.primary else cs.onPrimaryContainer
                        } else {
                            cs.onSurfaceVariant
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "nav_icon_${dest.name}",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(NavTabClipShape)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                role = Role.Tab,
                                onClick = { onSelect(dest) },
                            )
                            .padding(top = 6.dp, bottom = 2.dp)
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 34.dp)
                                .drawWithCache {
                                    val pillCorner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    onDrawBehind {
                                        if (indicatorBg.alpha > 0f) {
                                            drawRoundRect(color = indicatorBg, cornerRadius = pillCorner)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
