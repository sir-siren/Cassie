package com.cashcounter.ledger.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DrawerTemplateDao {
    @Query("SELECT * FROM drawer_templates ORDER BY updatedAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<DrawerTemplateEntity>>

    @Query("SELECT * FROM drawer_templates ORDER BY updatedAtMillis DESC, id DESC")
    suspend fun getAllOnce(): List<DrawerTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DrawerTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DrawerTemplateEntity>)

    @Query("DELETE FROM drawer_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM drawer_templates")
    suspend fun clearAll()
}
