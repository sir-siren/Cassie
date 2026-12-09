package com.cashcounter.ledger.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cashcounter.ledger.core.database.EntityMappers
import com.cashcounter.ledger.core.model.AccentColor
import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.StartupTab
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
import kotlinx.coroutines.flow.onEach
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
    private val startupSnapshotCache = StartupSnapshotCache(context.applicationContext)

    private object Keys {
        val SHOW_COINS = booleanPreferencesKey("show_coins")
        val WORDS_LANGUAGE = stringPreferencesKey("words_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val COMPACT_DENSITY = booleanPreferencesKey("compact_density")
        val DEFAULT_STARTUP_TAB = stringPreferencesKey("default_startup_tab")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val CONFIRM_BEFORE_CLEAR = booleanPreferencesKey("confirm_before_clear")
        val AUTO_DETECT_SHIFT = booleanPreferencesKey("auto_detect_shift")
        val DEFAULT_GST_PERCENT = intPreferencesKey("default_gst_percent")
        val HIDDEN_DENOMINATIONS = stringPreferencesKey("hidden_denominations")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val PRIVACY_SCREEN = booleanPreferencesKey("privacy_screen_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DRAFT_COUNTS_ENC = stringPreferencesKey("draft_counts_enc")
    }

    fun readCachedSnapshot(): UserSettings? = startupSnapshotCache.readOrNull()

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs.toUserSettings() }
        .distinctUntilChanged()
        .onEach { settings -> startupSnapshotCache.write(settings) }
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
        var committed = UserSettings()
        dataStore.edit { prefs ->
            val updated = transform(prefs.toUserSettings())
            committed = updated
            prefs[Keys.SHOW_COINS] = updated.showCoins
            prefs[Keys.WORDS_LANGUAGE] = updated.wordsLanguage.name
            prefs[Keys.THEME_MODE] = updated.themeMode
            prefs[Keys.ACCENT_COLOR] = updated.accentColor.name
            prefs[Keys.COMPACT_DENSITY] = updated.compactDensity
            prefs[Keys.DEFAULT_STARTUP_TAB] = updated.defaultStartupTab.name
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.KEEP_SCREEN_AWAKE] = updated.keepScreenAwake
            prefs[Keys.CONFIRM_BEFORE_CLEAR] = updated.confirmBeforeClear
            prefs[Keys.AUTO_DETECT_SHIFT] = updated.autoDetectShift
            prefs[Keys.DEFAULT_GST_PERCENT] = if (updated.defaultGstPercent in UserSettings.SUPPORTED_GST_RATES) {
                updated.defaultGstPercent
            } else {
                18
            }
            prefs[Keys.HIDDEN_DENOMINATIONS] = updated.hiddenDenominationIds.sorted().joinToString(",")
            prefs[Keys.SHOP_NAME] = updated.shopName.trim().take(60)
            prefs[Keys.BACKUP_REMINDER_DAYS] = if (updated.backupReminderDays in UserSettings.SUPPORTED_REMINDER_DAYS) {
                updated.backupReminderDays
            } else {
                0
            }
            prefs[Keys.LAST_BACKUP_TIMESTAMP] = updated.lastBackupTimestampMillis.coerceAtLeast(0L)
            prefs[Keys.PRIVACY_SCREEN] = updated.privacyScreenEnabled
            prefs[Keys.APP_LOCK_ENABLED] = updated.appLockEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
        }
        startupSnapshotCache.write(committed)
    }

    private fun Preferences.toUserSettings(): UserSettings {
        val rawHidden = this[Keys.HIDDEN_DENOMINATIONS].orEmpty()
        val hiddenSet = if (rawHidden.isBlank()) {
            emptySet()
        } else {
            rawHidden.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet()
        }
        val gst = this[Keys.DEFAULT_GST_PERCENT] ?: 18
        val reminder = this[Keys.BACKUP_REMINDER_DAYS] ?: 0
        return UserSettings(
            showCoins = this[Keys.SHOW_COINS] ?: true,
            wordsLanguage = runCatching {
                WordsLanguage.valueOf(this[Keys.WORDS_LANGUAGE] ?: WordsLanguage.EN_IN.name)
            }.getOrDefault(WordsLanguage.EN_IN),
            themeMode = this[Keys.THEME_MODE] ?: "SYSTEM",
            accentColor = AccentColor.fromNameOrDefault(this[Keys.ACCENT_COLOR]),
            compactDensity = this[Keys.COMPACT_DENSITY] ?: false,
            defaultStartupTab = StartupTab.fromNameOrDefault(this[Keys.DEFAULT_STARTUP_TAB]),
            hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: true,
            keepScreenAwake = this[Keys.KEEP_SCREEN_AWAKE] ?: false,
            confirmBeforeClear = this[Keys.CONFIRM_BEFORE_CLEAR] ?: true,
            autoDetectShift = this[Keys.AUTO_DETECT_SHIFT] ?: true,
            defaultGstPercent = if (gst in UserSettings.SUPPORTED_GST_RATES) gst else 18,
            hiddenDenominationIds = hiddenSet,
            shopName = this[Keys.SHOP_NAME].orEmpty(),
            backupReminderDays = if (reminder in UserSettings.SUPPORTED_REMINDER_DAYS) reminder else 0,
            lastBackupTimestampMillis = (this[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L).coerceAtLeast(0L),
            privacyScreenEnabled = this[Keys.PRIVACY_SCREEN] ?: false,
            appLockEnabled = this[Keys.APP_LOCK_ENABLED] ?: false,
            onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }
}
