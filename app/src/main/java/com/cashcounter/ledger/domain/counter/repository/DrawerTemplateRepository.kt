package com.cashcounter.ledger.domain.counter.repository

import com.cashcounter.ledger.core.model.DrawerTemplate
import kotlinx.coroutines.flow.Flow

/** Domain contract for saved Opening Float & multi-drawer templates. */
interface DrawerTemplateRepository {
    fun observeAll(): Flow<List<DrawerTemplate>>
    suspend fun getAllSnapshot(): List<DrawerTemplate>
    suspend fun save(template: DrawerTemplate): Long
    suspend fun saveAll(templates: List<DrawerTemplate>)
    suspend fun delete(id: Long)
    suspend fun clearAll()
}
