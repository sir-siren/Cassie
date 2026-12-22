/**
 * Manual process-scoped dependency container for Caisse.
 *
 * Defers SQLCipher and Android Keystore initialization until the first IO call so
 * cold start renders the first interactive frame without blocking the main thread.
 *
 * @module di/AppContainer
 * @fileoverview Wire lazy repositories and encryption handles
 * @version 3.3.0
 * @since 3.0.0
 * @license MIT
 */
package com.cashcounter.ledger.di

import android.content.Context
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.datastore.PreferencesStore
import com.cashcounter.ledger.core.datastore.StartupSnapshotCache
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.security.CryptoVault
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.data.calculator.RoomCalculatorHistoryRepository
import com.cashcounter.ledger.data.counter.RoomCashCountRepository
import com.cashcounter.ledger.data.counter.RoomDrawerTemplateRepository
import com.cashcounter.ledger.data.settings.DataStorePreferencesRepository
import com.cashcounter.ledger.data.settings.RoomBackupRestoreExecutor
import com.cashcounter.ledger.data.update.GitHubAppUpdateRepository
import com.cashcounter.ledger.domain.calculator.repository.CalculatorHistoryRepository
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.counter.repository.DrawerTemplateRepository
import com.cashcounter.ledger.domain.settings.backup.BackupRestoreExecutor
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import com.cashcounter.ledger.domain.update.repository.AppUpdateRepository
import com.cashcounter.ledger.widget.CaisseWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val maintenanceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cryptoVaultInitialized = false

    @Volatile
    private var databaseInitialized = false

    private val cryptoVault: CryptoVault by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        cryptoVaultInitialized = true
        CryptoVault(appContext)
    }

    private val database: AppDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        databaseInitialized = true
        AppDatabase.getInstance(appContext, cryptoVault)
    }

    private val startupSnapshotCache: StartupSnapshotCache by lazy(LazyThreadSafetyMode.PUBLICATION) {
        StartupSnapshotCache(appContext)
    }

    private val preferencesStore: PreferencesStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PreferencesStore(
            context = appContext,
            ioDispatcher = Dispatchers.IO,
            startupSnapshotCache = startupSnapshotCache,
        ) { cryptoVault }
    }

    fun readCachedStartupSettings(): UserSettings? = startupSnapshotCache.readOrNull()

    val cashCountRepository: CashCountRepository by lazy(LazyThreadSafetyMode.NONE) {
        RoomCashCountRepository(
            ioDispatcher = Dispatchers.IO,
            onDataChanged = { syncHomeScreenWidgets() },
        ) { database }
    }

    val drawerTemplateRepository: DrawerTemplateRepository by lazy(LazyThreadSafetyMode.NONE) {
        RoomDrawerTemplateRepository(ioDispatcher = Dispatchers.IO) { database }
    }

    val calculatorHistoryRepository: CalculatorHistoryRepository by lazy(LazyThreadSafetyMode.NONE) {
        RoomCalculatorHistoryRepository(ioDispatcher = Dispatchers.IO) { database }
    }

    val backupRestoreExecutor: BackupRestoreExecutor by lazy(LazyThreadSafetyMode.NONE) {
        RoomBackupRestoreExecutor(ioDispatcher = Dispatchers.IO) { database }
    }

    val preferencesRepository: PreferencesRepository by lazy(LazyThreadSafetyMode.NONE) {
        DataStorePreferencesRepository(
            store = preferencesStore,
            onSettingsChanged = { syncHomeScreenWidgets() },
        )
    }

    val appUpdateRepository: AppUpdateRepository by lazy(LazyThreadSafetyMode.NONE) {
        GitHubAppUpdateRepository(context = appContext, ioDispatcher = Dispatchers.IO)
    }

    /** Pre-warms startup snapshot and DataStore asynchronously at process start without blocking main thread. */
    suspend fun prewarmPreferences() = withContext(Dispatchers.IO) {
        runCatching { startupSnapshotCache.readOrNull() }
        runSuspendCatching { preferencesRepository.settings.first() }
    }

    suspend fun warmUpInBackground() = withContext(Dispatchers.IO) {
        runCatching { database.openHelper.readableDatabase }
    }

    fun onMemoryTrim() {
        if (cryptoVaultInitialized) {
            runCatching { cryptoVault.clearCachedKey() }
        }
        if (databaseInitialized) {
            // Offload SQLite PRAGMA shrink_memory off the main thread to avoid ON_STOP / trim ANR contention.
            maintenanceScope.launch {
                runCatching { AppDatabase.shrinkMemory(database) }
            }
        }
    }

    suspend fun syncHomeScreenWidgets() {
        runSuspendCatching { CaisseWidgetUpdater.syncFromApp(appContext, this) }
    }

    suspend fun wipeAllEncryptedData() = withContext(Dispatchers.IO) {
        runSuspendCatching { cashCountRepository.clearAll() }
        runSuspendCatching { drawerTemplateRepository.clearAll() }
        runSuspendCatching { calculatorHistoryRepository.clearAll() }
        runSuspendCatching { preferencesRepository.clearDraft() }
        runCatching { SafePlatformActions.clearAllExportCaches(appContext) }
        syncHomeScreenWidgets()
    }
}
