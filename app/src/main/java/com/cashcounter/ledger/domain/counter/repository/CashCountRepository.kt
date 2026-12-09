package com.cashcounter.ledger.domain.counter.repository

import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.FlowPeriodSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.math.BigInteger

/** Domain contract for observing and persisting cash denomination counts. */
interface CashCountRepository {
    fun observeAll(): Flow<List<CashCountRecord>>
    fun observeRecent(limit: Int): Flow<List<CashCountRecord>>
    fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>>
    fun observeFrequentParties(limit: Int = 8): Flow<List<String>> = flowOf(emptyList())

    fun observeFlowSummarySince(sinceMillis: Long): Flow<FlowPeriodSummary> =
        observeSince(sinceMillis).map { records ->
            var cashIn = BigInteger.ZERO
            var cashOut = BigInteger.ZERO
            var upiTotal = BigInteger.ZERO
            var cardTotal = BigInteger.ZERO
            var bankTotal = BigInteger.ZERO
            for (rec in records) {
                when (rec.flowType) {
                    CashFlowType.CASH_IN -> cashIn = cashIn.add(rec.cashTotal)
                    CashFlowType.CASH_OUT -> cashOut = cashOut.add(rec.cashTotal)
                    CashFlowType.COUNT_ONLY -> Unit
                }
                upiTotal = upiTotal.add(rec.upiAmount)
                cardTotal = cardTotal.add(rec.cardAmount)
                bankTotal = bankTotal.add(rec.bankAmount)
            }
            FlowPeriodSummary(
                cashIn = cashIn,
                cashOut = cashOut,
                slipCount = records.size,
                upiTotal = upiTotal,
                cardTotal = cardTotal,
                bankTotal = bankTotal,
            )
        }

    fun observeCount(): Flow<Int>
    suspend fun getAllSnapshot(): List<CashCountRecord>
    suspend fun save(record: CashCountRecord): Long
    suspend fun saveAll(records: List<CashCountRecord>) {
        for (rec in records) save(rec)
    }
    suspend fun delete(id: Long)
    suspend fun clearAll()
}
