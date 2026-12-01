package com.cashcounter.ledger.domain.counter.repository

import com.cashcounter.ledger.core.model.CashCountRecord
import kotlinx.coroutines.flow.Flow

/** Domain contract for observing and persisting cash denomination counts. */
interface CashCountRepository {
    fun observeAll(): Flow<List<CashCountRecord>>
    fun observeRecent(limit: Int): Flow<List<CashCountRecord>>
    fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>>
    fun observeCount(): Flow<Int>
    suspend fun getAllSnapshot(): List<CashCountRecord>
    suspend fun save(record: CashCountRecord): Long
    suspend fun delete(id: Long)
    suspend fun clearAll()
}
