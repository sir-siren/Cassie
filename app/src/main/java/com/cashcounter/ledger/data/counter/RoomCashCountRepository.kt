package com.cashcounter.ledger.data.counter

import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.database.EntityMappers.toDomain
import com.cashcounter.ledger.core.database.EntityMappers.toEntity
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Room-backed implementation of [CashCountRepository].
 * All local database I/O is deferred and dispatched on [ioDispatcher]
 * so cold start remains unblocked and tests stay deterministic.
 */
class RoomCashCountRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseProvider: () -> AppDatabase,
) : CashCountRepository {

    override fun observeAll(): Flow<List<CashCountRecord>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(dao.observeAll().map { list -> list.map { it.toDomain() } })
    }.flowOn(ioDispatcher)

    override fun observeRecent(limit: Int): Flow<List<CashCountRecord>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(dao.observeRecent(limit).map { list -> list.map { it.toDomain() } })
    }.flowOn(ioDispatcher)

    override fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(dao.observeSince(sinceMillis).map { list -> list.map { it.toDomain() } })
    }.flowOn(ioDispatcher)

    override fun observeCount(): Flow<Int> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(dao.observeCount())
    }.flowOn(ioDispatcher)

    override suspend fun getAllSnapshot(): List<CashCountRecord> = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun save(record: CashCountRecord): Long = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().insert(record.toEntity())
    }

    override suspend fun delete(id: Long) = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().deleteById(id)
    }

    override suspend fun clearAll() = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().clearAll()
    }
}
