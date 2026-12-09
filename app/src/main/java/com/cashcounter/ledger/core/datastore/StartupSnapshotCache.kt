package com.cashcounter.ledger.core.datastore

import android.content.Context
import androidx.core.content.edit
import com.cashcounter.ledger.core.model.AccentColor
import com.cashcounter.ledger.core.model.StartupTab
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage

/**
 * Tiny synchronous cold-start bootstrap snapshot (<150 bytes) mirroring non-sensitive
 * launch preferences so Frame 1 renders immediately on the user's chosen theme, accent,
 * and startup tab with zero blank flash while DataStore remains the canonical source of truth.
 */
class StartupSnapshotCache(
    context: Context,
    prefsName: String = PREFS_NAME,
) {

    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun readOrNull(): UserSettings? = runCatching {
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) return@runCatching null
        val rawHidden = prefs.getString(KEY_HIDDEN_DENOMS, "").orEmpty()
        val hiddenSet = if (rawHidden.isBlank()) {
            emptySet()
        } else {
            rawHidden.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet()
        }
        val gst = prefs.getInt(KEY_DEFAULT_GST, 18)
        val reminderDays = prefs.getInt(KEY_BACKUP_REMINDER_DAYS, 0)
        UserSettings(
            showCoins = prefs.getBoolean(KEY_SHOW_COINS, true),
            wordsLanguage = runCatching {
                WordsLanguage.valueOf(prefs.getString(KEY_WORDS_LANGUAGE, WordsLanguage.EN_IN.name) ?: WordsLanguage.EN_IN.name)
            }.getOrDefault(WordsLanguage.EN_IN),
            themeMode = prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM",
            accentColor = AccentColor.fromNameOrDefault(prefs.getString(KEY_ACCENT_COLOR, AccentColor.EMERALD.name)),
            compactDensity = prefs.getBoolean(KEY_COMPACT_DENSITY, false),
            defaultStartupTab = StartupTab.fromNameOrDefault(prefs.getString(KEY_STARTUP_TAB, StartupTab.COUNTER.name)),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
            keepScreenAwake = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false),
            confirmBeforeClear = prefs.getBoolean(KEY_CONFIRM_BEFORE_CLEAR, true),
            autoDetectShift = prefs.getBoolean(KEY_AUTO_DETECT_SHIFT, true),
            defaultGstPercent = if (gst in UserSettings.SUPPORTED_GST_RATES) gst else 18,
            hiddenDenominationIds = hiddenSet,
            shopName = prefs.getString(KEY_SHOP_NAME, "").orEmpty(),
            backupReminderDays = if (reminderDays in UserSettings.SUPPORTED_REMINDER_DAYS) reminderDays else 0,
            lastBackupTimestampMillis = prefs.getLong(KEY_LAST_BACKUP_TS, 0L),
            privacyScreenEnabled = prefs.getBoolean(KEY_PRIVACY_SCREEN, false),
            appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
        )
    }.getOrNull()

    fun write(settings: UserSettings) {
        runCatching {
            prefs.edit {
                putBoolean(KEY_INITIALIZED, true)
                putBoolean(KEY_SHOW_COINS, settings.showCoins)
                putString(KEY_WORDS_LANGUAGE, settings.wordsLanguage.name)
                putString(KEY_THEME_MODE, settings.themeMode)
                putString(KEY_ACCENT_COLOR, settings.accentColor.name)
                putBoolean(KEY_COMPACT_DENSITY, settings.compactDensity)
                putString(KEY_STARTUP_TAB, settings.defaultStartupTab.name)
                putBoolean(KEY_HAPTICS_ENABLED, settings.hapticsEnabled)
                putBoolean(KEY_KEEP_SCREEN_AWAKE, settings.keepScreenAwake)
                putBoolean(KEY_CONFIRM_BEFORE_CLEAR, settings.confirmBeforeClear)
                putBoolean(KEY_AUTO_DETECT_SHIFT, settings.autoDetectShift)
                putInt(KEY_DEFAULT_GST, settings.defaultGstPercent)
                putString(KEY_HIDDEN_DENOMS, settings.hiddenDenominationIds.sorted().joinToString(","))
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
        const val PREFS_NAME = "caisse_startup_bootstrap"
        const val KEY_INITIALIZED = "init"
        const val KEY_SHOW_COINS = "coins"
        const val KEY_WORDS_LANGUAGE = "lang"
        const val KEY_THEME_MODE = "theme"
        const val KEY_ACCENT_COLOR = "accent"
        const val KEY_COMPACT_DENSITY = "compact"
        const val KEY_STARTUP_TAB = "tab"
        const val KEY_HAPTICS_ENABLED = "haptics"
        const val KEY_KEEP_SCREEN_AWAKE = "awake"
        const val KEY_CONFIRM_BEFORE_CLEAR = "confirm_clear"
        const val KEY_AUTO_DETECT_SHIFT = "auto_shift"
        const val KEY_DEFAULT_GST = "gst"
        const val KEY_HIDDEN_DENOMS = "hidden_denoms"
        const val KEY_SHOP_NAME = "shop_name"
        const val KEY_BACKUP_REMINDER_DAYS = "backup_remind"
        const val KEY_LAST_BACKUP_TS = "last_backup_ts"
        const val KEY_PRIVACY_SCREEN = "privacy"
        const val KEY_APP_LOCK = "lock"
        const val KEY_ONBOARDING_COMPLETED = "onboarded"
    }
}
