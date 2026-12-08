package com.cashcounter.ledger.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.FlowPeriodSummary
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.util.Calendar

private data class PeriodMetrics(
    val summary: FlowPeriodSummary,
    val dailyFlowPoints: List<DailyFlowPoint>,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HistoryViewModel(
    private val cashCountRepository: CashCountRepository,
    preferencesRepository: PreferencesRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    searchDebounceMs: Long = SEARCH_DEBOUNCE_MS,
) : ViewModel() {

    private val safeHandler = safeCoroutineExceptionHandler()
    private val filterFlow = MutableStateFlow(HistoryFilterState())
    private val pageLimitFlow = MutableStateFlow(PAGE_SIZE)

    private val debouncedQueryFlow: Flow<String> = filterFlow
        .map { it.searchQuery.trim().lowercase() }
        .distinctUntilChanged()
        .debounce { query -> if (query.isEmpty()) 0L else searchDebounceMs }
        .distinctUntilChanged()

    private val windowedRecordsFlow = pageLimitFlow.flatMapLatest { limit ->
        cashCountRepository.observeRecent(limit).catch { emit(emptyList()) }
    }

    /**
     * Uses SQL `SUM`/`GROUP BY` for [SummaryWindow.TODAY] (zero row deserialization) and
     * streams raw rows only for multi-day 7/30-day charts.
     */
    private val periodMetricsFlow: Flow<PeriodMetrics> = filterFlow
        .map { it.summaryWindow }
        .distinctUntilChanged()
        .flatMapLatest { window ->
            val sinceMillis = DateFormatter.startOfDaysAgo(window.daysBack)
            if (window == SummaryWindow.TODAY) {
                cashCountRepository.observeFlowSummarySince(sinceMillis).map { summary ->
                    PeriodMetrics(summary = summary, dailyFlowPoints = emptyList())
                }
            } else {
                cashCountRepository.observeSince(sinceMillis).map { records ->
                    val summary = summarizeRecords(records)
                    val points = buildDailyFlowPoints(
                        window = window,
                        records = records,
                        nowMillis = System.currentTimeMillis(),
                    )
                    PeriodMetrics(summary = summary, dailyFlowPoints = points)
                }
            }
        }
        .flowOn(defaultDispatcher)
        .catch { emit(PeriodMetrics(FlowPeriodSummary(), emptyList())) }

    private val filterAndQueryFlow = combine(filterFlow, debouncedQueryFlow) { filter, query ->
        filter to query
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        windowedRecordsFlow,
        periodMetricsFlow,
        cashCountRepository.observeCount().catch { emit(0) },
        preferencesRepository.settings,
        filterAndQueryFlow,
    ) { records, periodMetrics, totalCount, settings, (filterState, query) ->
        val currency = Currencies.INR
        val useIndianGrouping = settings.wordsLanguage.usesIndianGrouping
        val periodIn = periodMetrics.summary.cashIn
        val periodOut = periodMetrics.summary.cashOut
        val periodNet = periodMetrics.summary.net
        val periodSlips = periodMetrics.summary.slipCount

        val dayBounds = DateFormatter.computeDayBounds()
        val grouped = LinkedHashMap<String, ArrayList<HistoryItemDisplay>>(8)
        var selected: CashCountRecord? = null
        val selectedId = filterState.selectedRecordId
        val flowFilter = filterState.flowFilter

        for (rec in records) {
            if (selectedId != null && rec.id == selectedId) {
                selected = rec
            }
            if (flowFilter != null && rec.flowType != flowFilter) continue
            if (query.isNotEmpty()) {
                val matchesQuery = rec.partyName.contains(query, ignoreCase = true) ||
                    rec.remark.contains(query, ignoreCase = true) ||
                    rec.shiftTag.contains(query, ignoreCase = true) ||
                    DateFormatter.formatDate(rec.timestamp).contains(query, ignoreCase = true)
                if (!matchesQuery) continue
            }

            val dayKey = DateFormatter.formatDayHeader(rec.timestamp, dayBounds)
            val piecesFormatted = CurrencyFormatter.formatDigits(rec.totalPieces, useIndianGrouping)
            val title = rec.partyName.ifBlank {
                rec.remark.ifBlank { "Cash Tally ($piecesFormatted pcs)" }
            }
            val subtitle = if (rec.partyName.isNotBlank() && rec.remark.isNotBlank()) rec.remark else null
            grouped.getOrPut(dayKey) { ArrayList(8) }.add(
                HistoryItemDisplay(
                    record = rec,
                    formattedAmount = CurrencyFormatter.formatWhole(rec.grandTotal, currency, useIndianGrouping),
                    formattedPieces = "$piecesFormatted pcs",
                    formattedTime = DateFormatter.formatTime(rec.timestamp),
                    displayTitle = title,
                    displaySubtitle = subtitle,
                ),
            )
        }

        val dayGroups = ArrayList<HistoryDayGroup>(grouped.size)
        for ((dayLabel, items) in grouped) {
            dayGroups.add(HistoryDayGroup(dayLabel, items))
        }

        HistoryUiState(
            currency = currency,
            wordsLanguage = settings.wordsLanguage,
            filterState = filterState,
            todayCashIn = periodIn,
            todayCashOut = periodOut,
            todayNet = periodNet,
            todaySlipsCount = periodSlips,
            todayCashInFormatted = CurrencyFormatter.formatWhole(periodIn, currency, useIndianGrouping),
            todayCashOutFormatted = CurrencyFormatter.formatWhole(periodOut, currency, useIndianGrouping),
            todayNetFormatted = CurrencyFormatter.formatWhole(periodNet, currency, useIndianGrouping),
            dailyFlowPoints = periodMetrics.dailyFlowPoints,
            dayGroups = dayGroups,
            selectedRecord = selected,
            loadedCount = records.size,
            totalCount = totalCount,
        )
    }.flowOn(defaultDispatcher)
        .catch { emit(HistoryUiState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState(),
        )

    fun setSearchQuery(query: String) {
        filterFlow.update { it.copy(searchQuery = query) }
    }

    fun setFlowFilter(type: CashFlowType?) {
        filterFlow.update { it.copy(flowFilter = type) }
    }

    fun setSummaryWindow(window: SummaryWindow) {
        filterFlow.update { it.copy(summaryWindow = window) }
    }

    fun loadMore() {
        pageLimitFlow.update { it + PAGE_SIZE }
    }

    fun selectRecord(id: Long?) {
        filterFlow.update { it.copy(selectedRecordId = id) }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { cashCountRepository.delete(id) }
            if (filterFlow.value.selectedRecordId == id) {
                filterFlow.update { it.copy(selectedRecordId = null) }
            }
        }
    }

    class Factory(
        private val cashCountRepository: CashCountRepository,
        private val preferencesRepository: PreferencesRepository,
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HistoryViewModel(cashCountRepository, preferencesRepository, defaultDispatcher) as T
    }

    companion object {
        const val PAGE_SIZE = 50
        private const val SEARCH_DEBOUNCE_MS = 200L
        private const val MILLIS_PER_DAY = 86_400_000L

        private fun summarizeRecords(records: List<CashCountRecord>): FlowPeriodSummary {
            var inLong = 0L
            var outLong = 0L
            var overflow = false
            var inBig = BigInteger.ZERO
            var outBig = BigInteger.ZERO

            for (rec in records) {
                val amt = rec.cashTotal
                when (rec.flowType) {
                    CashFlowType.CASH_IN -> {
                        if (!overflow && amt.bitLength() <= 60) {
                            val v = amt.toLong()
                            if (v >= 0L && inLong <= Long.MAX_VALUE - v) {
                                inLong += v
                            } else {
                                overflow = true
                                inBig = BigInteger.valueOf(inLong).add(amt)
                                outBig = BigInteger.valueOf(outLong)
                            }
                        } else {
                            if (!overflow) {
                                overflow = true
                                inBig = BigInteger.valueOf(inLong)
                                outBig = BigInteger.valueOf(outLong)
                            }
                            inBig = inBig.add(amt)
                        }
                    }
                    CashFlowType.CASH_OUT -> {
                        if (!overflow && amt.bitLength() <= 60) {
                            val v = amt.toLong()
                            if (v >= 0L && outLong <= Long.MAX_VALUE - v) {
                                outLong += v
                            } else {
                                overflow = true
                                inBig = BigInteger.valueOf(inLong)
                                outBig = BigInteger.valueOf(outLong).add(amt)
                            }
                        } else {
                            if (!overflow) {
                                overflow = true
                                inBig = BigInteger.valueOf(inLong)
                                outBig = BigInteger.valueOf(outLong)
                            }
                            outBig = outBig.add(amt)
                        }
                    }
                    CashFlowType.COUNT_ONLY -> Unit
                }
            }
            return FlowPeriodSummary(
                cashIn = if (overflow) inBig else BigInteger.valueOf(inLong),
                cashOut = if (overflow) outBig else BigInteger.valueOf(outLong),
                slipCount = records.size,
            )
        }

        internal fun buildDailyFlowPoints(
            window: SummaryWindow,
            records: List<CashCountRecord>,
            nowMillis: Long,
        ): List<DailyFlowPoint> {
            if (window == SummaryWindow.TODAY) return emptyList()

            val bucketCount: Int
            val daysPerBucket: Int
            val isWeekdayLabel: Boolean
            when (window) {
                SummaryWindow.SEVEN_DAYS -> {
                    bucketCount = 7
                    daysPerBucket = 1
                    isWeekdayLabel = true
                }
                SummaryWindow.THIRTY_DAYS -> {
                    bucketCount = 6
                    daysPerBucket = 5
                    isWeekdayLabel = false
                }
                SummaryWindow.TODAY -> return emptyList()
            }

            val windowStart = DateFormatter.startOfDaysAgo(window.daysBack, nowMillis)
            val bucketSpanMillis = daysPerBucket * MILLIS_PER_DAY
            val inLongs = LongArray(bucketCount)
            val outLongs = LongArray(bucketCount)
            var inBigs: Array<BigInteger>? = null
            var outBigs: Array<BigInteger>? = null

            for (rec in records) {
                if (rec.timestamp < windowStart) continue
                val idx = ((rec.timestamp - windowStart) / bucketSpanMillis)
                    .toInt()
                    .coerceIn(0, bucketCount - 1)
                val amt = rec.cashTotal
                when (rec.flowType) {
                    CashFlowType.CASH_IN -> {
                        val existingBig = inBigs
                        if (existingBig == null && amt.bitLength() <= 60) {
                            val v = amt.toLong()
                            if (v >= 0L && inLongs[idx] <= Long.MAX_VALUE - v) {
                                inLongs[idx] += v
                            } else {
                                val promoted = Array(bucketCount) { i -> BigInteger.valueOf(inLongs[i]) }
                                promoted[idx] = promoted[idx].add(amt)
                                inBigs = promoted
                            }
                        } else {
                            val promoted = existingBig ?: Array(bucketCount) { i -> BigInteger.valueOf(inLongs[i]) }.also { inBigs = it }
                            promoted[idx] = promoted[idx].add(amt)
                        }
                    }
                    CashFlowType.CASH_OUT -> {
                        val existingBig = outBigs
                        if (existingBig == null && amt.bitLength() <= 60) {
                            val v = amt.toLong()
                            if (v >= 0L && outLongs[idx] <= Long.MAX_VALUE - v) {
                                outLongs[idx] += v
                            } else {
                                val promoted = Array(bucketCount) { i -> BigInteger.valueOf(outLongs[i]) }
                                promoted[idx] = promoted[idx].add(amt)
                                outBigs = promoted
                            }
                        } else {
                            val promoted = existingBig ?: Array(bucketCount) { i -> BigInteger.valueOf(outLongs[i]) }.also { outBigs = it }
                            promoted[idx] = promoted[idx].add(amt)
                        }
                    }
                    CashFlowType.COUNT_ONLY -> Unit
                }
            }

            val cal = Calendar.getInstance()
            val result = ArrayList<DailyFlowPoint>(bucketCount)
            for (idx in 0 until bucketCount) {
                cal.timeInMillis = windowStart
                cal.add(Calendar.DAY_OF_YEAR, idx * daysPerBucket)
                val label = if (isWeekdayLabel) {
                    DateFormatter.formatShortWeekday(cal.timeInMillis)
                } else {
                    DateFormatter.formatDayMonthShort(cal.timeInMillis)
                }
                result.add(
                    DailyFlowPoint(
                        label = label,
                        cashIn = inBigs?.get(idx) ?: BigInteger.valueOf(inLongs[idx]),
                        cashOut = outBigs?.get(idx) ?: BigInteger.valueOf(outLongs[idx]),
                    ),
                )
            }
            return result
        }
    }
}
