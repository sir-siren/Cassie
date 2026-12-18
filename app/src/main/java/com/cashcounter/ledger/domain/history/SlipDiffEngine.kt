package com.cashcounter.ledger.domain.history

import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DenominationSpec
import java.math.BigInteger

data class DenominationDiffRow(
    val spec: DenominationSpec,
    val baseCount: BigInteger,
    val targetCount: BigInteger,
    val countDelta: BigInteger,
    val valueDelta: BigInteger,
    val valueDeltaMinor: BigInteger = valueDelta.multiply(BigInteger.valueOf(100L)),
)

data class SlipDiffResult(
    val base: CashCountRecord,
    val target: CashCountRecord,
    val cashDelta: BigInteger,
    val digitalDelta: BigInteger,
    val grandDelta: BigInteger,
    val pieceDelta: BigInteger,
    val denominationDiffs: List<DenominationDiffRow>,
    val cashDeltaMinor: BigInteger = cashDelta.multiply(BigInteger.valueOf(100L)),
    val grandDeltaMinor: BigInteger = grandDelta.multiply(BigInteger.valueOf(100L)),
) {
    val isIdentical: Boolean
        get() = cashDeltaMinor.signum() == 0 &&
            digitalDelta.signum() == 0 &&
            denominationDiffs.isEmpty()
}

/**
 * Pure Kotlin side-by-side cash slip comparison engine computing exact
 * per-denomination count/value deltas plus physical & digital settlement deltas.
 */
object SlipDiffEngine {

    private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)

    fun compare(
        base: CashCountRecord,
        target: CashCountRecord,
    ): SlipDiffResult {
        val specById = LinkedHashMap<String, DenominationSpec>()
        for (spec in Currencies.byCode(target.currencyCode).denominations) {
            specById.putIfAbsent(spec.id, spec)
        }
        for (spec in Currencies.byCode(base.currencyCode).denominations) {
            specById.putIfAbsent(spec.id, spec)
        }
        for (id in base.counts.keys + target.counts.keys) {
            if (!specById.containsKey(id)) {
                Currencies.specByIdAny(id)?.let { specById[id] = it }
            }
        }
        val orderedSpecs = specById.values.sortedWith(
            compareBy<DenominationSpec> { it.isCoin }.thenByDescending { it.minorUnitValue },
        )
        val diffs = ArrayList<DenominationDiffRow>(orderedSpecs.size)
        for (spec in orderedSpecs) {
            val baseQty = base.counts[spec.id] ?: BigInteger.ZERO
            val targetQty = target.counts[spec.id] ?: BigInteger.ZERO
            val countDelta = targetQty.subtract(baseQty)
            if (countDelta.signum() != 0) {
                val valueDeltaMinor = countDelta.multiply(BigInteger.valueOf(spec.minorUnitValue))
                val valueDelta = valueDeltaMinor.divide(BIG_HUNDRED)
                diffs.add(
                    DenominationDiffRow(
                        spec = spec,
                        baseCount = baseQty,
                        targetCount = targetQty,
                        countDelta = countDelta,
                        valueDelta = valueDelta,
                        valueDeltaMinor = valueDeltaMinor,
                    ),
                )
            }
        }

        val cashDeltaMinor = target.exactCashTotalMinor().subtract(base.exactCashTotalMinor())
        val digitalDelta = target.digitalTotal.subtract(base.digitalTotal)
        val grandDeltaMinor = cashDeltaMinor.add(digitalDelta.multiply(BIG_HUNDRED))
        val cashDelta = cashDeltaMinor.divide(BIG_HUNDRED)
        val grandDelta = grandDeltaMinor.divide(BIG_HUNDRED)
        val pieceDelta = target.totalPieces.subtract(base.totalPieces)

        return SlipDiffResult(
            base = base,
            target = target,
            cashDelta = cashDelta,
            digitalDelta = digitalDelta,
            grandDelta = grandDelta,
            pieceDelta = pieceDelta,
            denominationDiffs = diffs,
            cashDeltaMinor = cashDeltaMinor,
            grandDeltaMinor = grandDeltaMinor,
        )
    }
}
