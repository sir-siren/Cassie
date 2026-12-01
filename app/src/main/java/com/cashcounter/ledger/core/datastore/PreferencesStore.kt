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
import com.cashcounter.ledger.core.model.CashDrawerProfile
import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.security.CryptoVault
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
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
        val PRIVACY_SCREEN = booleanPreferencesKey("privacy_screen_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val OPENING_FLOAT_AMOUNT = stringPreferencesKey("opening_float_amount")
        val DEDUCT_OPENING_FLOAT = booleanPreferencesKey("deduct_opening_float")
        val ACTIVE_DRAWER_ID = stringPreferencesKey("active_drawer_id")
        val DRAFT_COUNTS_ENC = stringPreferencesKey("draft_counts_enc")
        val DRAFT_COUNTS_COUNTER2_ENC = stringPreferencesKey("draft_counts_counter_2_enc")
        val DRAFT_COUNTS_SAFE_ENC = stringPreferencesKey("draft_counts_safe_enc")

        fun draftKeyFor(drawerId: String): Preferences.Key<String> = when (drawerId) {
            CashDrawerProfile.COUNTER_2.id -> DRAFT_COUNTS_COUNTER2_ENC
            CashDrawerProfile.SAFE.id -> DRAFT_COUNTS_SAFE_ENC
            else -> DRAFT_COUNTS_ENC
        }
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs.toUserSettings() }
        .flowOn(ioDispatcher)

    suspend fun loadDraft(): DraftSnapshot = withContext(ioDispatcher) {
        val prefs = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        val vault = cryptoVaultProvider()
        val drawerMap = LinkedHashMap<String, Map<String, BigInteger>>()
        for (drawer in CashDrawerProfile.entries) {
            val encrypted = prefs[Keys.draftKeyFor(drawer.id)].orEmpty()
            if (encrypted.isNotEmpty()) {
                val decoded = EntityMappers.decodeCounts(vault.decryptString(encrypted))
                if (decoded.isNotEmpty()) {
                    drawerMap[drawer.id] = decoded
                }
            }
        }
        val mainCounts = drawerMap[CashDrawerProfile.MAIN.id].orEmpty()
        DraftSnapshot(counts = mainCounts, drawerCounts = drawerMap)
    }

    suspend fun saveDraft(counts: Map<String, BigInteger>) {
        saveDrawerDraft(CashDrawerProfile.MAIN.id, counts)
    }

    suspend fun saveDrawerDraft(drawerId: String, counts: Map<String, BigInteger>) = withContext(ioDispatcher) {
        val key = Keys.draftKeyFor(drawerId)
        if (counts.isEmpty()) {
            dataStore.edit { prefs -> prefs.remove(key) }
            return@withContext
        }
        val encodedCounts = EntityMappers.encodeCounts(counts)
        val encCounts = cryptoVaultProvider().encryptString(encodedCounts)
        dataStore.edit { prefs ->
            prefs[key] = encCounts
        }
    }

    suspend fun clearDraft() = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            for (drawer in CashDrawerProfile.entries) {
                prefs.remove(Keys.draftKeyFor(drawer.id))
            }
        }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toUserSettings())
            prefs[Keys.SHOW_COINS] = updated.showCoins
            prefs[Keys.WORDS_LANGUAGE] = updated.wordsLanguage.name
            prefs[Keys.THEME_MODE] = updated.themeMode
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.PRIVACY_SCREEN] = updated.privacyScreenEnabled
            prefs[Keys.APP_LOCK_ENABLED] = updated.appLockEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            prefs[Keys.OPENING_FLOAT_AMOUNT] = updated.openingFloatAmount.filter { it in '0'..'9' }.take(18)
            prefs[Keys.DEDUCT_OPENING_FLOAT] = updated.deductOpeningFloat
            prefs[Keys.ACTIVE_DRAWER_ID] = CashDrawerProfile.fromId(updated.activeDrawerId).id
        }
    }

    private fun Preferences.toUserSettings(): UserSettings = UserSettings(
        showCoins = this[Keys.SHOW_COINS] ?: true,
        wordsLanguage = runCatching {
            WordsLanguage.valueOf(this[Keys.WORDS_LANGUAGE] ?: WordsLanguage.EN_IN.name)
        }.getOrDefault(WordsLanguage.EN_IN),
        themeMode = this[Keys.THEME_MODE] ?: "SYSTEM",
        hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: true,
        privacyScreenEnabled = this[Keys.PRIVACY_SCREEN] ?: false,
        appLockEnabled = this[Keys.APP_LOCK_ENABLED] ?: false,
        onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
        openingFloatAmount = this[Keys.OPENING_FLOAT_AMOUNT].orEmpty().filter { it in '0'..'9' }.take(18),
        deductOpeningFloat = this[Keys.DEDUCT_OPENING_FLOAT] ?: false,
        activeDrawerId = CashDrawerProfile.fromId(this[Keys.ACTIVE_DRAWER_ID] ?: CashDrawerProfile.MAIN.id).id,
    )
}
