/**
 * Single launcher Activity hosting the Caisse Compose shell and security gates.
 *
 * Configures edge-to-edge bars, applies `FLAG_SECURE` before Frame 1 when enabled,
 * tracks Battery Saver and reduced-motion flags, enforces biometric unlock on resume,
 * and allowlists incoming tab launch intents.
 *
 * @module app/MainActivity
 * @fileoverview Host main shell and security gates
 * @version 3.4.0
 * @since 3.0.0
 * @license MIT
 */
package com.cashcounter.ledger

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.CashLedgerTheme
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.ui.BiometricLockController
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.di.AppContainer
import com.cashcounter.ledger.navigation.AppDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield

class MainActivity : FragmentActivity() {

    private val appContainer: AppContainer
        get() = (application as CaisseApplication).appContainer

    private var pendingLaunchTab by mutableStateOf<AppDestination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            enableEdgeToEdge()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
        pendingLaunchTab = parseAllowedLaunchTab(intent)
        val initialSnapshot = appContainer.readCachedStartupSettings()
        if (initialSnapshot?.privacyScreenEnabled == true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContent {
            val loadedSettings by appContainer.preferencesRepository.settings
                .collectAsStateWithLifecycle(initialValue = initialSnapshot)

            ReportDrawnWhen { loadedSettings != null }

            val effectiveSettings = loadedSettings ?: UserSettings()
            val darkTheme = when (effectiveSettings.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            var isUnlocked by rememberSaveable { mutableStateOf(false) }
            val suppressNextStopLock = remember { mutableStateOf(false) }
            val lifecycleOwner = LocalLifecycleOwner.current

            val powerManager = remember {
                runCatching { getSystemService(PowerManager::class.java) }.getOrNull()
            }
            val readLowPowerMode = remember(powerManager) {
                {
                    val batterySaver = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
                    val animScale = runCatching {
                        android.provider.Settings.Global.getFloat(
                            contentResolver,
                            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                            1f,
                        )
                    }.getOrDefault(1f)
                    batterySaver || animScale == 0f
                }
            }
            var isPowerSaveMode by remember { mutableStateOf(readLowPowerMode()) }

            DisposableEffect(lifecycleOwner, readLowPowerMode) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        isPowerSaveMode = readLowPowerMode()
                    }
                }
                var registered = false
                fun registerIfNeeded() {
                    if (!registered) {
                        runCatching {
                            ContextCompat.registerReceiver(
                                this@MainActivity,
                                receiver,
                                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                                ContextCompat.RECEIVER_NOT_EXPORTED,
                            )
                            registered = true
                        }
                    }
                }
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    registerIfNeeded()
                }
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            isPowerSaveMode = readLowPowerMode()
                            registerIfNeeded()
                        }
                        Lifecycle.Event.ON_STOP -> {
                            if (registered) {
                                runCatching { unregisterReceiver(receiver) }
                                registered = false
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    if (registered) {
                        runCatching { unregisterReceiver(receiver) }
                    }
                }
            }

            DisposableEffect(lifecycleOwner, effectiveSettings.appLockEnabled) {
                if (!effectiveSettings.appLockEnabled) {
                    isUnlocked = true
                }
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        if (suppressNextStopLock.value) {
                            suppressNextStopLock.value = false
                        } else {
                            if (effectiveSettings.appLockEnabled) {
                                isUnlocked = false
                            }
                            runCatching { appContainer.onMemoryTrim() }
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val markExternalPickerLaunch: () -> Unit = remember {
                { suppressNextStopLock.value = true }
            }

            val triggerUnlock = remember(this) {
                {
                    val canAuth = runCatching { BiometricLockController.canAuthenticate(this) }
                        .getOrDefault(false)
                    if (!canAuth) {
                        isUnlocked = true
                    } else {
                        BiometricLockController.authenticate(
                            activity = this,
                            onSuccess = { isUnlocked = true },
                            onError = { msg ->
                                SafePlatformActions.safeToast(this, msg)
                            },
                        )
                    }
                }
            }

            val lockActive = loadedSettings != null &&
                effectiveSettings.appLockEnabled &&
                effectiveSettings.onboardingCompleted &&
                !isUnlocked

            val wasLockActive = remember { mutableStateOf(false) }
            SideEffect {
                if (lockActive && !wasLockActive.value) {
                    triggerUnlock()
                }
                wasLockActive.value = lockActive
            }

            val lastAppliedDarkTheme = remember { mutableStateOf<Boolean?>(null) }
            SideEffect {
                if (lastAppliedDarkTheme.value != darkTheme) {
                    lastAppliedDarkTheme.value = darkTheme
                    runCatching {
                        enableEdgeToEdge(
                            statusBarStyle = if (darkTheme) {
                                SystemBarStyle.dark(Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                            },
                            navigationBarStyle = if (darkTheme) {
                                SystemBarStyle.dark(Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                            },
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            window.isNavigationBarContrastEnforced = false
                        }
                    }
                }
            }

            val requireSecureWindow = effectiveSettings.privacyScreenEnabled || lockActive
            val lastSecureFlag = remember { mutableStateOf<Boolean?>(null) }
            SideEffect {
                if (lastSecureFlag.value != requireSecureWindow) {
                    lastSecureFlag.value = requireSecureWindow
                    runCatching {
                        if (requireSecureWindow) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
            }

            LaunchedEffect(loadedSettings != null, isPowerSaveMode) {
                if (loadedSettings != null && !isPowerSaveMode) {
                    withFrameNanos { }
                    yield()
                    delay(180L)
                    appContainer.warmUpInBackground()
                }
            }

            CompositionLocalProvider(LocalExternalPickerGuard provides markExternalPickerLaunch) {
                CashLedgerTheme(
                    themeMode = effectiveSettings.themeMode,
                    compactDensity = effectiveSettings.compactDensity,
                    hapticsEnabled = effectiveSettings.hapticsEnabled,
                    powerSaveMode = isPowerSaveMode,
                ) {
                    val resolved = loadedSettings
                    if (resolved == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                        )
                    } else if (lockActive) {
                        AppLockOverlay(onUnlockClick = triggerUnlock)
                    } else {
                        CashLedgerAppShell(
                            container = appContainer,
                            settings = resolved,
                            requestedTab = pendingLaunchTab,
                            onConsumeRequestedTab = { pendingLaunchTab = null },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseAllowedLaunchTab(intent)?.let { requested ->
            pendingLaunchTab = requested
        }
    }

    companion object {
        const val ACTION_OPEN_TAB = "com.cashcounter.ledger.action.OPEN_TAB"
        const val EXTRA_LAUNCH_TAB = "extra_launch_tab"

        /**
         * Strictly allowlists incoming tab navigation intents against [AppDestination.entries].
         * Rejects missing/unrecognized actions, unknown destination strings, and never reads
         * untrusted nested intents.
         */
        internal fun parseAllowedLaunchTab(intent: Intent?): AppDestination? {
            if (intent == null || intent.action != ACTION_OPEN_TAB) return null
            val rawTab = runCatching { intent.getStringExtra(EXTRA_LAUNCH_TAB) }.getOrNull()
                ?.trim()
                ?.take(32)
                ?: return null
            return AppDestination.entries.firstOrNull { it.name == rawTab }
        }
    }
}

@Composable
private fun AppLockOverlay(
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(32.dp)
            .testTag("app_lock_overlay"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ExpressiveCookieBadge(
            containerColor = CaisseBrandMint,
            shape = ExpressiveTheme.shapes.cookie12,
            modifier = Modifier.size(96.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_caisse_logo),
                contentDescription = "Caisse logo",
                modifier = Modifier.size(54.dp),
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Caisse is Locked",
            style = ExpressiveTheme.typography.headlineMediumEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Use your device biometric or screen lock to open your cash register.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(28.dp))
        ExpressiveMorphButton(
            onClick = onUnlockClick,
            modifier = Modifier.testTag("app_lock_unlock_button"),
        ) {
            Icon(
                imageVector = CaisseIcons.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Unlock Caisse",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
            )
        }
    }
}
