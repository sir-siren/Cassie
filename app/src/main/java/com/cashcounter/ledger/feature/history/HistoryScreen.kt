package com.cashcounter.ledger.feature.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.designsystem.LocalCompactDensity
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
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
private val FilterChipShape = RoundedCornerShape(8.dp)
private val LightFilterChipShape = RoundedCornerShape(14.dp)
private val LightModeSwitcherShape = RoundedCornerShape(14.dp)
private val SearchBoxShape = RoundedCornerShape(8.dp)
private val LightSearchBoxShape = RoundedCornerShape(16.dp)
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
                    item(key = "analytics_panel") {
                        HistoryAnalyticsPanel(
                            window = state.filterState.summaryWindow,
                            snapshot = state.analytics,
                            wordsLanguage = state.wordsLanguage,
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
            val isLight = !ExpressiveTheme.palette.isDark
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
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (isLight) 0.dp else 8.dp),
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
    val isLight = !palette.isDark
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isLight) 16.dp else 8.dp,
                end = if (isLight) 16.dp else 8.dp,
                top = if (isLight) 10.dp else 6.dp,
                bottom = if (isLight) 8.dp else 4.dp,
            ),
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
                style = if (isLight) {
                    MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = cs.onSurfaceVariant,
            )
        }

        // Ledger | Analytics compact pill switcher
        Surface(
            shape = if (isLight) LightModeSwitcherShape else FilterChipShape,
            color = if (isLight) cs.surface else cs.surfaceContainerLow,
            border = BorderStroke(1.dp, if (isLight) palette.strongBorder else palette.border),
        ) {
            Row(
                modifier = Modifier.padding(if (isLight) 4.dp else 2.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isLight) 4.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HistoryViewMode.entries.forEach { mode ->
                    val selected = mode == viewMode
                    Surface(
                        onClick = {
                            CaisseHaptics.tick(view, hapticsEnabled)
                            onSelectViewMode(mode)
                        },
                        shape = RoundedCornerShape(if (isLight) 10.dp else 6.dp),
                        color = when {
                            selected && isLight -> palette.calc.limeFill
                            selected -> cs.primaryContainer
                            else -> Color.Transparent
                        },
                        contentColor = when {
                            selected && isLight -> palette.strongBorder
                            selected -> cs.onPrimaryContainer
                            isLight -> palette.strongBorder
                            else -> cs.onSurfaceVariant
                        },
                        border = if (selected && isLight) {
                            BorderStroke(1.dp, palette.calc.limeBorder)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = if (isLight) 42.dp else 32.dp)
                            .testTag("history_mode_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isLight) 16.dp else 10.dp,
                                vertical = if (isLight) 10.dp else 6.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (mode == HistoryViewMode.ANALYTICS) {
                                Icon(
                                    imageVector = CaisseIcons.BarChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(if (isLight) 17.dp else 15.dp),
                                )
                            }
                            Text(
                                text = mode.label,
                                style = if (isLight) {
                                    ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                } else if (selected) {
                                    ExpressiveTheme.typography.labelMediumEmphasized
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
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
                Text(
                    text = "Cancel",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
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
    val isLight = !palette.isDark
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_filter_controls"),
        verticalArrangement = Arrangement.spacedBy(if (isLight) 12.dp else 6.dp),
    ) {
        Surface(
            shape = if (isLight) LightSearchBoxShape else SearchBoxShape,
            color = if (isLight) cs.surface else cs.surfaceContainerLow,
            border = BorderStroke(1.dp, if (isLight) palette.strongBorder else palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLight) 54.dp else 40.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isLight) 16.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = if (isLight) palette.strongBorder else cs.onSurfaceVariant,
                    modifier = Modifier.size(if (isLight) 22.dp else 17.dp),
                )
                BasicTextField(
                    value = searchField.value,
                    onValueChange = searchField.onValueChange,
                    singleLine = true,
                    textStyle = if (isLight) {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            color = cs.onSurface,
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface)
                    },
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
                                    text = "Search party, shift, drawer, or note...",
                                    style = if (isLight) {
                                        MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp)
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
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
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isLight) 10.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val selected = filterState.flowFilter == option
                val bg by animateColorAsState(
                    targetValue = when {
                        isLight && selected && option == CashFlowType.CASH_OUT -> palette.calc.pinkFill
                        isLight && selected -> palette.calc.limeFill
                        isLight -> cs.surface
                        selected && option == CashFlowType.CASH_IN -> palette.creditContainer
                        selected && option == CashFlowType.CASH_OUT -> palette.debitContainer
                        selected -> cs.primaryContainer
                        else -> cs.surfaceContainerLow
                    },
                    animationSpec = motion.fastEffectsSpec(),
                    label = "hist_flow_bg_${option?.name ?: "ALL"}",
                )
                val fg by animateColorAsState(
                    targetValue = when {
                        isLight && selected && option == CashFlowType.CASH_OUT -> palette.calc.pinkContent
                        isLight -> palette.strongBorder
                        selected && option == CashFlowType.CASH_IN -> palette.onCreditContainer
                        selected && option == CashFlowType.CASH_OUT -> palette.onDebitContainer
                        selected -> cs.onPrimaryContainer
                        else -> cs.onSurfaceVariant
                    },
                    animationSpec = motion.fastEffectsSpec(),
                    label = "hist_flow_fg_${option?.name ?: "ALL"}",
                )
                val chipBorderColor = when {
                    isLight && selected && option == CashFlowType.CASH_OUT -> palette.calc.pinkBorder
                    isLight && selected -> palette.calc.limeBorder
                    isLight -> palette.strongBorder
                    selected -> fg.copy(alpha = 0.55f)
                    else -> palette.border
                }
                Surface(
                    onClick = {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        onFlowFilterChange(option)
                    },
                    shape = if (isLight) LightFilterChipShape else FilterChipShape,
                    color = bg,
                    contentColor = fg,
                    border = BorderStroke(
                        width = if (selected && !isLight) 1.25.dp else 1.dp,
                        color = chipBorderColor,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = if (isLight) 48.dp else 34.dp)
                        .testTag("history_filter_${option?.name?.lowercase() ?: "all"}"),
                ) {
                    Box(
                        modifier = Modifier.padding(
                            horizontal = 4.dp,
                            vertical = if (isLight) 12.dp else 6.dp,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option?.label ?: "All",
                            style = if (isLight) {
                                ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            } else if (selected) {
                                ExpressiveTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
    val isLight = !ExpressiveTheme.palette.isDark
    val itemHorizontalPadding = if (isLight && includeInlineSummary) 16.dp else 0.dp

    LazyColumn(
        state = listState,
        modifier = modifier.testTag("history_feed_list"),
        contentPadding = PaddingValues(
            top = if (isSearchingWithIme) 6.dp else 2.dp,
            bottom = bottomClearance + 14.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (isLight) 10.dp else 6.dp),
    ) {
        if (includeInlineSummary) {
            item(key = "history_summary_bento", contentType = "summary_bento") {
                HistorySummaryBento(
                    state = state,
                    onSelectWindow = onSelectWindow,
                    onExportPeriodAuditPdf = onExportPeriodAuditPdf,
                    horizontalInset = itemHorizontalPadding,
                    modifier = Modifier.padding(bottom = if (isLight) 4.dp else 2.dp),
                )
            }
        }

        if (state.filterState.viewMode == HistoryViewMode.ANALYTICS) {
            item(key = "history_analytics_inline", contentType = "analytics") {
                HistoryAnalyticsPanel(
                    window = state.filterState.summaryWindow,
                    snapshot = state.analytics,
                    wordsLanguage = state.wordsLanguage,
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
                            vertical = if (isLight) 12.dp else 24.dp,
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
        defaultColor = cs.surfaceContainerLowest,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_record_${record.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(if (compact) 28.dp else 34.dp)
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
                    modifier = Modifier.size(if (compact) 34.dp else 38.dp),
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
                            Text(
                                text = record.shiftTag,
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                color = cs.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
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
