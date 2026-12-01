package com.cashcounter.ledger.core.testing

import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.math.BigInteger

/**
 * In-memory fake implementation of [PreferencesRepository] for deterministic JVM and Robolectric tests.
 */
class FakePreferencesRepository(
    initial: UserSettings = UserSettings(onboardingCompleted = true),
) : PreferencesRepository {
    val state = MutableStateFlow(initial)
    private var draftCounts: Map<String, BigInteger> = emptyMap()

    override val settings: Flow<UserSettings> = state

    override suspend fun loadDraft(): DraftSnapshot = DraftSnapshot(counts = draftCounts)

    override suspend fun saveDraft(counts: Map<String, BigInteger>) {
        draftCounts = counts
    }

    override suspend fun clearDraft() {
        draftCounts = emptyMap()
    }

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        state.update(transform)
    }
}
