/**
 * Synchronous cold-start preference cache mirrored from DataStore.
 *
 * Holds under 150 bytes of non-sensitive launch flags so Frame 1 renders in the
 * chosen theme without a blank flash while DataStore remains the canonical store.
 *
 * @module core/datastore/StartupSnapshotCache
 * @fileoverview Cache launch settings for Frame 1
 * @version 3.4.0
 * @since 3.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.datastore

import android.content.Context
import androidx.core.content.edit
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage

class StartupSnapshotCache(
    context: Context,
    prefsName: String = PREFS_NAME,
) {

    private val prefs by lazy(LazyThreadSafetyMode.PUBLICATION) {
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    }

    @Volatile
    private var hasLoaded = false

    @Volatile
    private var inMemorySnapshot: UserSettings? = null

    @Volatile
    private var inMemoryDraftHint: Boolean? = null

    fun hasSavedDraftHint(): Boolean {
        inMemoryDraftHint?.let { return it }
        val resolved = runCatching {
            if (!prefs.contains(KEY_HAS_SAVED_DRAFT)) {
                true
            } else {
                prefs.getBoolean(KEY_HAS_SAVED_DRAFT, true)
            }
        }.getOrDefault(true)
        inMemoryDraftHint = resolved
        return resolved
    }

    fun writeHasSavedDraftHint(hasDraft: Boolean) {
        inMemoryDraftHint = hasDraft
        runCatching {
            prefs.edit {
                putBoolean(KEY_HAS_SAVED_DRAFT, hasDraft)
            }
        }
    }

    fun readOrNull(): UserSettings? {
        if (hasLoaded) return inMemorySnapshot
        val loaded = runCatching {
            if (!prefs.getBoolean(KEY_INITIALIZED, false)) return@runCatching null
            val gst = prefs.getInt(KEY_DEFAULT_GST, 18)
            val reminderDays = prefs.getInt(KEY_BACKUP_REMINDER_DAYS, 0)
            val rawTheme = prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
            val safeTheme = if (rawTheme in VALID_THEME_MODES) rawTheme else "SYSTEM"
            UserSettings(
                currencyCode = Currencies.byCode(prefs.getString(KEY_CURRENCY_CODE, "INR") ?: "INR").code,
                showCoins = prefs.getBoolean(KEY_SHOW_COINS, true),
                wordsLanguage = runCatching {
                    WordsLanguage.valueOf(prefs.getString(KEY_WORDS_LANGUAGE, WordsLanguage.EN_IN.name) ?: WordsLanguage.EN_IN.name)
                }.getOrDefault(WordsLanguage.EN_IN),
                themeMode = safeTheme,
                compactDensity = prefs.getBoolean(KEY_COMPACT_DENSITY, false),
                hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
                keepScreenAwake = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false),
                confirmBeforeClear = prefs.getBoolean(KEY_CONFIRM_BEFORE_CLEAR, true),
                autoDetectShift = prefs.getBoolean(KEY_AUTO_DETECT_SHIFT, true),
                defaultGstPercent = if (gst in UserSettings.SUPPORTED_GST_RATES) gst else 18,
                shopName = prefs.getString(KEY_SHOP_NAME, "").orEmpty().take(60),
                backupReminderDays = if (reminderDays in UserSettings.SUPPORTED_REMINDER_DAYS) reminderDays else 0,
                lastBackupTimestampMillis = prefs.getLong(KEY_LAST_BACKUP_TS, 0L).coerceAtLeast(0L),
                privacyScreenEnabled = prefs.getBoolean(KEY_PRIVACY_SCREEN, false),
                appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false),
                onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            )
        }.getOrNull()
        inMemorySnapshot = loaded
        hasLoaded = true
        return loaded
    }

    fun write(settings: UserSettings) {
        inMemorySnapshot = settings
        hasLoaded = true
        runCatching {
            prefs.edit {
                putBoolean(KEY_INITIALIZED, true)
                putString(KEY_CURRENCY_CODE, Currencies.byCode(settings.currencyCode).code)
                putBoolean(KEY_SHOW_COINS, settings.showCoins)
                putString(KEY_WORDS_LANGUAGE, settings.wordsLanguage.name)
                putString(KEY_THEME_MODE, settings.themeMode)
                putBoolean(KEY_COMPACT_DENSITY, settings.compactDensity)
                putBoolean(KEY_HAPTICS_ENABLED, settings.hapticsEnabled)
                putBoolean(KEY_KEEP_SCREEN_AWAKE, settings.keepScreenAwake)
                putBoolean(KEY_CONFIRM_BEFORE_CLEAR, settings.confirmBeforeClear)
                putBoolean(KEY_AUTO_DETECT_SHIFT, settings.autoDetectShift)
                putInt(KEY_DEFAULT_GST, settings.defaultGstPercent)
                putString(KEY_SHOP_NAME, settings.shopName)
                putInt(KEY_BACKUP_REMINDER_DAYS, settings.backupReminderDays)
                putLong(KEY_LAST_BACKUP_TS, settings.lastBackupTimestampMillis)
                putBoolean(KEY_PRIVACY_SCREEN, settings.privacyScreenEnabled)
                putBoolean(KEY_APP_LOCK, settings.appLockEnabled)
                putBoolean(KEY_ONBOARDING_COMPLETED, settings.onboardingCompleted)
            }
        }
    }

    private companion object {
        val VALID_THEME_MODES = setOf("SYSTEM", "LIGHT", "DARK")
        const val PREFS_NAME = "caisse_startup_bootstrap"
        const val KEY_INITIALIZED = "init"
        const val KEY_HAS_SAVED_DRAFT = "has_saved_draft"
        const val KEY_CURRENCY_CODE = "currency"
        const val KEY_SHOW_COINS = "coins"
        const val KEY_WORDS_LANGUAGE = "lang"
        const val KEY_THEME_MODE = "theme"
        const val KEY_COMPACT_DENSITY = "compact"
        const val KEY_HAPTICS_ENABLED = "haptics"
        const val KEY_KEEP_SCREEN_AWAKE = "awake"
        const val KEY_CONFIRM_BEFORE_CLEAR = "confirm_clear"
        const val KEY_AUTO_DETECT_SHIFT = "auto_shift"
        const val KEY_DEFAULT_GST = "gst"
        const val KEY_SHOP_NAME = "shop_name"
        const val KEY_BACKUP_REMINDER_DAYS = "backup_remind"
        const val KEY_LAST_BACKUP_TS = "last_backup_ts"
        const val KEY_PRIVACY_SCREEN = "privacy"
        const val KEY_APP_LOCK = "lock"
        const val KEY_ONBOARDING_COMPLETED = "onboarded"
    }
}
