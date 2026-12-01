package com.cashcounter.ledger.data.settings

import com.cashcounter.ledger.core.datastore.PreferencesStore
import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import java.math.BigInteger

/** Jetpack DataStore-backed implementation of [PreferencesRepository]. */
class DataStorePreferencesRepository(
    private val store: PreferencesStore,
) : PreferencesRepository {
    override val settings: Flow<UserSettings> = store.settingsFlow

    override suspend fun loadDraft(): DraftSnapshot = store.loadDraft()

    override suspend fun saveDraft(counts: Map<String, BigInteger>) {
        store.saveDraft(counts)
    }

    override suspend fun saveDrawerDraft(drawerId: String, counts: Map<String, BigInteger>) {
        store.saveDrawerDraft(drawerId, counts)
    }

    override suspend fun clearDraft() {
        store.clearDraft()
    }

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        store.updateSettings(transform)
    }
}
