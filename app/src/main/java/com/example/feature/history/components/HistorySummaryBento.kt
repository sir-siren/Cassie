package com.example.feature.history.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.ui.AutoSizeAmountText
import com.example.core.ui.CaisseHaptics
import com.example.core.ui.LocalHapticsEnabled
import com.example.feature.history.HistoryUiState
import com.example.feature.history.SummaryWindow

/**
 * Single Unified Ergonomic Cash Flow Bento Card:
 * Embeds the Today / 7 Days / 30 Days switcher directly inside a sleek glass capsule
 * at the top of the emerald hero surface—eliminating stacked double button bars and
 * giving saved slips maximum screen space above the fold.
 */
@Composable
fun HistorySummaryBento(
    state: HistoryUiState,
    onSelectWindow: (SummaryWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val window = state.filterState.summaryWindow
    val glowColor = palette.heroGlow
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveTheme.shapes.asymmetricHero,
        color = palette.heroCardBg,
        shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level2,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val center = Offset(size.width * 0.90f, size.height * 0.12f)
                    val radius = size.width * 0.68f
                    val brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = center,
                        radius = radius,
                    )
                    onDrawBehind {
                        drawCircle(brush = brush, radius = radius, center = center)
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Embedded Glass Capsule Period Switcher (Today / 7 Days / 30 Days)
            Surface(
                shape = ExpressiveTheme.shapes.full,
                color = palette.heroCardFg.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, palette.heroCardFg.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SummaryWindow.entries.forEach { option ->
                        val selected = option == window
                        val bg by animateColorAsState(
                            targetValue = if (selected) palette.heroBadgeBg else Color.Transparent,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "hist_win_bg_${option.name}",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) palette.heroBadgeFg else palette.heroCardFg.copy(alpha = 0.85f),
                            animationSpec = motion.fastEffectsSpec(),
                            label = "hist_win_fg_${option.name}",
                        )
                        Surface(
                            onClick = {
                                if (!selected) {
                                    CaisseHaptics.tick(view, hapticsEnabled)
                                    onSelectWindow(option)
                                }
                            },
                            shape = ExpressiveTheme.shapes.full,
                            color = bg,
                            contentColor = fg,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 34.dp)
                                .testTag("history_window_${option.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = option.label,
                                    style = ExpressiveTheme.typography.labelMediumEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Net Flow Readout + Active Window Slip Count Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = window.bannerTitle,
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = palette.heroCardFg.copy(alpha = 0.78f),
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    AutoSizeAmountText(
                        text = state.todayNetFormatted,
                        color = palette.heroAmountColor,
                        maxFontSize = 27.sp,
                        minFontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        style = ExpressiveTheme.typography.numericHeadline,
                    )
                }
                Surface(
                    shape = ExpressiveTheme.shapes.full,
                    color = palette.heroPillBg,
                ) {
                    Text(
                        text = "${state.todaySlipsCount} SLIPS",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = palette.heroPillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Integrated 2-Column Cash In / Cash Out Tile Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowMetricTile(
                    label = "CASH IN",
                    amount = state.todayCashInFormatted,
                    icon = Icons.AutoMirrored.Filled.CallReceived,
                    containerColor = palette.creditContainer,
                    contentColor = palette.onCreditContainer,
                    borderColor = palette.credit.copy(alpha = 0.25f),
                    modifier = Modifier.weight(1f),
                )
                FlowMetricTile(
                    label = "CASH OUT",
                    amount = state.todayCashOutFormatted,
                    icon = Icons.AutoMirrored.Filled.CallMade,
                    containerColor = palette.debitContainer,
                    contentColor = palette.onDebitContainer,
                    borderColor = palette.debit.copy(alpha = 0.25f),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FlowMetricTile(
    label: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    fontSize = 9.5.sp,
                    color = contentColor.copy(alpha = 0.82f),
                )
                AutoSizeAmountText(
                    text = amount,
                    color = contentColor,
                    maxFontSize = 15.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = ExpressiveTheme.typography.numericTitle,
                )
            }
        }
    }
}
