package com.cashcounter.ledger.domain.counter.repository

import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.FlowPeriodSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigInteger

/** Domain contract for observing and persisting cash denomination counts. */
interface CashCountRepository {
    fun observeAll(): Flow<List<CashCountRecord>>
    fun observeRecent(limit: Int): Flow<List<CashCountRecord>>
    fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>>
    fun observeFlowSummarySince(sinceMillis: Long): Flow<FlowPeriodSummary> =
        observeSince(sinceMillis).map { records ->
            var cashIn = BigInteger.ZERO
            var cashOut = BigInteger.ZERO
            for (rec in records) {
                when (rec.flowType) {
                    CashFlowType.CASH_IN -> cashIn = cashIn.add(rec.cashTotal)
                    CashFlowType.CASH_OUT -> cashOut = cashOut.add(rec.cashTotal)
                    CashFlowType.COUNT_ONLY -> Unit
                }
            }
            FlowPeriodSummary(cashIn = cashIn, cashOut = cashOut, slipCount = records.size)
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
