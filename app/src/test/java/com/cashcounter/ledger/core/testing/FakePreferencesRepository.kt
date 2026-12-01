package com.cashcounter.ledger.core.testing

import com.cashcounter.ledger.core.model.CashDrawerProfile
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
    private val drawerMap = LinkedHashMap<String, Map<String, BigInteger>>()

    override val settings: Flow<UserSettings> = state

    override suspend fun loadDraft(): DraftSnapshot = DraftSnapshot(
        counts = drawerMap[CashDrawerProfile.MAIN.id].orEmpty(),
        drawerCounts = drawerMap.toMap(),
    )

    override suspend fun saveDraft(counts: Map<String, BigInteger>) {
        saveDrawerDraft(CashDrawerProfile.MAIN.id, counts)
    }

    override suspend fun saveDrawerDraft(drawerId: String, counts: Map<String, BigInteger>) {
        if (counts.isEmpty()) {
            drawerMap.remove(drawerId)
        } else {
            drawerMap[drawerId] = counts
        }
    }

    override suspend fun clearDraft() {
        drawerMap.clear()
    }

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        state.update(transform)
    }
}
