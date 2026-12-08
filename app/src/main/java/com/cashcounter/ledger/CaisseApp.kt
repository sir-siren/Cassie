package com.cashcounter.ledger

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.di.AppContainer
import com.cashcounter.ledger.feature.calculator.CalculatorRoute
import com.cashcounter.ledger.feature.calculator.CalculatorViewModel
import com.cashcounter.ledger.feature.counter.CashCounterViewModel
import com.cashcounter.ledger.feature.counter.CounterRoute
import com.cashcounter.ledger.feature.history.HistoryRoute
import com.cashcounter.ledger.feature.history.HistoryViewModel
import com.cashcounter.ledger.feature.onboarding.OnboardingScreen
import com.cashcounter.ledger.feature.settings.SettingsRoute
import com.cashcounter.ledger.feature.settings.SettingsViewModel
import com.cashcounter.ledger.navigation.AppDestination
import com.cashcounter.ledger.navigation.CaisseNavigationBar

@Composable
fun CashLedgerAppShell(
    container: AppContainer,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val counterViewModel: CashCounterViewModel = viewModel(
        factory = CashCounterViewModel.Factory(
            container.cashCountRepository,
            container.preferencesRepository,
        ),
    )
    val calculatorViewModel: CalculatorViewModel = viewModel(
        factory = CalculatorViewModel.Factory(
            container.calculatorHistoryRepository,
            container.preferencesRepository,
        ),
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.Factory(
            container.cashCountRepository,
            container.preferencesRepository,
        ),
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            preferencesRepository = container.preferencesRepository,
            cashCountRepository = container.cashCountRepository,
            calculatorHistoryRepository = container.calculatorHistoryRepository,
            wipeAllAction = { container.wipeAllEncryptedData() },
            appUpdateRepository = container.appUpdateRepository,
            backupRestoreExecutor = container.backupRestoreExecutor,
        ),
    )

    CashLedgerAppContent(
        settings = settings,
        counterViewModel = counterViewModel,
        calculatorViewModel = calculatorViewModel,
        historyViewModel = historyViewModel,
        settingsViewModel = settingsViewModel,
        modifier = modifier,
    )
}

@Composable
fun CashLedgerAppContent(
    settings: UserSettings,
    counterViewModel: CashCounterViewModel,
    calculatorViewModel: CalculatorViewModel,
    historyViewModel: HistoryViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            themeMode = settings.themeMode,
            wordsLanguage = settings.wordsLanguage,
            onSelectThemeMode = settingsViewModel::setThemeMode,
            onSelectWordsLanguage = settingsViewModel::setWordsLanguage,
            onComplete = settingsViewModel::completeOnboarding,
            modifier = modifier,
        )
        return
    }

    var activeTab by rememberSaveable { mutableStateOf(AppDestination.COUNTER) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val counterListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    BackHandler(enabled = activeTab != AppDestination.COUNTER) {
        activeTab = AppDestination.COUNTER
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val windowTier = WindowSizeTier.fromWidth(maxWidth)
        val palette = ExpressiveTheme.palette
        val motion = ExpressiveTheme.motion

        val screenContent: @Composable (Modifier) -> Unit = { contentMod ->
            AnimatedContent(
                targetState = activeTab,
                modifier = contentMod,
                transitionSpec = {
                    val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (fadeIn(motion.fastEffectsSpec()) +
                        slideInHorizontally(
                            animationSpec = motion.defaultSpatialSpec(),
                            initialOffsetX = { width -> (width * 0.06f * direction).toInt() },
                        ) +
                        scaleIn(
                            initialScale = 0.985f,
                            animationSpec = motion.defaultSpatialSpec(),
                        )) togetherWith (fadeOut(motion.fastEffectsSpec()) +
                        slideOutHorizontally(
                            animationSpec = motion.fastSpatialSpec(),
                            targetOffsetX = { width -> (-width * 0.04f * direction).toInt() },
                        ))
                },
                label = "caisse_tab_transition",
            ) { destination ->
                saveableStateHolder.SaveableStateProvider(key = destination.name) {
                    when (destination) {
                        AppDestination.COUNTER -> CounterRoute(
                            viewModel = counterViewModel,
                            windowTier = windowTier,
                            modifier = Modifier.fillMaxSize(),
                            listState = counterListState,
                        )
                        AppDestination.CALCULATOR -> CalculatorRoute(
                            viewModel = calculatorViewModel,
                            windowTier = windowTier,
                            onResetCounterCounts = counterViewModel::resetCountsOnly,
                            onApplyToCounterTarget = { targetAmount ->
                                counterViewModel.applyExpectedFromCalculator(targetAmount)
                                activeTab = AppDestination.COUNTER
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppDestination.HISTORY -> HistoryRoute(
                            viewModel = historyViewModel,
                            windowTier = windowTier,
                            onReloadInCounter = { record ->
                                counterViewModel.loadRecordForEdit(record)
                                activeTab = AppDestination.COUNTER
                            },
                            modifier = Modifier.fillMaxSize(),
                            listState = historyListState,
                        )
                        AppDestination.SETTINGS -> SettingsRoute(
                            viewModel = settingsViewModel,
                            windowTier = windowTier,
                            onDataWiped = {
                                counterViewModel.clearAll()
                                calculatorViewModel.onClearAll()
                            },
                            modifier = Modifier.fillMaxSize(),
                            listState = settingsListState,
                        )
                    }
                }
            }
        }

        if (windowTier.isDualPane) {
            CompositionLocalProvider(LocalBottomBarClearance provides 0.dp) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            header = {
                                ExpressiveCookieBadge(
                                    containerColor = CaisseBrandMint,
                                    shape = ExpressiveTheme.shapes.cookie12,
                                    modifier = Modifier
                                        .padding(top = 12.dp, bottom = 8.dp)
                                        .size(48.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_caisse_logo),
                                        contentDescription = "Caisse logo",
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = activeTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        CaisseHaptics.click(view, hapticsEnabled)
                                        if (!selected) {
                                            activeTab = dest
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = if (selected) {
                                                ExpressiveTheme.typography.labelSmallEmphasized
                                            } else {
                                                MaterialTheme.typography.labelSmall
                                            },
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        VerticalDivider(thickness = 1.dp, color = palette.border)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            screenContent(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        } else {
            val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            CompositionLocalProvider(LocalBottomBarClearance provides 0.dp) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!isImeVisible) {
                            CaisseNavigationBar(
                                activeTab = activeTab,
                                onSelect = { dest ->
                                    CaisseHaptics.click(view, hapticsEnabled)
                                    if (activeTab != dest) {
                                        activeTab = dest
                                    }
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        screenContent(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
