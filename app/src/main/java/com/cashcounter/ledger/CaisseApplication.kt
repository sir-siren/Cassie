package com.cashcounter.ledger

import android.app.Application
import com.cashcounter.ledger.di.AppContainer

/**
 * Application entry point owning the process-scoped [AppContainer] so repositories,
 * DataStore, and lazy Room/SQLCipher handles survive Activity configuration changes
 * without recreating database or preferences instances.
 */
class CaisseApplication : Application() {
    val appContainer: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this)
    }
}
