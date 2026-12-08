package com.cashcounter.ledger.feature.history.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.feature.history.HistoryUiState
import com.cashcounter.ledger.feature.history.SummaryWindow

private val HeroCardShape = RoundedCornerShape(8.dp)
private val MetricTileShape = RoundedCornerShape(8.dp)
private val SlipsBadgeShape = RoundedCornerShape(4.dp)

/**
 * Green Material 3 Expressive History Summary:
 * - Dedicated, evenly spaced 3-column Today / 7 Days / 30 Days segmented control (8dp/4dp).
 * - Solid botanical Cash Flow hero card (8dp) directly beneath with Net Flow readout,
 *   active slip count badge (4dp), and balanced 2-column Cash In / Cash Out tiles (8dp).
 * - Compact dual-bar chart shown for 7-Day and 30-Day windows.
 */
@Composable
fun HistorySummaryBento(
    state: HistoryUiState,
    onSelectWindow: (SummaryWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val motion = ExpressiveTheme.motion
    val window = state.filterState.summaryWindow

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Dedicated, crisp 3-equal-column Period Switcher (Today | 7 Days | 30 Days)
        ExpressiveConnectedButtonGroup(
            options = SummaryWindow.entries,
            selected = window,
            labelOf = { it.label },
            onSelect = onSelectWindow,
            selectedContainerColor = cs.primaryContainer,
            selectedContentColor = cs.onPrimaryContainer,
            unselectedContainerColor = cs.surfaceContainerLowest,
            unselectedContentColor = cs.onSurfaceVariant,
            itemTestTag = { "history_window_${it.name.lowercase()}" },
        )

        // Compact Cash Flow Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = HeroCardShape,
            color = palette.heroCardBg,
            border = BorderStroke(1.dp, if (palette.isDark) palette.border else cs.primary.copy(alpha = 0.20f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = palette.heroCardFg.copy(alpha = 0.78f),
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        AutoSizeAmountText(
                            text = state.todayNetFormatted,
                            color = palette.heroAmountColor,
                            maxFontSize = 22.sp,
                            minFontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            style = ExpressiveTheme.typography.numericHeadline,
                        )
                    }
                    Surface(
                        shape = SlipsBadgeShape,
                        color = palette.heroPillBg,
                        border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.14f)),
                    ) {
                        Text(
                            text = "${state.todaySlipsCount} SLIPS",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = palette.heroPillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                HorizontalDivider(color = palette.heroCardFg.copy(alpha = 0.12f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowMetricTile(
                        label = "CASH IN",
                        amount = state.todayCashInFormatted,
                        icon = CaisseIcons.CallReceived,
                        containerColor = palette.creditContainer,
                        contentColor = palette.onCreditContainer,
                        borderColor = palette.credit.copy(alpha = 0.25f),
                        modifier = Modifier.weight(1f),
                    )
                    FlowMetricTile(
                        label = "CASH OUT",
                        amount = state.todayCashOutFormatted,
                        icon = CaisseIcons.CallMade,
                        containerColor = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
                        borderColor = palette.debit.copy(alpha = 0.25f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (window != SummaryWindow.TODAY && state.dailyFlowPoints.isNotEmpty()) {
            HistoryFlowChart(
                window = window,
                points = state.dailyFlowPoints,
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp),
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
