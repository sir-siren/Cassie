package com.cashcounter.ledger.feature.settings

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.domain.update.model.UpdateState

enum class SettingsOperation(val label: String) {
    EXPORT_CASH_PDF("Exporting Cash Register PDF…"),
    EXPORT_CSV("Exporting Cash Ledger CSV…"),
    EXPORT_CALC_PDF("Exporting Calculator History PDF…"),
    EXPORT_BACKUP("Creating Caisse Backup…"),
    RESTORE_BACKUP("Restoring Caisse Backup…"),
}

@Immutable
data class BackupRestorePreview(
    val schemaVersion: Int,
    val cashSlipsToAdd: Int,
    val calculationsToAdd: Int,
    val drawerTemplatesToAdd: Int = 0,
    val duplicatesSkipped: Int,
    val includesPortableSettings: Boolean,
    val includesDraft: Boolean,
    val isEncrypted: Boolean = false,
)

@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val currency: CurrencyConfig = Currencies.INR,
    val savedCountsTotal: Int = 0,
    val savedCalculationsTotal: Int = 0,
    val savedTemplatesTotal: Int = 0,
    val isBackupOverdue: Boolean = false,
    val daysSinceLastBackup: Int? = null,
    val updateState: UpdateState = UpdateState.Idle,
    val activeOperation: SettingsOperation? = null,
    val pendingRestorePreview: BackupRestorePreview? = null,
    val awaitingRestorePassphrase: Boolean = false,
    val restorePassphraseError: String? = null,
) {
    val isBusy: Boolean get() = activeOperation != null
}
