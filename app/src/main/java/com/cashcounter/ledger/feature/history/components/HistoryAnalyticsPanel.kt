package com.cashcounter.ledger.feature.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.EmptyStateBox
import com.cashcounter.ledger.domain.history.AnalyticsTrendBucket
import com.cashcounter.ledger.domain.history.HistoryAnalyticsSnapshot
import com.cashcounter.ledger.feature.history.DailyFlowPoint
import com.cashcounter.ledger.feature.history.SummaryWindow
import java.math.BigInteger

private val CardShape = RoundedCornerShape(16.dp)
private val BarChipShape = RoundedCornerShape(8.dp)

/**
 * Native Compose Canvas Analytics dashboard for Caisse History:
 * Displays the Cash Flow Trend dual-bar graph across dates and days.
 */
@Composable
fun HistoryAnalyticsPanel(
    window: SummaryWindow,
    snapshot: HistoryAnalyticsSnapshot,
    wordsLanguage: WordsLanguage,
    modifier: Modifier = Modifier,
    currency: CurrencyConfig = Currencies.INR,
    @Suppress("UNUSED_PARAMETER") dailyFlowPoints: List<DailyFlowPoint> = emptyList(),
) {
    val cs = MaterialTheme.colorScheme
    val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_analytics_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Unified Real-Data Bar Chart across ALL filter windows (Today, 7 Days, 30 Days, Month, All Time)
        if (snapshot.trendBuckets.isNotEmpty()) {
            TrendBarChartCard(
                window = window,
                buckets = snapshot.trendBuckets,
                currency = currency,
                useIndianGrouping = useIndianGrouping,
            )
        }

        if (snapshot.slipCount == 0) {
            EmptyStateBox(
                icon = CaisseIcons.BarChart,
                title = "No Slips in ${window.label}",
                subtitle = "Save cash slips during this period to see totals by date and day.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .testTag("history_analytics_empty"),
            )
            return
        }

        // Calm summary footnote
        Text(
            text = styledNumericText("Computed from ${snapshot.slipCount} saved ${if (snapshot.slipCount == 1) "slip" else "slips"} in ${window.label}."),
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun TrendBarChartCard(
    window: SummaryWindow,
    buckets: List<AnalyticsTrendBucket>,
    currency: CurrencyConfig,
    useIndianGrouping: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val defaultIndex = remember(buckets) {
        val lastNonEmpty = buckets.indexOfLast { it.slipCount > 0 }
        if (lastNonEmpty >= 0) lastNonEmpty else buckets.lastIndex.coerceAtLeast(0)
    }
    var selectedIdx by remember(buckets) { mutableIntStateOf(defaultIndex) }
    val activeBucket = buckets.getOrNull(selectedIdx)

    // Precompute normalized bar ratios outside Canvas draw pass for zero per-frame allocations
    val barRatios = remember(buckets) {
        var maxBig = BigInteger.ONE
        for (b in buckets) {
            val candidate = b.maxFlow
            if (candidate > maxBig) maxBig = candidate
        }
        val maxDouble = maxBig.toDouble().coerceAtLeast(1.0)
        val inRatios = FloatArray(buckets.size)
        val outRatios = FloatArray(buckets.size)
        for (i in buckets.indices) {
            val b = buckets[i]
            inRatios[i] = if (b.cashIn.signum() > 0) (b.cashIn.toDouble() / maxDouble).toFloat().coerceIn(0f, 1f) else 0f
            outRatios[i] = if (b.cashOut.signum() > 0) (b.cashOut.toDouble() / maxDouble).toFloat().coerceIn(0f, 1f) else 0f
        }
        inRatios to outRatios
    }

    Surface(
        shape = CardShape,
        color = cs.surface,
        border = BorderStroke(1.dp, palette.strongBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_flow_chart"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = styledNumericText("CASH FLOW TREND (${window.label.uppercase()})"),
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(label = "In", color = palette.credit)
                    LegendDot(label = "Out", color = palette.debit)
                }
            }

            if (activeBucket != null) {
                Surface(
                    shape = BarChipShape,
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = styledNumericText("${activeBucket.label} • ${activeBucket.slipCount} slips"),
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                color = cs.onSurface,
                            )
                            if (activeBucket.digitalTotal.signum() > 0) {
                                Text(
                                    text = styledNumericText("Digital ${CurrencyFormatter.formatWhole(activeBucket.digitalTotal, currency, useIndianGrouping)}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("IN", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(
                                    text = CurrencyFormatter.formatWhole(activeBucket.cashIn, currency, useIndianGrouping),
                                    style = ExpressiveTheme.typography.numericLabel,
                                    color = palette.credit,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("OUT", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(
                                    text = CurrencyFormatter.formatWhole(activeBucket.cashOut, currency, useIndianGrouping),
                                    style = ExpressiveTheme.typography.numericLabel,
                                    color = palette.debit,
                                )
                            }
                        }
                    }
                }
            }

            val inColor = palette.credit
            val outColor = palette.debit
            val trackColor = palette.border
            val highlightBg = cs.primary.copy(alpha = 0.08f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .pointerInput(buckets.size) {
                        detectTapGestures { offset ->
                            if (buckets.isNotEmpty() && size.width > 0) {
                                val colW = size.width.toFloat() / buckets.size
                                val tapped = (offset.x / colW).toInt().coerceIn(0, buckets.lastIndex)
                                selectedIdx = tapped
                            }
                        }
                    },
            ) {
                val count = buckets.size
                if (count == 0 || size.width <= 0f || size.height <= 0f) return@Canvas
                val colWidth = size.width / count
                val chartHeight = (size.height - 6.dp.toPx()).coerceAtLeast(1f)
                val baseY = (size.height - 2.dp.toPx()).coerceAtLeast(1f)
                val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                // Subtle horizontal baseline
                drawLine(
                    color = trackColor,
                    start = Offset(0f, baseY),
                    end = Offset(size.width, baseY),
                    strokeWidth = 1.dp.toPx(),
                )

                val inRatios = barRatios.first
                val outRatios = barRatios.second
                val minBarPx = 4.dp.toPx()
                val stubBarPx = 2.dp.toPx()
                val highlightRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val barGap = 3.dp.toPx()
                val barW = ((colWidth - 14.dp.toPx() - barGap) / 2f).coerceIn(4.dp.toPx(), 18.dp.toPx())
                val stubColor = trackColor.copy(alpha = 0.40f)
                val highlightInset = 2.dp.toPx()
                val highlightWidth = (colWidth - highlightInset * 2f).coerceAtLeast(0f)

                for (idx in 0 until count) {
                    val left = idx * colWidth
                    if (idx == selectedIdx && highlightWidth > 0f) {
                        drawRoundRect(
                            color = highlightBg,
                            topLeft = Offset(left + highlightInset, 0f),
                            size = Size(highlightWidth, baseY),
                            cornerRadius = highlightRadius,
                        )
                    }
                    val groupStart = left + (colWidth - (barW * 2f + barGap)) / 2f
                    val inRatio = inRatios[idx]
                    val outRatio = outRatios[idx]

                    val inH = if (inRatio > 0f) (chartHeight * inRatio).coerceAtLeast(minBarPx) else 0f
                    val outH = if (outRatio > 0f) (chartHeight * outRatio).coerceAtLeast(minBarPx) else 0f

                    if (inH > 0f) {
                        drawRoundRect(
                            color = if (idx == selectedIdx) inColor else inColor.copy(alpha = 0.72f),
                            topLeft = Offset(groupStart, baseY - inH),
                            size = Size(barW, inH),
                            cornerRadius = corner,
                        )
                    } else {
                        drawRoundRect(
                            color = stubColor,
                            topLeft = Offset(groupStart, baseY - stubBarPx),
                            size = Size(barW, stubBarPx),
                            cornerRadius = corner,
                        )
                    }
                    if (outH > 0f) {
                        drawRoundRect(
                            color = if (idx == selectedIdx) outColor else outColor.copy(alpha = 0.72f),
                            topLeft = Offset(groupStart + barW + barGap, baseY - outH),
                            size = Size(barW, outH),
                            cornerRadius = corner,
                        )
                    } else {
                        drawRoundRect(
                            color = stubColor,
                            topLeft = Offset(groupStart + barW + barGap, baseY - stubBarPx),
                            size = Size(barW, stubBarPx),
                            cornerRadius = corner,
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                buckets.forEachIndexed { idx, bucket ->
                    Text(
                        text = styledNumericText(bucket.label),
                        style = if (idx == selectedIdx) {
                            ExpressiveTheme.typography.labelSmallEmphasized
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
                        color = if (idx == selectedIdx) {
                            if (palette.isDark) cs.primary else palette.accent
                        } else {
                            cs.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = color,
            modifier = Modifier.size(8.dp),
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
