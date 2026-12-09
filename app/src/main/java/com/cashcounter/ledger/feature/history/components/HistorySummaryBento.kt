package com.cashcounter.ledger.feature.history.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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

private val HeroCardShape = RoundedCornerShape(10.dp)
private val MetricTileShape = RoundedCornerShape(8.dp)
private val SlipsBadgeShape = RoundedCornerShape(6.dp)
private val WindowChipShape = RoundedCornerShape(8.dp)

/**
 * Caisse v3 History Summary:
 * - Horizontally scrollable 5-window switcher: Today | 7 Days | 30 Days | Month | All Time.
 * - Calm net flow hero card with Period Audit PDF export action, optional Digital Total badge,
 *   and Cash In / Cash Out tiles.
 * - Compact inline trend chart shown in Ledger mode for multi-day windows.
 */
@Composable
fun HistorySummaryBento(
    state: HistoryUiState,
    onSelectWindow: (SummaryWindow) -> Unit,
    onExportPeriodAuditPdf: () -> Unit,
    modifier: Modifier = Modifier,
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
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryWindow.entries.forEach { option ->
                val selected = option == window
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onSelectWindow(option)
                    },
                    shape = WindowChipShape,
                    color = if (selected) cs.primaryContainer else cs.surfaceContainerLowest,
                    contentColor = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    border = BorderStroke(
                        width = if (selected) 1.25.dp else 1.dp,
                        color = if (selected) {
                            (if (palette.isDark) cs.primary else palette.accent).copy(alpha = 0.55f)
                        } else {
                            palette.border
                        },
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("history_window_${option.name.lowercase()}"),
                ) {
                    Text(
                        text = styledNumericText(option.label),
                        style = if (selected) {
                            ExpressiveTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Calm Cash Flow Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = HeroCardShape,
            color = palette.heroCardBg,
            border = BorderStroke(1.dp, palette.border),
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
                            color = palette.heroCardFg.copy(alpha = 0.72f),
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = SlipsBadgeShape,
                            color = palette.heroPillBg,
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Text(
                                text = styledNumericText("${state.todaySlipsCount} SLIPS"),
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                color = palette.heroPillFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                onExportPeriodAuditPdf()
                            },
                            shape = SlipsBadgeShape,
                            color = if (palette.isDark) cs.primaryContainer else palette.heroPillBg,
                            contentColor = if (palette.isDark) cs.onPrimaryContainer else palette.heroPillFg,
                            border = BorderStroke(
                                1.dp,
                                if (palette.isDark) cs.primary.copy(alpha = 0.35f) else palette.border,
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 32.dp)
                                .testTag("history_audit_pdf_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = CaisseIcons.PictureAsPdf,
                                    contentDescription = "Export period audit PDF",
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Audit PDF",
                                    style = ExpressiveTheme.typography.labelSmallEmphasized,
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
                            color = palette.heroCardFg.copy(alpha = 0.72f),
                        )
                        Text(
                            text = state.periodDigitalFormatted,
                            style = ExpressiveTheme.typography.numericLabel,
                            color = if (palette.isDark) cs.primary else palette.accent,
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowMetricTile(
                        label = "CASH IN",
                        amount = state.todayCashInFormatted,
                        icon = CaisseIcons.CallReceived,
                        containerColor = if (palette.isDark) palette.creditContainer else cs.surfaceContainerLowest,
                        contentColor = if (palette.isDark) palette.onCreditContainer else palette.credit,
                        borderColor = if (palette.isDark) palette.credit.copy(alpha = 0.22f) else palette.border,
                        modifier = Modifier.weight(1f),
                    )
                    FlowMetricTile(
                        label = "CASH OUT",
                        amount = state.todayCashOutFormatted,
                        icon = CaisseIcons.CallMade,
                        containerColor = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
                        borderColor = palette.debit.copy(alpha = 0.22f),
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
