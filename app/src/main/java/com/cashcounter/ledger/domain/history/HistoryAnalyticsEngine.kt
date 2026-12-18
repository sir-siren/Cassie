package com.cashcounter.ledger.domain.history

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DenominationSpec
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AnalyticsRange {
    TODAY,
    SEVEN_DAYS,
    THIRTY_DAYS,
    THIS_MONTH,
    ALL_TIME,
}

@Immutable
data class AnalyticsTrendBucket(
    val label: String,
    val cashIn: BigInteger,
    val cashOut: BigInteger,
    val digitalTotal: BigInteger,
    val slipCount: Int,
) {
    val maxFlow: BigInteger get() = cashIn.max(cashOut)
}

@Immutable
data class DenominationShare(
    val spec: DenominationSpec,
    val totalPieces: BigInteger,
    val totalValue: BigInteger,
    val sharePermille: Int,
)

@Immutable
data class HistoryAnalyticsSnapshot(
    val totalCashIn: BigInteger = BigInteger.ZERO,
    val totalCashOut: BigInteger = BigInteger.ZERO,
    val totalUpi: BigInteger = BigInteger.ZERO,
    val totalCard: BigInteger = BigInteger.ZERO,
    val totalBank: BigInteger = BigInteger.ZERO,
    val slipCount: Int = 0,
    val trendBuckets: List<AnalyticsTrendBucket> = emptyList(),
    val topDenominations: List<DenominationShare> = emptyList(),
) {
    val netCashFlow: BigInteger get() = totalCashIn.subtract(totalCashOut)
    val totalDigital: BigInteger get() = totalUpi.add(totalCard).add(totalBank)
    val totalAllChannels: BigInteger get() = totalCashIn.add(totalDigital)
}

/**
 * Pure Kotlin single-pass O(N) analytics aggregator for History Cash Flow Trend Bars
 * across all time ranges (Today 4h blocks, 7 Days daily, 30 Days 5-day spans,
 * This Month weekly, and All Time multi-day / multi-month / multi-year),
 * Channel Mix (Cash / UPI / Card / Bank), and Top 5 Denomination Value Share.
 */
object HistoryAnalyticsEngine {

    private const val MILLIS_PER_DAY = 86_400_000L
    private val TODAY_HOUR_LABELS = arrayOf("12a", "4a", "8a", "12p", "4p", "8p")

