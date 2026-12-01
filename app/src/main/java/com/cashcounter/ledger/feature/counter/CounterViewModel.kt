package com.cashcounter.ledger.feature.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashDrawerProfile
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DenominationSpec
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigInteger

@OptIn(FlowPreview::class)
class CashCounterViewModel(
    private val cashCountRepository: CashCountRepository,
    private val preferencesRepository: PreferencesRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val draftFlow = MutableStateFlow(CashCounterDraft())

    // Reuses unchanged DenominationRowState objects across keystrokes so Compose skips
    // recomposing sibling denomination rows (guarded sequentially inside combine on defaultDispatcher).
    private val rowCache = HashMap<String, DenominationRowState>(Currencies.INR.denominations.size)

    val uiState: StateFlow<CashCounterUiState> = combine(
        preferencesRepository.settings,
        draftFlow,
    ) { settings, draft ->
        val currency = Currencies.INR

        var notesTotal = BigInteger.ZERO
        var notesPieces = BigInteger.ZERO
        val noteRows = ArrayList<DenominationRowState>(currency.notes.size)
        for (spec in currency.notes) {
            val qty = draft.counts[spec.id] ?: BigInteger.ZERO
            val row = buildOrReuseRow(spec, qty)
            if (qty.signum() > 0) {
                notesTotal = notesTotal.add(row.subtotal)
                notesPieces = notesPieces.add(qty)
            }
            noteRows.add(row)
        }

        var coinsTotal = BigInteger.ZERO
        var coinsPieces = BigInteger.ZERO
        val coinRows = if (settings.showCoins) {
            ArrayList<DenominationRowState>(currency.coins.size).also { list ->
                for (spec in currency.coins) {
                    val qty = draft.counts[spec.id] ?: BigInteger.ZERO
                    val row = buildOrReuseRow(spec, qty)
                    if (qty.signum() > 0) {
                        coinsTotal = coinsTotal.add(row.subtotal)
                        coinsPieces = coinsPieces.add(qty)
                    }
                    list.add(row)
                }
            }
        } else {
            emptyList()
        }

        val grandTotal = notesTotal.add(coinsTotal)
        val totalPieces = notesPieces.add(coinsPieces)

        val expected = draft.expectedAmount
        val variance = expected?.let { grandTotal.subtract(it) }
        val varianceStatus = when {
            variance == null -> TillVarianceStatus.NONE
            variance.signum() == 0 -> TillVarianceStatus.EXACT_MATCH
            variance.signum() > 0 -> TillVarianceStatus.EXCESS
            else -> TillVarianceStatus.SHORTAGE
        }
        val formattedVariance = when (varianceStatus) {
            TillVarianceStatus.NONE -> ""
            TillVarianceStatus.EXACT_MATCH -> "₹0"
            TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatWhole(variance ?: BigInteger.ZERO, currency)}"
            TillVarianceStatus.SHORTAGE -> "−${CurrencyFormatter.formatWhole((variance ?: BigInteger.ZERO).abs(), currency)}"
        }

        val openingFloatText = filterDigits(settings.openingFloatAmount)
        val openingFloat = openingFloatText
            .takeIf { it.isNotEmpty() }
            ?.let { runCatching { BigInteger(it) }.getOrNull() }
            ?.takeIf { it.signum() > 0 }
        val formattedOpeningFloat = openingFloat?.let { CurrencyFormatter.formatWhole(it, currency) }.orEmpty()
        val netSalesTotal = if (settings.deductOpeningFloat && openingFloat != null) {
            grandTotal.subtract(openingFloat)
        } else {
            null
        }
        val formattedNetSalesTotal = netSalesTotal?.let { net ->
            val prefix = if (net.signum() < 0) "−" else ""
            "$prefix${CurrencyFormatter.formatWhole(net.abs(), currency)}"
        }.orEmpty()

        val drawerHasData = CashDrawerProfile.entries.associate { profile ->
            val map = if (profile == draft.activeDrawer) draft.counts else draft.drawerCounts[profile.id].orEmpty()
            profile.id to map.values.any { it.signum() > 0 }
        }

        CashCounterUiState(
            settings = settings,
            activeDrawer = draft.activeDrawer,
            drawerHasData = drawerHasData,
            noteRows = noteRows,
            coinRows = coinRows,
            flowType = draft.flowType,
            shiftTag = draft.shiftTag,
            partyName = draft.partyName,
            remark = draft.remark,
            expectedAmountText = draft.expectedAmountText,
            expectedAmount = expected,
            formattedExpectedAmount = expected?.let { CurrencyFormatter.formatWhole(it, currency) }.orEmpty(),
            variance = variance,
            varianceStatus = varianceStatus,
            formattedVariance = formattedVariance,
            openingFloatText = openingFloatText,
            openingFloat = openingFloat,
            formattedOpeningFloat = formattedOpeningFloat,
            deductOpeningFloat = settings.deductOpeningFloat,
            netSalesTotal = netSalesTotal,
            formattedNetSalesTotal = formattedNetSalesTotal,
            noteStepSize = draft.noteStepSize,
            editingRecordId = draft.editingRecordId,
            notesTotal = notesTotal,
            formattedNotesTotal = CurrencyFormatter.formatWhole(notesTotal, currency),
            notesPieces = notesPieces,
            coinsTotal = coinsTotal,
            formattedCoinsTotal = CurrencyFormatter.formatWhole(coinsTotal, currency),
            coinsPieces = coinsPieces,
            grandTotal = grandTotal,
            formattedGrandTotal = CurrencyFormatter.formatWhole(grandTotal, currency),
            totalPieces = totalPieces,
            formattedTotalPieces = CurrencyFormatter.formatDigits(totalPieces, indianGrouping = true),
            amountInWords = NumberToWordsConverter.convert(grandTotal, currency, settings.wordsLanguage),
        )
    }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(30_000L),
            initialValue = CashCounterUiState(),
        )

    private fun buildOrReuseRow(spec: DenominationSpec, qty: BigInteger): DenominationRowState {
        val cached = rowCache[spec.id]
        if (cached != null && cached.count == qty) {
            return cached
        }
        val subtotal = if (qty.signum() > 0) BigInteger.valueOf(spec.value).multiply(qty) else BigInteger.ZERO
        val fresh = DenominationRowState(
            spec = spec,
            count = qty,
            countText = if (qty.signum() <= 0) "" else qty.toString(),
            subtotal = subtotal,
            formattedSubtotal = CurrencyFormatter.formatWhole(subtotal, Currencies.INR),
        )
        rowCache[spec.id] = fresh
        return fresh
    }

    init {
        viewModelScope.launch {
            val initialSettings = preferencesRepository.settings.first()
            val savedDrawer = CashDrawerProfile.fromId(initialSettings.activeDrawerId)
            val snapshot = preferencesRepository.loadDraft()
            val mergedDrawers = HashMap<String, Map<String, BigInteger>>().apply {
                putAll(snapshot.drawerCounts)
                if (snapshot.counts.isNotEmpty() && !containsKey(CashDrawerProfile.MAIN.id)) {
                    put(CashDrawerProfile.MAIN.id, snapshot.counts)
                }
            }
            draftFlow.update { current ->
                if (current.counts.isNotEmpty()) {
                    current.copy(drawerCounts = mergedDrawers + (current.activeDrawer.id to current.counts))
                } else {
                    val activeCounts = mergedDrawers[savedDrawer.id].orEmpty()
                    current.copy(
                        activeDrawer = savedDrawer,
                        counts = activeCounts,
                        drawerCounts = mergedDrawers,
                    )
                }
            }
        }

        viewModelScope.launch {
            draftFlow
                .drop(1)
                .debounce(350L)
                .collect { draft ->
                    preferencesRepository.saveDrawerDraft(draft.activeDrawer.id, draft.counts)
                }
        }
    }

    /**
     * Switches between cash drawers (`Main Till`, `Counter 2`, `Safe`) while preserving
     * independent live denomination counts in each drawer.
     */
    fun selectDrawer(profile: CashDrawerProfile) {
        val previous = draftFlow.value
        if (previous.activeDrawer == profile) return
        val outgoingDrawerId = previous.activeDrawer.id
        val outgoingCounts = previous.counts

        draftFlow.update { current ->
            val updatedMap = HashMap<String, Map<String, BigInteger>>(current.drawerCounts.size + 1).apply {
                putAll(current.drawerCounts)
                put(current.activeDrawer.id, current.counts)
            }
            val nextCounts = updatedMap[profile.id].orEmpty()
            current.copy(
                activeDrawer = profile,
                counts = nextCounts,
                drawerCounts = updatedMap,
                editingRecordId = 0L,
            )
        }

        viewModelScope.launch {
            preferencesRepository.saveDrawerDraft(outgoingDrawerId, outgoingCounts)
            preferencesRepository.updateSettings { it.copy(activeDrawerId = profile.id) }
        }
    }

    fun setOpeningFloat(rawInput: String) {
        val cleaned = filterDigits(rawInput).take(15)
        viewModelScope.launch {
            preferencesRepository.updateSettings { current ->
                current.copy(
                    openingFloatAmount = cleaned,
                    deductOpeningFloat = if (cleaned.isEmpty()) false else current.deductOpeningFloat,
                )
            }
        }
    }

    fun setDeductOpeningFloat(deduct: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(deductOpeningFloat = deduct) }
        }
    }

    fun clearOpeningFloat() {
        viewModelScope.launch {
            preferencesRepository.updateSettings {
                it.copy(openingFloatAmount = "", deductOpeningFloat = false)
            }
        }
    }

    /**
     * Unlimited arbitrary-precision quantity entry — accepts any number of digits with zero cap.
     */
    fun setCount(denominationId: String, rawInput: String) {
        val cleaned = filterDigits(rawInput)
        val parsed = if (cleaned.isEmpty()) {
            BigInteger.ZERO
        } else {
            runCatching { BigInteger(cleaned) }.getOrDefault(BigInteger.ZERO)
        }
        draftFlow.update { draft ->
            val current = draft.counts[denominationId] ?: BigInteger.ZERO
            if (current == parsed) return@update draft
            val updated = HashMap<String, BigInteger>(draft.counts.size + 1).apply { putAll(draft.counts) }
            if (parsed.signum() <= 0) updated.remove(denominationId) else updated[denominationId] = parsed
            draft.copy(
                counts = updated,
                drawerCounts = draft.drawerCounts + (draft.activeDrawer.id to updated),
            )
        }
    }

    /**
     * Tactile +/- stepper with zero upper limit and clean floor at 0.
     */
    fun stepCount(denominationId: String, delta: Int) {
        if (delta == 0) return
        val step = BigInteger.valueOf(delta.toLong())
        draftFlow.update { draft ->
            val current = draft.counts[denominationId] ?: BigInteger.ZERO
            val rawNext = current.add(step)
            val next = if (rawNext.signum() < 0) BigInteger.ZERO else rawNext
            if (current == next) return@update draft
            val updated = HashMap<String, BigInteger>(draft.counts.size + 1).apply { putAll(draft.counts) }
            if (next.signum() <= 0) updated.remove(denominationId) else updated[denominationId] = next
            draft.copy(
                counts = updated,
                drawerCounts = draft.drawerCounts + (draft.activeDrawer.id to updated),
            )
        }
    }

    fun setNoteStepSize(step: Int) {
        if (step !in CashCounterUiState.BUNDLE_STEP_OPTIONS) return
        draftFlow.update { it.copy(noteStepSize = step) }
    }

    fun clearDenomination(denominationId: String) {
        draftFlow.update { draft ->
            if (!draft.counts.containsKey(denominationId)) return@update draft
            val updated = HashMap<String, BigInteger>(draft.counts.size).apply {
                putAll(draft.counts)
                remove(denominationId)
            }
            draft.copy(
                counts = updated,
                drawerCounts = draft.drawerCounts + (draft.activeDrawer.id to updated),
            )
        }
    }

    fun setExpectedAmount(rawInput: String) {
        val cleaned = filterDigits(rawInput)
        val parsed = if (cleaned.isEmpty()) null else runCatching { BigInteger(cleaned) }.getOrNull()
        draftFlow.update { draft ->
            draft.copy(
                expectedAmountText = cleaned,
                expectedAmount = parsed,
            )
        }
    }

    fun clearExpectedAmount() {
        draftFlow.update { it.copy(expectedAmountText = "", expectedAmount = null) }
    }

    fun applyExpectedFromCalculator(amount: BigInteger) {
        val positive = amount.abs()
        draftFlow.update { draft ->
            draft.copy(
                expectedAmountText = positive.toString(),
                expectedAmount = positive,
            )
        }
    }

    fun setFlowType(type: CashFlowType) {
        draftFlow.update { it.copy(flowType = type) }
    }

    fun setShiftTag(tag: ShiftTag) {
        draftFlow.update { draft ->
            val next = if (draft.shiftTag == tag) ShiftTag.NONE else tag
            draft.copy(shiftTag = next)
        }
    }

    fun setPartyName(name: String) {
        draftFlow.update { it.copy(partyName = name.take(60)) }
    }

    fun setRemark(remark: String) {
        draftFlow.update { it.copy(remark = remark.take(120)) }
    }

    fun clearAll() {
        val current = draftFlow.value
        val updatedDrawers = current.drawerCounts + (current.activeDrawer.id to emptyMap())
        draftFlow.value = CashCounterDraft(
            activeDrawer = current.activeDrawer,
            counts = emptyMap(),
            drawerCounts = updatedDrawers,
            flowType = current.flowType,
            noteStepSize = current.noteStepSize,
        )
    }

    fun resetCountsOnly() {
        draftFlow.update { current ->
            current.copy(
                counts = emptyMap(),
                drawerCounts = current.drawerCounts + (current.activeDrawer.id to emptyMap()),
            )
        }
    }

    fun loadRecordForEdit(record: CashCountRecord) {
        val current = draftFlow.value
        draftFlow.value = CashCounterDraft(
            activeDrawer = current.activeDrawer,
            counts = record.counts,
            drawerCounts = current.drawerCounts + (current.activeDrawer.id to record.counts),
            flowType = record.flowType,
            shiftTag = ShiftTag.fromLabel(record.shiftTag),
            partyName = record.partyName,
            remark = record.remark,
            noteStepSize = current.noteStepSize,
            editingRecordId = record.id,
        )
    }

    fun buildCurrentRecord(): CashCountRecord {
        val state = uiState.value
        val activeCounts = LinkedHashMap<String, BigInteger>(state.noteRows.size + state.coinRows.size)
        for (row in state.noteRows) {
            if (row.isActive) activeCounts[row.spec.id] = row.count
        }
        for (row in state.coinRows) {
            if (row.isActive) activeCounts[row.spec.id] = row.count
        }
        val drawerNote = if (state.activeDrawer != CashDrawerProfile.MAIN && state.remark.isBlank()) {
            state.activeDrawer.label
        } else {
            state.remark.trim()
        }
        return CashCountRecord(
            id = state.editingRecordId,
            currencyCode = Currencies.INR.code,
            counts = activeCounts,
            cashTotal = state.grandTotal,
            grandTotal = state.grandTotal,
            totalPieces = state.totalPieces,
            flowType = state.flowType,
            shiftTag = state.shiftTag.label,
            partyName = state.partyName.trim(),
            remark = drawerNote,
            timestamp = System.currentTimeMillis(),
        )
    }

    fun buildFormattedSlip(): String {
        val state = uiState.value
        return ReceiptFormatter.formatCashSlip(buildCurrentRecord(), state.settings.wordsLanguage)
    }

    fun saveCurrentCount(onSaved: () -> Unit) {
        val state = uiState.value
        if (!state.hasData) return
        val record = buildCurrentRecord()
        viewModelScope.launch {
            cashCountRepository.save(record)
            draftFlow.update { it.copy(editingRecordId = 0L) }
            onSaved()
        }
    }

    private fun filterDigits(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') append(ch)
        }
    }

    class Factory(
        private val cashCountRepository: CashCountRepository,
        private val preferencesRepository: PreferencesRepository,
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CashCounterViewModel(cashCountRepository, preferencesRepository, defaultDispatcher) as T
    }
}
