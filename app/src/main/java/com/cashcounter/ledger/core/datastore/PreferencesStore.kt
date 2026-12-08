package com.cashcounter.ledger.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cashcounter.ledger.core.database.EntityMappers
import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.HapticIntensity
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.security.CryptoVault
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import java.math.BigInteger

private val Context.cashCounterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cash_counter_prefs",
)

class PreferencesStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val cryptoVaultProvider: () -> CryptoVault,
) {
    private val dataStore = context.applicationContext.cashCounterDataStore

    private object Keys {
        val SHOW_COINS = booleanPreferencesKey("show_coins")
        val WORDS_LANGUAGE = stringPreferencesKey("words_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        val PRIVACY_SCREEN = booleanPreferencesKey("privacy_screen_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val AUTO_CLEAR_CLIPBOARD = booleanPreferencesKey("auto_clear_clipboard")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DRAFT_COUNTS_ENC = stringPreferencesKey("draft_counts_enc")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs.toUserSettings() }
        .distinctUntilChanged()
        .flowOn(ioDispatcher)

    suspend fun loadDraft(): DraftSnapshot = withContext(ioDispatcher) {
        val prefs = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        val encrypted = prefs[Keys.DRAFT_COUNTS_ENC].orEmpty()
        if (encrypted.isEmpty()) return@withContext DraftSnapshot()
        val decoded = EntityMappers.decodeCounts(cryptoVaultProvider().decryptString(encrypted))
        DraftSnapshot(counts = decoded)
    }

    suspend fun saveDraft(counts: Map<String, BigInteger>) = withContext(ioDispatcher) {
        if (counts.isEmpty()) {
            dataStore.edit { prefs -> prefs.remove(Keys.DRAFT_COUNTS_ENC) }
            return@withContext
        }
        val encodedCounts = EntityMappers.encodeCounts(counts)
        val encCounts = cryptoVaultProvider().encryptString(encodedCounts)
        dataStore.edit { prefs ->
            prefs[Keys.DRAFT_COUNTS_ENC] = encCounts
        }
    }

    suspend fun clearDraft() = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs.remove(Keys.DRAFT_COUNTS_ENC)
        }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toUserSettings())
            prefs[Keys.SHOW_COINS] = updated.showCoins
            prefs[Keys.WORDS_LANGUAGE] = updated.wordsLanguage.name
            prefs[Keys.THEME_MODE] = updated.themeMode
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.HAPTIC_INTENSITY] = updated.hapticIntensity.name
            prefs[Keys.PRIVACY_SCREEN] = updated.privacyScreenEnabled
            prefs[Keys.APP_LOCK_ENABLED] = updated.appLockEnabled
            prefs[Keys.AUTO_CLEAR_CLIPBOARD] = updated.autoClearClipboard
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
        }
    }

    private fun Preferences.toUserSettings(): UserSettings = UserSettings(
        showCoins = this[Keys.SHOW_COINS] ?: true,
        wordsLanguage = runCatching {
            WordsLanguage.valueOf(this[Keys.WORDS_LANGUAGE] ?: WordsLanguage.EN_IN.name)
        }.getOrDefault(WordsLanguage.EN_IN),
        themeMode = this[Keys.THEME_MODE] ?: "SYSTEM",
        hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: true,
        hapticIntensity = runCatching {
            HapticIntensity.valueOf(this[Keys.HAPTIC_INTENSITY] ?: HapticIntensity.MEDIUM.name)
        }.getOrDefault(HapticIntensity.MEDIUM),
        privacyScreenEnabled = this[Keys.PRIVACY_SCREEN] ?: false,
        appLockEnabled = this[Keys.APP_LOCK_ENABLED] ?: false,
        autoClearClipboard = this[Keys.AUTO_CLEAR_CLIPBOARD] ?: false,
        onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
    )
}
