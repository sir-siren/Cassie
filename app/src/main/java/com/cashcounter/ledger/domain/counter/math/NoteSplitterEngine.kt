package com.cashcounter.ledger.domain.counter.math

import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DenominationSpec
import java.math.BigInteger

/**
 * Formats Indian 100-note bank bundles (straps) for rapid bank deposit verification.
 * Only applies to banknotes (coins return null).
 */
object BankBundleFormatter {
    private val HUNDRED = BigInteger.valueOf(100L)

    fun formatCompactBadge(count: BigInteger, isCoin: Boolean): String? {
        if (isCoin || count < HUNDRED) return null
        val (bundles, loose) = count.divideAndRemainder(HUNDRED)
        return if (loose.signum() == 0) {
            "${bundles}B"
        } else {
            "${bundles}B + $loose"
        }
    }

    fun countTotalBundles(counts: Map<String, BigInteger>): BigInteger {
        var total = BigInteger.ZERO
        for (spec in Currencies.INR.notes) {
            val qty = counts[spec.id] ?: continue
            if (qty >= HUNDRED) {
                total = total.add(qty.divide(HUNDRED))
            }
        }
        return total
    }
}

data class ExactChangePlan(
    val targetAmount: BigInteger,
    val breakdown: Map<String, BigInteger>,
    val allocatedAmount: BigInteger,
    val remainder: BigInteger,
    val totalPieces: BigInteger,
) {
    val isExact: Boolean get() = remainder.signum() == 0
}

data class BankDepositPlan(
    val drawerTotal: BigInteger,
    val keepTarget: BigInteger,
    val keepCounts: Map<String, BigInteger>,
    val keepTotal: BigInteger,
    val depositCounts: Map<String, BigInteger>,
    val depositTotal: BigInteger,
    val keepShortfall: BigInteger,
) {
    val isExactKeep: Boolean get() = keepShortfall.signum() == 0
}

/**
 * Pure domain solver for:
 * 1. Exact Change / Target Amount Splitting (with excluded denominations & Notes-Only toggle).
 * 2. Bank Deposit Partitioning of real physical drawer inventory into Keep-in-Till vs Bank Deposit,
 *    strictly preserving `keep[d] + deposit[d] == available[d]` for every denomination.
 */
object NoteSplitterEngine {

    fun splitExactChange(
        targetAmount: BigInteger,
        excludedDenomIds: Set<String> = emptySet(),
        notesOnly: Boolean = false,
    ): ExactChangePlan {
        if (targetAmount.signum() <= 0) {
            return ExactChangePlan(
                targetAmount = BigInteger.ZERO,
                breakdown = emptyMap(),
                allocatedAmount = BigInteger.ZERO,
                remainder = BigInteger.ZERO,
                totalPieces = BigInteger.ZERO,
            )
        }

        val candidates: List<DenominationSpec> = Currencies.INR.denominations
            .filter { spec ->
                (!notesOnly || !spec.isCoin) && spec.id !in excludedDenomIds
            }
            .sortedWith(compareByDescending<DenominationSpec> { it.value }.thenBy { it.isCoin })

        var remaining = targetAmount
        var allocated = BigInteger.ZERO
        var pieces = BigInteger.ZERO
        val breakdown = LinkedHashMap<String, BigInteger>()

        for (spec in candidates) {
            if (remaining.signum() <= 0) break
            val denomVal = BigInteger.valueOf(spec.value)
            val needed = remaining.divide(denomVal)
            if (needed.signum() > 0) {
                breakdown[spec.id] = needed
                val usedValue = needed.multiply(denomVal)
                allocated = allocated.add(usedValue)
                remaining = remaining.subtract(usedValue)
                pieces = pieces.add(needed)
            }
        }

        return ExactChangePlan(
            targetAmount = targetAmount,
            breakdown = breakdown,
            allocatedAmount = allocated,
            remainder = remaining,
            totalPieces = pieces,
        )
    }

