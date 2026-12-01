package com.cashcounter.ledger.domain.calculator.repository

import com.cashcounter.ledger.core.model.CalculationRecord
import kotlinx.coroutines.flow.Flow

/** Domain contract for observing and persisting calculator tape history. */
interface CalculatorHistoryRepository {
    fun observeRecent(limit: Int = 50): Flow<List<CalculationRecord>>
    fun observeCount(): Flow<Int>
    suspend fun getAllSnapshot(): List<CalculationRecord>
    suspend fun save(record: CalculationRecord): Long
    suspend fun saveAll(records: List<CalculationRecord>) {
        for (rec in records) save(rec)
    }
    suspend fun delete(id: Long)
    suspend fun clearAll()
}
