/**
 * Process entry point for the Caisse Android application.
 *
 * Owns the lazy [AppContainer], installs [CaisseCrashShield] before any Activity launches,
 * and pre-warms the bundled font and DataStore preferences on IO threads so Frame 1 avoids
 * disk stalls.
 *
 * @module app/CaisseApplication
 * @fileoverview Initialize app container and prewarm caches
 * @version 3.4.0
 * @since 3.0.0
 * @license MIT
 */
package com.cashcounter.ledger

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.core.content.res.ResourcesCompat
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.safety.CaisseCrashShield
import com.cashcounter.ledger.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CaisseApplication : Application() {
    @Volatile
    private var containerInitialized = false

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val appContainer: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        containerInitialized = true
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        CaisseCrashShield.install(this)
        appScope.launch {
            runCatching { ResourcesCompat.getFont(this@CaisseApplication, R.font.google_sans_flex) }
        }
        appScope.launch {
            runCatching { appContainer.prewarmPreferences() }
        }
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
