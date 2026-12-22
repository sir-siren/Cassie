/**
 * Root Compose shell coordinating onboarding, adaptive navigation, and lazy tabs.
 *
 * Instantiates each tab's ViewModel on first visit or cross-tab handoff, switches
 * between bottom navigation bar and navigation rail by window width, and applies
 * conditional backdrop blur when API 31+ and normal power mode allow it.
 *
 * @module app/CaisseApp
 * @fileoverview Coordinate root shell and lazy tabs
 * @version 3.3.0
 * @since 3.0.0
 * @license MIT
 */
package com.cashcounter.ledger

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveEasing
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.LocalPowerSaveMode
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.core.ui.BackdropBlurState
import com.cashcounter.ledger.core.ui.CaisseFailsafeChipCard
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalBackdropBlurState
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.LocalWindowPosture
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.WindowPosture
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
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lazy on-demand ViewModel shell: each tab's ViewModel is created only on first visit (or
 * cross-tab handoff) so cold start never initializes unused repositories or Combine pipelines.
 */
@Composable
fun CashLedgerAppShell(
    container: AppContainer,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    requestedTab: AppDestination? = null,
    onConsumeRequestedTab: () -> Unit = {},
) {
    val storeOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "CashLedgerAppShell requires a ViewModelStoreOwner"
    }

    val counterVmProvider: () -> CashCounterViewModel = remember(storeOwner, container) {
        return@remember {
            ViewModelProvider(
                storeOwner,
                CashCounterViewModel.Factory(
                    cashCountRepository = container.cashCountRepository,
                    preferencesRepository = container.preferencesRepository,
                    drawerTemplateRepository = container.drawerTemplateRepository,
                ),
            )[CashCounterViewModel::class.java]
        }
    }
    val calculatorVmProvider: () -> CalculatorViewModel = remember(storeOwner, container) {
        return@remember {
            ViewModelProvider(
                storeOwner,
                CalculatorViewModel.Factory(
                    historyRepository = container.calculatorHistoryRepository,
                    preferencesRepository = container.preferencesRepository,
                    defaultDispatcher = Dispatchers.Default,
                ),
            )[CalculatorViewModel::class.java]
        }
    }
    val historyVmProvider: () -> HistoryViewModel = remember(storeOwner, container) {
        return@remember {
            ViewModelProvider(
                storeOwner,
                HistoryViewModel.Factory(
                    cashCountRepository = container.cashCountRepository,
                    preferencesRepository = container.preferencesRepository,
                ),
            )[HistoryViewModel::class.java]
        }
    }
    val settingsVmProvider: () -> SettingsViewModel = remember(storeOwner, container) {
        return@remember {
            ViewModelProvider(
                storeOwner,
                SettingsViewModel.Factory(
                    preferencesRepository = container.preferencesRepository,
                    cashCountRepository = container.cashCountRepository,
                    calculatorHistoryRepository = container.calculatorHistoryRepository,
                    wipeAllAction = { container.wipeAllEncryptedData() },
                    drawerTemplateRepository = container.drawerTemplateRepository,
                    appUpdateRepository = container.appUpdateRepository,
                    backupRestoreExecutor = container.backupRestoreExecutor,
                ),
            )[SettingsViewModel::class.java]
        }
    }

    CashLedgerAppContentLazy(
        settings = settings,
        counterViewModelProvider = counterVmProvider,
        calculatorViewModelProvider = calculatorVmProvider,
        historyViewModelProvider = historyVmProvider,
        settingsViewModelProvider = settingsVmProvider,
        requestedTab = requestedTab,
        onConsumeRequestedTab = onConsumeRequestedTab,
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
    requestedTab: AppDestination? = null,
    onConsumeRequestedTab: () -> Unit = {},
) {
    CashLedgerAppContentLazy(
        settings = settings,
        counterViewModelProvider = { counterViewModel },
        calculatorViewModelProvider = { calculatorViewModel },
        historyViewModelProvider = { historyViewModel },
        settingsViewModelProvider = { settingsViewModel },
        requestedTab = requestedTab,
        onConsumeRequestedTab = onConsumeRequestedTab,
        modifier = modifier,
    )
}

