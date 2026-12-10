package com.cashcounter.ledger.feature.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.feature.history.DailyFlowPoint
import com.cashcounter.ledger.feature.history.SummaryWindow
import java.math.BigInteger

private val ChartCardRadius = RoundedCornerShape(16.dp)
private val LegendDotShape = RoundedCornerShape(4.dp)

/**
 * Lightweight dual-bar chart displaying Cash In vs Cash Out across
 * 7-day (daily) or 30-day (5-day grouped) periods in the Analytics view.
 */
@Composable
fun HistoryFlowChart(
    window: SummaryWindow,
    points: List<DailyFlowPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme

    val maxAmount = remember(points) {
        var max = BigInteger.ZERO
        for (pt in points) {
            if (pt.cashIn > max) max = pt.cashIn
            if (pt.cashOut > max) max = pt.cashOut
        }
        max
    }
    val hasAnyFlow = maxAmount.signum() > 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_flow_chart"),
        shape = ChartCardRadius,
        color = cs.surface,
        border = BorderStroke(1.dp, palette.strongBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val chartTitle = when (window) {
                    SummaryWindow.SEVEN_DAYS -> "7-DAY FLOW TREND"
                    SummaryWindow.THIRTY_DAYS -> "30-DAY FLOW TREND"
                    SummaryWindow.THIS_MONTH -> "THIS MONTH FLOW TREND"
                    SummaryWindow.ALL_TIME -> "ALL-TIME FLOW TREND"
                    SummaryWindow.TODAY -> "TODAY FLOW TREND"
                }
                Text(
                    text = styledNumericText(chartTitle),
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(color = palette.credit, label = "In")
                    LegendDot(color = palette.debit, label = "Out")
                }
            }

            val creditColor = palette.credit
            val debitColor = palette.debit
            val guideColor = palette.border
            val trackColor = cs.surfaceContainerHigh

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
            ) {
                val chartW = size.width
                val chartH = size.height
                val baselineY = chartH - 2.dp.toPx()
                val usableH = (baselineY - 6.dp.toPx()).coerceAtLeast(1f)
                val groupW = chartW / points.size.coerceAtLeast(1)
                val barGap = 3.dp.toPx()
                val barW = ((groupW * 0.62f - barGap) / 2f).coerceIn(5.dp.toPx(), 16.dp.toPx())
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val minBarH = 4.dp.toPx()

                // Baseline & subtle midpoint reference line
                drawLine(
                    color = guideColor.copy(alpha = 0.7f),
                    start = Offset(0f, baselineY),
                    end = Offset(chartW, baselineY),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = guideColor.copy(alpha = 0.35f),
                    start = Offset(0f, baselineY - usableH * 0.5f),
                    end = Offset(chartW, baselineY - usableH * 0.5f),
                    strokeWidth = 1.dp.toPx(),
                )

                val maxDouble = if (hasAnyFlow) maxAmount.toDouble().coerceAtLeast(1.0) else 1.0

                points.forEachIndexed { idx, pt ->
                    val centerX = idx * groupW + groupW / 2f
                    val inLeft = centerX - barGap / 2f - barW
                    val outLeft = centerX + barGap / 2f

                    val inRatio = if (hasAnyFlow && pt.cashIn.signum() > 0) {
                        (pt.cashIn.toDouble() / maxDouble).toFloat().coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val outRatio = if (hasAnyFlow && pt.cashOut.signum() > 0) {
                        (pt.cashOut.toDouble() / maxDouble).toFloat().coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    val inH = if (inRatio > 0f) (usableH * inRatio).coerceAtLeast(minBarH) else minBarH
                    val outH = if (outRatio > 0f) (usableH * outRatio).coerceAtLeast(minBarH) else minBarH

                    drawRoundRect(
                        color = if (inRatio > 0f) creditColor else trackColor,
                        topLeft = Offset(inLeft, baselineY - inH),
                        size = Size(barW, inH),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = if (outRatio > 0f) debitColor else trackColor,
                        topLeft = Offset(outLeft, baselineY - outH),
                        size = Size(barW, outH),
                        cornerRadius = corner,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                points.forEach { pt ->
                    Text(
                        text = styledNumericText(pt.label),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(LegendDotShape)
                .background(color),
        )
        Text(
            text = label,
            style = ExpressiveTheme.typography.labelSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