    /**
     * Partitions physical bills/coins in [availableCounts] so the cashier keeps smaller
     * change in the till up to [keepInTillTarget] (preferring coins & lower denominations first
     * for operational change, then higher denominations if needed) and sends larger bills to the bank.
     * Invariant: for every denomination `d`, `keepCounts[d] + depositCounts[d] == availableCounts[d]`.
     */
    fun splitBankDeposit(
        availableCounts: Map<String, BigInteger>,
        keepInTillTarget: BigInteger,
    ): BankDepositPlan {
        val sanitizedAvailable = LinkedHashMap<String, BigInteger>()
        var drawerTotal = BigInteger.ZERO
        for (spec in Currencies.INR.denominations) {
            val qty = availableCounts[spec.id] ?: continue
            if (qty.signum() > 0) {
                sanitizedAvailable[spec.id] = qty
                drawerTotal = drawerTotal.add(BigInteger.valueOf(spec.value).multiply(qty))
            }
        }

        val clampedKeepTarget = keepInTillTarget.coerceAtLeast(BigInteger.ZERO).coerceAtMost(drawerTotal)
        if (clampedKeepTarget.signum() == 0) {
            return BankDepositPlan(
                drawerTotal = drawerTotal,
                keepTarget = BigInteger.ZERO,
                keepCounts = emptyMap(),
                keepTotal = BigInteger.ZERO,
                depositCounts = sanitizedAvailable,
                depositTotal = drawerTotal,
                keepShortfall = BigInteger.ZERO,
            )
        }

        // First allocate larger bills from the highest denomination down to hit keepTarget cleanly,
        // OR prefer keeping small bills/coins first: greedy descending on available gives the closest
        // exact fit without leaving unnecessary unbreakable shortfalls, then we swap high bills for
        // equivalent smaller bills when available! Let's run greedy descending for exactness,
        // and prefer keeping smaller notes/coins by doing ascending fill when remainder allows.
        val keepCounts = LinkedHashMap<String, BigInteger>()
        val depositCounts = LinkedHashMap<String, BigInteger>()

        // Strategy: keep smaller denominations first up to clampedKeepTarget? Wait: if we have 500x2 and 100x3
        // and want to keep 1000, descending gives 500x2 (exact), while ascending gives 100x3 + 500x1 = 800 (200 shortfall!).
        // Better: compute depositTarget = drawerTotal - clampedKeepTarget using largest denominations first!
        // Taking largest denominations for BANK DEPOSIT naturally leaves smaller denominations + coins in the till
        // AND hits the exact keep amount whenever possible!
        val depositTarget = drawerTotal.subtract(clampedKeepTarget)
        var remainingDeposit = depositTarget
        val descendingSpecs = Currencies.INR.denominations
            .sortedWith(compareByDescending<DenominationSpec> { it.value }.thenBy { it.isCoin })

        for (spec in descendingSpecs) {
            val avail = sanitizedAvailable[spec.id] ?: continue
            val denomVal = BigInteger.valueOf(spec.value)
            val takeForDeposit = if (remainingDeposit.signum() > 0) {
                remainingDeposit.divide(denomVal).min(avail)
            } else {
                BigInteger.ZERO
            }
            val keepQty = avail.subtract(takeForDeposit)
            if (takeForDeposit.signum() > 0) {
                depositCounts[spec.id] = takeForDeposit
                remainingDeposit = remainingDeposit.subtract(takeForDeposit.multiply(denomVal))
            }
            if (keepQty.signum() > 0) {
                keepCounts[spec.id] = keepQty
            }
        }

        var keepTotal = BigInteger.ZERO
        var depositTotal = BigInteger.ZERO
        for (spec in Currencies.INR.denominations) {
            val v = BigInteger.valueOf(spec.value)
            keepCounts[spec.id]?.let { keepTotal = keepTotal.add(v.multiply(it)) }
            depositCounts[spec.id]?.let { depositTotal = depositTotal.add(v.multiply(it)) }
        }

        // Note: because we bounded deposit <= depositTarget, keepTotal >= clampedKeepTarget;
        // any leftover remainingDeposit means the till kept slightly more than target due to bill granularity.
        val shortfall = keepInTillTarget.subtract(keepTotal).coerceAtLeast(BigInteger.ZERO)

        return BankDepositPlan(
            drawerTotal = drawerTotal,
            keepTarget = keepInTillTarget.coerceAtLeast(BigInteger.ZERO),
            keepCounts = keepCounts,
            keepTotal = keepTotal,
            depositCounts = depositCounts,
            depositTotal = depositTotal,
            keepShortfall = shortfall,
        )
    }
}
