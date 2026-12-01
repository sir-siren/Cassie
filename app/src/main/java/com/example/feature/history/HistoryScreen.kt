package com.example.feature.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.CurrencyFormatter
import com.example.core.designsystem.ExpressiveMorphButton
import com.example.core.designsystem.ExpressiveSegmentedListSurface
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.model.CashCountRecord
import com.example.core.model.CashFlowType
import com.example.core.ui.AutoSizeAmountText
import com.example.core.ui.CaisseHaptics
import com.example.core.ui.EmptyStateBox
import com.example.core.ui.LedgerCard
import com.example.core.ui.LocalBottomBarClearance
import com.example.core.ui.LocalHapticsEnabled
import com.example.core.ui.WindowSizeTier
import com.example.feature.history.components.HistoryDetailContent
import com.example.feature.history.components.HistoryDetailSheet
import com.example.feature.history.components.HistorySummaryBento

/**
 * True Thumb-First Ergonomic History Screen:
 * - Phones:
 *   - Clean top title + unified Cash Flow Bento card + full-height slip timeline.
 *   - Docked BOTTOM Thumb Filter & Search Deck pinned directly above the navigation bar
 *     so searching and switching All / Cash In / Cash Out / Count never requires stretching
 *     to the top of the screen—even 50 slips deep.
 *   - When typing a search query, the top header & Bento collapse smoothly so matching slips
 *     fill the screen right above the keyboard.
 * - Tablets / Foldables:
 *   - Dual-pane master-detail split with persistent detail panel on the right.
 */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    windowTier: WindowSizeTier,
    listState: LazyListState,
    onSelectWindow: (SummaryWindow) -> Unit,
    onSearchChange: (String) -> Unit,
    onFlowFilterChange: (CashFlowType?) -> Unit,
    onSelectRecord: (CashCountRecord) -> Unit,
    onDismissDetail: () -> Unit,
    onLoadMore: () -> Unit,
    onReloadRecord: (CashCountRecord) -> Unit,
    onCopyRecord: (CashCountRecord) -> Unit,
    onShareRecord: (CashCountRecord) -> Unit,
    onExportSlipPdf: (CashCountRecord) -> Unit,
    onDeleteRecord: (CashCountRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = windowTier.isDualPane || !isImeVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            HistoryTopHeader(totalCount = state.totalCount)
        }

        if (windowTier.isDualPane) {
            HistorySummaryBento(
                state = state,
                onSelectWindow = onSelectWindow,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                ) {
                    HistoryThumbFilterDock(
                        filterState = state.filterState,
                        onSearchChange = onSearchChange,
                        onFlowFilterChange = onFlowFilterChange,
                        showTopDivider = false,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    HistoryFeedList(
                        state = state,
                        listState = listState,
                        includeInlineSummary = false,
                        isSearchingWithIme = false,
                        onSelectWindow = onSelectWindow,
                        onSelectRecord = onSelectRecord,
                        onLoadMore = onLoadMore,
                        modifier = Modifier.weight(1f),
                    )
                }

                LedgerCard(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    shape = ExpressiveTheme.shapes.extraLarge,
                    contentPadding = 16.dp,
                ) {
                    val selected = state.selectedRecord
                    if (selected != null) {
                        HistoryDetailContent(
                            record = selected,
                            wordsLanguage = state.wordsLanguage,
                            onReload = { onReloadRecord(selected) },
                            onCopy = { onCopyRecord(selected) },
                            onShare = { onShareRecord(selected) },
                            onExportPdf = { onExportSlipPdf(selected) },
                            onDelete = { onDeleteRecord(selected) },
                        )
                    } else {
                        EmptyStateBox(
                            icon = Icons.Filled.History,
                            title = "Select a Saved Slip",
                            subtitle = "Tap any slip to inspect its breakdown, export PDF, or reload into Counter.",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        } else {
            HistoryFeedList(
                state = state,
                listState = listState,
                includeInlineSummary = !isImeVisible,
                isSearchingWithIme = isImeVisible,
                onSelectWindow = onSelectWindow,
                onSelectRecord = onSelectRecord,
                onLoadMore = onLoadMore,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            )

            // Bottom Thumb-Zone Search & Flow Filter Dock (always in immediate thumb reach!)
            HistoryThumbFilterDock(
                filterState = state.filterState,
                onSearchChange = onSearchChange,
                onFlowFilterChange = onFlowFilterChange,
                showTopDivider = true,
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
            onCopy = { onCopyRecord(activeSelected) },
            onShare = { onShareRecord(activeSelected) },
            onExportPdf = { onExportSlipPdf(activeSelected) },
            onDelete = { onDeleteRecord(activeSelected) },
        )
    }
}

@Composable
private fun HistoryTopHeader(totalCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "History",
            style = ExpressiveTheme.typography.editorialHeadline,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = ExpressiveTheme.shapes.full,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
        ) {
            Text(
                text = "$totalCount TOTAL",
                style = ExpressiveTheme.typography.labelSmallEmphasized,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            )
        }
    }
}

/**
 * Ergonomic Bottom-Anchored Search & Cash Flow Filter Dock:
 * Places the search pill and flow filter chips directly in the lower thumb arc,
 * eliminating top-of-screen stretching and letting users filter while scrolling deep in history.
 */
@Composable
private fun HistoryThumbFilterDock(
    filterState: HistoryFilterState,
    onSearchChange: (String) -> Unit,
    onFlowFilterChange: (CashFlowType?) -> Unit,
    showTopDivider: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val options = listOf<CashFlowType?>(null) + CashFlowType.entries

    Surface(
        color = if (showTopDivider) {
            if (palette.isDark) cs.surfaceContainerLow else cs.surfaceContainerLowest
        } else {
            cs.background
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_thumb_filter_dock"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (showTopDivider) {
                HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.55f))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (showTopDivider) 14.dp else 0.dp,
                        vertical = if (showTopDivider) 8.dp else 0.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // Single-row thumb-friendly Flow Filter Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEach { option ->
                        val selected = filterState.flowFilter == option
                        val bg by animateColorAsState(
                            targetValue = when {
                                selected && option == CashFlowType.CASH_IN -> palette.creditContainer
                                selected && option == CashFlowType.CASH_OUT -> palette.debitContainer
                                selected -> cs.primaryContainer
                                else -> cs.surfaceContainerHigh
                            },
                            animationSpec = motion.fastEffectsSpec(),
                            label = "hist_flow_bg_${option?.name ?: "ALL"}",
                        )
                        val fg by animateColorAsState(
                            targetValue = when {
                                selected && option == CashFlowType.CASH_IN -> palette.onCreditContainer
                                selected && option == CashFlowType.CASH_OUT -> palette.onDebitContainer
                                selected -> cs.onPrimaryContainer
                                else -> cs.onSurfaceVariant
                            },
                            animationSpec = motion.fastEffectsSpec(),
                            label = "hist_flow_fg_${option?.name ?: "ALL"}",
                        )
                        Surface(
                            onClick = {
                                CaisseHaptics.tick(view, hapticsEnabled)
                                onFlowFilterChange(option)
                            },
                            shape = ExpressiveTheme.shapes.full,
                            color = bg,
                            contentColor = fg,
                            border = if (!selected) BorderStroke(0.75.dp, palette.border.copy(alpha = 0.55f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("history_filter_${option?.name?.lowercase() ?: "all"}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = option?.label ?: "All",
                                    style = if (selected) {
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

                // Compact Bottom-Zone Pill Search Bar
                Surface(
                    shape = ExpressiveTheme.shapes.full,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        BasicTextField(
                            value = filterState.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_search_input"),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (filterState.searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search party, shift, or remark…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        if (filterState.searchQuery.isNotEmpty()) {
                            Surface(
                                onClick = {
                                    CaisseHaptics.click(view, hapticsEnabled)
                                    onSearchChange("")
                                },
                                shape = ExpressiveTheme.shapes.full,
                                color = cs.surfaceContainerHighest,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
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
    isSearchingWithIme: Boolean,
    onSelectWindow: (SummaryWindow) -> Unit,
    onSelectRecord: (CashCountRecord) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomClearance = LocalBottomBarClearance.current

    LazyColumn(
        state = listState,
        modifier = modifier.testTag("history_feed_list"),
        contentPadding = PaddingValues(
            top = if (isSearchingWithIme) 6.dp else 4.dp,
            bottom = bottomClearance + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (includeInlineSummary) {
            item(key = "history_summary_bento", contentType = "summary_bento") {
                HistorySummaryBento(
                    state = state,
                    onSelectWindow = onSelectWindow,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }

        if (state.dayGroups.isEmpty()) {
            item(key = "history_empty", contentType = "empty_state") {
                EmptyStateBox(
                    icon = Icons.Filled.History,
                    title = if (state.filterState.searchQuery.isNotBlank() || state.filterState.flowFilter != null) {
                        "No Matching Slips"
                    } else {
                        "No Saved Slips Yet"
                    },
                    subtitle = if (state.filterState.searchQuery.isNotBlank() || state.filterState.flowFilter != null) {
                        "Try clearing your search text or switching the cash flow filter below."
                    } else {
                        "Count notes in Counter and tap Save Slip to build your daily ledger."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                )
            }
        } else {
            state.dayGroups.forEach { group ->
                item(key = "header_${group.dayLabel}", contentType = "day_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = group.dayLabel.uppercase(),
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${group.items.size} ${if (group.items.size == 1) "slip" else "slips"}",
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
                    HistorySlipRow(
                        item = item,
                        index = index,
                        groupSize = group.items.size,
                        isSelected = state.filterState.selectedRecordId == item.record.id,
                        onClick = { onSelectRecord(item.record) },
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
                            .padding(top = 8.dp)
                            .testTag("history_load_more_button"),
                    ) {
                        Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Load More Slips (${state.loadedCount} of ${state.totalCount})",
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
) {
    val record = item.record
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme

    val (iconBg, iconFg, accentBar, flowIcon) = when (record.flowType) {
        CashFlowType.CASH_IN -> QuadFlow(
            palette.creditContainer,
            palette.onCreditContainer,
            palette.credit,
            Icons.AutoMirrored.Filled.CallReceived,
        )
        CashFlowType.CASH_OUT -> QuadFlow(
            palette.debitContainer,
            palette.onDebitContainer,
            palette.debit,
            Icons.AutoMirrored.Filled.CallMade,
        )
        CashFlowType.COUNT_ONLY -> QuadFlow(
            cs.surfaceContainerHigh,
            cs.onSurfaceVariant,
            cs.outline,
            Icons.Filled.Payments,
        )
    }

    ExpressiveSegmentedListSurface(
        index = index,
        count = groupSize,
        isEmphasized = isSelected,
        emphasizedColor = cs.primaryContainer.copy(alpha = 0.25f),
        defaultColor = cs.surfaceContainerLowest,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_record_${record.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(36.dp)
                        .clip(ExpressiveTheme.shapes.full)
                        .background(accentBar),
                )
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = iconBg,
                    modifier = Modifier.size(38.dp),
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
                            shape = ExpressiveTheme.shapes.full,
                            color = cs.tertiaryContainer,
                        ) {
                            Text(
                                text = record.shiftTag,
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                color = cs.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp),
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
                        text = "• ${item.formattedTime}",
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
                    text = "${CurrencyFormatter.formatDigits(record.totalPieces, true)} pcs",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

private data class QuadFlow(
    val bg: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val bar: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
