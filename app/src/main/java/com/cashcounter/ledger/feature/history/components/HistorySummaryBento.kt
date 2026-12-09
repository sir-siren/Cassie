package com.cashcounter.ledger.feature.history.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.feature.history.HistoryUiState
import com.cashcounter.ledger.feature.history.HistoryViewMode
import com.cashcounter.ledger.feature.history.SummaryWindow

private val HeroCardShape = RoundedCornerShape(18.dp)
private val MetricTileShape = RoundedCornerShape(12.dp)
private val WindowChipShape = RoundedCornerShape(12.dp)

/**
 * Caisse v3 History Summary:
 * - Horizontally scrollable 5-window switcher: Today | 7 Days | 30 Days | Month | All Time.
 * - Expressive lime net flow hero card with Period Audit PDF export action, optional Digital Total badge,
 *   and Cash In / Cash Out tiles across both Light and Dark themes.
 * - Compact inline trend chart shown in Ledger mode for multi-day windows.
 */
@Composable
fun HistorySummaryBento(
    state: HistoryUiState,
    onSelectWindow: (SummaryWindow) -> Unit,
    onExportPeriodAuditPdf: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalInset: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val window = state.filterState.summaryWindow

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 5-window horizontally scrollable period selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalInset),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryWindow.entries.forEach { option ->
                val selected = option == window
                val chipInteraction = remember { MutableInteractionSource() }
                val isChipPressed by chipInteraction.collectIsPressedAsState()
                val chipBg by animateColorAsState(
                    targetValue = if (selected) palette.calc.limeFill else cs.surface,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "hist_win_bg_${option.name}",
                )
                val chipFg by animateColorAsState(
                    targetValue = if (selected) palette.heroCardFg else cs.onSurface,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "hist_win_fg_${option.name}",
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (selected) palette.calc.limeBorder else palette.strongBorder,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "hist_win_border_${option.name}",
                )
                val chipScale by animateFloatAsState(
                    targetValue = if (isChipPressed) 0.95f else 1f,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "hist_win_scale_${option.name}",
                )
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onSelectWindow(option)
                    },
                    interactionSource = chipInteraction,
                    shape = WindowChipShape,
                    color = chipBg,
                    contentColor = chipFg,
                    border = BorderStroke(1.dp, chipBorder),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .graphicsLayer {
                            scaleX = chipScale
                            scaleY = chipScale
                        }
                        .testTag("history_window_${option.name.lowercase()}"),
                ) {
                    Text(
                        text = styledNumericText(option.label),
                        style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Compact Cash Flow Hero Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalInset),
            shape = HeroCardShape,
            color = palette.heroCardBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (palette.isDark) palette.calc.limeBorder else palette.strongBorder,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = window.bannerTitle,
                            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.25.sp,
                            ),
                            color = palette.heroCardFg,
                        )
                        AutoSizeAmountText(
                            text = state.todayNetFormatted,
                            color = palette.heroAmountColor,
                            maxFontSize = 26.sp,
                            minFontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            style = ExpressiveTheme.typography.numericHeadline,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.heroBadgeBg,
                        ) {
                            Text(
                                text = styledNumericText("${state.todaySlipsCount} SLIPS"),
                                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.heroBadgeFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        Surface(
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                onExportPeriodAuditPdf()
                            },
                            shape = CircleShape,
                            color = palette.heroBadgeBg,
                            contentColor = palette.heroBadgeFg,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 30.dp)
                                .testTag("history_audit_pdf_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = CaisseIcons.PictureAsPdf,
                                    contentDescription = "Export period audit PDF",
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Audit PDF",
                                    style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }
                }

                if (state.hasPeriodDigital) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Digital Settlements (UPI / Card / Bank)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.heroCardFg.copy(alpha = 0.85f),
                        )
                        Text(
                            text = state.periodDigitalFormatted,
                            style = ExpressiveTheme.typography.numericLabel,
                            color = palette.heroAmountColor,
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.calc.limeBorder.copy(alpha = 0.85f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FlowMetricTile(
                        label = "CASH IN",
                        amount = state.todayCashInFormatted,
                        icon = CaisseIcons.CallReceived,
                        containerColor = cs.surface,
                        contentColor = cs.onSurface,
                        borderColor = if (palette.isDark) palette.heroCardFg else palette.strongBorder,
                        modifier = Modifier.weight(1f),
                    )
                    FlowMetricTile(
                        label = "CASH OUT",
                        amount = state.todayCashOutFormatted,
                        icon = CaisseIcons.CallMade,
                        containerColor = palette.calc.pinkFill,
                        contentColor = palette.calc.pinkContent,
                        borderColor = palette.calc.pinkBorder,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (
            state.filterState.viewMode == HistoryViewMode.LEDGER &&
            window != SummaryWindow.TODAY &&
            state.dailyFlowPoints.isNotEmpty()
        ) {
            HistoryFlowChart(
                window = window,
                points = state.dailyFlowPoints,
                modifier = Modifier.padding(horizontal = horizontalInset),
            )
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
        shape = MetricTileShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = contentColor.copy(alpha = 0.92f),
                )
                AutoSizeAmountText(
                    text = amount,
                    color = contentColor,
                    maxFontSize = 17.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = ExpressiveTheme.typography.numericTitle,
                )
            }
        }
    }
}
