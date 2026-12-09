package com.cashcounter.ledger.domain.settings.backup

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.DrawerTemplate

/**
 * Persists restored cash slips, calculator entries, and drawer templates together as a single
 * atomic transaction. If any table insert fails, all inserts roll back completely.
 */
interface BackupRestoreExecutor {
    suspend fun insertAtomically(
        cashSlips: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        drawerTemplates: List<DrawerTemplate> = emptyList(),
    )
}
