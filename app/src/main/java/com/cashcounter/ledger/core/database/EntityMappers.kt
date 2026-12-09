package com.cashcounter.ledger.core.database

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DrawerTemplate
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

    /** Primitive Long fast-path summation with transparent BigInteger overflow promotion. */
    fun computeTotals(counts: Map<String, BigInteger>): Pair<BigInteger, BigInteger> {
        if (counts.isEmpty()) return BigInteger.ZERO to BigInteger.ZERO
        var longSum = 0L
        var longPieces = 0L
        var overflowed = false
        for ((id, qty) in counts) {
            if (qty.signum() <= 0) continue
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
            return BigInteger.valueOf(longSum) to BigInteger.valueOf(longPieces)
        }
        var sum = BigInteger.ZERO
        var pcs = BigInteger.ZERO
        for ((id, qty) in counts) {
            if (qty.signum() <= 0) continue
            val spec = Currencies.INR.specById(id) ?: continue
            sum = sum.add(BigInteger.valueOf(spec.value).multiply(qty))
            pcs = pcs.add(qty)
        }
        return sum to pcs
    }

    fun parseNonNegativeBigInt(raw: String?): BigInteger {
        if (raw.isNullOrBlank()) return BigInteger.ZERO
        val parsed = runCatching { BigInteger(raw.trim()) }.getOrNull() ?: return BigInteger.ZERO
        return if (parsed.signum() > 0) parsed else BigInteger.ZERO
    }

    fun CashCountEntity.toDomain(): CashCountRecord {
        val decoded = decodeCounts(countsSerialized)
        val (exactCashTotal, exactPieces) = if (decoded.isNotEmpty()) {
            computeTotals(decoded)
        } else {
            BigInteger.valueOf(cashTotal.coerceAtLeast(0L)) to BigInteger.valueOf(totalPieces.toLong().coerceAtLeast(0L))
        }
        val upi = parseNonNegativeBigInt(upiAmount)
        val card = parseNonNegativeBigInt(cardAmount)
        val bank = parseNonNegativeBigInt(bankAmount)
        val shiftTotal = exactCashTotal.add(upi).add(card).add(bank)
        return CashCountRecord(
            id = id,
            currencyCode = "INR",
            counts = decoded,
            cashTotal = exactCashTotal,
            grandTotal = shiftTotal,
            totalPieces = exactPieces,
            flowType = runCatching { CashFlowType.valueOf(flowType) }.getOrDefault(CashFlowType.CASH_IN),
            shiftTag = shiftTag,
            partyName = partyName,
            remark = remark,
            timestamp = timestamp,
            upiAmount = upi,
            cardAmount = card,
            bankAmount = bank,
            drawerName = drawerName.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
        )
    }

    fun CashCountRecord.toEntity(): CashCountEntity {
        val effectiveGrand = cashTotal.add(upiAmount).add(cardAmount).add(bankAmount)
        return CashCountEntity(
            id = id,
            currencyCode = "INR",
            countsSerialized = encodeCounts(counts),
            cashTotal = cashTotal.coerceIn(LONG_MIN, LONG_MAX).toLong(),
            grandTotal = effectiveGrand.coerceIn(LONG_MIN, LONG_MAX).toLong(),
            totalPieces = totalPieces.coerceIn(BigInteger.ZERO, INT_MAX).toInt(),
            flowType = flowType.name,
            shiftTag = shiftTag,
            partyName = partyName,
            remark = remark,
            timestamp = timestamp,
            upiAmount = upiAmount.coerceAtLeast(BigInteger.ZERO).toString(),
            cardAmount = cardAmount.coerceAtLeast(BigInteger.ZERO).toString(),
            bankAmount = bankAmount.coerceAtLeast(BigInteger.ZERO).toString(),
            drawerName = drawerName.trim().ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
        )
    }

    fun DrawerTemplateEntity.toDomain(): DrawerTemplate {
        val decoded = decodeCounts(countsSerialized)
        val (computedTotal, computedPieces) = computeTotals(decoded)
        val resolvedTotal = if (decoded.isNotEmpty()) computedTotal else parseNonNegativeBigInt(totalAmount)
        return DrawerTemplate(
            id = id,
            name = name,
            drawerName = drawerName.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            counts = decoded,
            totalAmount = resolvedTotal,
            totalPieces = computedPieces,
            updatedAtMillis = updatedAtMillis,
        )
    }

    fun DrawerTemplate.toEntity(): DrawerTemplateEntity {
        val (computedTotal, _) = computeTotals(counts)
        val effectiveTotal = if (counts.isNotEmpty()) computedTotal else totalAmount.coerceAtLeast(BigInteger.ZERO)
        return DrawerTemplateEntity(
            id = id,
            name = name.trim().take(64),
            drawerName = drawerName.trim().take(48).ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            countsSerialized = encodeCounts(counts),
            totalAmount = effectiveTotal.toString(),
            updatedAtMillis = updatedAtMillis,
        )
    }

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
