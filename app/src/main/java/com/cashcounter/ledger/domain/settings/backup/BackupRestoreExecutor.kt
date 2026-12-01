package com.cashcounter.ledger.domain.settings.backup

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord

/**
 * Persists restored cash slips and calculator entries together as a single atomic unit.
 * If inserting the second table fails, the first table's inserts must roll back completely.
 */
interface BackupRestoreExecutor {
    suspend fun insertAtomically(
        cashSlips: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
    )
}
