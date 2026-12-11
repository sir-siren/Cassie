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
    private val onDataChanged: suspend () -> Unit = {},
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

    override fun observeFrequentParties(limit: Int): Flow<List<String>> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(
            dao.observeFrequentParties(limit)
                .distinctUntilChanged()
                .map { names -> names.map { it.trim() }.filter { it.isNotEmpty() }.distinct() },
        )
    }.flowOn(ioDispatcher)

    override fun observeFlowSummarySince(sinceMillis: Long): Flow<FlowPeriodSummary> = flow {
        val dao = databaseProvider().cashCountDao()
        emitAll(
            dao.observeSince(sinceMillis)
                .distinctUntilChanged()
                .map { entities ->
                    var cashIn = BigInteger.ZERO
                    var cashOut = BigInteger.ZERO
                    var upiTotal = BigInteger.ZERO
                    var cardTotal = BigInteger.ZERO
                    var bankTotal = BigInteger.ZERO
                    for (entity in entities) {
                        val domain = entity.toDomain()
                        when (domain.flowType) {
                            CashFlowType.CASH_IN -> cashIn = cashIn.add(domain.cashTotal)
                            CashFlowType.CASH_OUT -> cashOut = cashOut.add(domain.cashTotal)
                            CashFlowType.COUNT_ONLY -> Unit
                        }
                        upiTotal = upiTotal.add(domain.upiAmount)
                        cardTotal = cardTotal.add(domain.cardAmount)
                        bankTotal = bankTotal.add(domain.bankAmount)
                    }
                    FlowPeriodSummary(
                        cashIn = cashIn,
                        cashOut = cashOut,
                        slipCount = entities.size,
                        upiTotal = upiTotal,
                        cardTotal = cardTotal,
                        bankTotal = bankTotal,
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
        val id = databaseProvider().cashCountDao().insert(record.toEntity())
        runCatching { onDataChanged() }
        id
    }

    override suspend fun saveAll(records: List<CashCountRecord>) {
        withContext(ioDispatcher) {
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
            runCatching { onDataChanged() }
        }
    }

    override suspend fun delete(id: Long) {
        withContext(ioDispatcher) {
            databaseProvider().cashCountDao().deleteById(id)
            runCatching { onDataChanged() }
        }
    }

    override suspend fun clearAll() {
        withContext(ioDispatcher) {
            databaseProvider().cashCountDao().clearAll()
            runCatching { onDataChanged() }
        }
    }
}
