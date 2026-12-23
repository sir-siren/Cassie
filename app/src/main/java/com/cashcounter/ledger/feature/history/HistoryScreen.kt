package com.cashcounter.ledger.feature.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.designsystem.LocalCompactDensity
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.EmptyStateBox
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState
import com.cashcounter.ledger.feature.history.components.HistoryAnalyticsPanel
import com.cashcounter.ledger.feature.history.components.HistoryDetailContent
import com.cashcounter.ledger.feature.history.components.HistoryDetailSheet
import com.cashcounter.ledger.feature.history.components.HistorySummaryBento
import com.cashcounter.ledger.feature.history.components.SlipCompareSheet

private val DetailCardShape = RoundedCornerShape(10.dp)
private val FlowIconShape = RoundedCornerShape(6.dp)
private val FilterChipShape = RoundedCornerShape(12.dp)
private val ModeSwitcherShape = RoundedCornerShape(12.dp)
private val PillShape9 = RoundedCornerShape(9.dp)
private val SearchBoxShape = RoundedCornerShape(12.dp)
private val ChipShape4 = RoundedCornerShape(4.dp)

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    windowTier: WindowSizeTier,
    listState: LazyListState,
    onSelectWindow: (SummaryWindow) -> Unit,
    onSelectViewMode: (HistoryViewMode) -> Unit,
    onExportPeriodAuditPdf: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFlowFilterChange: (CashFlowType?) -> Unit,
    onSelectRecord: (CashCountRecord) -> Unit,
    onDismissDetail: () -> Unit,
    onStartCompare: (CashCountRecord) -> Unit,
    onClearCompare: () -> Unit,
    onLoadMore: () -> Unit,
    onReloadRecord: (CashCountRecord) -> Unit,
    onCopyRecord: (CashCountRecord) -> Unit,
    onShareRecord: (CashCountRecord) -> Unit,
    onShareSlipImage: (CashCountRecord) -> Unit,
    onExportSlipPdf: (CashCountRecord) -> Unit,
    onDeleteRecord: (CashCountRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    Column(modifier = modifier.fillMaxSize()) {
        if (windowTier.isDualPane || !isImeVisible) {
            HistoryTopHeader(
                totalCount = state.totalCount,
                viewMode = state.filterState.viewMode,
                onSelectViewMode = onSelectViewMode,
            )
        }

        // Compare Mode selection banner
        val compareBase = state.compareBaseRecord
        if (compareBase != null && state.compareTargetRecord == null) {
            CompareModeBanner(
                baseRecord = compareBase,
                onCancel = onClearCompare,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        if (windowTier.isDualPane) {
            HistorySummaryBento(
                state = state,
                onSelectWindow = onSelectWindow,
                onExportPeriodAuditPdf = onExportPeriodAuditPdf,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
            if (state.filterState.viewMode == HistoryViewMode.ANALYTICS) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = LocalBottomBarClearance.current + 14.dp),
                ) {
                    item(key = "analytics_panel", contentType = "analytics_panel") {
                        HistoryAnalyticsPanel(
                            window = state.filterState.summaryWindow,
                            snapshot = state.analytics,
                            wordsLanguage = state.wordsLanguage,
                            currency = state.currency,
                            dailyFlowPoints = state.dailyFlowPoints,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                    ) {
                        HistoryFilterControls(
                            filterState = state.filterState,
                            onSearchChange = onSearchChange,
                            onFlowFilterChange = onFlowFilterChange,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        HistoryFeedList(
                            state = state,
                            listState = listState,
                            includeInlineSummary = false,
                            includeInlineFilters = false,
                            isSearchingWithIme = false,
                            onSelectWindow = onSelectWindow,
                            onExportPeriodAuditPdf = onExportPeriodAuditPdf,
                            onSearchChange = onSearchChange,
                            onFlowFilterChange = onFlowFilterChange,
                            onSelectRecord = onSelectRecord,
                            onLoadMore = onLoadMore,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    LedgerCard(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        shape = DetailCardShape,
                        contentPadding = 12.dp,
                    ) {
                        val selected = state.selectedRecord
                        if (selected != null) {
                            HistoryDetailContent(
                                record = selected,
                                wordsLanguage = state.wordsLanguage,
                                onReload = { onReloadRecord(selected) },
                                onCompare = { onStartCompare(selected) },
                                onCopy = { onCopyRecord(selected) },
                                onShare = { onShareRecord(selected) },
                                onShareImage = { onShareSlipImage(selected) },
                                onExportPdf = { onExportSlipPdf(selected) },
                                onDelete = { onDeleteRecord(selected) },
                            )
                        } else {
                            EmptyStateBox(
                                icon = CaisseIcons.History,
                                title = "Select a Saved Slip",
                                subtitle = "Tap any slip to inspect its breakdown, compare slips, export PDF, or reload into Counter.",
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        } else {
            HistoryFeedList(
                state = state,
                listState = listState,
                includeInlineSummary = !isImeVisible,
                includeInlineFilters = state.filterState.viewMode == HistoryViewMode.LEDGER,
                isSearchingWithIme = isImeVisible,
                onSelectWindow = onSelectWindow,
                onExportPeriodAuditPdf = onExportPeriodAuditPdf,
                onSearchChange = onSearchChange,
                onFlowFilterChange = onFlowFilterChange,
                onSelectRecord = onSelectRecord,
                onLoadMore = onLoadMore,
                modifier = Modifier.weight(1f),
            )
        }
    }

    val activeSelected = state.selectedRecord
    if (!windowTier.isDualPane && activeSelected != null) {
        HistoryDetailSheet(
            record = activeSelected,
            wordsLanguage = state.wordsLanguage,
            onDismiss = onDismissDetail,
            onReload = { onReloadRecord(activeSelected) },
            onCompare = { onStartCompare(activeSelected) },
            onCopy = { onCopyRecord(activeSelected) },
            onShare = { onShareRecord(activeSelected) },
            onShareImage = { onShareSlipImage(activeSelected) },
            onExportPdf = { onExportSlipPdf(activeSelected) },
            onDelete = { onDeleteRecord(activeSelected) },
        )
    }

    val cmpBase = state.compareBaseRecord
    val cmpTarget = state.compareTargetRecord
    if (cmpBase != null && cmpTarget != null) {
        SlipCompareSheet(
            base = cmpBase,
            target = cmpTarget,
            wordsLanguage = state.wordsLanguage,
            onDismiss = onClearCompare,
        )
    }
}

@Composable
private fun HistoryTopHeader(
    totalCount: Int,
    viewMode: HistoryViewMode,
    onSelectViewMode: (HistoryViewMode) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tab_history),
                style = ExpressiveTheme.typography.screenHeader,
                color = cs.onBackground,
            )
            Text(
                text = styledNumericText("$totalCount saved ${if (totalCount == 1) "slip" else "slips"}"),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = cs.onSurfaceVariant,
            )
        }

        // Ledger | Analytics sliding pill switcher matching Settings segmented controls
        val motion = ExpressiveTheme.motion
        val tabBounds = remember { mutableStateMapOf<HistoryViewMode, Pair<Float, Float>>() }
        val selectedIndex = if (viewMode == HistoryViewMode.ANALYTICS) 1f else 0f
        val animatedProgressState = animateFloatAsState(
            targetValue = selectedIndex,
            animationSpec = motion.slidingPillSpec(),
            label = "history_mode_pill_progress",
        )

        Surface(
            shape = ModeSwitcherShape,
            color = cs.surface,
            border = BorderStroke(1.dp, palette.strongBorder),
        ) {
            Box(
                modifier = Modifier
                    .padding(3.dp)
                    .height(IntrinsicSize.Min),
            ) {
                val ledgerBounds = tabBounds[HistoryViewMode.LEDGER]
                val analyticsBounds = tabBounds[HistoryViewMode.ANALYTICS]
                val fallbackBounds = tabBounds[viewMode]
                if (fallbackBounds != null || (ledgerBounds != null && analyticsBounds != null)) {
                    Surface(
                        shape = PillShape9,
                        color = palette.calc.limeFill,
                        border = BorderStroke(1.dp, palette.calc.limeBorder),
                        modifier = Modifier
                            .fillMaxHeight()
                            .layout { measurable, constraints ->
                                val progress = animatedProgressState.value
                                val xPx: Float
                                val wPx: Float
                                if (ledgerBounds != null && analyticsBounds != null) {
                                    xPx = ledgerBounds.first + (analyticsBounds.first - ledgerBounds.first) * progress
                                    wPx = ledgerBounds.second + (analyticsBounds.second - ledgerBounds.second) * progress
                                } else {
                                    val b = fallbackBounds ?: (0f to 0f)
                                    xPx = b.first
                                    wPx = b.second
                                }
                                val targetW = wPx.roundToInt().coerceAtLeast(0)
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = targetW, maxWidth = targetW),
                                )
                                layout(placeable.width, placeable.height) {
                                    placeable.placeRelative(xPx.roundToInt(), 0)
                                }
                            },
                    ) {}
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HistoryViewMode.entries.forEach { mode ->
                        val selected = mode == viewMode
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) palette.heroCardFg else cs.onSurface,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "history_mode_fg_${mode.name}",
                        )
                        val pressScaleState = animateFloatAsState(
                            targetValue = if (isPressed) 0.95f else 1f,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "history_mode_scale_${mode.name}",
                        )
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .onPlaced { coords ->
                                    tabBounds[mode] = coords.positionInParent().x to coords.size.width.toFloat()
                                }
                                .clip(PillShape9)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        CaisseHaptics.tick(view, hapticsEnabled)
                                        onSelectViewMode(mode)
                                    },
                                )
                                .graphicsLayer {
                                    val s = pressScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                                .testTag("history_mode_${mode.name.lowercase()}"),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (mode == HistoryViewMode.ANALYTICS) {
                                Icon(
                                    imageVector = CaisseIcons.BarChart,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = mode.label,
                                color = contentColor,
                                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareModeBanner(
    baseRecord: CashCountRecord,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val baseTitle = baseRecord.partyName.ifBlank { baseRecord.shiftTag.ifBlank { baseRecord.flowType.label } }

    Surface(
        shape = FilterChipShape,
        color = cs.primaryContainer,
        contentColor = cs.onPrimaryContainer,
        border = BorderStroke(
            1.dp,
            (if (palette.isDark) cs.primary else palette.accent).copy(alpha = 0.40f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_compare_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = CaisseIcons.CompareArrows,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Comparing with $baseTitle",
                    style = ExpressiveTheme.typography.labelMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Tap any other slip below to view exact denomination diffs",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.80f),
                )
            }
            Surface(
                onClick = {
                    CaisseHaptics.click(view, hapticsEnabled)
                    onCancel()
                },
                shape = ChipShape4,
                color = cs.surfaceContainerLowest.copy(alpha = 0.25f),
                modifier = Modifier.testTag("history_compare_cancel"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Cancel",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryFilterControls(
    filterState: HistoryFilterState,
    onSearchChange: (String) -> Unit,
    onFlowFilterChange: (CashFlowType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val options = listOf<CashFlowType?>(null) + CashFlowType.entries
    val searchField = rememberCursorSafeTextFieldState(
        externalValue = filterState.searchQuery,
        key = "history_search",
        onValueChange = onSearchChange,
    )

    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val activeFilter = filterState.flowFilter
    val filterToggleInteraction = remember { MutableInteractionSource() }
    val isFilterTogglePressed by filterToggleInteraction.collectIsPressedAsState()
    val filterToggleScaleState = animateFloatAsState(
        targetValue = if (isFilterTogglePressed) 0.95f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "hist_filter_toggle_scale",
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (filtersExpanded) 180f else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "hist_filter_chevron",
    )
    val filterToggleBg by animateColorAsState(
        targetValue = when {
            activeFilter == CashFlowType.CASH_OUT -> palette.calc.pinkFill
            filtersExpanded || activeFilter != null -> palette.calc.limeFill
            else -> cs.surface
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "hist_filter_toggle_bg",
    )
    val filterToggleFg by animateColorAsState(
        targetValue = when {
            activeFilter == CashFlowType.CASH_OUT -> palette.calc.pinkContent
            filtersExpanded || activeFilter != null -> palette.heroCardFg
            else -> cs.onSurface
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "hist_filter_toggle_fg",
    )
    val filterToggleBorder by animateColorAsState(
        targetValue = when {
            activeFilter == CashFlowType.CASH_OUT -> palette.calc.pinkBorder
            filtersExpanded || activeFilter != null -> palette.calc.limeBorder
            else -> palette.strongBorder
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "hist_filter_toggle_border",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_filter_controls"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = SearchBoxShape,
                color = cs.surface,
                border = BorderStroke(1.dp, palette.strongBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = CaisseIcons.Search,
                        contentDescription = null,
                        tint = cs.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                    BasicTextField(
                        value = searchField.value,
                        onValueChange = searchField.onValueChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            color = cs.onSurface,
                        ),
                        cursorBrush = SolidColor(if (palette.isDark) cs.primary else palette.strongBorder),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_search_input"),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchField.value.text.isEmpty()) {
                                    Text(
                                        text = "Search slips...",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        color = cs.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (searchField.value.text.isNotEmpty()) {
                        Surface(
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                searchField.clear()
                            },
                            shape = ChipShape4,
                            color = cs.surfaceContainerHighest,
                            modifier = Modifier.size(24.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CaisseIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    CaisseHaptics.tick(view, hapticsEnabled)
                    filtersExpanded = !filtersExpanded
                },
                interactionSource = filterToggleInteraction,
                shape = FilterChipShape,
                color = filterToggleBg,
                contentColor = filterToggleFg,
                border = BorderStroke(1.dp, filterToggleBorder),
                modifier = Modifier
                    .height(42.dp)
                    .graphicsLayer {
                        val s = filterToggleScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .testTag("history_filter_toggle"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = activeFilter?.label ?: "Filter",
                        style = ExpressiveTheme.typography.labelMediumEmphasized.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (filtersExpanded || activeFilter != null) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = CaisseIcons.ExpandMore,
                        contentDescription = if (filtersExpanded) "Hide filters" else "Show filters",
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotationState.value },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = filtersExpanded,
            enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(animationSpec = motion.fastEffectsSpec()),
            exit = shrinkVertically(animationSpec = motion.defaultSpatialSpec()) + fadeOut(animationSpec = motion.fastEffectsSpec()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEach { option ->
                    val selected = filterState.flowFilter == option
                    val bg by animateColorAsState(
                        targetValue = when {
                            selected && option == CashFlowType.CASH_OUT -> palette.calc.pinkFill
                            selected -> palette.calc.limeFill
                            else -> cs.surface
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "hist_flow_bg_${option?.name ?: "ALL"}",
                    )
                    val fg by animateColorAsState(
                        targetValue = when {
                            selected && option == CashFlowType.CASH_OUT -> palette.calc.pinkContent
                            selected -> palette.heroCardFg
                            else -> cs.onSurface
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "hist_flow_fg_${option?.name ?: "ALL"}",
                    )
                    val chipBorderColor by animateColorAsState(
                        targetValue = when {
                            selected && option == CashFlowType.CASH_OUT -> palette.calc.pinkBorder
                            selected -> palette.calc.limeBorder
                            else -> palette.strongBorder
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "hist_flow_border_${option?.name ?: "ALL"}",
                    )
                    val chipInteraction = remember { MutableInteractionSource() }
                    val isChipPressed by chipInteraction.collectIsPressedAsState()
                    val chipScaleState = animateFloatAsState(
                        targetValue = if (isChipPressed) 0.95f else 1f,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "hist_flow_scale_${option?.name ?: "ALL"}",
                    )
                    Surface(
                        onClick = {
                            CaisseHaptics.tick(view, hapticsEnabled)
                            onFlowFilterChange(option)
                        },
                        interactionSource = chipInteraction,
                        shape = FilterChipShape,
                        color = bg,
                        contentColor = fg,
                        border = BorderStroke(1.dp, chipBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 38.dp)
                            .graphicsLayer {
                                val s = chipScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .testTag("history_filter_${option?.name?.lowercase() ?: "all"}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = option?.label ?: "All",
                                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryFeedList(
    state: HistoryUiState,
    listState: LazyListState,
    includeInlineSummary: Boolean,
    includeInlineFilters: Boolean,
    isSearchingWithIme: Boolean,
    onSelectWindow: (SummaryWindow) -> Unit,
    onExportPeriodAuditPdf: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFlowFilterChange: (CashFlowType?) -> Unit,
    onSelectRecord: (CashCountRecord) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomClearance = LocalBottomBarClearance.current
    val motion = ExpressiveTheme.motion
    val itemHorizontalPadding = if (includeInlineSummary) 8.dp else 0.dp

    LazyColumn(
        state = listState,
        modifier = modifier.testTag("history_feed_list"),
        contentPadding = PaddingValues(
            top = if (isSearchingWithIme) 6.dp else 2.dp,
            bottom = bottomClearance + 14.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (includeInlineSummary) {
            item(key = "history_summary_bento", contentType = "summary_bento") {
                HistorySummaryBento(
                    state = state,
                    onSelectWindow = onSelectWindow,
                    onExportPeriodAuditPdf = onExportPeriodAuditPdf,
                    horizontalInset = itemHorizontalPadding,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }

        if (state.filterState.viewMode == HistoryViewMode.ANALYTICS) {
            item(key = "history_analytics_inline", contentType = "analytics") {
                HistoryAnalyticsPanel(
                    window = state.filterState.summaryWindow,
                    snapshot = state.analytics,
                    wordsLanguage = state.wordsLanguage,
                    currency = state.currency,
                    dailyFlowPoints = state.dailyFlowPoints,
                    modifier = Modifier.padding(horizontal = itemHorizontalPadding),
                )
            }
            return@LazyColumn
        }

        if (includeInlineFilters) {
            item(key = "history_inline_filters", contentType = "inline_filters") {
                HistoryFilterControls(
                    filterState = state.filterState,
                    onSearchChange = onSearchChange,
                    onFlowFilterChange = onFlowFilterChange,
                    modifier = Modifier.padding(
                        start = itemHorizontalPadding,
                        end = itemHorizontalPadding,
                        bottom = 2.dp,
                    ),
                )
            }
        }

        if (state.dayGroups.isEmpty()) {
            item(key = "history_empty", contentType = "empty_state") {
                EmptyStateBox(
                    icon = CaisseIcons.History,
                    title = if (state.filterState.searchQuery.isNotBlank() || state.filterState.flowFilter != null) {
                        "No Matching Slips"
                    } else {
                        "No Saved Slips Yet"
                    },
                    subtitle = if (state.filterState.searchQuery.isNotBlank() || state.filterState.flowFilter != null) {
                        "Try clearing your search text or switching the cash flow filter above."
                    } else {
                        "Count notes in Counter and tap Save to History to build your daily ledger."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = itemHorizontalPadding,
                            vertical = 12.dp,
                        ),
                )
            }
        } else {
            state.dayGroups.forEach { group ->
                item(key = "header_${group.dayLabel}", contentType = "day_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = 6.dp,
                                bottom = 2.dp,
                                start = itemHorizontalPadding + 4.dp,
                                end = itemHorizontalPadding + 4.dp,
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = styledNumericText(group.dayLabel.uppercase()),
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = styledNumericText("${group.items.size} ${if (group.items.size == 1) "slip" else "slips"}"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
                itemsIndexed(
                    items = group.items,
                    key = { _, item -> item.record.id },
                    contentType = { _, _ -> "history_card" },
                ) { index, item ->
                    val isCompareBase = state.filterState.compareBaseRecordId == item.record.id
                    HistorySlipRow(
                        item = item,
                        index = index,
                        groupSize = group.items.size,
                        isSelected = state.filterState.selectedRecordId == item.record.id || isCompareBase,
                        onClick = { onSelectRecord(item.record) },
                        modifier = Modifier
                            .padding(horizontal = itemHorizontalPadding)
                            .animateItem(
                                fadeInSpec = motion.fastEffectsSpec(),
                                placementSpec = motion.defaultSpatialSpec(),
                                fadeOutSpec = motion.fastEffectsSpec(),
                            ),
                    )
                }
            }

            if (state.hasMore) {
                item(key = "history_load_more", contentType = "load_more") {
                    ExpressiveMorphButton(
                        onClick = onLoadMore,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = itemHorizontalPadding,
                                end = itemHorizontalPadding,
                                top = 8.dp,
                            )
                            .testTag("history_load_more_button"),
                    ) {
                        Icon(CaisseIcons.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = styledNumericText("Load More Slips (${state.loadedCount} of ${state.totalCount})"),
                            style = ExpressiveTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySlipRow(
    item: HistoryItemDisplay,
    index: Int,
    groupSize: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val record = item.record
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val compact = LocalCompactDensity.current

    val (iconBg, iconFg, accentBar, flowIcon) = when (record.flowType) {
        CashFlowType.CASH_IN -> QuadFlow(
            palette.creditContainer,
            palette.onCreditContainer,
            palette.credit,
            CaisseIcons.CallReceived,
        )
        CashFlowType.CASH_OUT -> QuadFlow(
            palette.debitContainer,
            palette.onDebitContainer,
            palette.debit,
            CaisseIcons.CallMade,
        )
        CashFlowType.COUNT_ONLY -> QuadFlow(
            cs.surfaceContainerHigh,
            cs.onSurfaceVariant,
            cs.outline,
            CaisseIcons.PaymentsFilled,
        )
    }

    ExpressiveSegmentedListSurface(
        index = index,
        count = groupSize,
        isEmphasized = isSelected,
        emphasizedColor = cs.primaryContainer.copy(alpha = 0.25f),
        defaultColor = cs.surface,
        borderColor = if (isSelected && palette.isDark) cs.primary else palette.strongBorder,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_record_${record.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 14.dp,
                    vertical = if (compact) 5.dp else 14.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(if (compact) 22.dp else 38.dp)
                        .drawWithCache {
                            val corner = CornerRadius(4.dp.toPx())
                            onDrawBehind {
                                drawRoundRect(color = accentBar, cornerRadius = corner)
                            }
                        },
                )
                Surface(
                    shape = FlowIconShape,
                    color = iconBg,
                    modifier = Modifier.size(if (compact) 30.dp else 42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = flowIcon,
                            contentDescription = record.flowType.label,
                            tint = iconFg,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.displayTitle,
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (record.shiftTag.isNotBlank()) {
                        Surface(
                            shape = ChipShape4,
                            color = cs.tertiaryContainer,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = record.shiftTag,
                                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                                    color = cs.onTertiaryContainer,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = record.flowType.label,
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = iconFg,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = styledNumericText("• ${item.formattedTime}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (item.displaySubtitle != null) {
                    Text(
                        text = item.displaySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                AutoSizeAmountText(
                    text = item.formattedAmount,
                    color = cs.onSurface,
                    maxFontSize = 16.sp,
                    minFontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = styledNumericText(item.formattedPieces),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
                val badge = item.reconciliationBadge
                if (badge != null && item.reconciliationStatus != TillVarianceStatus.NONE) {
                    val (badgeBg, badgeFg) = when (item.reconciliationStatus) {
                        TillVarianceStatus.EXACT_MATCH -> palette.heroBadgeBg to palette.heroBadgeFg
                        TillVarianceStatus.EXCESS -> palette.creditContainer to palette.onCreditContainer
                        TillVarianceStatus.SHORTAGE -> palette.debitContainer to palette.onDebitContainer
                        TillVarianceStatus.NONE -> cs.surfaceContainerLow to cs.onSurfaceVariant
                    }
                    Surface(
                        shape = ChipShape4,
                        color = badgeBg,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(
                            text = styledNumericText(badge),
                            style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 10.sp),
                            color = badgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

private data class QuadFlow(
    val bg: Color,
    val fg: Color,
    val bar: Color,
    val icon: ImageVector,
)
