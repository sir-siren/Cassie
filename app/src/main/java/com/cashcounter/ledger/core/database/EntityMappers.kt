package com.cashcounter.ledger.core.database

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.domain.counter.math.CountCodec
import java.math.BigInteger

object EntityMappers {

    private val LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE)
    private val LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE)
    private val INT_MAX = BigInteger.valueOf(Int.MAX_VALUE.toLong())

    /**
     * Zero-reflection serialization supporting distinct note/coin IDs and arbitrary-precision counts:
     * e.g. "N500:4,N20:2,C20:5,C10:3,C5:2"
     */
    fun encodeCounts(counts: Map<String, BigInteger>): String = CountCodec.encodeCounts(counts)

    /**
     * Decodes both modern ID keys ("N500:4,C20:5") and legacy numeric keys ("500:4,5:2")
     * losslessly into arbitrary-precision [BigInteger] counts.
     */
    fun decodeCounts(raw: String): Map<String, BigInteger> = CountCodec.decodeCounts(raw)

    /** Primitive Long fast-path summation with transparent BigInteger overflow promotion. */
    fun computeTotals(counts: Map<String, BigInteger>): Pair<BigInteger, BigInteger> =
        CountCodec.computeTotals(counts)

    fun parseNonNegativeBigInt(raw: String?): BigInteger = CountCodec.parseNonNegativeBigInt(raw)

    fun CashCountEntity.toDomain(): CashCountRecord {
        val decoded = decodeCounts(countsSerialized)
        val (exactCashTotal, exactPieces) = if (decoded.isNotEmpty()) {
            computeTotals(decoded)
        } else {
            BigInteger.valueOf(cashTotal.coerceAtLeast(0L)) to BigInteger.valueOf(totalPieces.toLong().coerceAtLeast(0L))
        }
        val upi = parseNonNegativeBigInt(upiAmount)
        val card = parseNonNegativeBigInt(cardAmount)
        val bank = parseNonNegativeBigInt(bankAmount)
        val shiftTotal = exactCashTotal.add(upi).add(card).add(bank)
        val resolvedCurrencyCode = Currencies.byCode(currencyCode).code
        val trimmedExpected = expectedAmount.trim()
        val parsedExpected = if (trimmedExpected.isNotEmpty() && trimmedExpected.all { it in '0'..'9' }) {
            runCatching { BigInteger(trimmedExpected) }.getOrNull()
        } else {
            null
        }
        return CashCountRecord(
            id = id,
            currencyCode = resolvedCurrencyCode,
            counts = decoded,
            cashTotal = exactCashTotal,
            grandTotal = shiftTotal,
            totalPieces = exactPieces,
            flowType = runCatching { CashFlowType.valueOf(flowType) }.getOrDefault(CashFlowType.CASH_IN),
            shiftTag = shiftTag,
            partyName = partyName,
            remark = remark,
            timestamp = timestamp,
            upiAmount = upi,
            cardAmount = card,
            bankAmount = bank,
            drawerName = drawerName.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            expectedAmount = parsedExpected,
        )
    }

    fun CashCountRecord.toEntity(): CashCountEntity {
        val effectiveGrand = cashTotal.add(upiAmount).add(cardAmount).add(bankAmount)
        return CashCountEntity(
            id = id,
            currencyCode = Currencies.byCode(currencyCode).code,
            countsSerialized = encodeCounts(counts),
            cashTotal = cashTotal.coerceIn(LONG_MIN, LONG_MAX).toLong(),
            grandTotal = effectiveGrand.coerceIn(LONG_MIN, LONG_MAX).toLong(),
            totalPieces = totalPieces.coerceIn(BigInteger.ZERO, INT_MAX).toInt(),
            flowType = flowType.name,
            shiftTag = shiftTag,
            partyName = partyName,
            remark = remark,
            timestamp = timestamp,
            upiAmount = upiAmount.coerceAtLeast(BigInteger.ZERO).toString(),
            cardAmount = cardAmount.coerceAtLeast(BigInteger.ZERO).toString(),
            bankAmount = bankAmount.coerceAtLeast(BigInteger.ZERO).toString(),
            drawerName = drawerName.trim().ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            expectedAmount = expectedAmount?.coerceAtLeast(BigInteger.ZERO)?.toString().orEmpty(),
        )
    }

    fun DrawerTemplateEntity.toDomain(): DrawerTemplate {
        val decoded = decodeCounts(countsSerialized)
        val (computedTotal, computedPieces) = computeTotals(decoded)
        val resolvedTotal = if (decoded.isNotEmpty()) computedTotal else parseNonNegativeBigInt(totalAmount)
        return DrawerTemplate(
            id = id,
            name = name,
            drawerName = drawerName.ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            counts = decoded,
            totalAmount = resolvedTotal,
            totalPieces = computedPieces,
            updatedAtMillis = updatedAtMillis,
        )
    }

    fun DrawerTemplate.toEntity(): DrawerTemplateEntity {
        val (computedTotal, _) = computeTotals(counts)
        val effectiveTotal = if (counts.isNotEmpty()) computedTotal else totalAmount.coerceAtLeast(BigInteger.ZERO)
        return DrawerTemplateEntity(
            id = id,
            name = name.trim().take(64),
            drawerName = drawerName.trim().take(48).ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME },
            countsSerialized = encodeCounts(counts),
            totalAmount = effectiveTotal.toString(),
            updatedAtMillis = updatedAtMillis,
        )
    }

    fun CalculationEntity.toDomain(): CalculationRecord = CalculationRecord(
        id = id,
        expression = expression,
        result = result,
        timestamp = timestamp,
    )

    fun CalculationRecord.toEntity(): CalculationEntity = CalculationEntity(
        id = id,
        expression = expression,
        result = result,
        timestamp = timestamp,
    )
}
