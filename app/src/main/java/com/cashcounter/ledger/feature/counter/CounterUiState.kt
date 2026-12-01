package com.cashcounter.ledger.feature.counter

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.CashDrawerProfile
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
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
) {
    val isActive: Boolean get() = count.signum() > 0
}

@Immutable
data class CashCounterDraft(
    val activeDrawer: CashDrawerProfile = CashDrawerProfile.MAIN,
    val counts: Map<String, BigInteger> = emptyMap(),
    val drawerCounts: Map<String, Map<String, BigInteger>> = emptyMap(),
    val flowType: CashFlowType = CashFlowType.CASH_IN,
    val shiftTag: ShiftTag = ShiftTag.NONE,
    val partyName: String = "",
    val remark: String = "",
    val expectedAmountText: String = "",
    val expectedAmount: BigInteger? = null,
    val noteStepSize: Int = 1,
    val editingRecordId: Long = 0L,
)

@Immutable
data class CashCounterUiState(
    val settings: UserSettings = UserSettings(),
    val activeDrawer: CashDrawerProfile = CashDrawerProfile.MAIN,
    val drawerHasData: Map<String, Boolean> = emptyMap(),
    val noteRows: List<DenominationRowState> = defaultNoteRows(),
    val coinRows: List<DenominationRowState> = defaultCoinRows(),
    val flowType: CashFlowType = CashFlowType.CASH_IN,
    val shiftTag: ShiftTag = ShiftTag.NONE,
    val partyName: String = "",
    val remark: String = "",
    val expectedAmountText: String = "",
    val expectedAmount: BigInteger? = null,
    val formattedExpectedAmount: String = "",
    val variance: BigInteger? = null,
    val varianceStatus: TillVarianceStatus = TillVarianceStatus.NONE,
    val formattedVariance: String = "",
    val openingFloatText: String = "",
    val openingFloat: BigInteger? = null,
    val formattedOpeningFloat: String = "",
    val deductOpeningFloat: Boolean = false,
    val netSalesTotal: BigInteger? = null,
    val formattedNetSalesTotal: String = "",
    val noteStepSize: Int = 1,
    val editingRecordId: Long = 0L,
    val notesTotal: BigInteger = BigInteger.ZERO,
    val formattedNotesTotal: String = "₹0",
    val notesPieces: BigInteger = BigInteger.ZERO,
    val coinsTotal: BigInteger = BigInteger.ZERO,
    val formattedCoinsTotal: String = "₹0",
    val coinsPieces: BigInteger = BigInteger.ZERO,
    val grandTotal: BigInteger = BigInteger.ZERO,
    val formattedGrandTotal: String = "₹0",
    val totalPieces: BigInteger = BigInteger.ZERO,
    val formattedTotalPieces: String = "0",
    val amountInWords: String = "Zero Rupees",
) {
    val rows: List<DenominationRowState> get() = noteRows + coinRows
    val hasData: Boolean get() = grandTotal.signum() != 0 || totalPieces.signum() > 0

    companion object {
        val BUNDLE_STEP_OPTIONS: List<Int> = listOf(1, 10, 50, 100)

        fun defaultNoteRows(): List<DenominationRowState> =
            Currencies.INR.notes.map { zeroRow(it) }

        fun defaultCoinRows(): List<DenominationRowState> =
            Currencies.INR.coins.map { zeroRow(it) }

        private fun zeroRow(spec: DenominationSpec): DenominationRowState = DenominationRowState(
            spec = spec,
            count = BigInteger.ZERO,
            countText = "",
            subtotal = BigInteger.ZERO,
            formattedSubtotal = "₹0",
        )
    }
}
