package com.cashcounter.ledger.core.common

import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyFormatter {

    /**
     * Bounded LRU cache for repeated digit-grouping formatting.
     * Policy (perf_rule.md §7.4):
     * - Key: "$indianGrouping:$digits" (value equality, immutable pure string function).
     * - Max size: 128 entries (LRU eviction on access; short inputs <= 3 chars bypass cache).
     * - Scope: Process lifetime, stateless pure transformation — never stale.
     * - Thread safety: Guarded by [cacheLock].
     */
    private const val MAX_CACHE_ENTRIES = 128
    private val cacheLock = Any()
    private val digitsCache = object : LinkedHashMap<String, String>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    internal fun clearCacheForTest() {
        synchronized(cacheLock) { digitsCache.clear() }
    }

    internal fun cacheSizeForTest(): Int = synchronized(cacheLock) { digitsCache.size }

    fun formatWhole(amount: Long, currency: CurrencyConfig = Currencies.INR): String {
        val sign = if (amount < 0) "-" else ""
        val formatted = formatDigits(abs(amount).toString(), currency.useIndianGrouping)
        return "$sign${currency.symbol}$formatted"
    }

    fun formatWhole(amount: BigInteger, currency: CurrencyConfig = Currencies.INR): String {
        val sign = if (amount.signum() < 0) "-" else ""
        val formatted = formatDigits(amount.abs().toString(), currency.useIndianGrouping)
        return "$sign${currency.symbol}$formatted"
    }

    fun formatDecimal(
        amount: Double,
        currency: CurrencyConfig = Currencies.INR,
        forceDecimals: Boolean = false,
    ): String {
        val sign = if (amount < 0.0) "-" else ""
        val absVal = abs(amount)
        val totalPaise = (absVal * 100.0).roundToLong()
        val whole = totalPaise / 100L
        val fraction = (totalPaise % 100L).toInt()
        val wholeStr = formatDigits(whole, currency.useIndianGrouping)
        return if (fraction == 0 && !forceDecimals) {
            "$sign${currency.symbol}$wholeStr"
        } else {
            val fracStr = if (fraction < 10) "0$fraction" else "$fraction"
            "$sign${currency.symbol}$wholeStr.$fracStr"
        }
    }

    fun formatDigits(value: Long, indianGrouping: Boolean): String =
        formatDigits(abs(value).toString(), indianGrouping)

    fun formatDigits(value: BigInteger, indianGrouping: Boolean): String =
        formatDigits(value.abs().toString(), indianGrouping)

    fun formatDigits(digits: String, indianGrouping: Boolean): String {
        if (digits.length <= 3) return digits
        val cacheKey = if (indianGrouping) "I:$digits" else "G:$digits"
        synchronized(cacheLock) {
            digitsCache[cacheKey]?.let { return it }
        }
        val sb = StringBuilder(digits.length + digits.length / 2)
        if (indianGrouping) {
            val lastThree = digits.substring(digits.length - 3)
            val rest = digits.substring(0, digits.length - 3)
            var idx = rest.length % 2
            if (idx > 0) {
                sb.append(rest, 0, idx)
                sb.append(',')
            }
            while (idx < rest.length) {
                sb.append(rest, idx, idx + 2)
                sb.append(',')
                idx += 2
            }
            sb.append(lastThree)
        } else {
            var idx = digits.length % 3
            if (idx > 0) {
                sb.append(digits, 0, idx)
                if (idx < digits.length) sb.append(',')
            }
            while (idx < digits.length) {
                sb.append(digits, idx, idx + 3)
                idx += 3
                if (idx < digits.length) sb.append(',')
            }
        }
        val formatted = sb.toString()
        synchronized(cacheLock) {
            digitsCache[cacheKey] = formatted
        }
        return formatted
    }
}

/**
 * API 24 (Android 7.0) safe date formatter using ThreadLocal SimpleDateFormat + Calendar.
 * Avoids java.time dependencies that require API 26+ or core library desugaring.
 */
object DateFormatter {
    private val dayMonthYear = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy", Locale.US)
    }

    private val timeFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("hh:mm a", Locale.US)
    }

    private val dateTimeFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    }

    fun formatDate(timestamp: Long): String =
        (dayMonthYear.get() ?: SimpleDateFormat("dd MMM yyyy", Locale.US)).format(Date(timestamp))

    fun formatTime(timestamp: Long): String =
        (timeFormat.get() ?: SimpleDateFormat("hh:mm a", Locale.US)).format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String =
        (dateTimeFormat.get() ?: SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)).format(Date(timestamp))

    fun formatDayHeader(timestamp: Long): String {
        val cal = Calendar.getInstance()
        val todayYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)

        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        val targetYear = target.get(Calendar.YEAR)
        val targetDay = target.get(Calendar.DAY_OF_YEAR)

        if (todayYear == targetYear && todayDay == targetDay) return "Today"
        cal.add(Calendar.DAY_OF_YEAR, -1)
        if (cal.get(Calendar.YEAR) == targetYear && cal.get(Calendar.DAY_OF_YEAR) == targetDay) {
            return "Yesterday"
        }
        return formatDate(timestamp)
    }

    fun isToday(timestamp: Long): Boolean {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        return now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    }

    /**
     * Returns midnight local-time epoch millis for [daysBack] days ago
     * (`0` = start of today, `6` = 7-day window including today, `29` = 30-day window).
     */
    fun startOfDaysAgo(daysBack: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (daysBack > 0) {
                add(Calendar.DAY_OF_YEAR, -daysBack)
            }
        }
        return cal.timeInMillis
    }
}
