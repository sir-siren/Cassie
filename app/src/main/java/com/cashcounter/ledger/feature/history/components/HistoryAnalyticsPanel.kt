package com.cashcounter.ledger.feature.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.EmptyStateBox
import com.cashcounter.ledger.core.ui.denominationAccentColor
import com.cashcounter.ledger.domain.history.AnalyticsTrendBucket
import com.cashcounter.ledger.domain.history.DenominationShare
import com.cashcounter.ledger.domain.history.HistoryAnalyticsSnapshot
import com.cashcounter.ledger.feature.history.DailyFlowPoint
import com.cashcounter.ledger.feature.history.SummaryWindow
import java.math.BigInteger

private val CardShape = RoundedCornerShape(16.dp)
private val BarChipShape = RoundedCornerShape(8.dp)

/**
 * Native Compose Canvas Analytics dashboard for Caisse History:
 * 1. 7-Day / 30-Day Flow Trend dual-bar chart (and interactive Trend Bars for other windows).
 * 2. Cash vs Digital Channel Mix (Cash / UPI / Card / Bank) stacked proportion bar.
 * 3. Top 5 Denominations value share.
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
                subtitle = "Save cash slips during this period to populate bar totals, channel mix, and top denomination share.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .testTag("history_analytics_empty"),
            )
            return
        }

        // 2. Payment Channel Mix (Cash / UPI / Card / Bank)
        ChannelMixCard(
            snapshot = snapshot,
            currency = currency,
            useIndianGrouping = useIndianGrouping,
        )

        // 3. Top 5 Denominations Share
        if (snapshot.topDenominations.isNotEmpty()) {
            TopDenominationsCard(
                shares = snapshot.topDenominations,
                currency = currency,
                useIndianGrouping = useIndianGrouping,
            )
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
private fun ChannelMixCard(
    snapshot: HistoryAnalyticsSnapshot,
    currency: CurrencyConfig,
    useIndianGrouping: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette

    val cashColor = if (palette.isDark) Color(0xFF0E0E11) else Color(0xFF141414)
    val upiColor = Color(0xFF2E7CE6)
    val cardColor = Color(0xFFD9822B)
    val bankColor = Color(0xFF7C4DFF)

    val channels = remember(snapshot, cashColor) {
        listOf(
            ChannelSegment("Physical Cash", snapshot.totalCashIn, cashColor),
            ChannelSegment("UPI", snapshot.totalUpi, upiColor),
            ChannelSegment("Card", snapshot.totalCard, cardColor),
            ChannelSegment("Bank", snapshot.totalBank, bankColor),
        )
    }
    val totalAll = snapshot.totalAllChannels.toDouble()

    Surface(
        shape = CardShape,
        color = cs.surface,
        border = BorderStroke(1.dp, palette.strongBorder),
        modifier = Modifier.fillMaxWidth(),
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
                    text = "PAYMENT CHANNEL MIX",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                Text(
                    text = CurrencyFormatter.formatWhole(snapshot.totalAllChannels, currency, useIndianGrouping),
                    style = ExpressiveTheme.typography.numericLabel,
                    color = cs.onSurface,
                )
            }

            // Stacked horizontal bar (pre-filtered outside draw pass)
            val activeSegments = remember(channels) { channels.filter { it.amount.signum() > 0 } }
            val trackBg = if (palette.isDark) Color(0xFF2C2C34) else cs.surfaceContainerHigh
            val darkOutline = if (palette.isDark) Color(0xFF565664) else Color.Transparent
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = trackBg, cornerRadius = radius)
                if (totalAll > 0.0 && activeSegments.isNotEmpty()) {
                    var cursorX = 0f
                    for (idx in activeSegments.indices) {
                        val seg = activeSegments[idx]
                        val frac = (seg.amount.toDouble() / totalAll).toFloat().coerceIn(0f, 1f)
                        val w = if (idx == activeSegments.lastIndex) {
                            (size.width - cursorX).coerceAtLeast(0f)
                        } else {
                            (size.width * frac).coerceAtLeast(3.dp.toPx())
                        }
                        if (w > 0f) {
                            drawRoundRect(
                                color = seg.color,
                                topLeft = Offset(cursorX, 0f),
                                size = Size(w, size.height),
                                cornerRadius = radius,
                            )
                            cursorX += w
                        }
                    }
                }
                if (palette.isDark) {
                    drawRoundRect(
                        color = darkOutline,
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                channels.forEach { seg ->
                    val pct = if (totalAll > 0.0) ((seg.amount.toDouble() / totalAll) * 100.0).toInt() else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = seg.color,
                                border = if (palette.isDark && seg.color == cashColor) {
                                    BorderStroke(1.dp, darkOutline)
                                } else {
                                    null
                                },
                                modifier = Modifier.size(9.dp),
                            ) {}
                            Text(
                                text = seg.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$pct%",
                                style = ExpressiveTheme.typography.numericLabel.copy(fontSize = 11.sp),
                                color = cs.onSurfaceVariant,
                            )
                            Text(
                                text = CurrencyFormatter.formatWhole(seg.amount, currency, useIndianGrouping),
                                style = ExpressiveTheme.typography.numericLabel,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopDenominationsCard(
    shares: List<DenominationShare>,
    currency: CurrencyConfig,
    useIndianGrouping: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val currencySymbol = currency.symbol

    Surface(
        shape = CardShape,
        color = cs.surface,
        border = BorderStroke(1.dp, palette.strongBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "TOP DENOMINATIONS BY VALUE",
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                color = cs.onSurfaceVariant,
            )

            shares.forEachIndexed { idx, share ->
                val accent = denominationAccentColor(share.spec.value, share.spec.isCoin)
                val pct = ((share.sharePermille / 10000f) * 100f).toInt().coerceIn(0, 100)
                if (idx > 0) {
                    HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = BarChipShape,
                            color = accent,
                            modifier = Modifier.defaultMinSize(minWidth = 56.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$currencySymbol${share.spec.label}",
                                    style = ExpressiveTheme.typography.numericLabel.copy(fontSize = 11.sp),
                                    color = Color.White,
                                )
                            }
                        }
                        Text(
                            text = styledNumericText("${CurrencyFormatter.formatDigits(share.totalPieces, useIndianGrouping)} pcs • $pct%"),
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        AutoSizeAmountText(
                            text = CurrencyFormatter.formatWhole(share.totalValue, currency, useIndianGrouping),
                            color = cs.onSurface,
                            maxFontSize = 14.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                    }
                    val trackBg = cs.surfaceContainerHigh
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    ) {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(color = trackBg, cornerRadius = radius)
                        val fillW = (size.width * (share.sharePermille / 10000f)).coerceIn(0f, size.width)
                        if (fillW > 0f) {
                            drawRoundRect(
                                color = accent,
                                size = Size(fillW, size.height),
                                cornerRadius = radius,
                            )
                        }
                    }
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

private data class ChannelSegment(
    val label: String,
    val amount: BigInteger,
    val color: Color,
)
