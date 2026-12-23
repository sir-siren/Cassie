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
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.history.AnalyticsRange
import com.cashcounter.ledger.domain.history.HistoryAnalyticsEngine
import com.cashcounter.ledger.domain.history.HistoryAnalyticsSnapshot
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
import java.util.Calendar

private data class PeriodMetrics(
    val summary: FlowPeriodSummary,
    val dailyFlowPoints: List<DailyFlowPoint>,
    val analytics: HistoryAnalyticsSnapshot,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HistoryViewModel(
    private val cashCountRepository: CashCountRepository,
    preferencesRepository: PreferencesRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    searchDebounceMs: Long = SEARCH_DEBOUNCE_MS,
) : ViewModel() {

    private val safeHandler = safeCoroutineExceptionHandler { err ->
        FailsafeEventBus.reportThrowable("History action paused", err)
    }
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

    private val periodMetricsFlow: Flow<PeriodMetrics> = filterFlow
        .map { it.summaryWindow to it.viewMode }
        .distinctUntilChanged()
        .flatMapLatest { (window, viewMode) ->
            val nowMillis = System.currentTimeMillis()
            val sinceMillis = windowStartMillis(window, nowMillis)
            if (window == SummaryWindow.TODAY && viewMode == HistoryViewMode.LEDGER) {
                cashCountRepository.observeFlowSummarySince(sinceMillis).map { summary ->
                    PeriodMetrics(
                        summary = summary,
                        dailyFlowPoints = emptyList(),
                        analytics = HistoryAnalyticsSnapshot(
                            totalCashIn = summary.cashIn,
                            totalCashOut = summary.cashOut,
                            totalUpi = summary.upiTotal,
                            totalCard = summary.cardTotal,
                            totalBank = summary.bankTotal,
                            slipCount = summary.slipCount,
                        ),
                    )
                }
            } else {
                cashCountRepository.observeSince(sinceMillis).map { records ->
                    val analytics = HistoryAnalyticsEngine.analyzeForRange(
                        range = window.toAnalyticsRange(),
                        records = records,
                        nowMillis = nowMillis,
                    )
                    val summary = FlowPeriodSummary(
                        cashIn = analytics.totalCashIn,
                        cashOut = analytics.totalCashOut,
                        slipCount = analytics.slipCount,
                        upiTotal = analytics.totalUpi,
                        cardTotal = analytics.totalCard,
                        bankTotal = analytics.totalBank,
                    )
                    val points = analytics.trendBuckets.map { bucket ->
                        DailyFlowPoint(
                            label = bucket.label,
                            cashIn = bucket.cashIn,
                            cashOut = bucket.cashOut,
                        )
                    }
                    PeriodMetrics(summary = summary, dailyFlowPoints = points, analytics = analytics)
                }
            }
        }
        .flowOn(defaultDispatcher)
        .catch { emit(PeriodMetrics(FlowPeriodSummary(), emptyList(), HistoryAnalyticsSnapshot())) }

    private val ledgerTodaySummaryFlow: Flow<FlowPeriodSummary> = cashCountRepository
        .observeFlowSummarySince(windowStartMillis(SummaryWindow.TODAY, System.currentTimeMillis()))
        .catch { emit(FlowPeriodSummary()) }

    private val combinedMetricsFlow = combine(periodMetricsFlow, ledgerTodaySummaryFlow) { period, today ->
        period to today
    }

    private val filterAndQueryFlow = combine(filterFlow, debouncedQueryFlow) { filter, query ->
        filter to query
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        windowedRecordsFlow,
        combinedMetricsFlow,
        cashCountRepository.observeCount().catch { emit(0) },
        preferencesRepository.settings,
        filterAndQueryFlow,
    ) { records, (periodMetrics, ledgerToday), totalCount, settings, (filterState, query) ->
        val currency = settings.currency
        val useIndianGrouping = settings.effectiveUseIndianGrouping
        val periodIn = periodMetrics.summary.cashIn
        val periodOut = periodMetrics.summary.cashOut
        val periodNet = periodMetrics.summary.net
        val periodSlips = periodMetrics.summary.slipCount
        val periodDigital = periodMetrics.summary.digitalTotal
        val ledgerTodayDigital = ledgerToday.digitalTotal

        val dayBounds = DateFormatter.computeDayBounds()
        val grouped = LinkedHashMap<String, ArrayList<HistoryItemDisplay>>(8)
        var selected: CashCountRecord? = null
        var compareBase: CashCountRecord? = null
        var compareTarget: CashCountRecord? = null
        val selectedId = filterState.selectedRecordId
        val compareBaseId = filterState.compareBaseRecordId
        val compareTargetId = filterState.compareTargetRecordId
        val flowFilter = filterState.flowFilter

        for (rec in records) {
            if (selectedId != null && rec.id == selectedId) selected = rec
            if (compareBaseId != null && rec.id == compareBaseId) compareBase = rec
            if (compareTargetId != null && rec.id == compareTargetId) compareTarget = rec

            if (flowFilter != null && rec.flowType != flowFilter) continue
            if (query.isNotEmpty()) {
                val matchesQuery = rec.partyName.contains(query, ignoreCase = true) ||
                    rec.remark.contains(query, ignoreCase = true) ||
                    rec.shiftTag.contains(query, ignoreCase = true) ||
                    rec.drawerName.contains(query, ignoreCase = true) ||
                    DateFormatter.formatDate(rec.timestamp).contains(query, ignoreCase = true)
                if (!matchesQuery) continue
            }

            val recCurrency = Currencies.byCode(rec.currencyCode)
            val recIndianGrouping = recCurrency.useIndianGrouping && settings.wordsLanguage.usesIndianGrouping
            val dayKey = DateFormatter.formatDayHeader(rec.timestamp, dayBounds)
            val piecesFormatted = CurrencyFormatter.formatDigits(rec.totalPieces, recIndianGrouping)
            val title = rec.partyName.ifBlank {
                rec.remark.ifBlank { "Cash Tally ($piecesFormatted pcs)" }
            }
            val subtitle = when {
                rec.partyName.isNotBlank() && rec.remark.isNotBlank() -> rec.remark
                rec.hasDigitalSettlement -> "Digital +${CurrencyFormatter.formatWhole(rec.digitalTotal, recCurrency, recIndianGrouping)}"
                else -> null
            }
            val recStatus = rec.varianceStatus()
            val recVarianceMinor = rec.varianceMinor()
            val recBadge = when (recStatus) {
                TillVarianceStatus.EXACT_MATCH -> "Match"
                TillVarianceStatus.EXCESS -> "Excess +${CurrencyFormatter.formatMinorUnits(recVarianceMinor ?: java.math.BigInteger.ZERO, recCurrency, recIndianGrouping)}"
                TillVarianceStatus.SHORTAGE -> "Shortage −${CurrencyFormatter.formatMinorUnits((recVarianceMinor ?: java.math.BigInteger.ZERO).abs(), recCurrency, recIndianGrouping)}"
                TillVarianceStatus.NONE -> null
            }
            grouped.getOrPut(dayKey) { ArrayList(8) }.add(
                HistoryItemDisplay(
                    record = rec,
                    formattedAmount = CurrencyFormatter.formatMinorUnits(rec.exactGrandTotalMinor(), recCurrency, recIndianGrouping),
                    formattedPieces = "$piecesFormatted pcs",
                    formattedTime = DateFormatter.formatTime(rec.timestamp),
                    displayTitle = title,
                    displaySubtitle = subtitle,
                    reconciliationBadge = recBadge,
                    reconciliationStatus = recStatus,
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
            shopName = settings.shopName,
            filterState = filterState,
            todayCashIn = periodIn,
            todayCashOut = periodOut,
            todayNet = periodNet,
            todaySlipsCount = periodSlips,
            todayCashInFormatted = CurrencyFormatter.formatWhole(periodIn, currency, useIndianGrouping),
            todayCashOutFormatted = CurrencyFormatter.formatWhole(periodOut, currency, useIndianGrouping),
            todayNetFormatted = CurrencyFormatter.formatWhole(periodNet, currency, useIndianGrouping),
            ledgerTodaySlipsCount = ledgerToday.slipCount,
            ledgerTodayCashInFormatted = CurrencyFormatter.formatWhole(ledgerToday.cashIn, currency, useIndianGrouping),
            ledgerTodayCashOutFormatted = CurrencyFormatter.formatWhole(ledgerToday.cashOut, currency, useIndianGrouping),
            ledgerTodayNetFormatted = CurrencyFormatter.formatWhole(ledgerToday.net, currency, useIndianGrouping),
            ledgerTodayDigitalFormatted = CurrencyFormatter.formatWhole(ledgerTodayDigital, currency, useIndianGrouping),
            hasLedgerTodayDigital = ledgerTodayDigital.signum() > 0,
            periodDigitalFormatted = CurrencyFormatter.formatWhole(periodDigital, currency, useIndianGrouping),
            hasPeriodDigital = periodDigital.signum() > 0,
            dailyFlowPoints = periodMetrics.dailyFlowPoints,
            analytics = periodMetrics.analytics,
            dayGroups = dayGroups,
            selectedRecord = selected,
            compareBaseRecord = compareBase,
            compareTargetRecord = compareTarget,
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

    fun setViewMode(mode: HistoryViewMode) {
        filterFlow.update { it.copy(viewMode = mode) }
    }

    fun loadMore() {
        pageLimitFlow.update { it + PAGE_SIZE }
    }

    fun selectRecord(id: Long?) {
        val current = filterFlow.value
        if (current.compareBaseRecordId != null && id != null && id != current.compareBaseRecordId) {
            filterFlow.update { it.copy(compareTargetRecordId = id, selectedRecordId = null) }
        } else {
            filterFlow.update { it.copy(selectedRecordId = id) }
        }
    }

    fun startCompare(baseRecordId: Long) {
        filterFlow.update {
            it.copy(
                selectedRecordId = null,
                compareBaseRecordId = baseRecordId,
                compareTargetRecordId = null,
            )
        }
    }

    fun clearCompare() {
        filterFlow.update {
            it.copy(compareBaseRecordId = null, compareTargetRecordId = null)
        }
    }

    fun wipeAllState() {
        filterFlow.value = HistoryFilterState()
        pageLimitFlow.value = PAGE_SIZE
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { cashCountRepository.delete(id) }
                .onFailure { err ->
                    FailsafeEventBus.reportThrowable("Could not delete cash slip", err)
                    return@launch
                }
            filterFlow.update { state ->
                state.copy(
                    selectedRecordId = if (state.selectedRecordId == id) null else state.selectedRecordId,
                    compareBaseRecordId = if (state.compareBaseRecordId == id) null else state.compareBaseRecordId,
                    compareTargetRecordId = if (state.compareTargetRecordId == id) null else state.compareTargetRecordId,
                )
            }
        }
    }

    suspend fun getPeriodRecordsForAuditPdf(): Pair<String, List<CashCountRecord>> {
        val current = filterFlow.value
        val window = if (current.viewMode == HistoryViewMode.LEDGER) SummaryWindow.TODAY else current.summaryWindow
        val sinceMillis = windowStartMillis(window, System.currentTimeMillis())
        val all = runSuspendCatching { cashCountRepository.getAllSnapshot() }.getOrDefault(emptyList())
        val filtered = if (sinceMillis <= 0L) all else all.filter { it.timestamp >= sinceMillis }
        return window.label to filtered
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

        internal fun windowStartMillis(window: SummaryWindow, nowMillis: Long): Long = when (window) {
            SummaryWindow.TODAY -> DateFormatter.startOfDaysAgo(0, nowMillis)
            SummaryWindow.SEVEN_DAYS -> DateFormatter.startOfDaysAgo(6, nowMillis)
            SummaryWindow.THIRTY_DAYS -> DateFormatter.startOfDaysAgo(29, nowMillis)
            SummaryWindow.THIS_MONTH -> Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            SummaryWindow.ALL_TIME -> 0L
        }

        internal fun SummaryWindow.toAnalyticsRange(): AnalyticsRange = when (this) {
            SummaryWindow.TODAY -> AnalyticsRange.TODAY
            SummaryWindow.SEVEN_DAYS -> AnalyticsRange.SEVEN_DAYS
            SummaryWindow.THIRTY_DAYS -> AnalyticsRange.THIRTY_DAYS
            SummaryWindow.THIS_MONTH -> AnalyticsRange.THIS_MONTH
            SummaryWindow.ALL_TIME -> AnalyticsRange.ALL_TIME
        }

        internal fun buildDailyFlowPoints(
            window: SummaryWindow,
            records: List<CashCountRecord>,
            nowMillis: Long,
        ): List<DailyFlowPoint> {
            val snapshot = HistoryAnalyticsEngine.analyzeForRange(
                range = window.toAnalyticsRange(),
                records = records,
                nowMillis = nowMillis,
            )
            return snapshot.trendBuckets.map { bucket ->
                DailyFlowPoint(
                    label = bucket.label,
                    cashIn = bucket.cashIn,
                    cashOut = bucket.cashOut,
                )
            }
        }
    }
}
