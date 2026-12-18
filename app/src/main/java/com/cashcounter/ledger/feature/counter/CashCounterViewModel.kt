package com.cashcounter.ledger.feature.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.DenominationSpec
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import com.cashcounter.ledger.domain.counter.math.BankBundleFormatter
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.counter.repository.DrawerTemplateRepository
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.util.Calendar

@OptIn(FlowPreview::class)
class CashCounterViewModel(
    private val cashCountRepository: CashCountRepository,
    private val preferencesRepository: PreferencesRepository,
    private val drawerTemplateRepository: DrawerTemplateRepository? = null,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val safeHandler = safeCoroutineExceptionHandler { err ->
        FailsafeEventBus.reportThrowable("Counter action paused", err)
    }
    private val draftFlow = MutableStateFlow(CashCounterDraft())
    private var saveJob: Job? = null

    private val undoStack = ArrayDeque<Map<String, BigInteger>>(MAX_UNDO_STEPS + 1)
    private val redoStack = ArrayDeque<Map<String, BigInteger>>(MAX_UNDO_STEPS + 1)
    private val undoRedoFlags = MutableStateFlow(false to false)

    // Reuses unchanged DenominationRowState objects across keystrokes so Compose skips
    // recomposing sibling denomination rows.
    private val rowCache = HashMap<String, DenominationRowState>(16)
    private var rowCacheIndianGrouping: Boolean? = null
    private var rowCacheCurrencyCode: String? = null

    private val cachedStartupSettings = preferencesRepository.readCachedSnapshot()

    private val settingsFlow = preferencesRepository.settings
        .onStart {
            if (cachedStartupSettings != null) {
                emit(cachedStartupSettings)
            }
        }
        .distinctUntilChanged()

    private val templatesFlow: Flow<List<DrawerTemplate>> =
        (drawerTemplateRepository?.observeAll()?.catch { emit(emptyList()) } ?: flowOf(emptyList()))
            .onStart { emit(emptyList()) }

    private val frequentPartiesFlow: Flow<List<String>> =
        cashCountRepository.observeFrequentParties(8)
            .catch { emit(emptyList()) }
            .onStart { emit(emptyList()) }

    val uiState: StateFlow<CashCounterUiState> = combine(
        settingsFlow,
        draftFlow,
        undoRedoFlags,
        templatesFlow,
        frequentPartiesFlow,
    ) { settings, draft, undoRedo, templates, frequentParties ->
        val currency = settings.currency
        val useIndianGrouping = settings.effectiveUseIndianGrouping
        if (rowCacheIndianGrouping != useIndianGrouping || rowCacheCurrencyCode != currency.code) {
            rowCache.clear()
            rowCacheIndianGrouping = useIndianGrouping
            rowCacheCurrencyCode = currency.code
        }

        var notesTotalMinorLong = 0L
        var notesPiecesLong = 0L
        var notesOverflow = false
        var notesTotalMinorBig = BigInteger.ZERO
        var notesPiecesBig = BigInteger.ZERO

        val noteRows = ArrayList<DenominationRowState>(currency.notes.size)
        for (spec in currency.notes) {
            val qty = draft.counts[spec.id] ?: BigInteger.ZERO
            val row = buildOrReuseRow(spec, qty, currency, useIndianGrouping)
            if (qty.signum() > 0) {
                val subMinor = row.subtotalMinor
                if (!notesOverflow && qty.bitLength() <= 40 && subMinor.bitLength() <= 55) {
                    val subLong = subMinor.toLong()
                    val qtyLong = qty.toLong()
                    if (notesTotalMinorLong <= Long.MAX_VALUE - subLong && notesPiecesLong <= Long.MAX_VALUE - qtyLong) {
                        notesTotalMinorLong += subLong
                        notesPiecesLong += qtyLong
                    } else {
                        notesOverflow = true
                        notesTotalMinorBig = BigInteger.valueOf(notesTotalMinorLong).add(subMinor)
                        notesPiecesBig = BigInteger.valueOf(notesPiecesLong).add(qty)
                    }
                } else {
                    if (!notesOverflow) {
                        notesOverflow = true
                        notesTotalMinorBig = BigInteger.valueOf(notesTotalMinorLong)
                        notesPiecesBig = BigInteger.valueOf(notesPiecesLong)
                    }
                    notesTotalMinorBig = notesTotalMinorBig.add(subMinor)
                    notesPiecesBig = notesPiecesBig.add(qty)
                }
            }
            noteRows.add(row)
        }
        val notesTotalMinor = if (notesOverflow) notesTotalMinorBig else BigInteger.valueOf(notesTotalMinorLong)
        val notesTotal = notesTotalMinor.divide(BIG_HUNDRED)
        val notesPieces = if (notesOverflow) notesPiecesBig else BigInteger.valueOf(notesPiecesLong)

        var coinsTotalMinorLong = 0L
        var coinsPiecesLong = 0L
        var coinsOverflow = false
        var coinsTotalMinorBig = BigInteger.ZERO
        var coinsPiecesBig = BigInteger.ZERO

        val coinRows = if (settings.showCoins) {
            ArrayList<DenominationRowState>(currency.coins.size).also { list ->
                for (spec in currency.coins) {
                    val qty = draft.counts[spec.id] ?: BigInteger.ZERO
                    val row = buildOrReuseRow(spec, qty, currency, useIndianGrouping)
                    if (qty.signum() > 0) {
                        val subMinor = row.subtotalMinor
                        if (!coinsOverflow && qty.bitLength() <= 40 && subMinor.bitLength() <= 55) {
                            val subLong = subMinor.toLong()
                            val qtyLong = qty.toLong()
                            if (coinsTotalMinorLong <= Long.MAX_VALUE - subLong && coinsPiecesLong <= Long.MAX_VALUE - qtyLong) {
                                coinsTotalMinorLong += subLong
                                coinsPiecesLong += qtyLong
                            } else {
                                coinsOverflow = true
                                coinsTotalMinorBig = BigInteger.valueOf(coinsTotalMinorLong).add(subMinor)
                                coinsPiecesBig = BigInteger.valueOf(coinsPiecesLong).add(qty)
                            }
                        } else {
                            if (!coinsOverflow) {
                                coinsOverflow = true
                                coinsTotalMinorBig = BigInteger.valueOf(coinsTotalMinorLong)
                                coinsPiecesBig = BigInteger.valueOf(coinsPiecesLong)
                            }
                            coinsTotalMinorBig = coinsTotalMinorBig.add(subMinor)
                            coinsPiecesBig = coinsPiecesBig.add(qty)
                        }
                    }
                    list.add(row)
                }
            }
        } else {
            emptyList()
        }
        val coinsTotalMinor = if (coinsOverflow) coinsTotalMinorBig else BigInteger.valueOf(coinsTotalMinorLong)
        val coinsTotal = coinsTotalMinor.divide(BIG_HUNDRED)
        val coinsPieces = if (coinsOverflow) coinsPiecesBig else BigInteger.valueOf(coinsPiecesLong)

        val grandTotalMinor = notesTotalMinor.add(coinsTotalMinor)
        val grandTotal = grandTotalMinor.divide(BIG_HUNDRED)
        val totalPieces = notesPieces.add(coinsPieces)
        val totalBundles = BankBundleFormatter.countTotalBundles(draft.counts, currency)

        val upiAmount = parsePositiveBigInt(draft.upiAmountText)
        val cardAmount = parsePositiveBigInt(draft.cardAmountText)
        val bankAmount = parsePositiveBigInt(draft.bankAmountText)
        val digitalTotal = upiAmount.add(cardAmount).add(bankAmount)
        val shiftGrandTotalMinor = grandTotalMinor.add(digitalTotal.multiply(BIG_HUNDRED))
        val shiftGrandTotal = shiftGrandTotalMinor.divide(BIG_HUNDRED)

        val effectiveShiftTag = if (
            settings.autoDetectShift &&
            !draft.shiftTagManuallySet &&
            draft.shiftTag == ShiftTag.NONE &&
            draft.editingRecordId == 0L
        ) {
            ShiftTag.detectForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        } else {
            draft.shiftTag
        }

        val expected = draft.expectedAmount
        val varianceMinor = expected?.let { shiftGrandTotalMinor.subtract(it.multiply(BIG_HUNDRED)) }
        val variance = varianceMinor?.divide(BIG_HUNDRED)
        val varianceStatus = when {
            varianceMinor == null -> TillVarianceStatus.NONE
            varianceMinor.signum() == 0 -> TillVarianceStatus.EXACT_MATCH
            varianceMinor.signum() > 0 -> TillVarianceStatus.EXCESS
            else -> TillVarianceStatus.SHORTAGE
        }
        val formattedVariance = when (varianceStatus) {
            TillVarianceStatus.NONE -> ""
            TillVarianceStatus.EXACT_MATCH -> "${currency.symbol}0"
            TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatMinorUnits(varianceMinor ?: BigInteger.ZERO, currency, useIndianGrouping)}"
            TillVarianceStatus.SHORTAGE -> "−${CurrencyFormatter.formatMinorUnits((varianceMinor ?: BigInteger.ZERO).abs(), currency, useIndianGrouping)}"
        }

        CashCounterUiState(
            settings = settings,
            currency = currency,
            noteRows = noteRows,
            coinRows = coinRows,
            flowType = draft.flowType,
            shiftTag = effectiveShiftTag,
            drawerName = draft.drawerName,
            partyName = draft.partyName,
            remark = draft.remark,
            upiAmountText = draft.upiAmountText,
            cardAmountText = draft.cardAmountText,
            bankAmountText = draft.bankAmountText,
            upiAmount = upiAmount,
            cardAmount = cardAmount,
            bankAmount = bankAmount,
            digitalTotal = digitalTotal,
            formattedDigitalTotal = CurrencyFormatter.formatWhole(digitalTotal, currency, useIndianGrouping),
            shiftGrandTotal = shiftGrandTotal,
            formattedShiftGrandTotal = CurrencyFormatter.formatMinorUnits(shiftGrandTotalMinor, currency, useIndianGrouping),
            expectedAmountText = draft.expectedAmountText,
            expectedAmount = expected,
            expectedRevealToken = draft.expectedRevealToken,
            formattedExpectedAmount = expected?.let { CurrencyFormatter.formatWhole(it, currency, useIndianGrouping) }.orEmpty(),
            variance = variance,
            varianceStatus = varianceStatus,
            formattedVariance = formattedVariance,
            noteStepSize = draft.noteStepSize,
            coinStepSize = draft.coinStepSize,
            editingRecordId = draft.editingRecordId,
            notesTotal = notesTotal,
            formattedNotesTotal = CurrencyFormatter.formatMinorUnits(notesTotalMinor, currency, useIndianGrouping),
            notesPieces = notesPieces,
            coinsTotal = coinsTotal,
            formattedCoinsTotal = CurrencyFormatter.formatMinorUnits(coinsTotalMinor, currency, useIndianGrouping),
            coinsPieces = coinsPieces,
            grandTotal = grandTotal,
            grandTotalMinor = grandTotalMinor,
            formattedGrandTotal = CurrencyFormatter.formatMinorUnits(grandTotalMinor, currency, useIndianGrouping),
            totalPieces = totalPieces,
            formattedTotalPieces = CurrencyFormatter.formatDigits(totalPieces, indianGrouping = useIndianGrouping),
            totalBankBundles = totalBundles,
            amountInWords = NumberToWordsConverter.convertMinorUnits(grandTotalMinor, currency, settings.wordsLanguage),
            canUndo = undoRedo.first,
            canRedo = undoRedo.second,
            drawerTemplates = templates,
            frequentParties = frequentParties,
        )
    }
        .flowOn(defaultDispatcher)
        .catch { emit(CashCounterUiState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = cachedStartupSettings?.let { cached ->
                val cur = cached.currency
                val zero = "${cur.symbol}0"
                CashCounterUiState(
                    settings = cached,
                    currency = cur,
                    noteRows = CashCounterUiState.defaultNoteRows(cur),
                    coinRows = if (cached.showCoins) CashCounterUiState.defaultCoinRows(cur) else emptyList(),
                    formattedDigitalTotal = zero,
                    formattedShiftGrandTotal = zero,
                    formattedNotesTotal = zero,
                    formattedCoinsTotal = zero,
                    formattedGrandTotal = zero,
                    amountInWords = NumberToWordsConverter.convert(BigInteger.ZERO, cur, cached.wordsLanguage),
                )
            } ?: CashCounterUiState(),
        )

    private fun buildOrReuseRow(
        spec: DenominationSpec,
        qty: BigInteger,
        currency: CurrencyConfig,
        useIndianGrouping: Boolean,
    ): DenominationRowState {
        val cached = rowCache[spec.id]
        if (cached != null && cached.count == qty) {
            return cached
        }
        val subtotalMinor = if (qty.signum() > 0) {
            if (qty.bitLength() <= 45) {
                BigInteger.valueOf(spec.minorUnitValue * qty.toLong())
            } else {
                spec.subtotalMinor(qty)
            }
        } else {
            BigInteger.ZERO
        }
        val subtotal = subtotalMinor.divide(BIG_HUNDRED)
        val fresh = DenominationRowState(
            spec = spec,
            count = qty,
            countText = if (qty.signum() <= 0) "" else qty.toString(),
            subtotal = subtotal,
            formattedSubtotal = CurrencyFormatter.formatMinorUnits(subtotalMinor, currency, useIndianGrouping),
            bankBundleBadge = BankBundleFormatter.formatCompactBadge(qty, spec.isCoin),
            subtotalMinor = subtotalMinor,
        )
        rowCache[spec.id] = fresh
        return fresh
    }

    init {
        if (preferencesRepository.hasCachedDraftHint()) {
            viewModelScope.launch(safeHandler) {
                val snapshot = runSuspendCatching { preferencesRepository.loadDraft() }.getOrNull()
                if (snapshot != null && snapshot.counts.isNotEmpty()) {
                    draftFlow.update { current ->
                        if (current.counts.isNotEmpty()) current else current.copy(counts = snapshot.counts)
                    }
                }
            }
        }

        viewModelScope.launch(safeHandler) {
            draftFlow
                .map { it.counts }
                .distinctUntilChanged()
                .drop(1)
                .debounce(400L)
                .collect { counts ->
                    runSuspendCatching { preferencesRepository.saveDraft(counts) }
                }
        }
    }

    /** Immediately persists any pending debounced counts when the UI moves to ON_STOP. */
    fun flushPendingDraft() {
        val countsSnapshot = draftFlow.value.counts
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.saveDraft(countsSnapshot) }
        }
    }

    private fun pushUndoSnapshot(previous: Map<String, BigInteger>) {
        if (undoStack.size >= MAX_UNDO_STEPS) {
            undoStack.removeFirst()
        }
        undoStack.addLast(previous)
        redoStack.clear()
        undoRedoFlags.value = undoStack.isNotEmpty() to redoStack.isNotEmpty()
    }

    fun undo(): Boolean {
        val prev = undoStack.removeLastOrNull() ?: return false
        val currentCounts = draftFlow.value.counts
        if (redoStack.size >= MAX_UNDO_STEPS) {
            redoStack.removeFirst()
        }
        redoStack.addLast(currentCounts)
        draftFlow.update { it.copy(counts = prev) }
        undoRedoFlags.value = undoStack.isNotEmpty() to redoStack.isNotEmpty()
        return true
    }

    fun redo(): Boolean {
        val next = redoStack.removeLastOrNull() ?: return false
        val currentCounts = draftFlow.value.counts
        if (undoStack.size >= MAX_UNDO_STEPS) {
            undoStack.removeFirst()
        }
        undoStack.addLast(currentCounts)
        draftFlow.update { it.copy(counts = next) }
        undoRedoFlags.value = undoStack.isNotEmpty() to redoStack.isNotEmpty()
        return true
    }

    fun setCount(denominationId: String, rawInput: String) {
        val cleaned = filterDigits(rawInput)
        val parsed = if (cleaned.isEmpty()) {
            BigInteger.ZERO
        } else {
            runCatching { BigInteger(cleaned) }.getOrDefault(BigInteger.ZERO)
        }
        var pushed = false
        draftFlow.update { draft ->
            val current = draft.counts[denominationId] ?: BigInteger.ZERO
            if (current == parsed) return@update draft
            if (!pushed) {
                pushUndoSnapshot(draft.counts)
                pushed = true
            }
            val updated = HashMap<String, BigInteger>(draft.counts.size + 1).apply { putAll(draft.counts) }
            if (parsed.signum() <= 0) updated.remove(denominationId) else updated[denominationId] = parsed
            draft.copy(counts = updated)
        }
    }

    fun stepCount(denominationId: String, delta: Int) {
        if (delta == 0) return
        val step = BigInteger.valueOf(delta.toLong())
        var pushed = false
        draftFlow.update { draft ->
            val current = draft.counts[denominationId] ?: BigInteger.ZERO
            val rawNext = current.add(step)
            val next = if (rawNext.signum() < 0) BigInteger.ZERO else rawNext
            if (current == next) return@update draft
            if (!pushed) {
                pushUndoSnapshot(draft.counts)
                pushed = true
            }
            val updated = HashMap<String, BigInteger>(draft.counts.size + 1).apply { putAll(draft.counts) }
            if (next.signum() <= 0) updated.remove(denominationId) else updated[denominationId] = next
            draft.copy(counts = updated)
        }
    }

    fun setNoteStepSize(step: Int) {
        if (step !in CashCounterUiState.BUNDLE_STEP_OPTIONS) return
        draftFlow.update { it.copy(noteStepSize = step) }
    }

    fun setCoinStepSize(step: Int) {
        if (step !in CashCounterUiState.BUNDLE_STEP_OPTIONS) return
        draftFlow.update { it.copy(coinStepSize = step) }
    }

    fun clearDenomination(denominationId: String) {
        var pushed = false
        draftFlow.update { draft ->
            if (!draft.counts.containsKey(denominationId)) return@update draft
            if (!pushed) {
                pushUndoSnapshot(draft.counts)
                pushed = true
            }
            val updated = HashMap<String, BigInteger>(draft.counts.size).apply {
                putAll(draft.counts)
                remove(denominationId)
            }
            draft.copy(counts = updated)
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
                expectedRevealToken = draft.expectedRevealToken + 1,
            )
        }
    }

    fun setFlowType(type: CashFlowType) {
        draftFlow.update { it.copy(flowType = type) }
    }

    fun setShiftTag(tag: ShiftTag) {
        draftFlow.update { draft ->
            val currentEffective = uiState.value.shiftTag
            val next = if (currentEffective == tag) ShiftTag.NONE else tag
            draft.copy(shiftTag = next, shiftTagManuallySet = true)
        }
    }

    fun setDrawerName(name: String) {
        val cleaned = name.take(36)
        draftFlow.update { it.copy(drawerName = cleaned.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME }) }
    }

    fun setPartyName(name: String) {
        draftFlow.update { it.copy(partyName = name.take(60)) }
    }

    fun setRemark(remark: String) {
        draftFlow.update { it.copy(remark = remark.take(120)) }
    }

    fun setUpiAmount(rawInput: String) {
        draftFlow.update { it.copy(upiAmountText = filterDigits(rawInput).take(15)) }
    }

    fun setCardAmount(rawInput: String) {
        draftFlow.update { it.copy(cardAmountText = filterDigits(rawInput).take(15)) }
    }

    fun setBankAmount(rawInput: String) {
        draftFlow.update { it.copy(bankAmountText = filterDigits(rawInput).take(15)) }
    }

    fun clearDigitalSettlement() {
        draftFlow.update { it.copy(upiAmountText = "", cardAmountText = "", bankAmountText = "") }
    }

    fun clearAll() {
        val current = draftFlow.value
        if (current.counts.isNotEmpty()) {
            pushUndoSnapshot(current.counts)
        }
        draftFlow.value = CashCounterDraft(
            counts = emptyMap(),
            flowType = current.flowType,
            drawerName = current.drawerName,
            noteStepSize = current.noteStepSize,
            coinStepSize = current.coinStepSize,
        )
    }

    /** Completely wipes all counter state including undo/redo stacks, previous counts, target, and metadata. */
    fun wipeAllState() {
        undoStack.clear()
        redoStack.clear()
        undoRedoFlags.value = false to false
        rowCache.clear()
        draftFlow.value = CashCounterDraft()
    }

    fun resetCountsOnly() {
        val current = draftFlow.value
        if (current.counts.isNotEmpty()) {
            pushUndoSnapshot(current.counts)
        }
        draftFlow.update { it.copy(counts = emptyMap()) }
    }

    fun loadFromNoteSplitter(newCounts: Map<String, BigInteger>) {
        val clean = LinkedHashMap<String, BigInteger>()
        for ((k, v) in newCounts) {
            if (v.signum() > 0) clean[k] = v
        }
        val current = draftFlow.value
        if (current.counts != clean) {
            pushUndoSnapshot(current.counts)
        }
        draftFlow.update { it.copy(counts = clean) }
    }

    fun saveDrawerTemplate(name: String, drawerLabel: String, onResult: (Boolean) -> Unit = {}) {
        if (saveJob?.isActive == true) return
        val repo = drawerTemplateRepository
        val cleanName = name.trim().take(48)
        val state = uiState.value
        if (repo == null || cleanName.isEmpty() || state.grandTotal.signum() <= 0) {
            onResult(false)
            return
        }
        val activeCounts = LinkedHashMap<String, BigInteger>()
        for (row in state.noteRows) {
            if (row.isActive) activeCounts[row.spec.id] = row.count
        }
        for (row in state.coinRows) {
            if (row.isActive) activeCounts[row.spec.id] = row.count
        }
        val template = DrawerTemplate(
            id = 0L,
            name = cleanName,
            drawerName = drawerLabel.trim().take(36).ifBlank { state.drawerName },
            counts = activeCounts,
            totalAmount = state.grandTotal,
            totalPieces = state.totalPieces,
            updatedAtMillis = System.currentTimeMillis(),
        )
        val job = viewModelScope.launch(safeHandler) {
            val saved = runSuspendCatching { repo.save(template) }
                .onFailure { err ->
                    FailsafeEventBus.reportThrowable("Could not save drawer preset", err)
                }
                .isSuccess
            onResult(saved)
        }
        saveJob = job
        job.invokeOnCompletion { if (saveJob === job) saveJob = null }
    }

    fun loadDrawerTemplate(template: DrawerTemplate) {
        val current = draftFlow.value
        if (current.counts != template.counts) {
            pushUndoSnapshot(current.counts)
        }
        draftFlow.update {
            it.copy(
                counts = template.counts,
                drawerName = template.drawerName.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            )
        }
    }

    /** Subtracts a saved opening float from current counts (floored at 0 per denomination) to isolate net sales. */
    fun deductDrawerTemplate(template: DrawerTemplate) {
        val current = draftFlow.value
        pushUndoSnapshot(current.counts)
        val updated = LinkedHashMap<String, BigInteger>()
        for (spec in uiState.value.currency.denominations) {
            val curr = current.counts[spec.id] ?: BigInteger.ZERO
            val sub = template.counts[spec.id] ?: BigInteger.ZERO
            val net = curr.subtract(sub)
            if (net.signum() > 0) {
                updated[spec.id] = net
            }
        }
        draftFlow.update { it.copy(counts = updated) }
    }

    fun deleteDrawerTemplate(id: Long) {
        val repo = drawerTemplateRepository ?: return
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { repo.delete(id) }
                .onFailure { err ->
                    FailsafeEventBus.reportThrowable("Could not delete drawer preset", err)
                }
        }
    }

    fun loadRecordForEdit(record: CashCountRecord) {
        val current = draftFlow.value
        if (current.counts.isNotEmpty()) {
            pushUndoSnapshot(current.counts)
        }
        draftFlow.value = CashCounterDraft(
            counts = record.counts,
            flowType = record.flowType,
            shiftTag = ShiftTag.fromLabel(record.shiftTag),
            shiftTagManuallySet = true,
            drawerName = record.drawerName.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            partyName = record.partyName,
            remark = record.remark,
            upiAmountText = if (record.upiAmount.signum() > 0) record.upiAmount.toString() else "",
            cardAmountText = if (record.cardAmount.signum() > 0) record.cardAmount.toString() else "",
            bankAmountText = if (record.bankAmount.signum() > 0) record.bankAmount.toString() else "",
            noteStepSize = current.noteStepSize,
            coinStepSize = current.coinStepSize,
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
        return CashCountRecord(
            id = state.editingRecordId,
            currencyCode = state.currency.code,
            counts = activeCounts,
            cashTotal = state.grandTotal,
            grandTotal = state.grandTotal,
            totalPieces = state.totalPieces,
            flowType = state.flowType,
            shiftTag = state.shiftTag.label,
            partyName = state.partyName.trim(),
            remark = state.remark.trim(),
            timestamp = System.currentTimeMillis(),
            upiAmount = state.upiAmount,
            cardAmount = state.cardAmount,
            bankAmount = state.bankAmount,
            drawerName = state.drawerName.trim().ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
        )
    }

    fun buildFormattedSlip(): String {
        val state = uiState.value
        return ReceiptFormatter.formatCashSlip(
            record = buildCurrentRecord(),
            wordsLanguage = state.settings.wordsLanguage,
            shopName = state.settings.shopName,
        )
    }

    fun saveCurrentCount(onSaved: () -> Unit) {
        if (saveJob?.isActive == true) return
        val state = uiState.value
        if (!state.hasData) return
        val record = buildCurrentRecord()
        val job = viewModelScope.launch(safeHandler) {
            runSuspendCatching { cashCountRepository.save(record) }
                .onSuccess {
                    draftFlow.update { it.copy(editingRecordId = 0L) }
                    onSaved()
                }
                .onFailure { err ->
                    FailsafeEventBus.reportThrowable("Could not save cash slip", err)
                }
        }
        saveJob = job
        job.invokeOnCompletion { if (saveJob === job) saveJob = null }
    }

    private fun parsePositiveBigInt(cleaned: String): BigInteger {
        if (cleaned.isEmpty()) return BigInteger.ZERO
        return runCatching { BigInteger(cleaned) }.getOrDefault(BigInteger.ZERO).coerceAtLeast(BigInteger.ZERO)
    }

    private fun filterDigits(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') append(ch)
        }
    }

    class Factory(
        private val cashCountRepository: CashCountRepository,
        private val preferencesRepository: PreferencesRepository,
        private val drawerTemplateRepository: DrawerTemplateRepository? = null,
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CashCounterViewModel(
                cashCountRepository = cashCountRepository,
                preferencesRepository = preferencesRepository,
                drawerTemplateRepository = drawerTemplateRepository,
                defaultDispatcher = defaultDispatcher,
            ) as T
    }

    companion object {
        const val MAX_UNDO_STEPS = 20
        private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)
    }
}
