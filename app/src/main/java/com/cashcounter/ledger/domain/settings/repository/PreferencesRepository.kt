package com.cashcounter.ledger.domain.settings.repository

import com.cashcounter.ledger.core.model.CashDrawerProfile
import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import java.math.BigInteger

/** Domain contract for persisted user preferences and multi-drawer counter drafts. */
interface PreferencesRepository {
    val settings: Flow<UserSettings>
    suspend fun loadDraft(): DraftSnapshot
    suspend fun saveDraft(counts: Map<String, BigInteger>)
    suspend fun saveDrawerDraft(drawerId: String, counts: Map<String, BigInteger>) {
        if (drawerId == CashDrawerProfile.MAIN.id) saveDraft(counts)
    }
    suspend fun clearDraft()
    suspend fun updateSettings(transform: (UserSettings) -> UserSettings)
}
