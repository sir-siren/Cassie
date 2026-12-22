/**
 * State holder for the business calculator and calculation history.
 *
 * Evaluates decimal-exact expressions via [CalculatorEngine], registers a weak
 * emergency supplier with [EmergencyDraftStore], and forwards rounded totals to
 * the Counter target when requested.
 *
 * @module feature/calculator/CalculatorViewModel
 * @fileoverview Manage calculator math and history state
 * @version 3.3.0
 * @since 1.0.0
 * @license MIT
 */
package com.cashcounter.ledger.feature.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.safety.EmergencyDraftStore
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import java.lang.ref.WeakReference
import com.cashcounter.ledger.domain.calculator.math.CalculatorEngine
import com.cashcounter.ledger.domain.calculator.repository.CalculatorHistoryRepository
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

class CalculatorViewModel(
    private val historyRepository: CalculatorHistoryRepository,
    preferencesRepository: PreferencesRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val safeHandler = safeCoroutineExceptionHandler { err ->
        FailsafeEventBus.reportThrowable("Calculator action paused", err)
    }
    private val draftFlow = MutableStateFlow(CalculatorDraft())
    private var saveJob: Job? = null

    init {
        val calcDraftRef = WeakReference(draftFlow)
        EmergencyDraftStore.registerCalculatorSupplier {
            calcDraftRef.get()?.value?.expression
        }
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            val recoveredExpr = runCatching { EmergencyDraftStore.consumeCalculatorExpression() }.getOrNull()
            if (!recoveredExpr.isNullOrBlank()) {
                draftFlow.update { current ->
                    if (current.expression.isNotEmpty()) current else current.copy(expression = recoveredExpr)
                }
            }
        }
    }

    val uiState: StateFlow<CalculatorUiState> = combine(
        preferencesRepository.settings,
        historyRepository.observeRecent(limit = 50).catch { emit(emptyList()) },
        draftFlow,
    ) { settings, history, draft ->
        val evalInput = stripTrailingOperators(draft.expression)
        val eval = if (evalInput.isEmpty()) {
            CalculatorEngine.EvalResult.Empty
        } else {
            CalculatorEngine.evaluate(evalInput)
        }

        val numericValue = (eval as? CalculatorEngine.EvalResult.Value)?.number
        val useIndianGrouping = settings.effectiveUseIndianGrouping
        val formattedResult = when {
            draft.errorText != null -> draft.errorText
            numericValue != null -> CalculatorEngine.formatResult(numericValue, useIndianGrouping = useIndianGrouping)
            draft.expression.isEmpty() -> "0"
            else -> ""
        }

        val hasOperator = draft.expression.any { it in OPERATORS || it == '%' }
        val livePreview = if (!draft.justEvaluated && hasOperator && numericValue != null) {
            "= $formattedResult"
        } else {
            ""
        }

        CalculatorUiState(
            settings = settings,
            expression = draft.expression,
            lastEvaluatedExpression = draft.lastEvaluatedExpression,
            livePreview = livePreview,
            displayResult = if (draft.justEvaluated && formattedResult.isNotEmpty()) {
                formattedResult
            } else if (draft.expression.isEmpty()) {
                "0"
            } else {
                draft.expression
            },
            numericValue = numericValue,
            errorText = draft.errorText,
            history = history,
        )
    }
        .flowOn(defaultDispatcher)
        .catch { emit(CalculatorUiState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CalculatorUiState(),
        )

    fun loadAmountFromCounter(amount: java.math.BigInteger) {
        draftFlow.value = CalculatorDraft(
            expression = amount.abs().toString(),
            lastEvaluatedExpression = "From Counter",
            justEvaluated = true,
            errorText = null,
        )
    }

    fun onDigit(digit: String) {
        draftFlow.update { draft ->
            if (draft.expression.length >= MAX_EXPR_LENGTH && !draft.justEvaluated) return@update draft
            val base = if (draft.justEvaluated || draft.errorText != null) "" else draft.expression
            val next = if (base == "0" && digit != ".") {
                if (digit == "00") "0" else digit
            } else if (base.isEmpty() && digit == "00") {
                "0"
            } else {
                base + digit
            }
            draft.copy(
                expression = next,
                lastEvaluatedExpression = if (draft.justEvaluated) "" else draft.lastEvaluatedExpression,
                justEvaluated = false,
                errorText = null,
            )
        }
    }

    fun onDecimal() {
        draftFlow.update { draft ->
            val base = if (draft.justEvaluated || draft.errorText != null) "" else draft.expression
            val currentSegment = lastNumberSegment(base)
            if (currentSegment.contains('.')) return@update draft
            val next = if (currentSegment.isEmpty() || base.endsWith('%')) {
                base + "0."
            } else {
                base + "."
            }
            draft.copy(
                expression = next,
                justEvaluated = false,
                errorText = null,
            )
        }
    }

    fun onOperator(op: Char) {
        draftFlow.update { draft ->
            val base = if (draft.errorText != null) "" else draft.expression
            if (base.isEmpty()) {
                if (op == '−') {
                    return@update draft.copy(expression = "−", justEvaluated = false, errorText = null)
                }
                return@update draft
            }
            if (base == "−") return@update draft
            val last = base.last()
            val next = if (last in OPERATORS) {
                base.dropLast(1) + op
            } else {
                base + op
            }
            draft.copy(
                expression = next,
                justEvaluated = false,
                errorText = null,
            )
        }
    }

    fun onPercent() {
        draftFlow.update { draft ->
            if (draft.expression.isEmpty() || draft.errorText != null) return@update draft
            val last = draft.expression.last()
            if (last in OPERATORS || last == '%' || last == '.') return@update draft
            draft.copy(
                expression = draft.expression + "%",
                justEvaluated = false,
                errorText = null,
            )
        }
    }

    private fun currentNumericValue(): BigDecimal? {
        val evalInput = stripTrailingOperators(draftFlow.value.expression)
        if (evalInput.isEmpty()) return null
        return (CalculatorEngine.evaluate(evalInput) as? CalculatorEngine.EvalResult.Value)?.number
    }

    fun onQuickAddGst(gstPercent: Int = uiState.value.settings.defaultGstPercent) {
        val currentVal = currentNumericValue() ?: return
        val basePlain = CalculatorEngine.formatPlainForReuse(currentVal)
        val gstExpr = "$basePlain+$gstPercent%"
        draftFlow.value = CalculatorDraft(
            expression = gstExpr,
            justEvaluated = false,
            errorText = null,
        )
        onEquals()
    }

    private fun saveHistory(record: CalculationRecord) {
        if (saveJob?.isActive == true) return
        val job = viewModelScope.launch(safeHandler) {
            runSuspendCatching { historyRepository.save(record) }
        }
        saveJob = job
        job.invokeOnCompletion { if (saveJob === job) saveJob = null }
    }

    fun onReverseGst(gstPercent: Int = uiState.value.settings.defaultGstPercent) {
        val gross = currentNumericValue() ?: return
        val result = CalculatorEngine.computeReverseGst(gross, gstPercent) ?: return
        val settings = uiState.value.settings
        val useIndian = settings.effectiveUseIndianGrouping
        val currencySymbol = settings.currency.symbol
        val formattedBase = CalculatorEngine.formatResult(result.baseAmount, useIndian)
        val formattedTax = CalculatorEngine.formatResult(result.taxAmount, useIndian)
        val formattedGross = CalculatorEngine.formatResult(gross, useIndian)
        val plainBase = CalculatorEngine.formatPlainForReuse(result.baseAmount)
        val label = "$formattedGross − $gstPercent% GST (Tax $currencySymbol$formattedTax)"

        draftFlow.value = CalculatorDraft(
            expression = plainBase,
            lastEvaluatedExpression = label,
            justEvaluated = true,
            errorText = null,
        )
        saveHistory(
            CalculationRecord(
                expression = label,
                result = formattedBase,
                timestamp = System.currentTimeMillis(),
            ),
        )
    }

    fun onQuickDiscount(discountPercent: Int = 10) {
        val currentVal = currentNumericValue() ?: return
        val discounted = CalculatorEngine.computeDiscount(currentVal, discountPercent)
        val useIndian = uiState.value.settings.effectiveUseIndianGrouping
        val formattedOrig = CalculatorEngine.formatResult(currentVal, useIndian)
        val formattedAfter = CalculatorEngine.formatResult(discounted, useIndian)
        val plain = CalculatorEngine.formatPlainForReuse(discounted)
        val label = "$formattedOrig − $discountPercent% Disc"

        draftFlow.value = CalculatorDraft(
            expression = plain,
            lastEvaluatedExpression = "$label =",
            justEvaluated = true,
            errorText = null,
        )
        saveHistory(
            CalculationRecord(
                expression = label,
                result = formattedAfter,
                timestamp = System.currentTimeMillis(),
            ),
        )
    }

    fun applyMarginValue(value: BigDecimal, label: String) {
        val useIndian = uiState.value.settings.effectiveUseIndianGrouping
        val plain = CalculatorEngine.formatPlainForReuse(value)
        val formatted = CalculatorEngine.formatResult(value, useIndian)
        draftFlow.value = CalculatorDraft(
            expression = plain,
            lastEvaluatedExpression = label,
            justEvaluated = true,
            errorText = null,
        )
        saveHistory(
            CalculationRecord(
                expression = label,
                result = formatted,
                timestamp = System.currentTimeMillis(),
            ),
        )
    }

    fun onQuickRoundWhole() {
        val currentVal = currentNumericValue() ?: return
        val rounded = currentVal.setScale(0, RoundingMode.HALF_UP)
        val plain = CalculatorEngine.formatPlainForReuse(rounded)
        draftFlow.value = CalculatorDraft(
            expression = plain,
            lastEvaluatedExpression = "Rounded ${uiState.value.settings.currency.symbol}",
            justEvaluated = true,
            errorText = null,
        )
    }

    fun onBackspace() {
        draftFlow.update { draft ->
            if (draft.errorText != null || draft.justEvaluated) {
                return@update CalculatorDraft()
            }
            if (draft.expression.isEmpty()) return@update draft
            draft.copy(expression = draft.expression.dropLast(1))
        }
    }

    fun onClearAll() {
        draftFlow.value = CalculatorDraft()
    }

    fun wipeAllState() {
        draftFlow.value = CalculatorDraft()
    }

    fun onEquals() {
        val current = draftFlow.value
        val raw = current.expression.trim()
        if (raw.isEmpty()) return

        val evalInput = stripTrailingOperators(raw)
        if (evalInput.isEmpty()) return

        when (val result = CalculatorEngine.evaluate(evalInput)) {
            is CalculatorEngine.EvalResult.Value -> {
                val plain = CalculatorEngine.formatPlainForReuse(result.number)
                val useIndianGrouping = uiState.value.settings.effectiveUseIndianGrouping
                val formatted = CalculatorEngine.formatResult(result.number, useIndianGrouping = useIndianGrouping)
                val hadCalculation = evalInput.any { it in OPERATORS || it == '%' }

                draftFlow.value = CalculatorDraft(
                    expression = plain,
                    lastEvaluatedExpression = if (hadCalculation) "$evalInput =" else "",
                    justEvaluated = true,
                    errorText = null,
                )

                if (hadCalculation) {
                    saveHistory(
                        CalculationRecord(
                            expression = evalInput,
                            result = formatted,
                            timestamp = System.currentTimeMillis(),
                        ),
                    )
                }
            }
            CalculatorEngine.EvalResult.Error -> {
                draftFlow.update {
                    it.copy(
                        errorText = "Cannot divide by 0",
                        justEvaluated = false,
                    )
                }
            }
            CalculatorEngine.EvalResult.Empty -> Unit
        }
    }

    fun reuseHistoryItem(record: CalculationRecord) {
        val cleaned = record.result.replace(",", "")
        draftFlow.value = CalculatorDraft(
            expression = cleaned,
            lastEvaluatedExpression = "${record.expression} =",
            justEvaluated = true,
            errorText = null,
        )
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { historyRepository.delete(id) }
                .onFailure { err ->
                    FailsafeEventBus.reportThrowable("Could not delete calculation", err)
                }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { historyRepository.clearAll() }
                .onFailure { err ->
                    FailsafeEventBus.reportThrowable("Could not clear calculator history", err)
                }
        }
    }

    suspend fun getAllHistoryForPdf(): List<CalculationRecord> =
        runSuspendCatching { historyRepository.getAllSnapshot() }.getOrDefault(emptyList())

    private fun stripTrailingOperators(expr: String): String {
        var end = expr.length
        while (end > 0 && (expr[end - 1] in OPERATORS || expr[end - 1] == '.')) {
            end--
        }
        return expr.substring(0, end)
    }

    private fun lastNumberSegment(expr: String): String {
        var idx = expr.length - 1
        while (idx >= 0 && expr[idx] !in OPERATORS) {
            idx--
        }
        return expr.substring(idx + 1)
    }

    class Factory(
        private val historyRepository: CalculatorHistoryRepository,
        private val preferencesRepository: PreferencesRepository,
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CalculatorViewModel(
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                defaultDispatcher = defaultDispatcher,
            ) as T
    }

    companion object {
        private const val MAX_EXPR_LENGTH = 48
        private val OPERATORS = charArrayOf('+', '−', '-', '×', '*', '÷', '/')
    }
}
