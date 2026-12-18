package com.cashcounter.ledger.domain.counter.math

import com.cashcounter.ledger.core.model.Currencies
import java.math.BigInteger

/**
 * Pure count serialization and totals for cash-count maps.
 * Extracted from the Room mappers so domain code (backup, preferences)
 * never depends on persistence types.
 */
object CountCodec {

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

    /** Primitive Long fast-path summation with transparent BigInteger overflow promotion (whole units). */
    fun computeTotals(counts: Map<String, BigInteger>): Pair<BigInteger, BigInteger> {
        val (minorSum, pieces) = computeTotalsMinor(counts)
        return minorSum.divide(BIG_HUNDRED) to pieces
    }

    /** Exact summation in minor units (cents/pence/paise) with transparent BigInteger overflow promotion. */
    fun computeTotalsMinor(counts: Map<String, BigInteger>): Pair<BigInteger, BigInteger> {
        if (counts.isEmpty()) return BigInteger.ZERO to BigInteger.ZERO
        var longSum = 0L
        var longPieces = 0L
        var overflowed = false
        for ((id, qty) in counts) {
            if (qty.signum() <= 0) continue
            val spec = Currencies.specByIdAny(id) ?: continue
            if (qty.bitLength() > 40) {
                overflowed = true
                break
            }
            val q = qty.toLong()
            val sub = spec.minorUnitValue * q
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
            val spec = Currencies.specByIdAny(id) ?: continue
            sum = sum.add(spec.subtotalMinor(qty))
            pcs = pcs.add(qty)
        }
        return sum to pcs
    }

    private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)

    fun parseNonNegativeBigInt(raw: String?): BigInteger {
        if (raw.isNullOrBlank()) return BigInteger.ZERO
        val parsed = runCatching { BigInteger(raw.trim()) }.getOrNull() ?: return BigInteger.ZERO
        return if (parsed.signum() > 0) parsed else BigInteger.ZERO
    }
}