    private val dayLabelFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM", Locale.US)
    }
    private val monthLabelFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM yy", Locale.US)
    }
    private val yearLabelFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy", Locale.US)
    }

    /**
     * Unified real-data analytics aggregator supporting Today, 7 Days, 30 Days, Month,
     * and All Time (automatically scaling across days, months, and years).
     */
    fun analyzeForRange(
        range: AnalyticsRange,
        records: List<CashCountRecord>,
        nowMillis: Long = System.currentTimeMillis(),
    ): HistoryAnalyticsSnapshot {
        var cashIn = BigInteger.ZERO
        var cashOut = BigInteger.ZERO
        var upi = BigInteger.ZERO
        var card = BigInteger.ZERO
        var bank = BigInteger.ZERO

        val denomPieces = LinkedHashMap<String, BigInteger>(12)
        val denomValues = LinkedHashMap<String, BigInteger>(12)
        var grandDenomValue = BigInteger.ZERO

        for (rec in records) {
            when (rec.flowType) {
                CashFlowType.CASH_IN -> cashIn = cashIn.add(rec.cashTotal)
                CashFlowType.CASH_OUT -> cashOut = cashOut.add(rec.cashTotal)
                CashFlowType.COUNT_ONLY -> Unit
            }
            upi = upi.add(rec.upiAmount)
            card = card.add(rec.cardAmount)
            bank = bank.add(rec.bankAmount)

            for ((id, qty) in rec.counts) {
                if (qty.signum() <= 0) continue
                val spec = Currencies.specByIdAny(id) ?: continue
                val lineVal = BigInteger.valueOf(spec.value).multiply(qty)
                denomPieces[id] = (denomPieces[id] ?: BigInteger.ZERO).add(qty)
                denomValues[id] = (denomValues[id] ?: BigInteger.ZERO).add(lineVal)
                grandDenomValue = grandDenomValue.add(lineVal)
            }
        }

        val trendBuckets = when (range) {
            AnalyticsRange.TODAY -> buildTodayBuckets(records, nowMillis)
            AnalyticsRange.SEVEN_DAYS -> buildRollingDayBuckets(records, nowMillis, daysBack = 6, bucketCount = 7, daysPerBucket = 1, weekdayLabels = true)
            AnalyticsRange.THIRTY_DAYS -> buildRollingDayBuckets(records, nowMillis, daysBack = 29, bucketCount = 6, daysPerBucket = 5, weekdayLabels = false)
            AnalyticsRange.THIS_MONTH -> buildMonthWeekBuckets(records, nowMillis)
            AnalyticsRange.ALL_TIME -> buildAllTimeBuckets(records, nowMillis)
        }

        val topDenoms = buildTopDenominations(denomPieces, denomValues, grandDenomValue)

        return HistoryAnalyticsSnapshot(
            totalCashIn = cashIn,
            totalCashOut = cashOut,
            totalUpi = upi,
            totalCard = card,
            totalBank = bank,
            slipCount = records.size,
            trendBuckets = trendBuckets,
            topDenominations = topDenoms,
        )
    }

    /**
     * Legacy generic bucket analyzer retained for direct unit-test compatibility.
     */
    fun analyze(
        records: List<CashCountRecord>,
        groupByMonth: Boolean = false,
        maxBuckets: Int = 7,
    ): HistoryAnalyticsSnapshot {
        if (records.isEmpty()) return HistoryAnalyticsSnapshot()

        var cashIn = BigInteger.ZERO
        var cashOut = BigInteger.ZERO
        var upi = BigInteger.ZERO
        var card = BigInteger.ZERO
        var bank = BigInteger.ZERO

        val denomPieces = LinkedHashMap<String, BigInteger>(12)
        val denomValues = LinkedHashMap<String, BigInteger>(12)
        var grandDenomValue = BigInteger.ZERO

        val bucketAccum = LinkedHashMap<Long, MutableBucket>()
        val cal = Calendar.getInstance()

        for (rec in records) {
            when (rec.flowType) {
                CashFlowType.CASH_IN -> cashIn = cashIn.add(rec.cashTotal)
                CashFlowType.CASH_OUT -> cashOut = cashOut.add(rec.cashTotal)
                CashFlowType.COUNT_ONLY -> Unit
            }
            upi = upi.add(rec.upiAmount)
            card = card.add(rec.cardAmount)
            bank = bank.add(rec.bankAmount)

            for ((id, qty) in rec.counts) {
                if (qty.signum() <= 0) continue
                val spec = Currencies.specByIdAny(id) ?: continue
                val lineVal = BigInteger.valueOf(spec.value).multiply(qty)
                denomPieces[id] = (denomPieces[id] ?: BigInteger.ZERO).add(qty)
                denomValues[id] = (denomValues[id] ?: BigInteger.ZERO).add(lineVal)
                grandDenomValue = grandDenomValue.add(lineVal)
            }

            cal.timeInMillis = rec.timestamp
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (groupByMonth) {
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
            val bucketKey = cal.timeInMillis
            val bucket = bucketAccum.getOrPut(bucketKey) { MutableBucket(bucketKey) }
            bucket.addRecord(rec)
        }

        val formatter = if (groupByMonth) {
            monthLabelFormat.get() ?: SimpleDateFormat("MMM yy", Locale.US)
        } else {
            dayLabelFormat.get() ?: SimpleDateFormat("dd MMM", Locale.US)
        }

        val sortedBuckets = bucketAccum.values
            .sortedBy { it.keyMillis }
            .takeLast(maxBuckets.coerceAtLeast(1))
            .map { b -> b.toTrendBucket(formatter.format(Date(b.keyMillis))) }

        return HistoryAnalyticsSnapshot(
            totalCashIn = cashIn,
            totalCashOut = cashOut,
            totalUpi = upi,
            totalCard = card,
            totalBank = bank,
            slipCount = records.size,
            trendBuckets = sortedBuckets,
            topDenominations = buildTopDenominations(denomPieces, denomValues, grandDenomValue),
        )
    }

    private fun buildTodayBuckets(
        records: List<CashCountRecord>,
        nowMillis: Long,
    ): List<AnalyticsTrendBucket> {
        val dayStart = DateFormatter.startOfDaysAgo(0, nowMillis)
        val buckets = Array(6) { MutableBucket(it.toLong()) }
        val cal = Calendar.getInstance()
        for (rec in records) {
            if (rec.timestamp < dayStart) continue
            cal.timeInMillis = rec.timestamp
            val slot = (cal.get(Calendar.HOUR_OF_DAY) / 4).coerceIn(0, 5)
            buckets[slot].addRecord(rec)
        }
        return List(6) { idx -> buckets[idx].toTrendBucket(TODAY_HOUR_LABELS[idx]) }
    }

    private fun buildRollingDayBuckets(
        records: List<CashCountRecord>,
        nowMillis: Long,
        daysBack: Int,
        bucketCount: Int,
        daysPerBucket: Int,
        weekdayLabels: Boolean,
    ): List<AnalyticsTrendBucket> {
        val windowStart = DateFormatter.startOfDaysAgo(daysBack, nowMillis)
        val bucketSpanMillis = daysPerBucket * MILLIS_PER_DAY
        val buckets = Array(bucketCount) { MutableBucket(it.toLong()) }

        for (rec in records) {
            if (rec.timestamp < windowStart) continue
            val idx = ((rec.timestamp - windowStart) / bucketSpanMillis)
                .toInt()
                .coerceIn(0, bucketCount - 1)
            buckets[idx].addRecord(rec)
        }

        val cal = Calendar.getInstance()
        return List(bucketCount) { idx ->
            cal.timeInMillis = windowStart
            cal.add(Calendar.DAY_OF_YEAR, idx * daysPerBucket)
            val label = if (weekdayLabels) {
                DateFormatter.formatShortWeekday(cal.timeInMillis)
            } else {
                DateFormatter.formatDayMonthShort(cal.timeInMillis)
            }
            buckets[idx].toTrendBucket(label)
        }
    }

    private fun buildMonthWeekBuckets(
        records: List<CashCountRecord>,
        nowMillis: Long,
    ): List<AnalyticsTrendBucket> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val weekCount = if (daysInMonth > 28) 5 else 4
        val monthYear = cal.get(Calendar.YEAR)
        val monthIdx = cal.get(Calendar.MONTH)
        val buckets = Array(weekCount) { MutableBucket(it.toLong()) }

        for (rec in records) {
            cal.timeInMillis = rec.timestamp
            if (cal.get(Calendar.YEAR) != monthYear || cal.get(Calendar.MONTH) != monthIdx) continue
            val weekIdx = ((cal.get(Calendar.DAY_OF_MONTH) - 1) / 7).coerceIn(0, weekCount - 1)
            buckets[weekIdx].addRecord(rec)
        }

        return List(weekCount) { idx ->
            val startDay = idx * 7 + 1
            val endDay = minOf(startDay + 6, daysInMonth)
            val label = "$startDay–$endDay"
            buckets[idx].toTrendBucket(label)
        }
    }

    private fun buildAllTimeBuckets(
        records: List<CashCountRecord>,
        nowMillis: Long,
    ): List<AnalyticsTrendBucket> {
        val monthFmt = monthLabelFormat.get() ?: SimpleDateFormat("MMM yy", Locale.US)
        val yearFmt = yearLabelFormat.get() ?: SimpleDateFormat("yyyy", Locale.US)
        val dayFmt = dayLabelFormat.get() ?: SimpleDateFormat("dd MMM", Locale.US)
        val cal = Calendar.getInstance()

        if (records.isEmpty()) {
            // Show real trailing 6 months baseline so the chart grid is always grounded in real calendar time
            val result = ArrayList<AnalyticsTrendBucket>(6)
            for (offset in 5 downTo 0) {
                cal.timeInMillis = nowMillis
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, -offset)
                result.add(
                    AnalyticsTrendBucket(
                        label = monthFmt.format(Date(cal.timeInMillis)),
                        cashIn = BigInteger.ZERO,
                        cashOut = BigInteger.ZERO,
                        digitalTotal = BigInteger.ZERO,
                        slipCount = 0,
                    ),
                )
            }
            return result
        }

        var minYear = Int.MAX_VALUE
        var maxYear = Int.MIN_VALUE
        var minMonthSerial = Int.MAX_VALUE
        var maxMonthSerial = Int.MIN_VALUE
        var maxTimestamp = Long.MIN_VALUE

        for (rec in records) {
            if (rec.timestamp > maxTimestamp) maxTimestamp = rec.timestamp
            cal.timeInMillis = rec.timestamp
            val y = cal.get(Calendar.YEAR)
            val mSerial = y * 12 + cal.get(Calendar.MONTH)
            if (y < minYear) minYear = y
            if (y > maxYear) maxYear = y
            if (mSerial < minMonthSerial) minMonthSerial = mSerial
            if (mSerial > maxMonthSerial) maxMonthSerial = mSerial
        }

        val monthSpan = (maxMonthSerial - minMonthSerial) + 1

        // Case 1: Records span more than 12 months across years -> group by Year
        if (monthSpan > 12 && maxYear > minYear) {
            val startYear = maxOf(minYear, maxYear - 7)
            val yearCount = (maxYear - startYear + 1).coerceAtLeast(1)
            val buckets = Array(yearCount) { MutableBucket((startYear + it).toLong()) }
            for (rec in records) {
                cal.timeInMillis = rec.timestamp
                val y = cal.get(Calendar.YEAR)
                if (y in startYear..maxYear) {
                    buckets[y - startYear].addRecord(rec)
                }
            }
            return List(yearCount) { idx ->
                cal.set(Calendar.YEAR, startYear + idx)
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                buckets[idx].toTrendBucket(yearFmt.format(Date(cal.timeInMillis)))
            }
        }

        // Case 2: Records span multiple months (2..12 months) -> contiguous Month bars
        if (monthSpan >= 2) {
            val startMonth = maxOf(minMonthSerial, maxMonthSerial - 7)
            val count = (maxMonthSerial - startMonth + 1).coerceAtLeast(1)
            val buckets = Array(count) { MutableBucket((startMonth + it).toLong()) }
            for (rec in records) {
                cal.timeInMillis = rec.timestamp
                val mSerial = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
                if (mSerial in startMonth..maxMonthSerial) {
                    buckets[mSerial - startMonth].addRecord(rec)
                }
            }
            return List(count) { idx ->
                val serial = startMonth + idx
                cal.set(Calendar.YEAR, serial / 12)
                cal.set(Calendar.MONTH, serial % 12)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                buckets[idx].toTrendBucket(monthFmt.format(Date(cal.timeInMillis)))
            }
        }

        // Case 3: All records are within a single calendar month -> daily bars (up to 7 recent days)
        val dayBuckets = LinkedHashMap<Long, MutableBucket>(8)
        for (rec in records) {
            cal.timeInMillis = rec.timestamp
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val dayKey = cal.timeInMillis
            dayBuckets.getOrPut(dayKey) { MutableBucket(dayKey) }.addRecord(rec)
        }
        return dayBuckets.values
            .sortedBy { it.keyMillis }
            .takeLast(7)
            .map { b -> b.toTrendBucket(dayFmt.format(Date(b.keyMillis))) }
    }

    private fun buildTopDenominations(
        denomPieces: Map<String, BigInteger>,
        denomValues: Map<String, BigInteger>,
        grandDenomValue: BigInteger,
    ): List<DenominationShare> = denomPieces.keys
        .mapNotNull { id ->
            val spec = Currencies.specByIdAny(id) ?: return@mapNotNull null
            val pcs = denomPieces[id] ?: return@mapNotNull null
            val totalVal = denomValues[id] ?: BigInteger.ZERO
            if (pcs.signum() <= 0) return@mapNotNull null
            val sharePermille = if (grandDenomValue.signum() > 0) {
                totalVal.multiply(BigInteger.valueOf(10_000L)).divide(grandDenomValue).toInt()
            } else {
                0
            }
            DenominationShare(
                spec = spec,
                totalPieces = pcs,
                totalValue = totalVal,
                sharePermille = sharePermille,
            )
        }
        .sortedByDescending { it.totalValue }
        .take(5)

    private class MutableBucket(val keyMillis: Long) {
        var cashIn: BigInteger = BigInteger.ZERO
        var cashOut: BigInteger = BigInteger.ZERO
        var digital: BigInteger = BigInteger.ZERO
        var count: Int = 0

        fun addRecord(rec: CashCountRecord) {
            when (rec.flowType) {
                CashFlowType.CASH_IN -> cashIn = cashIn.add(rec.cashTotal)
                CashFlowType.CASH_OUT -> cashOut = cashOut.add(rec.cashTotal)
                CashFlowType.COUNT_ONLY -> Unit
            }
            digital = digital.add(rec.digitalTotal)
            count += 1
        }

        fun toTrendBucket(label: String): AnalyticsTrendBucket = AnalyticsTrendBucket(
            label = label,
            cashIn = cashIn,
            cashOut = cashOut,
            digitalTotal = digital,
            slipCount = count,
        )
    }
}
