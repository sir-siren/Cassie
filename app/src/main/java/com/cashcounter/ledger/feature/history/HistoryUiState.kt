package com.cashcounter.ledger.feature.history

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.WordsLanguage
import java.math.BigInteger

enum class SummaryWindow(val label: String, val bannerTitle: String, val daysBack: Int) {
    TODAY("Today", "TODAY'S NET FLOW", 0),
    SEVEN_DAYS("7 Days", "7-DAY NET FLOW", 6),
    THIRTY_DAYS("30 Days", "30-DAY NET FLOW", 29),
}

@Immutable
data class DailyFlowPoint(
    val label: String,
    val cashIn: BigInteger,
    val cashOut: BigInteger,
)

@Immutable
data class HistoryItemDisplay(
    val record: CashCountRecord,
    val formattedAmount: String,
    val formattedPieces: String,
    val formattedTime: String,
    val displayTitle: String,
    val displaySubtitle: String?,
)

@Immutable
data class HistoryDayGroup(
    val dayLabel: String,
    val items: List<HistoryItemDisplay>,
)

@Immutable
data class HistoryFilterState(
    val searchQuery: String = "",
    val flowFilter: CashFlowType? = null,
    val summaryWindow: SummaryWindow = SummaryWindow.TODAY,
    val selectedRecordId: Long? = null,
)

@Immutable
data class HistoryUiState(
    val currency: CurrencyConfig = Currencies.INR,
    val wordsLanguage: WordsLanguage = WordsLanguage.EN_IN,
    val filterState: HistoryFilterState = HistoryFilterState(),
    val todayCashIn: BigInteger = BigInteger.ZERO,
    val todayCashOut: BigInteger = BigInteger.ZERO,
    val todayNet: BigInteger = BigInteger.ZERO,
    val todaySlipsCount: Int = 0,
    val todayCashInFormatted: String = "₹0",
    val todayCashOutFormatted: String = "₹0",
    val todayNetFormatted: String = "₹0",
    val dailyFlowPoints: List<DailyFlowPoint> = emptyList(),
    val dayGroups: List<HistoryDayGroup> = emptyList(),
    val selectedRecord: CashCountRecord? = null,
    val loadedCount: Int = 0,
    val totalCount: Int = 0,
) {
    val hasMore: Boolean get() = loadedCount < totalCount
}
