/**
 * Immutable UI state models for the Counter tab and denomination rows.
 *
 * Declares `@Immutable` state holders plus cached per-currency empty defaults so
 * Compose skips unchanged subtrees during high-frequency counting updates.
 *
 * @module feature/counter/CounterUiState
 * @fileoverview Define immutable counter UI state
 * @version 3.4.0
 * @since 1.0.0
 * @license MIT
 */
package com.cashcounter.ledger.feature.counter

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.DenominationSpec
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.UserSettings
import java.math.BigInteger

@Immutable
data class DenominationRowState(
    val spec: DenominationSpec,
    val count: BigInteger,
    val countText: String,
    val subtotal: BigInteger,
    val formattedSubtotal: String,
    val bankBundleBadge: String? = null,
    val subtotalMinor: BigInteger = subtotal.multiply(BIG_HUNDRED),
) {
    val isActive: Boolean get() = count.signum() > 0

    companion object {
        private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)
    }
}

@Immutable
data class CashCounterDraft(
    val counts: Map<String, BigInteger> = emptyMap(),
    val flowType: CashFlowType = CashFlowType.CASH_IN,
    val shiftTag: ShiftTag = ShiftTag.NONE,
    val shiftTagManuallySet: Boolean = false,
    val drawerName: String = CashCountRecord.DEFAULT_DRAWER_NAME,
    val partyName: String = "",
    val remark: String = "",
    val upiAmountText: String = "",
    val cardAmountText: String = "",
    val bankAmountText: String = "",
    val expectedAmountText: String = "",
    val expectedAmount: BigInteger? = null,
    val expectedRevealToken: Int = 0,
    val noteStepSize: Int = 1,
    val coinStepSize: Int = 1,
    val editingRecordId: Long = 0L,
)

@Immutable
data class CashCounterUiState(
    val settings: UserSettings = UserSettings(),
    val currency: CurrencyConfig = Currencies.INR,
    val noteRows: List<DenominationRowState> = defaultNoteRows(),
    val coinRows: List<DenominationRowState> = defaultCoinRows(),
    val flowType: CashFlowType = CashFlowType.CASH_IN,
    val shiftTag: ShiftTag = ShiftTag.NONE,
    val drawerName: String = CashCountRecord.DEFAULT_DRAWER_NAME,
    val partyName: String = "",
    val remark: String = "",
    val upiAmountText: String = "",
    val cardAmountText: String = "",
    val bankAmountText: String = "",
    val upiAmount: BigInteger = BigInteger.ZERO,
    val cardAmount: BigInteger = BigInteger.ZERO,
    val bankAmount: BigInteger = BigInteger.ZERO,
    val digitalTotal: BigInteger = BigInteger.ZERO,
    val formattedDigitalTotal: String = "₹0",
    val shiftGrandTotal: BigInteger = BigInteger.ZERO,
    val formattedShiftGrandTotal: String = "₹0",
    val expectedAmountText: String = "",
    val expectedAmount: BigInteger? = null,
    val expectedRevealToken: Int = 0,
    val formattedExpectedAmount: String = "",
    val variance: BigInteger? = null,
    val varianceStatus: TillVarianceStatus = TillVarianceStatus.NONE,
    val formattedVariance: String = "",
    val formattedPillVariance: String = "",
    val noteStepSize: Int = 1,
    val coinStepSize: Int = 1,
    val editingRecordId: Long = 0L,
    val notesTotal: BigInteger = BigInteger.ZERO,
    val formattedNotesTotal: String = "₹0",
    val notesPieces: BigInteger = BigInteger.ZERO,
    val coinsTotal: BigInteger = BigInteger.ZERO,
    val formattedCoinsTotal: String = "₹0",
    val coinsPieces: BigInteger = BigInteger.ZERO,
    val grandTotal: BigInteger = BigInteger.ZERO,
    val grandTotalMinor: BigInteger = BigInteger.ZERO,
    val formattedGrandTotal: String = "₹0",
    val totalPieces: BigInteger = BigInteger.ZERO,
    val formattedTotalPieces: String = "0",
    val totalBankBundles: BigInteger = BigInteger.ZERO,
    val amountInWords: String = "Zero Rupees",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val frequentParties: List<String> = emptyList(),
) {
    val rows: List<DenominationRowState> get() = noteRows + coinRows
    val hasDigitalSettlement: Boolean get() = digitalTotal.signum() > 0
    val hasData: Boolean get() = grandTotalMinor.signum() != 0 || grandTotal.signum() != 0 || totalPieces.signum() > 0 || digitalTotal.signum() > 0

    companion object {
        val BUNDLE_STEP_OPTIONS: List<Int> = listOf(1, 10, 50, 100)

        private val DEFAULT_NOTE_ROWS_BY_CODE: Map<String, List<DenominationRowState>> =
            Currencies.all.associate { currency ->
                currency.code to currency.notes.map { zeroRow(it, currency) }
            }

        private val DEFAULT_COIN_ROWS_BY_CODE: Map<String, List<DenominationRowState>> =
            Currencies.all.associate { currency ->
                currency.code to currency.coins.map { zeroRow(it, currency) }
            }

        fun defaultNoteRows(currency: CurrencyConfig = Currencies.INR): List<DenominationRowState> =
            DEFAULT_NOTE_ROWS_BY_CODE[currency.code] ?: currency.notes.map { zeroRow(it, currency) }

        fun defaultCoinRows(currency: CurrencyConfig = Currencies.INR): List<DenominationRowState> =
            DEFAULT_COIN_ROWS_BY_CODE[currency.code] ?: currency.coins.map { zeroRow(it, currency) }

        private fun zeroRow(spec: DenominationSpec, currency: CurrencyConfig): DenominationRowState = DenominationRowState(
            spec = spec,
            count = BigInteger.ZERO,
            countText = "",
            subtotal = BigInteger.ZERO,
            formattedSubtotal = "${currency.symbol}0",
            bankBundleBadge = null,
        )
    }
}
