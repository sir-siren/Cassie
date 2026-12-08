package com.cashcounter.ledger.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme

/**
 * Ergonomic 56dp icon-only bottom navigation bar sitting cleanly above system navigation insets
 * with crisp high-contrast separation, Material 3 Expressive spring scale/corner-morph physics,
 * pointer hover feedback for desktop/tablet trackpads, and zero grey touch ripple wash.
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
                color = palette.border,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(56.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AppDestination.entries.forEach { dest ->
                    val isSelected = activeTab == dest
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val isHovered by interactionSource.collectIsHoveredAsState()

                    val indicatorBg by animateColorAsState(
                        targetValue = when {
                            isSelected -> cs.primaryContainer
                            isHovered -> cs.surfaceContainerHigh
                            else -> Color.Transparent
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "nav_indicator_${dest.name}",
                    )
                    val indicatorBorder by animateColorAsState(
                        targetValue = when {
                            isSelected -> if (palette.isDark) cs.primary.copy(alpha = 0.45f) else palette.strongBorder.copy(alpha = 0.55f)
                            isHovered -> palette.border
                            else -> Color.Transparent
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "nav_border_${dest.name}",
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
                            isPressed -> 0.88f
                            isSelected -> 1.04f
                            isHovered -> 1.02f
                            else -> 1f
                        },
                        animationSpec = motion.fastSpatialSpec(),
                        label = "nav_scale_${dest.name}",
                    )
                    val pillScaleXState = animateFloatAsState(
                        targetValue = if (isSelected || isHovered) 1f else 0.72f,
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
                            .hoverable(interactionSource = interactionSource)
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
                                .size(width = 56.dp, height = 36.dp)
                                .graphicsLayer {
                                    val s = pressScaleState.value
                                    scaleX = s * pillScaleXState.value
                                    scaleY = s
                                }
                                .drawWithCache {
                                    val pillCorner = CornerRadius(pillRadius.toPx(), pillRadius.toPx())
                                    val strokeWidth = 1.dp.toPx()
                                    onDrawBehind {
                                        if (indicatorBg.alpha > 0f) {
                                            drawRoundRect(color = indicatorBg, cornerRadius = pillCorner)
                                        }
                                        if (indicatorBorder.alpha > 0f) {
                                            drawRoundRect(
                                                color = indicatorBorder,
                                                cornerRadius = pillCorner,
                                                style = Stroke(width = strokeWidth),
                                            )
                                        }
                                    }
                                },
                        )
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(24.dp)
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
