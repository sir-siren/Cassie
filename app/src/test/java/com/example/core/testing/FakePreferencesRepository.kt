package com.example.core.testing

import com.example.core.model.DraftSnapshot
import com.example.core.model.UserSettings
import com.example.domain.settings.repository.PreferencesRepository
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
    private var draft = DraftSnapshot()

    override val settings: Flow<UserSettings> = state

    override suspend fun loadDraft(): DraftSnapshot = draft

    override suspend fun saveDraft(counts: Map<String, BigInteger>) {
        draft = DraftSnapshot(counts = counts)
    }

    override suspend fun clearDraft() {
        draft = DraftSnapshot()
    }

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        state.update(transform)
    }
}
