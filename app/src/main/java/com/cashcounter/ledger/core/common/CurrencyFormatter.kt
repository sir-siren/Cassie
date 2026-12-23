/**
 * Currency digit-grouping formatter with a bounded LRU cache.
 *
 * Formats whole and minor-unit amounts in Indian (`12,34,567`) or international
 * (`1,234,567`) grouping while caching up to 128 formatted digit strings for live
 * typing and scrolling.
 *
 * @module core/common/CurrencyFormatter
 * @fileoverview Format amounts with bounded LRU cache
 * @version 3.4.0
 * @since 1.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.common

import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import java.math.BigInteger
import kotlin.math.abs

object CurrencyFormatter {

    // Bounded LRU cache for repeated digit grouping during live typing and list scrolling.
    // Inputs <= 3 digits skip caching because formatting is a no-op.
    private const val MAX_CACHE_ENTRIES = 128
    private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)
    private val cacheLock = Any()
    private val digitsCache = object : LinkedHashMap<String, String>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    fun clearCache() {
        synchronized(cacheLock) { digitsCache.clear() }
    }

    internal fun clearCacheForTest() = clearCache()

    internal fun cacheSizeForTest(): Int = synchronized(cacheLock) { digitsCache.size }

    fun formatWhole(
        amount: Long,
        currency: CurrencyConfig = Currencies.INR,
        useIndianGrouping: Boolean = currency.useIndianGrouping,
    ): String {
        val sign = if (amount < 0) "-" else ""
        val formatted = formatDigits(abs(amount).toString(), useIndianGrouping)
        return "$sign${currency.symbol}$formatted"
    }

    fun formatWhole(
        amount: BigInteger,
        currency: CurrencyConfig = Currencies.INR,
        useIndianGrouping: Boolean = currency.useIndianGrouping,
    ): String {
        val sign = if (amount.signum() < 0) "-" else ""
        val formatted = formatDigits(amount.abs().toString(), useIndianGrouping)
        return "$sign${currency.symbol}$formatted"
    }

    /** Formats an exact minor-unit amount (cents/pence/paise), omitting `.00` when the remainder is zero. */
    fun formatMinorUnits(
        amountMinor: BigInteger,
        currency: CurrencyConfig = Currencies.INR,
        useIndianGrouping: Boolean = currency.useIndianGrouping,
        forceDecimals: Boolean = false,
    ): String {
        val sign = if (amountMinor.signum() < 0) "-" else ""
        val (whole, rem) = amountMinor.abs().divideAndRemainder(BIG_HUNDRED)
        val wholeStr = formatDigits(whole.toString(), useIndianGrouping)
        val frac = rem.toInt()
        return if (frac == 0 && !forceDecimals) {
            "$sign${currency.symbol}$wholeStr"
        } else {
            val fracStr = if (frac < 10) "0$frac" else "$frac"
            "$sign${currency.symbol}$wholeStr.$fracStr"
        }
    }

    fun formatDigits(value: Long, indianGrouping: Boolean): String =
        formatDigits(abs(value).toString(), indianGrouping)

    fun formatDigits(value: BigInteger, indianGrouping: Boolean): String =
        formatDigits(value.abs().toString(), indianGrouping)

    fun formatDigits(digits: String, indianGrouping: Boolean): String {
        val len = digits.length
        if (len <= 3) return digits
        val cacheKey = if (indianGrouping) "I$digits" else "G$digits"
        synchronized(cacheLock) {
            digitsCache[cacheKey]?.let { return it }
            val formatted = buildGroupedDigits(digits, indianGrouping)
            digitsCache[cacheKey] = formatted
            return formatted
        }
    }

    /** Zero-substring grouped digit builder keeping heap churn minimal during live counting. */
    private fun buildGroupedDigits(digits: String, indianGrouping: Boolean): String {
        val len = digits.length
        val sb = StringBuilder(len + len / 2)
        if (indianGrouping) {
            // Indian numbering groups the trailing 3 digits, then pairs to the left: 12,34,567.
            val restLen = len - 3
            var idx = restLen % 2
            if (idx > 0) {
                sb.append(digits, 0, idx)
                sb.append(',')
            }
            while (idx < restLen) {
                sb.append(digits, idx, idx + 2)
                sb.append(',')
                idx += 2
            }
            sb.append(digits, restLen, len)
        } else {
            var idx = len % 3
            if (idx > 0) {
                sb.append(digits, 0, idx)
                sb.append(',')
            }
            while (idx < len) {
                sb.append(digits, idx, idx + 3)
                idx += 3
                if (idx < len) sb.append(',')
            }
        }
        return sb.toString()
    }
}
