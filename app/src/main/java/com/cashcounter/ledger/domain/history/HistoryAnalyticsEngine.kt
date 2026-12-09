package com.cashcounter.ledger.domain.history

import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DenominationSpec
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AnalyticsTrendBucket(
    val label: String,
    val cashIn: BigInteger,
    val cashOut: BigInteger,
    val digitalTotal: BigInteger,
    val slipCount: Int,
) {
    val maxFlow: BigInteger get() = cashIn.max(cashOut)
}

data class DenominationShare(
    val spec: DenominationSpec,
    val totalPieces: BigInteger,
    val totalValue: BigInteger,
    val sharePermille: Int,
)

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
 * Pure Kotlin analytics aggregator for History Cash Flow Trend Bars,
 * Channel Mix (Cash / UPI / Card / Bank), and Top 5 Denomination Value Share.
 */
object HistoryAnalyticsEngine {

    private val dayLabelFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM", Locale.US)
    }
    private val monthLabelFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM yy", Locale.US)
    }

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
                val spec = Currencies.INR.specById(id) ?: continue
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
            when (rec.flowType) {
                CashFlowType.CASH_IN -> bucket.cashIn = bucket.cashIn.add(rec.cashTotal)
                CashFlowType.CASH_OUT -> bucket.cashOut = bucket.cashOut.add(rec.cashTotal)
                CashFlowType.COUNT_ONLY -> Unit
            }
            bucket.digital = bucket.digital.add(rec.digitalTotal)
            bucket.count += 1
        }

        val formatter = if (groupByMonth) {
            monthLabelFormat.get() ?: SimpleDateFormat("MMM yy", Locale.US)
        } else {
            dayLabelFormat.get() ?: SimpleDateFormat("dd MMM", Locale.US)
        }

        val sortedBuckets = bucketAccum.values
            .sortedBy { it.keyMillis }
            .takeLast(maxBuckets.coerceAtLeast(1))
            .map { b ->
                AnalyticsTrendBucket(
                    label = formatter.format(Date(b.keyMillis)),
                    cashIn = b.cashIn,
                    cashOut = b.cashOut,
                    digitalTotal = b.digital,
                    slipCount = b.count,
                )
            }

        val topDenoms = Currencies.INR.denominations
            .mapNotNull { spec ->
                val pcs = denomPieces[spec.id] ?: return@mapNotNull null
                val totalVal = denomValues[spec.id] ?: BigInteger.ZERO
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

        return HistoryAnalyticsSnapshot(
            totalCashIn = cashIn,
            totalCashOut = cashOut,
            totalUpi = upi,
            totalCard = card,
            totalBank = bank,
            slipCount = records.size,
            trendBuckets = sortedBuckets,
            topDenominations = topDenoms,
        )
    }

    private class MutableBucket(val keyMillis: Long) {
        var cashIn: BigInteger = BigInteger.ZERO
        var cashOut: BigInteger = BigInteger.ZERO
        var digital: BigInteger = BigInteger.ZERO
        var count: Int = 0
    }
}
