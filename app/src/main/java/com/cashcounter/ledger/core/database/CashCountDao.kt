package com.cashcounter.ledger.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Lightweight SQL projection for pre-aggregated cash flow totals (SUM + GROUP BY). */
data class FlowTotalRow(
    val flowType: String,
    val slipCount: Int,
    val totalAmount: Long,
)

@Dao
interface CashCountDao {
    @Query("SELECT * FROM cash_counts ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<CashCountEntity>>

    @Query("SELECT * FROM cash_counts ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CashCountEntity>>

    @Query(
        "SELECT * FROM cash_counts " +
            "WHERE timestamp < :beforeTimestamp OR (timestamp = :beforeTimestamp AND id < :beforeId) " +
            "ORDER BY timestamp DESC, id DESC LIMIT :limit",
    )
    suspend fun getPageBefore(beforeTimestamp: Long, beforeId: Long, limit: Int): List<CashCountEntity>

    @Query("SELECT * FROM cash_counts WHERE timestamp >= :sinceMillis ORDER BY timestamp DESC")
    fun observeSince(sinceMillis: Long): Flow<List<CashCountEntity>>

    @Query(
        "SELECT flowType, COUNT(*) AS slipCount, COALESCE(SUM(cashTotal), 0) AS totalAmount " +
            "FROM cash_counts WHERE timestamp >= :sinceMillis GROUP BY flowType",
    )
    fun observeFlowTotalsSince(sinceMillis: Long): Flow<List<FlowTotalRow>>

    @Query(
        "SELECT partyName FROM cash_counts " +
            "WHERE TRIM(partyName) != '' " +
            "GROUP BY TRIM(partyName) " +
            "ORDER BY COUNT(*) DESC, MAX(timestamp) DESC LIMIT :limit",
    )
    fun observeFrequentParties(limit: Int = 8): Flow<List<String>>

    @Query("SELECT * FROM cash_counts ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<CashCountEntity>

    @Query("SELECT * FROM cash_counts WHERE flowType = :flowType ORDER BY timestamp DESC")
    fun observeByFlowType(flowType: String): Flow<List<CashCountEntity>>

    @Query(
        "SELECT * FROM cash_counts " +
            "WHERE partyName LIKE '%' || :query || '%' " +
            "OR remark LIKE '%' || :query || '%' " +
            "OR shiftTag LIKE '%' || :query || '%' " +
            "OR drawerName LIKE '%' || :query || '%' " +
            "ORDER BY timestamp DESC",
    )
    fun search(query: String): Flow<List<CashCountEntity>>

    @Query("SELECT COUNT(*) FROM cash_counts")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CashCountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CashCountEntity>)

    @Query("DELETE FROM cash_counts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM cash_counts")
    suspend fun clearAll()
}
