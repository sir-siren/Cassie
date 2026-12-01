package com.cashcounter.ledger.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigInteger

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val cashCountRepository: CashCountRepository,
    preferencesRepository: PreferencesRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val filterFlow = MutableStateFlow(HistoryFilterState())
    private val pageLimitFlow = MutableStateFlow(PAGE_SIZE)

    private val windowedRecordsFlow = pageLimitFlow.flatMapLatest { limit ->
        cashCountRepository.observeRecent(limit)
    }

    private val summaryRecordsFlow = filterFlow
        .map { it.summaryWindow }
        .distinctUntilChanged()
        .flatMapLatest { window ->
            cashCountRepository.observeSince(DateFormatter.startOfDaysAgo(window.daysBack))
        }

    val uiState: StateFlow<HistoryUiState> = combine(
        windowedRecordsFlow,
        summaryRecordsFlow,
        cashCountRepository.observeCount(),
        preferencesRepository.settings,
        filterFlow,
    ) { records, summaryRecords, totalCount, settings, filterState ->
        val currency = Currencies.INR
        var periodIn = BigInteger.ZERO
        var periodOut = BigInteger.ZERO
        val periodSlips = summaryRecords.size

        summaryRecords.forEach { rec ->
            when (rec.flowType) {
                CashFlowType.CASH_IN -> periodIn = periodIn.add(rec.cashTotal)
                CashFlowType.CASH_OUT -> periodOut = periodOut.add(rec.cashTotal)
                CashFlowType.COUNT_ONLY -> Unit
            }
        }

        val query = filterState.searchQuery.trim().lowercase()
        val filtered = records.filter { rec ->
            val matchesFlow = filterState.flowFilter == null || rec.flowType == filterState.flowFilter
            val matchesQuery = query.isEmpty() ||
                rec.partyName.lowercase().contains(query) ||
                rec.remark.lowercase().contains(query) ||
                rec.shiftTag.lowercase().contains(query) ||
                DateFormatter.formatDate(rec.timestamp).lowercase().contains(query)
            matchesFlow && matchesQuery
        }

        val grouped = LinkedHashMap<String, MutableList<HistoryItemDisplay>>()
        filtered.forEach { rec ->
            val dayKey = DateFormatter.formatDayHeader(rec.timestamp)
            val title = rec.partyName.ifBlank {
                rec.remark.ifBlank { "Cash Tally (${CurrencyFormatter.formatDigits(rec.totalPieces, true)} pcs)" }
            }
            val subtitle = if (rec.partyName.isNotBlank() && rec.remark.isNotBlank()) rec.remark else null
            grouped.getOrPut(dayKey) { mutableListOf() }.add(
                HistoryItemDisplay(
                    record = rec,
                    formattedAmount = CurrencyFormatter.formatWhole(rec.grandTotal, currency),
                    formattedTime = DateFormatter.formatTime(rec.timestamp),
                    displayTitle = title,
                    displaySubtitle = subtitle,
                ),
            )
        }
        val dayGroups = grouped.entries.map { HistoryDayGroup(it.key, it.value) }
        val selected = filterState.selectedRecordId?.let { id ->
            records.firstOrNull { it.id == id }
        }
        val periodNet = periodIn.subtract(periodOut)

        HistoryUiState(
            currency = currency,
            wordsLanguage = settings.wordsLanguage,
            filterState = filterState,
            todayCashIn = periodIn,
            todayCashOut = periodOut,
            todayNet = periodNet,
            todaySlipsCount = periodSlips,
            todayCashInFormatted = CurrencyFormatter.formatWhole(periodIn, currency),
            todayCashOutFormatted = CurrencyFormatter.formatWhole(periodOut, currency),
            todayNetFormatted = CurrencyFormatter.formatWhole(periodNet, currency),
            dayGroups = dayGroups,
            selectedRecord = selected,
            loadedCount = records.size,
            totalCount = totalCount,
        )
    }.flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(30_000L),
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
        viewModelScope.launch {
            cashCountRepository.delete(id)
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
    }
}
