package com.example.di

import android.content.Context
import com.example.core.database.AppDatabase
import com.example.core.datastore.PreferencesStore
import com.example.core.security.CryptoVault
import com.example.data.calculator.RoomCalculatorHistoryRepository
import com.example.data.counter.RoomCashCountRepository
import com.example.data.settings.DataStorePreferencesRepository
import com.example.data.update.GitHubAppUpdateRepository
import com.example.domain.calculator.repository.CalculatorHistoryRepository
import com.example.domain.counter.repository.CashCountRepository
import com.example.domain.settings.repository.PreferencesRepository
import com.example.domain.update.repository.AppUpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight, zero-reflection dependency container engineered for fast cold start.
 * Owned by [com.example.CaisseApplication] so handles survive Activity recreation.
 * Neither SQLCipher nor AndroidKeyStore is touched on the main thread during startup.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val cryptoVault: CryptoVault by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        CryptoVault(appContext)
    }

    val database: AppDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppDatabase.getInstance(appContext, cryptoVault)
    }

    private val preferencesStore: PreferencesStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PreferencesStore(context = appContext, ioDispatcher = Dispatchers.IO) { cryptoVault }
    }

    val cashCountRepository: CashCountRepository by lazy(LazyThreadSafetyMode.NONE) {
        RoomCashCountRepository(ioDispatcher = Dispatchers.IO) { database }
    }

    val calculatorHistoryRepository: CalculatorHistoryRepository by lazy(LazyThreadSafetyMode.NONE) {
        RoomCalculatorHistoryRepository(ioDispatcher = Dispatchers.IO) { database }
    }

    val preferencesRepository: PreferencesRepository by lazy(LazyThreadSafetyMode.NONE) {
        DataStorePreferencesRepository(preferencesStore)
    }

    val appUpdateRepository: AppUpdateRepository by lazy(LazyThreadSafetyMode.NONE) {
        GitHubAppUpdateRepository(context = appContext, ioDispatcher = Dispatchers.IO)
    }

    suspend fun wipeAllEncryptedData() = withContext(Dispatchers.IO) {
        cashCountRepository.clearAll()
        calculatorHistoryRepository.clearAll()
        preferencesRepository.clearDraft()
    }
}
