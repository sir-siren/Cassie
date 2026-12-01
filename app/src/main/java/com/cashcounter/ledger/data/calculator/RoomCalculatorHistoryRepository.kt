package com.cashcounter.ledger.data.calculator

import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.database.EntityMappers.toDomain
import com.cashcounter.ledger.core.database.EntityMappers.toEntity
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.domain.calculator.repository.CalculatorHistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Room-backed implementation of [CalculatorHistoryRepository]. */
class RoomCalculatorHistoryRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseProvider: () -> AppDatabase,
) : CalculatorHistoryRepository {

    override fun observeRecent(limit: Int): Flow<List<CalculationRecord>> = flow {
        val dao = databaseProvider().calculationDao()
        emitAll(dao.observeRecent(limit).map { list -> list.map { it.toDomain() } })
    }.flowOn(ioDispatcher)

    override fun observeCount(): Flow<Int> = flow {
        val dao = databaseProvider().calculationDao()
        emitAll(dao.observeCount())
    }.flowOn(ioDispatcher)

    override suspend fun getAllSnapshot(): List<CalculationRecord> = withContext(ioDispatcher) {
        databaseProvider().calculationDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun save(record: CalculationRecord): Long = withContext(ioDispatcher) {
        databaseProvider().calculationDao().insert(record.toEntity())
    }

    override suspend fun delete(id: Long) = withContext(ioDispatcher) {
        databaseProvider().calculationDao().deleteById(id)
    }

    override suspend fun clearAll() = withContext(ioDispatcher) {
        databaseProvider().calculationDao().clearAll()
    }
}
