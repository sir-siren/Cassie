package com.example.domain.settings.repository

import com.example.core.model.DraftSnapshot
import com.example.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import java.math.BigInteger

/** Domain contract for persisted user preferences and active counter drafts. */
interface PreferencesRepository {
    val settings: Flow<UserSettings>
    suspend fun loadDraft(): DraftSnapshot
    suspend fun saveDraft(counts: Map<String, BigInteger>)
    suspend fun clearDraft()
    suspend fun updateSettings(transform: (UserSettings) -> UserSettings)
}
