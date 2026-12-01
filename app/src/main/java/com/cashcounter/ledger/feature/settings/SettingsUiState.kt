package com.cashcounter.ledger.feature.settings

import androidx.compose.runtime.Immutable
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.domain.update.model.UpdateState

@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val currency: CurrencyConfig = Currencies.INR,
    val savedCountsTotal: Int = 0,
    val savedCalculationsTotal: Int = 0,
    val updateState: UpdateState = UpdateState.Idle,
)
