package com.cashcounter.ledger.data.settings

import androidx.room.withTransaction
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.database.EntityMappers.toEntity
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.domain.settings.backup.BackupRestoreExecutor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Room-backed atomic restore executor: wraps both table inserts in a single SQLite/SQLCipher
 * transaction so a failure mid-restore rolls back cleanly with zero partial writes.
 */
class RoomBackupRestoreExecutor(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseProvider: () -> AppDatabase,
) : BackupRestoreExecutor {

    override suspend fun insertAtomically(
        cashSlips: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
    ): Unit = withContext(ioDispatcher) {
        if (cashSlips.isEmpty() && calculations.isEmpty()) return@withContext
        val db = databaseProvider()
        db.withTransaction {
            if (cashSlips.isNotEmpty()) {
                db.cashCountDao().insertAll(cashSlips.map { it.toEntity() })
            }
            if (calculations.isNotEmpty()) {
                db.calculationDao().insertAll(calculations.map { it.toEntity() })
            }
        }
        AppDatabase.runAnalyze(db)
    }
}
