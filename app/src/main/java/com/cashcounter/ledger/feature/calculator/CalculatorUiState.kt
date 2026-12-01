package com.cashcounter.ledger.feature.calculator

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.UserSettings
import java.math.BigDecimal

@Immutable
data class CalculatorDraft(
    val expression: String = "",
    val lastEvaluatedExpression: String = "",
    val justEvaluated: Boolean = false,
    val errorText: String? = null,
)

@Immutable
data class CalculatorUiState(
    val settings: UserSettings = UserSettings(),
    val expression: String = "",
    val lastEvaluatedExpression: String = "",
    val livePreview: String = "",
    val displayResult: String = "0",
    val numericValue: BigDecimal? = null,
    val errorText: String? = null,
    val history: List<CalculationRecord> = emptyList(),
)
