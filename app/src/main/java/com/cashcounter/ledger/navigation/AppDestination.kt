package com.cashcounter.ledger.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme

private val Radius8 = RoundedCornerShape(8.dp)

/** Top-level destinations in the Caisse navigation shell. */
enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    COUNTER("Counter", CaisseIcons.PaymentsFilled, CaisseIcons.PaymentsOutlined, "nav_counter"),
    CALCULATOR("Calculator", CaisseIcons.CalculateFilled, CaisseIcons.CalculateOutlined, "nav_calculator"),
    HISTORY("History", CaisseIcons.History, CaisseIcons.History, "nav_history"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
}

/**
 * Grounded, compact Material 3 docked bottom navigation bar seated lower toward the bottom edge
 * while preserving edge-to-edge navigation bar insets and >=48dp accessible touch targets.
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
        color = if (palette.isDark) cs.surfaceContainer else cs.surfaceContainerLowest,
        contentColor = cs.onSurface,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_navbar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.border.copy(alpha = 0.55f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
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
                        targetValue = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "nav_icon_${dest.name}",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) cs.primary else cs.onSurfaceVariant,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "nav_label_${dest.name}",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 54.dp)
                            .clip(Radius8)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                role = Role.Tab,
                                onClick = { onSelect(dest) },
                            )
                            .padding(top = 6.dp, bottom = 4.dp)
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 28.dp)
                                .drawWithCache {
                                    val corner = CornerRadius(8.dp.toPx())
                                    onDrawBehind {
                                        if (indicatorBg.alpha > 0f) {
                                            drawRoundRect(color = indicatorBg, cornerRadius = corner)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = if (isSelected) {
                                ExpressiveTheme.typography.labelSmallEmphasized
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