@Composable
private fun CashLedgerAppContentLazy(
    settings: UserSettings,
    counterViewModelProvider: () -> CashCounterViewModel,
    calculatorViewModelProvider: () -> CalculatorViewModel,
    historyViewModelProvider: () -> HistoryViewModel,
    settingsViewModelProvider: () -> SettingsViewModel,
    requestedTab: AppDestination?,
    onConsumeRequestedTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!settings.onboardingCompleted) {
        val settingsVm = remember(settingsViewModelProvider) { settingsViewModelProvider() }
        OnboardingScreen(
            themeMode = settings.themeMode,
            currencyCode = settings.currencyCode,
            wordsLanguage = settings.wordsLanguage,
            onSelectThemeMode = settingsVm::setThemeMode,
            onSelectCurrency = settingsVm::setCurrencyCode,
            onSelectWordsLanguage = settingsVm::setWordsLanguage,
            onComplete = settingsVm::completeOnboarding,
            modifier = modifier,
        )
        return
    }

    var activeTab by rememberSaveable { mutableStateOf(AppDestination.COUNTER) }
    var exitingTab by remember { mutableStateOf<AppDestination?>(null) }
    var slideDirection by remember { mutableFloatStateOf(1f) }
    var transitionToken by remember { mutableIntStateOf(0) }
    val transitionProgress = remember { Animatable(1f) }
    val transitionScope = rememberCoroutineScope()
    val activeTransitionJob = remember { mutableStateOf<Job?>(null) }
    val powerSaveMode = LocalPowerSaveMode.current

    fun selectTab(target: AppDestination) {
        if (target == activeTab) return
        val previous = activeTab
        val direction = if (target.ordinal >= previous.ordinal) 1f else -1f
        val token = transitionToken + 1
        transitionToken = token
        slideDirection = direction
        exitingTab = previous
        activeTab = target
        activeTransitionJob.value?.cancel()
        activeTransitionJob.value = transitionScope.launch(start = CoroutineStart.UNDISPATCHED) {
            // Snap synchronously before the first composed frame so there is zero 1-frame flash.
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = if (powerSaveMode) {
                    tween(
                        durationMillis = 90,
                        easing = ExpressiveEasing.EmphasizedDecelerate,
                    )
                } else {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 560f,
                        visibilityThreshold = 0.001f,
                    )
                },
            )
            if (transitionToken == token) {
                exitingTab = null
            }
        }
    }

    SideEffect {
        if (requestedTab != null) {
            if (activeTab != requestedTab) {
                selectTab(requestedTab)
            }
            onConsumeRequestedTab()
        }
    }

    var mountedTabs by remember { mutableStateOf(listOf(activeTab)) }
    val effectiveMountedTabs = if (activeTab in mountedTabs) {
        mountedTabs
    } else {
        mountedTabs + activeTab
    }
    SideEffect {
        if (effectiveMountedTabs !== mountedTabs) {
            mountedTabs = effectiveMountedTabs
        }
    }

    // Staggered post-first-frame idle pre-warming so first-ever tab switches are instant at 120fps
    // while keeping cold startup strictly focused on Frame 1 of Counter.
    LaunchedEffect(powerSaveMode) {
        if (powerSaveMode) return@LaunchedEffect
        withFrameNanos { }
        delay(320L)
        for (destination in AppDestination.entries) {
            if (destination !in mountedTabs) {
                withFrameNanos { }
                mountedTabs = mountedTabs + destination
                delay(140L)
            }
        }
    }

    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    val backEventState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backEventState,
        isBackEnabled = activeTab != AppDestination.COUNTER,
        onBackCompleted = { selectTab(AppDestination.COUNTER) },
    )

    val keyboardShortcutModifier = Modifier.onPreviewKeyEvent { event: KeyEvent ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val primaryModifier = event.isCtrlPressed || event.isMetaPressed
        if (primaryModifier) {
            when (event.key) {
                Key.One -> {
                    selectTab(AppDestination.COUNTER)
                    return@onPreviewKeyEvent true
                }
                Key.Two -> {
                    selectTab(AppDestination.CALCULATOR)
                    return@onPreviewKeyEvent true
                }
                Key.Three -> {
                    selectTab(AppDestination.HISTORY)
                    return@onPreviewKeyEvent true
                }
                Key.Four -> {
                    selectTab(AppDestination.SETTINGS)
                    return@onPreviewKeyEvent true
                }
                Key.S -> {
                    if (activeTab == AppDestination.COUNTER) {
                        val counterVm = counterViewModelProvider()
                        if (counterVm.uiState.value.hasData) {
                            counterVm.saveCurrentCount {
                                CaisseHaptics.confirm(view, hapticsEnabled)
                                SafePlatformActions.safeToast(context, "Cash slip saved to History")
                            }
                        }
                        return@onPreviewKeyEvent true
                    }
                }
            }
        }
        if (activeTab == AppDestination.CALCULATOR && !primaryModifier) {
            return@onPreviewKeyEvent dispatchCalculatorHardwareKey(event, calculatorViewModelProvider())
        }
        false
    }

    val backdropBlurState = remember { BackdropBlurState() }
    val failsafeNotice by FailsafeEventBus.notice.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val supportsRootBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !powerSaveMode
    val blurRadiusPxState = if (supportsRootBlur) {
        val targetBlurPx = if (backdropBlurState.isBlurred) {
            with(density) { 10.dp.toPx() }
        } else {
            0f
        }
        animateFloatAsState(
            targetValue = targetBlurPx,
            animationSpec = tween(
                durationMillis = if (backdropBlurState.isBlurred) 190 else 260,
                easing = ExpressiveEasing.EmphasizedDecelerate,
            ),
            label = "root_modal_backdrop_blur_px",
        )
    } else {
        null
    }

    val initialContainerPx = LocalWindowInfo.current.containerSize
    var rootSizePx by remember { mutableStateOf(initialContainerPx) }
    val (rootWidthDp, rootHeightDp) = with(density) {
        val w = if (rootSizePx.width > 0) rootSizePx.width.toDp() else 411.dp
        val h = if (rootSizePx.height > 0) rootSizePx.height.toDp() else 915.dp
        w to h
    }

    CompositionLocalProvider(LocalBackdropBlurState provides backdropBlurState) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { newSize: IntSize ->
                        if (newSize.width > 0 && newSize.height > 0 && newSize != rootSizePx) {
                            rootSizePx = newSize
                        }
                    }
                    .graphicsLayer {
                        if (supportsRootBlur && blurRadiusPxState != null) {
                            val r = blurRadiusPxState.value
                            renderEffect = if (r > 0.25f) {
                                RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
                                    .asComposeRenderEffect()
                            } else {
                                null
                            }
                        } else {
                            renderEffect = null
                        }
                    }
                    .then(keyboardShortcutModifier),
            ) {
                val windowTier = remember(rootWidthDp) { WindowSizeTier.fromWidth(rootWidthDp) }
                val windowPosture = remember(rootWidthDp, rootHeightDp) {
                    WindowPosture.resolve(rootWidthDp, rootHeightDp)
                }
                val palette = ExpressiveTheme.palette
                val defaultBg = MaterialTheme.colorScheme.background

        val screenContent: @Composable (Modifier) -> Unit = { contentMod ->
            CompositionLocalProvider(LocalWindowPosture provides windowPosture) {
                Box(modifier = contentMod) {
                    effectiveMountedTabs.forEach { destination ->
                        key(destination) {
                            val isSelected = destination == activeTab
                            val isExiting = destination == exitingTab && !isSelected
                            val isPlaced = isSelected || isExiting
                            val tabSurfaceBg = if (destination == AppDestination.CALCULATOR) {
                                palette.calc.screenBg
                            } else {
                                defaultBg
                            }
                            val tabModifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isSelected) 1f else 0f)
                                .then(if (!isSelected) Modifier.clearAndSetSemantics {} else Modifier)
                                .layout { measurable, constraints ->
                                    // Measure once at full viewport constraints so cached LazyColumn
                                    // viewports never re-measure on return; skip placement when hidden
                                    // for 0 GPU draw & 0 touch cost.
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) {
                                        if (isPlaced) {
                                            placeable.placeRelative(0, 0)
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    if (!isPlaced) return@graphicsLayer
                                    val p = transitionProgress.value.coerceIn(0f, 1f)
                                    if (isSelected) {
                                        val backEvent = (backEventState.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
                                        val backProgress = backEvent?.progress?.coerceIn(0f, 1f) ?: 0f
                                        val backShift = when (backEvent?.swipeEdge) {
                                            NavigationEvent.EDGE_LEFT -> backProgress * 18.dp.toPx()
                                            NavigationEvent.EDGE_RIGHT -> -backProgress * 18.dp.toPx()
                                            else -> 0f
                                        }
                                        val enterAlpha = if (exitingTab != null) {
                                            ((p - 0.06f) / 0.68f).coerceIn(0f, 1f)
                                        } else {
                                            1f
                                        }
                                        val enterScale = 0.985f + (0.015f * p)
                                        val backScale = 1f - (backProgress * 0.04f)
                                        val combinedScale = enterScale * backScale
                                        scaleX = combinedScale
                                        scaleY = combinedScale
                                        alpha = enterAlpha * (1f - (backProgress * 0.08f))
                                        translationX = ((1f - p) * 18.dp.toPx() * slideDirection) + backShift
                                    } else {
                                        val exitAlpha = (1f - (p / 0.55f)).coerceIn(0f, 1f)
                                        val exitScale = 1f - (0.015f * p)
                                        scaleX = exitScale
                                        scaleY = exitScale
                                        alpha = exitAlpha
                                        translationX = -p * 12.dp.toPx() * slideDirection
                                    }
                                }
                                .background(tabSurfaceBg)
                            Box(modifier = tabModifier) {
                                when (destination) {
                                    AppDestination.COUNTER -> CounterRoute(
                                        viewModel = remember(counterViewModelProvider) { counterViewModelProvider() },
                                        windowTier = windowTier,
                                        modifier = Modifier.fillMaxSize(),
                                        listState = rememberLazyListState(),
                                        isActive = isSelected,
                                    )
                                    AppDestination.CALCULATOR -> CalculatorRoute(
                                        viewModel = remember(calculatorViewModelProvider) { calculatorViewModelProvider() },
                                        windowTier = windowTier,
                                        onResetCounterCounts = { counterViewModelProvider().resetCountsOnly() },
                                        onApplyToCounterTarget = { targetAmount ->
                                            counterViewModelProvider().applyExpectedFromCalculator(targetAmount)
                                            selectTab(AppDestination.COUNTER)
                                        },
                                        onLoadSplitToCounter = { splitCounts ->
                                            counterViewModelProvider().loadFromNoteSplitter(splitCounts)
                                            selectTab(AppDestination.COUNTER)
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    AppDestination.HISTORY -> HistoryRoute(
                                        viewModel = remember(historyViewModelProvider) { historyViewModelProvider() },
                                        windowTier = windowTier,
                                        onReloadInCounter = { record ->
                                            counterViewModelProvider().loadRecordForEdit(record)
                                            selectTab(AppDestination.COUNTER)
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                        listState = rememberLazyListState(),
                                    )
                                    AppDestination.SETTINGS -> SettingsRoute(
                                        viewModel = remember(settingsViewModelProvider) { settingsViewModelProvider() },
                                        windowTier = windowTier,
                                        onDataWiped = {
                                            counterViewModelProvider().wipeAllState()
                                            calculatorViewModelProvider().wipeAllState()
                                            historyViewModelProvider().wipeAllState()
                                            val settingsVm = settingsViewModelProvider()
                                            settingsVm.dismissPendingEncryptedRestore()
                                            settingsVm.dismissPendingRestore()
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                        listState = rememberLazyListState(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (windowTier.isDualPane) {
            CompositionLocalProvider(LocalBottomBarClearance provides 0.dp) {
                val scaffoldBg = if (activeTab == AppDestination.CALCULATOR) {
                    palette.calc.screenBg
                } else {
                    defaultBg
                }
                Scaffold(
                    containerColor = scaffoldBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    ) {
                        NavigationRail(
                            containerColor = palette.navBarBg,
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
                                        selectTab(dest)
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
                                        indicatorColor = palette.navPillBg,
                                        selectedIconColor = palette.navActiveIcon,
                                        selectedTextColor = palette.navLabelActive,
                                        unselectedIconColor = palette.navInactiveIcon,
                                        unselectedTextColor = palette.navLabelInactive,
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
                val scaffoldBg = if (activeTab == AppDestination.CALCULATOR) {
                    palette.calc.screenBg
                } else {
                    defaultBg
                }
                Scaffold(
                    containerColor = scaffoldBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!isImeVisible) {
                            CaisseNavigationBar(
                                activeTab = activeTab,
                                onSelect = { dest ->
                                    CaisseHaptics.click(view, hapticsEnabled)
                                    selectTab(dest)
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    ) {
                        screenContent(Modifier.fillMaxSize())
                    }
                }
            }
        }
            }
            CaisseFailsafeChipCard(
                notice = failsafeNotice,
                onDismiss = FailsafeEventBus::dismiss,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

private fun dispatchCalculatorHardwareKey(
    event: KeyEvent,
    viewModel: CalculatorViewModel,
): Boolean {
    if (event.isShiftPressed) {
        when (event.key) {
            Key.Equals, Key.Plus -> {
                viewModel.onOperator('+')
                return true
            }
            Key.Eight -> {
                viewModel.onOperator('×')
                return true
            }
            Key.Five -> {
                viewModel.onPercent()
                return true
            }
            else -> Unit
        }
    }
    return when (event.key) {
        Key.Zero, Key.NumPad0 -> { viewModel.onDigit("0"); true }
        Key.One, Key.NumPad1 -> { viewModel.onDigit("1"); true }
        Key.Two, Key.NumPad2 -> { viewModel.onDigit("2"); true }
        Key.Three, Key.NumPad3 -> { viewModel.onDigit("3"); true }
        Key.Four, Key.NumPad4 -> { viewModel.onDigit("4"); true }
        Key.Five, Key.NumPad5 -> { viewModel.onDigit("5"); true }
        Key.Six, Key.NumPad6 -> { viewModel.onDigit("6"); true }
        Key.Seven, Key.NumPad7 -> { viewModel.onDigit("7"); true }
        Key.Eight, Key.NumPad8 -> { viewModel.onDigit("8"); true }
        Key.Nine, Key.NumPad9 -> { viewModel.onDigit("9"); true }
        Key.Period, Key.NumPadDot -> { viewModel.onDecimal(); true }
        Key.Plus, Key.NumPadAdd -> { viewModel.onOperator('+'); true }
        Key.Minus, Key.NumPadSubtract -> { viewModel.onOperator('−'); true }
        Key.Multiply, Key.NumPadMultiply -> { viewModel.onOperator('×'); true }
        Key.Slash, Key.NumPadDivide -> { viewModel.onOperator('÷'); true }
        Key.Enter, Key.NumPadEnter, Key.Equals, Key.NumPadEquals -> { viewModel.onEquals(); true }
        Key.Backspace -> { viewModel.onBackspace(); true }
        Key.Escape, Key.Delete -> { viewModel.onClearAll(); true }
        else -> false
    }
}
