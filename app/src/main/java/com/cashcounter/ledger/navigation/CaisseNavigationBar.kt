package com.cashcounter.ledger.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme

private val NavPillShape = RoundedCornerShape(10.dp)
private val NavPillCornerRadius = 10.dp
private val NavBarHeight = 52.dp
private val NavPillWidth = 64.dp
private val NavPillHeight = 34.dp

/**
 * Full-width flat bottom navigation bar for Light & AMOLED Dark themes.
 * Uses phase-deferred draw/layer reads (zero recompositions during pill glide, icon tint,
 * press scale, or hover fade) and eliminates BoxWithConstraints subcomposition overhead.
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(NavBarHeight)
                    .padding(horizontal = 8.dp),
            ) {
                val animatedIndexState = animateFloatAsState(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = motion.slidingPillSpec(),
                    label = "nav_sliding_pill_index",
                )

                // GPU-only gliding active tab pill positioned via placeWithLayer (zero subcomposition, zero relayout)
                Box(
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val barWidthPx = constraints.maxWidth
                            val barHeightPx = constraints.maxHeight
                            val pillWidthPx = NavPillWidth.roundToPx().coerceAtMost(barWidthPx)
                            val pillHeightPx = NavPillHeight.roundToPx().coerceAtMost(barHeightPx)
                            val slotPx = barWidthPx.toFloat() / entries.size.coerceAtLeast(1)
                            val topPx = ((barHeightPx - pillHeightPx) / 2).coerceAtLeast(0)
                            val placeable = measurable.measure(
                                Constraints.fixed(pillWidthPx, pillHeightPx),
                            )
                            layout(barWidthPx, barHeightPx) {
                                placeable.placeWithLayer(0, topPx) {
                                    translationX = slotPx * animatedIndexState.value + (slotPx - pillWidthPx) / 2f
                                }
                            }
                        }
                        .clip(NavPillShape)
                        .background(palette.navPillBg),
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

                        val hoverBgState = animateColorAsState(
                            targetValue = if (!isSelected && isHovered) cs.surfaceContainerHigh else Color.Transparent,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "nav_hover_bg_${dest.name}",
                        )
                        val iconTintState = animateColorAsState(
                            targetValue = if (isSelected) palette.navActiveIcon else palette.navInactiveIcon,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "nav_icon_${dest.name}",
                        )
                        val pressScaleState = animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.90f
                                isHovered -> 1.04f
                                else -> 1f
                            },
                            animationSpec = motion.fastSpatialSpec(),
                            label = "nav_scale_${dest.name}",
                        )
                        val iconTintProducer = remember(iconTintState) {
                            ColorProducer { iconTintState.value }
                        }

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
                                modifier = Modifier
                                    .size(width = NavPillWidth, height = NavPillHeight)
                                    .drawBehind {
                                        val bg = hoverBgState.value
                                        if (bg.alpha > 0.001f) {
                                            val radiusPx = NavPillCornerRadius.toPx()
                                            drawRoundRect(
                                                color = bg,
                                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = rememberVectorPainter(
                                        image = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                    ),
                                    contentDescription = dest.label,
                                    tint = iconTintProducer,
                                    modifier = Modifier
                                        .size(22.dp)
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
    }
}
