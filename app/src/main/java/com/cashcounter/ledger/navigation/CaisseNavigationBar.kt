package com.cashcounter.ledger.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme

/**
 * Full-width flat bottom navigation bar for Light & AMOLED Dark themes with a buttery
 * spring-gliding active pill indicator, 24dp filled/outlined icons, pointer hover feedback
 * for tablets/ChromeOS, and zero grey touch ripple wash.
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
    val isLight = !palette.isDark
    val entries = AppDestination.entries
    val selectedIndex = entries.indexOf(activeTab).coerceAtLeast(0)

    Surface(
        color = palette.navBarBg,
        contentColor = cs.onSurface,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_navbar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.navBarDivider,
            )
            val barHeight = if (isLight) 62.dp else 72.dp
            val pillWidth = if (isLight) 70.dp else 64.dp
            val pillHeight = if (isLight) 40.dp else 32.dp
            val pillShape = if (isLight) RoundedCornerShape(10.dp) else CircleShape
            val pillBg by animateColorAsState(
                targetValue = palette.navPillBg,
                animationSpec = motion.fastEffectsSpec(),
                label = "nav_sliding_pill_bg",
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(barHeight)
                    .padding(horizontal = 8.dp),
            ) {
                val slotWidth = maxWidth / entries.size
                val animatedIndexState = animateFloatAsState(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = motion.slidingPillSpec(),
                    label = "nav_sliding_pill_index",
                )
                val pillTopOffset = if (isLight) (barHeight - pillHeight) / 2 else 11.dp

                // Gliding active tab pill behind the tab icons
                Box(
                    modifier = Modifier
                        .offset {
                            val pillX = slotWidth.toPx() * animatedIndexState.value + (slotWidth.toPx() - pillWidth.toPx()) / 2f
                            IntOffset(pillX.toInt(), pillTopOffset.roundToPx())
                        }
                        .size(width = pillWidth, height = pillHeight)
                        .clip(pillShape)
                        .background(pillBg),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    entries.forEach { dest ->
                        val isSelected = activeTab == dest
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val isHovered by interactionSource.collectIsHoveredAsState()

                        val hoverBg by animateColorAsState(
                            targetValue = if (!isSelected && isHovered) cs.surfaceContainerHigh else Color.Transparent,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "nav_hover_bg_${dest.name}",
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) palette.navActiveIcon else palette.navInactiveIcon,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "nav_icon_${dest.name}",
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) palette.navLabelActive else palette.navLabelInactive,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "nav_label_${dest.name}",
                        )
                        val pressScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.90f
                                isHovered -> 1.04f
                                else -> 1f
                            },
                            animationSpec = motion.fastSpatialSpec(),
                            label = "nav_scale_${dest.name}",
                        )

                        Column(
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
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier.size(width = pillWidth, height = pillHeight),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = pillWidth, height = pillHeight)
                                            .clip(pillShape)
                                            .background(hoverBg),
                                    )
                                }
                                Icon(
                                    imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer {
                                            scaleX = pressScale
                                            scaleY = pressScale
                                        },
                                )
                            }
                            if (!isLight) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dest.label,
                                    color = labelColor,
                                    fontSize = 12.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
