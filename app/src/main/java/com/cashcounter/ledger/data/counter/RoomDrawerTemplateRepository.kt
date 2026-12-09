package com.cashcounter.ledger.data.counter

import androidx.room.withTransaction
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.database.DrawerTemplateEntity
import com.cashcounter.ledger.core.database.EntityMappers.toDomain
import com.cashcounter.ledger.core.database.EntityMappers.toEntity
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.domain.counter.repository.DrawerTemplateRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomDrawerTemplateRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseProvider: () -> AppDatabase,
) : DrawerTemplateRepository {

    override fun observeAll(): Flow<List<DrawerTemplate>> = flow {
        val dao = databaseProvider().drawerTemplateDao()
        emitAll(
            dao.observeAll()
                .distinctUntilChanged()
                .map { list -> list.map { it.toDomain() } },
        )
    }.flowOn(ioDispatcher)

    override suspend fun getAllSnapshot(): List<DrawerTemplate> = withContext(ioDispatcher) {
        databaseProvider().drawerTemplateDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun save(template: DrawerTemplate): Long = withContext(ioDispatcher) {
        databaseProvider().drawerTemplateDao().insert(template.toEntity())
    }

    override suspend fun saveAll(templates: List<DrawerTemplate>) = withContext(ioDispatcher) {
        if (templates.isEmpty()) return@withContext
        val db = databaseProvider()
        val entities = ArrayList<DrawerTemplateEntity>(templates.size)
        for (item in templates) {
            entities.add(item.toEntity())
        }
        db.withTransaction {
            db.drawerTemplateDao().insertAll(entities)
        }
    }

    override suspend fun delete(id: Long) = withContext(ioDispatcher) {
        databaseProvider().drawerTemplateDao().deleteById(id)
    }

    override suspend fun clearAll() = withContext(ioDispatcher) {
        databaseProvider().drawerTemplateDao().clearAll()
    }
}
