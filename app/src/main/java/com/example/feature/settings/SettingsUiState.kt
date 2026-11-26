package com.example.feature.settings

import androidx.compose.runtime.Immutable
import com.example.core.model.Currencies
import com.example.core.model.CurrencyConfig
import com.example.core.model.UserSettings
import com.example.domain.update.model.UpdateState

@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val currency: CurrencyConfig = Currencies.INR,
    val savedCountsTotal: Int = 0,
    val savedCalculationsTotal: Int = 0,
    val updateState: UpdateState = UpdateState.Idle,
)
