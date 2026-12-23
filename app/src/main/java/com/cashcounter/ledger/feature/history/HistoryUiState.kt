package com.cashcounter.ledger.feature.history

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.history.HistoryAnalyticsSnapshot
import java.math.BigInteger

enum class SummaryWindow(val label: String, val bannerTitle: String, val daysBack: Int) {
    TODAY("Today", "TODAY'S NET FLOW", 0),
    SEVEN_DAYS("7 Days", "7-DAY NET FLOW", 6),
    THIRTY_DAYS("30 Days", "30-DAY NET FLOW", 29),
    THIS_MONTH("Month", "THIS MONTH NET FLOW", -1),
    ALL_TIME("All Time", "ALL-TIME NET FLOW", -2),
}

enum class HistoryViewMode(val label: String) {
    LEDGER("Ledger"),
    ANALYTICS("Analytics"),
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
    val reconciliationBadge: String? = null,
    val reconciliationStatus: TillVarianceStatus = TillVarianceStatus.NONE,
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
    val viewMode: HistoryViewMode = HistoryViewMode.LEDGER,
    val selectedRecordId: Long? = null,
    val compareBaseRecordId: Long? = null,
    val compareTargetRecordId: Long? = null,
)

@Immutable
data class HistoryUiState(
    val currency: CurrencyConfig = Currencies.INR,
    val wordsLanguage: WordsLanguage = WordsLanguage.EN_IN,
    val shopName: String = "",
    val filterState: HistoryFilterState = HistoryFilterState(),
    val todayCashIn: BigInteger = BigInteger.ZERO,
    val todayCashOut: BigInteger = BigInteger.ZERO,
    val todayNet: BigInteger = BigInteger.ZERO,
    val todaySlipsCount: Int = 0,
    val todayCashInFormatted: String = "₹0",
    val todayCashOutFormatted: String = "₹0",
    val todayNetFormatted: String = "₹0",
    val ledgerTodaySlipsCount: Int = 0,
    val ledgerTodayCashInFormatted: String = "₹0",
    val ledgerTodayCashOutFormatted: String = "₹0",
    val ledgerTodayNetFormatted: String = "₹0",
    val ledgerTodayDigitalFormatted: String = "₹0",
    val hasLedgerTodayDigital: Boolean = false,
    val periodDigitalFormatted: String = "₹0",
    val hasPeriodDigital: Boolean = false,
    val dailyFlowPoints: List<DailyFlowPoint> = emptyList(),
    val analytics: HistoryAnalyticsSnapshot = HistoryAnalyticsSnapshot(),
    val dayGroups: List<HistoryDayGroup> = emptyList(),
    val selectedRecord: CashCountRecord? = null,
    val compareBaseRecord: CashCountRecord? = null,
    val compareTargetRecord: CashCountRecord? = null,
    val loadedCount: Int = 0,
    val totalCount: Int = 0,
) {
    val hasMore: Boolean get() = loadedCount < totalCount
    val isComparing: Boolean get() = compareBaseRecord != null
}
