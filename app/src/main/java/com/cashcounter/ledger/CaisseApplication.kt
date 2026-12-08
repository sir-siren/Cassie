package com.cashcounter.ledger

import android.app.Application
import android.content.ComponentCallbacks2
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.safety.CaisseCrashShield
import com.cashcounter.ledger.di.AppContainer

/**
 * Application entry point owning the process-scoped [AppContainer] so repositories,
 * DataStore, and lazy Room/SQLCipher handles survive Activity configuration changes
 * without recreating database or preferences instances.
 */
class CaisseApplication : Application() {
    @Volatile
    private var containerInitialized = false

    val appContainer: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        containerInitialized = true
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        CaisseCrashShield.install(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            releaseTransientCaches()
        }
    }

    @Deprecated("Required for Android 7.0 low-memory callback fallback")
    override fun onLowMemory() {
        @Suppress("DEPRECATION")
        super.onLowMemory()
        releaseTransientCaches()
    }

    private fun releaseTransientCaches() {
        runCatching { CurrencyFormatter.clearCache() }
        if (containerInitialized) {
            runCatching { appContainer.onMemoryTrim() }
        }
    }
}
