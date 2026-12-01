package com.cashcounter.ledger.data.counter

import androidx.room.withTransaction
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.database.EntityMappers.toDomain
import com.cashcounter.ledger.core.database.EntityMappers.toEntity
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.FlowPeriodSummary
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.math.BigInteger

/**
 * Room-backed implementation of [CashCountRepository].
 * All local database I/O is deferred and dispatched on [ioDispatcher]
 * with distinctUntilChanged() and transactional batch writes.
 */
class RoomCashCountRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseProvider: () -> AppDatabase,
) : CashCountRepository {

    override fun observeAll(): Flow<List<CashCountRecord>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(
            dao.observeAll()
                .distinctUntilChanged()
                .map { list -> list.map { it.toDomain() } },
        )
    }.flowOn(ioDispatcher)

    override fun observeRecent(limit: Int): Flow<List<CashCountRecord>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(
            dao.observeRecent(limit)
                .distinctUntilChanged()
                .map { list -> list.map { it.toDomain() } },
        )
    }.flowOn(ioDispatcher)

    override fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(
            dao.observeSince(sinceMillis)
                .distinctUntilChanged()
                .map { list -> list.map { it.toDomain() } },
        )
    }.flowOn(ioDispatcher)

    override fun observeFlowSummarySince(sinceMillis: Long): Flow<FlowPeriodSummary> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(
            dao.observeFlowTotalsSince(sinceMillis)
                .distinctUntilChanged()
                .map { rows ->
                    var cashIn = 0L
                    var cashOut = 0L
                    var slips = 0
                    for (row in rows) {
                        slips += row.slipCount
                        when (row.flowType) {
                            CashFlowType.CASH_IN.name -> cashIn += row.totalAmount
                            CashFlowType.CASH_OUT.name -> cashOut += row.totalAmount
                        }
                    }
                    FlowPeriodSummary(
                        cashIn = BigInteger.valueOf(cashIn),
                        cashOut = BigInteger.valueOf(cashOut),
                        slipCount = slips,
                    )
                },
        )
    }.flowOn(ioDispatcher)

    override fun observeCount(): Flow<Int> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(dao.observeCount().distinctUntilChanged())
    }.flowOn(ioDispatcher)

    override suspend fun getAllSnapshot(): List<CashCountRecord> = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun save(record: CashCountRecord): Long = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().insert(record.toEntity())
    }

    override suspend fun saveAll(records: List<CashCountRecord>) = withContext(ioDispatcher) {
        if (records.isEmpty()) return@withContext
        val db = databaseProvider()
        val entities = ArrayList<com.cashcounter.ledger.core.database.CashCountEntity>(records.size)
        for (rec in records) {
            entities.add(rec.toEntity())
        }
        db.withTransaction {
            db.cashCountDao().insertAll(entities)
        }
        AppDatabase.runAnalyze(db)
    }

    override suspend fun delete(id: Long) = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().deleteById(id)
    }

    override suspend fun clearAll() = withContext(ioDispatcher) {
        databaseProvider().cashCountDao().clearAll()
    }
}
