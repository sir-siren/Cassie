package com.cashcounter.ledger

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.withFrameNanos
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.CashLedgerTheme
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.ui.BiometricLockController
import com.cashcounter.ledger.di.AppContainer
import kotlinx.coroutines.yield

class MainActivity : FragmentActivity() {

    private val appContainer: AppContainer
        get() = (application as CaisseApplication).appContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Collect as nullable so DataStore resolves cleanly before deciding Onboarding vs Main shell
            // (eliminates any flash of onboarding for returning users while keeping cold start fast).
            val loadedSettings by appContainer.preferencesRepository.settings
                .collectAsStateWithLifecycle(initialValue = null as UserSettings?)

            // Signal TTFD once primary app settings & content are genuinely ready to interact with.
            ReportDrawnWhen { loadedSettings != null }

            val effectiveSettings = loadedSettings ?: UserSettings()
            val darkTheme = when (effectiveSettings.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            // Optional Biometric / PIN Lock state
            var isUnlocked by rememberSaveable { mutableStateOf(false) }
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner, effectiveSettings.appLockEnabled) {
                if (!effectiveSettings.appLockEnabled) {
                    isUnlocked = true
                    onDispose {}
                } else {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) {
                            isUnlocked = false
                            appContainer.onMemoryTrim()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }
            }

            val triggerUnlock = remember(this) {
                {
                    if (!BiometricLockController.canAuthenticate(this)) {
                        isUnlocked = true
                    } else {
                        BiometricLockController.authenticate(
                            activity = this,
                            onSuccess = { isUnlocked = true },
                            onError = { msg ->
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                }
            }

            val lockActive = loadedSettings != null &&
                effectiveSettings.appLockEnabled &&
                effectiveSettings.onboardingCompleted &&
                !isUnlocked

            LaunchedEffect(lockActive) {
                if (lockActive) {
                    triggerUnlock()
                }
            }

            DisposableEffect(darkTheme) {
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
                onDispose {}
            }

            LaunchedEffect(effectiveSettings.privacyScreenEnabled, lockActive) {
                if (effectiveSettings.privacyScreenEnabled || lockActive) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Defer SQLCipher warm-up until after the first interactive frame commits on screen
            // so Cortex-A53 cold-start CPU stays 100% dedicated to first-frame composition & draw.
            LaunchedEffect(loadedSettings != null) {
                if (loadedSettings != null) {
                    withFrameNanos { }
                    yield()
                    appContainer.warmUpInBackground()
                }
            }

            CashLedgerTheme(
                themeMode = effectiveSettings.themeMode,
                hapticsEnabled = effectiveSettings.hapticsEnabled,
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
                    )
                }
            }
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
            .padding(32.dp)
            .testTag("app_lock_overlay"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ExpressiveCookieBadge(
            containerColor = CaisseBrandMint,
            shape = ExpressiveTheme.shapes.cookie12,
            modifier = Modifier.size(92.dp),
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
        Spacer(modifier = Modifier.height(6.dp))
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
