package com.cashcounter.ledger.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CashCountDao {
    @Query("SELECT * FROM cash_counts ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<CashCountEntity>>

    @Query("SELECT * FROM cash_counts ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CashCountEntity>>

    @Query("SELECT * FROM cash_counts WHERE timestamp >= :sinceMillis ORDER BY timestamp DESC")
    fun observeSince(sinceMillis: Long): Flow<List<CashCountEntity>>

    @Query("SELECT * FROM cash_counts ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<CashCountEntity>

    @Query("SELECT * FROM cash_counts WHERE flowType = :flowType ORDER BY timestamp DESC")
    fun observeByFlowType(flowType: String): Flow<List<CashCountEntity>>

    @Query(
        "SELECT * FROM cash_counts " +
            "WHERE partyName LIKE '%' || :query || '%' " +
            "OR remark LIKE '%' || :query || '%' " +
            "OR shiftTag LIKE '%' || :query || '%' " +
            "ORDER BY timestamp DESC",
    )
    fun search(query: String): Flow<List<CashCountEntity>>

    @Query("SELECT COUNT(*) FROM cash_counts")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CashCountEntity): Long

    @Query("DELETE FROM cash_counts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM cash_counts")
    suspend fun clearAll()
}
