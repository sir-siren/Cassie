package com.cashcounter.ledger.core.database

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import java.math.BigInteger

object EntityMappers {

    private val LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE)
    private val LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE)
    private val INT_MAX = BigInteger.valueOf(Int.MAX_VALUE.toLong())

    /**
     * Zero-reflection serialization supporting distinct note/coin IDs and arbitrary-precision counts:
     * e.g. "N500:4,N20:2,C20:5,C10:3,C5:2"
     */
    fun encodeCounts(counts: Map<String, BigInteger>): String {
        if (counts.isEmpty()) return ""
        val sb = StringBuilder(counts.size * 10)
        var first = true
        for ((denomId, qty) in counts) {
            if (qty.signum() <= 0) continue
            if (!first) sb.append(',')
            sb.append(denomId).append(':').append(qty.toString())
            first = false
        }
        return sb.toString()
    }

    /**
     * Decodes both modern ID keys ("N500:4,C20:5") and legacy numeric keys ("500:4,5:2")
     * losslessly into arbitrary-precision [BigInteger] counts.
     */
    fun decodeCounts(raw: String): Map<String, BigInteger> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, BigInteger>(12)
        var start = 0
        val len = raw.length
        while (start < len) {
            var end = raw.indexOf(',', start)
            if (end == -1) end = len
            val colon = raw.indexOf(':', start)
            if (colon in (start + 1) until end) {
                val rawKey = raw.substring(start, colon)
                val resolvedId = Currencies.resolveDenominationId(rawKey)
                val qty = runCatching { BigInteger(raw.substring(colon + 1, end)) }.getOrNull()
                if (resolvedId != null && qty != null && qty.signum() > 0) {
                    val existing = result[resolvedId]
                    result[resolvedId] = if (existing == null) qty else existing.add(qty)
                }
            }
            start = end + 1
        }
        return result
    }

    fun CashCountEntity.toDomain(): CashCountRecord {
        val decoded = decodeCounts(countsSerialized)
        val exactTotal: BigInteger
        val exactPieces: BigInteger
        if (decoded.isNotEmpty()) {
            var longSum = 0L
            var longPieces = 0L
            var overflowed = false
            for ((id, qty) in decoded) {
                val spec = Currencies.INR.specById(id) ?: continue
                if (qty.bitLength() > 45) {
                    overflowed = true
                    break
                }
                val q = qty.toLong()
                val sub = spec.value * q
                if (longSum > Long.MAX_VALUE - sub || longPieces > Long.MAX_VALUE - q) {
                    overflowed = true
                    break
                }
                longSum += sub
                longPieces += q
            }
            if (!overflowed) {
                exactTotal = BigInteger.valueOf(longSum)
                exactPieces = BigInteger.valueOf(longPieces)
            } else {
                var sum = BigInteger.ZERO
                var pcs = BigInteger.ZERO
                for ((id, qty) in decoded) {
                    val spec = Currencies.INR.specById(id) ?: continue
                    sum = sum.add(BigInteger.valueOf(spec.value).multiply(qty))
                    pcs = pcs.add(qty)
                }
                exactTotal = sum
                exactPieces = pcs
            }
        } else {
            exactTotal = BigInteger.valueOf(grandTotal)
            exactPieces = BigInteger.valueOf(totalPieces.toLong())
        }
        return CashCountRecord(
            id = id,
            currencyCode = "INR",
            counts = decoded,
            cashTotal = exactTotal,
            grandTotal = exactTotal,
            totalPieces = exactPieces,
            flowType = runCatching { CashFlowType.valueOf(flowType) }.getOrDefault(CashFlowType.CASH_IN),
            shiftTag = shiftTag,
            partyName = partyName,
            remark = remark,
            timestamp = timestamp,
        )
    }

    fun CashCountRecord.toEntity(): CashCountEntity = CashCountEntity(
        id = id,
        currencyCode = "INR",
        countsSerialized = encodeCounts(counts),
        cashTotal = cashTotal.coerceIn(LONG_MIN, LONG_MAX).toLong(),
        grandTotal = grandTotal.coerceIn(LONG_MIN, LONG_MAX).toLong(),
        totalPieces = totalPieces.coerceIn(BigInteger.ZERO, INT_MAX).toInt(),
        flowType = flowType.name,
        shiftTag = shiftTag,
        partyName = partyName,
        remark = remark,
        timestamp = timestamp,
    )

    fun CalculationEntity.toDomain(): CalculationRecord = CalculationRecord(
        id = id,
        expression = expression,
        result = result,
        timestamp = timestamp,
    )

    fun CalculationRecord.toEntity(): CalculationEntity = CalculationEntity(
        id = id,
        expression = expression,
        result = result,
        timestamp = timestamp,
    )
}
