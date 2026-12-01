package com.cashcounter.ledger.core.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * API 24-safe date formatter using ThreadLocal [SimpleDateFormat] + a reusable [Date].
 * Avoids desugaring overhead and keeps list-item timestamp formatting allocation-free.
 */
object DateFormatter {
    data class DayBounds(
        val startOfTodayMillis: Long,
        val startOfTomorrowMillis: Long,
        val startOfYesterdayMillis: Long,
    )

    private val reusableDate = object : ThreadLocal<Date>() {
        override fun initialValue(): Date = Date()
    }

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

    private val shortWeekdayFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("EEE", Locale.US)
    }

    private val dayMonthShortFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("d MMM", Locale.US)
    }

    private fun dateFor(timestamp: Long): Date =
        (reusableDate.get() ?: Date()).apply { time = timestamp }

    fun formatDate(timestamp: Long): String =
        (dayMonthYear.get() ?: SimpleDateFormat("dd MMM yyyy", Locale.US)).format(dateFor(timestamp))

    fun formatTime(timestamp: Long): String =
        (timeFormat.get() ?: SimpleDateFormat("hh:mm a", Locale.US)).format(dateFor(timestamp))

    fun formatDateTime(timestamp: Long): String =
        (dateTimeFormat.get() ?: SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)).format(dateFor(timestamp))

    fun formatShortWeekday(timestamp: Long): String =
        (shortWeekdayFormat.get() ?: SimpleDateFormat("EEE", Locale.US)).format(dateFor(timestamp))

    fun formatDayMonthShort(timestamp: Long): String =
        (dayMonthShortFormat.get() ?: SimpleDateFormat("d MMM", Locale.US)).format(dateFor(timestamp))

    fun computeDayBounds(nowMillis: Long = System.currentTimeMillis()): DayBounds {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfToday = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val startOfTomorrow = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -2)
        val startOfYesterday = cal.timeInMillis
        return DayBounds(
            startOfTodayMillis = startOfToday,
            startOfTomorrowMillis = startOfTomorrow,
            startOfYesterdayMillis = startOfYesterday,
        )
    }

    /** Zero-Calendar-allocation header lookup when [bounds] is computed once per list emission. */
    fun formatDayHeader(timestamp: Long, bounds: DayBounds): String = when {
        timestamp >= bounds.startOfTodayMillis && timestamp < bounds.startOfTomorrowMillis -> "Today"
        timestamp >= bounds.startOfYesterdayMillis && timestamp < bounds.startOfTodayMillis -> "Yesterday"
        else -> formatDate(timestamp)
    }

    fun formatDayHeader(timestamp: Long): String =
        formatDayHeader(timestamp, computeDayBounds())

    fun isToday(timestamp: Long): Boolean {
        val bounds = computeDayBounds()
        return timestamp >= bounds.startOfTodayMillis && timestamp < bounds.startOfTomorrowMillis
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
