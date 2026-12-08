package com.cashcounter.ledger.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme

/**
 * Ultra-slim, icon-only bottom navigation bar sitting cleanly above system navigation insets
 * with Material 3 Expressive spring physics, 8dp/4dp morphing indicator pills, and zero grey
 * touch ripple wash.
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
                    .height(42.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AppDestination.entries.forEach { dest ->
                    val isSelected = activeTab == dest
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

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
                    val pressScaleState = animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.86f
                            isSelected -> 1.04f
                            else -> 1f
                        },
                        animationSpec = motion.fastSpatialSpec(),
                        label = "nav_scale_${dest.name}",
                    )
                    val pillScaleXState = animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.72f,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "nav_pill_scale_${dest.name}",
                    )
                    val pillRadius by animateDpAsState(
                        targetValue = if (isPressed) 4.dp else 8.dp,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "nav_pill_radius_${dest.name}",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(dest) },
                            )
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 30.dp)
                                .graphicsLayer {
                                    val s = pressScaleState.value
                                    scaleX = s * pillScaleXState.value
                                    scaleY = s
                                }
                                .drawWithCache {
                                    val pillCorner = CornerRadius(pillRadius.toPx(), pillRadius.toPx())
                                    onDrawBehind {
                                        if (indicatorBg.alpha > 0f) {
                                            drawRoundRect(color = indicatorBg, cornerRadius = pillCorner)
                                        }
                                    }
                                },
                        )
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    val s = pressScaleState.value
                                    scaleX = s
                                    scaleY = s
                                },
                        )
                    }
                }
            }
        }
    }
}
