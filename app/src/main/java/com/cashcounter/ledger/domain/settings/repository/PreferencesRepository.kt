package com.cashcounter.ledger.domain.settings.repository

import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import java.math.BigInteger

/** Domain contract for persisted user preferences and active counter draft. */
interface PreferencesRepository {
    val settings: Flow<UserSettings>
    fun readCachedSnapshot(): UserSettings? = null
    fun hasCachedDraftHint(): Boolean = true
    suspend fun loadDraft(): DraftSnapshot
    suspend fun saveDraft(counts: Map<String, BigInteger>)
    suspend fun clearDraft()
    suspend fun updateSettings(transform: (UserSettings) -> UserSettings)
}
