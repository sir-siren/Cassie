package com.example.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.CurrencyFormatter
import com.example.core.common.DateFormatter
import com.example.core.designsystem.ExpressiveConnectedButtonGroup
import com.example.core.designsystem.ExpressiveMorphButton
import com.example.core.designsystem.ExpressiveSegmentedListSurface
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.designsystem.GoogleSansFlexNumeric
import com.example.core.model.CashCountRecord
import com.example.core.model.CashFlowType
import com.example.core.model.Currencies
import com.example.core.model.WordsLanguage
import com.example.core.ui.AutoSizeAmountText
import com.example.core.ui.EmptyStateBox
import com.example.core.ui.LedgerCard
import com.example.core.ui.LocalBottomBarClearance
import com.example.core.ui.WindowSizeTier
import com.example.core.ui.caisseTextFieldColors
import com.example.domain.counter.math.NumberToWordsConverter
import java.math.BigInteger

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
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "History",
                    style = ExpressiveTheme.typography.editorialHeadline,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Saved register slips & cash flow summary",
                    style = ExpressiveTheme.typography.editorialSubtitleItalic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = ExpressiveTheme.shapes.full,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
            ) {
                Text(
                    text = "${state.totalCount} SLIPS",
                    style = ExpressiveTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        SummaryBentoInsights(
            state = state,
            onSelectWindow = onSelectWindow,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )

        if (windowTier.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                ) {
                    HistoryFiltersBar(
                        filterState = state.filterState,
                        onSearchChange = onSearchChange,
                        onFlowFilterChange = onFlowFilterChange,
                    )
                    HistoryListContent(
                        state = state,
                        listState = listState,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
            ) {
                HistoryFiltersBar(
                    filterState = state.filterState,
                    onSearchChange = onSearchChange,
                    onFlowFilterChange = onFlowFilterChange,
                )
                HistoryListContent(
                    state = state,
                    listState = listState,
                    onSelectRecord = onSelectRecord,
                    onLoadMore = onLoadMore,
                    modifier = Modifier.weight(1f),
                )
            }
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
private fun SummaryBentoInsights(
    state: HistoryUiState,
    onSelectWindow: (SummaryWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val window = state.filterState.summaryWindow

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpressiveConnectedButtonGroup(
            options = SummaryWindow.entries,
            selected = window,
            labelOf = { it.label },
            onSelect = onSelectWindow,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            itemTestTag = { "history_window_${it.name.lowercase()}" },
        )

        // Asymmetric Bento Top Banner (Selected Period Net Flow)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveTheme.shapes.extraLarge,
            color = palette.heroCardBg,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = window.bannerTitle,
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = palette.heroCardFg.copy(alpha = 0.78f),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AutoSizeAmountText(
                        text = state.todayNetFormatted,
                        color = palette.heroAmountColor,
                        maxFontSize = 26.sp,
                        minFontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        style = ExpressiveTheme.typography.numericHeadline,
                    )
                }
                Surface(
                    shape = ExpressiveTheme.shapes.full,
                    color = palette.heroBadgeBg,
                ) {
                    Text(
                        text = "${state.todaySlipsCount} ${window.label.uppercase()}",
                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                        color = palette.heroBadgeFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 2-Column Color-Blocked Bento Tiles (Cash In Emerald + Cash Out Coral)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = ExpressiveTheme.shapes.largeIncreased,
                color = palette.creditContainer,
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                    Text(
                        text = "CASH IN",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        fontSize = 10.sp,
                        color = palette.onCreditContainer.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AutoSizeAmountText(
                        text = state.todayCashInFormatted,
                        color = palette.onCreditContainer,
                        maxFontSize = 18.sp,
                        minFontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        style = ExpressiveTheme.typography.numericTitle,
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = ExpressiveTheme.shapes.largeIncreased,
                color = palette.debitContainer,
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                    Text(
                        text = "CASH OUT",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        fontSize = 10.sp,
                        color = palette.onDebitContainer.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AutoSizeAmountText(
                        text = state.todayCashOutFormatted,
                        color = palette.onDebitContainer,
                        maxFontSize = 18.sp,
                        minFontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        style = ExpressiveTheme.typography.numericTitle,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryFiltersBar(
    filterState: HistoryFilterState,
    onSearchChange: (String) -> Unit,
    onFlowFilterChange: (CashFlowType?) -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = filterState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search party, shift, remark, or date") },
            shape = ExpressiveTheme.shapes.full,
            colors = caisseTextFieldColors(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = {
                if (filterState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input"),
        )

        val options = listOf<CashFlowType?>(null) + CashFlowType.entries
        ExpressiveConnectedButtonGroup(
            options = options,
            selected = filterState.flowFilter,
            labelOf = { it?.label ?: "All" },
            onSelect = onFlowFilterChange,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun HistoryListContent(
    state: HistoryUiState,
    listState: LazyListState,
    onSelectRecord: (CashCountRecord) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val bottomClearance = LocalBottomBarClearance.current
    if (state.dayGroups.isEmpty()) {
        EmptyStateBox(
            icon = Icons.Filled.History,
            title = "No Saved Slips Yet",
            subtitle = "Count notes in Caisse Counter and tap Save to build your daily history.",
            modifier = modifier.padding(bottom = bottomClearance),
        )
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomClearance + 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            state.dayGroups.forEach { group ->
                item(key = "header_${group.dayLabel}", contentType = "day_header") {
                    Text(
                        text = group.dayLabel.uppercase(),
                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp),
                    )
                }
                itemsIndexed(
                    items = group.items,
                    key = { _, item -> item.record.id },
                    contentType = { _, _ -> "history_card" },
                ) { index, item ->
                    val record = item.record
                    val isSelected = state.filterState.selectedRecordId == record.id
                    val (badgeBg, badgeFg) = when (record.flowType) {
                        CashFlowType.CASH_IN -> palette.creditContainer to palette.onCreditContainer
                        CashFlowType.CASH_OUT -> palette.debitContainer to palette.onDebitContainer
                        CashFlowType.COUNT_ONLY -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    ExpressiveSegmentedListSurface(
                        index = index,
                        count = group.items.size,
                        isEmphasized = isSelected,
                        emphasizedColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        defaultColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        onClick = { onSelectRecord(record) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_record_${record.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(shape = ExpressiveTheme.shapes.full, color = badgeBg) {
                                        Text(
                                            text = record.flowType.label,
                                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        )
                                    }
                                    if (record.shiftTag.isNotBlank()) {
                                        Surface(
                                            shape = ExpressiveTheme.shapes.full,
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                        ) {
                                            Text(
                                                text = record.shiftTag,
                                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.formattedTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = item.displayTitle,
                                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.displaySubtitle != null) {
                                    Text(
                                        text = item.displaySubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                AutoSizeAmountText(
                                    text = item.formattedAmount,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxFontSize = 17.sp,
                                    minFontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    textAlign = TextAlign.End,
                                )
                                Text(
                                    text = "${CurrencyFormatter.formatDigits(record.totalPieces, true)} pcs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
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
                            .padding(top = 10.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryDetailSheet(
    record: CashCountRecord,
    wordsLanguage: WordsLanguage,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        HistoryDetailContent(
            record = record,
            wordsLanguage = wordsLanguage,
            onReload = onReload,
            onCopy = onCopy,
            onShare = onShare,
            onExportPdf = onExportPdf,
            onDelete = onDelete,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun HistoryDetailContent(
    record: CashCountRecord,
    wordsLanguage: WordsLanguage,
    onReload: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency = Currencies.INR
    val palette = ExpressiveTheme.palette
    val activeDenoms = currency.denominations.mapNotNull { spec ->
        val qty = record.counts[spec.id] ?: BigInteger.ZERO
        if (qty.signum() > 0) spec to qty else null
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.partyName.ifBlank { "Caisse Cash Slip" },
                    style = ExpressiveTheme.typography.editorialHeadlineItalic,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = buildString {
                        append(record.flowType.label)
                        if (record.shiftTag.isNotBlank()) append(" • ${record.shiftTag}")
                        append(" • ${DateFormatter.formatDateTime(record.timestamp)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("history_delete_button")) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete saved count",
                    tint = palette.debit,
                )
            }
        }

        if (record.remark.isNotBlank()) {
            Text(
                text = "Note: ${record.remark}",
                style = ExpressiveTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = ExpressiveTheme.shapes.largeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, palette.border),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                activeDenoms.forEach { (spec, qty) ->
                    val subtotal = BigInteger.valueOf(spec.value).multiply(qty)
                    val kindTag = if (spec.isCoin) "Coin" else "Note"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${currency.symbol}${spec.label} $kindTag × ${CurrencyFormatter.formatDigits(qty, true)}",
                            style = ExpressiveTheme.typography.numericBody.copy(fontFamily = GoogleSansFlexNumeric),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        AutoSizeAmountText(
                            text = CurrencyFormatter.formatWhole(subtotal, currency),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxFontSize = 15.sp,
                            minFontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.End,
                        )
                    }
                }
                HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Grand Total (${CurrencyFormatter.formatDigits(record.totalPieces, true)} pcs)",
                        style = ExpressiveTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    AutoSizeAmountText(
                        text = CurrencyFormatter.formatWhole(record.grandTotal, currency),
                        color = MaterialTheme.colorScheme.primary,
                        maxFontSize = 18.sp,
                        minFontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        textAlign = TextAlign.End,
                    )
                }
                Text(
                    text = NumberToWordsConverter.convert(record.grandTotal, currency, wordsLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ExpressiveMorphButton(
            onClick = onReload,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_reload_button"),
        ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Load in Counter", style = ExpressiveTheme.typography.labelLargeEmphasized)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveMorphButton(
                onClick = onCopy,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
            ExpressiveMorphButton(
                onClick = onShare,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
            ExpressiveMorphButton(
                onClick = onExportPdf,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_detail_pdf_button"),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF", style = ExpressiveTheme.typography.labelLargeEmphasized)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
