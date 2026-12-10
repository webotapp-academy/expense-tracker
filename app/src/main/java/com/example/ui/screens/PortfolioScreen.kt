package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.HoldingEntity
import com.example.data.model.AssetClass
import com.example.data.model.ChartTimeframe
import com.example.data.model.Formatters
import com.example.data.model.HoldingSortOption
import com.example.ui.components.DonutSliceData
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmptyLedgerHeroCard
import com.example.ui.components.GainLossPill
import com.example.ui.components.HoldingItemCard
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.PortfolioLineChart
import com.example.ui.components.assetClassColor
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularHeroNumberStyle
import com.example.ui.viewmodel.FinanceUiState

@Composable
fun PortfolioScreen(
    uiState: FinanceUiState,
    onAddHoldingClick: () -> Unit,
    onEditHoldingClick: (HoldingEntity) -> Unit,
    onQuickUpdatePriceClick: (HoldingEntity) -> Unit,
    onQuickUpdateAllPricesClick: () -> Unit,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
    onSelectSortOption: (HoldingSortOption) -> Unit,
    onToggleAssetClassFilter: (AssetClass?) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.preferences.currency
    val financeColors = LocalFinanceColors.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.allHoldings.isEmpty()) {
                item {
                    EmptyLedgerHeroCard(
                        title = "Build your portfolio",
                        subtitle = "Add stocks, ETFs, crypto, bonds, or cash reserves. Update prices anytime to track allocation and P&L history.",
                        primaryLabel = "Add First Holding",
                        onPrimaryClick = onAddHoldingClick,
                        secondaryLabel = if (uiState.recentExpenses.isEmpty()) "Load Sample Portfolio" else null,
                        onSecondaryClick = if (uiState.recentExpenses.isEmpty()) onLoadSampleData else null
                    )
                }
            } else {
                // Portfolio Valuation Hero Card
                item {
                    EditorialCard(modifier = Modifier.testTag("portfolio_summary_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "TOTAL MARKET VALUE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatMoney(uiState.totalPortfolioValue, currency),
                                    style = TabularHeroNumberStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = onQuickUpdateAllPricesClick,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("portfolio_batch_update_btn"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AttachMoney,
                                    contentDescription = "Update all prices",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Update All")
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GainLossPill(
                                amount = uiState.totalUnrealizedGain,
                                percent = uiState.totalUnrealizedGainPercent,
                                currency = currency
                            )
                            Text(
                                text = "Cost ${Formatters.formatMoney(uiState.totalPortfolioCost, currency)}",
                                style = TabularAmountStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        TimeframeRow(
                            selected = uiState.selectedTimeframe,
                            onSelect = onSelectTimeframe
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PortfolioLineChart(
                            snapshots = uiState.chartSnapshots,
                            currency = currency,
                            isPositiveTrend = uiState.periodChangeAmount >= 0
                        )
                    }
                }

                // Asset Class Allocation Donut Chart
                item {
                    val slices = uiState.assetAllocation.map { slice ->
                        DonutSliceData(
                            id = slice.assetClass.name,
                            label = slice.assetClass.displayName,
                            amount = slice.value,
                            share = slice.share,
                            color = assetClassColor(slice.assetClass)
                        )
                    }
                    EditorialCard(modifier = Modifier.testTag("portfolio_allocation_card")) {
                        Text(
                            text = "Asset Allocation",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveDonutChart(
                            slices = slices,
                            totalAmount = uiState.totalPortfolioValue,
                            currency = currency,
                            centerTitle = "${uiState.allHoldings.size} Assets",
                            selectedId = uiState.selectedAssetClassFilter?.name,
                            onSelectSlice = { id ->
                                val ac = id?.let { AssetClass.fromName(it) }
                                onToggleAssetClassFilter(ac)
                            }
                        )
                    }
                }

                // Holdings Header, Filters & Sort
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Holdings (${uiState.displayedHoldings.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Box {
                                TextButton(
                                    onClick = { sortMenuExpanded = true },
                                    modifier = Modifier.testTag("sort_holdings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                                        contentDescription = "Sort holdings",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(uiState.holdingSortOption.label)
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    HoldingSortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label) },
                                            onClick = {
                                                onSelectSortOption(option)
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = uiState.selectedAssetClassFilter == null,
                                    onClick = { onToggleAssetClassFilter(null) },
                                    label = { Text("All Classes") },
                                    modifier = Modifier.testTag("asset_filter_all")
                                )
                            }
                            items(AssetClass.entries) { assetClass ->
                                FilterChip(
                                    selected = uiState.selectedAssetClassFilter == assetClass,
                                    onClick = { onToggleAssetClassFilter(assetClass) },
                                    label = { Text(assetClass.displayName) },
                                    modifier = Modifier.testTag("asset_filter_${assetClass.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Holding Cards
                items(
                    items = uiState.displayedHoldings,
                    key = { it.id }
                ) { holding ->
                    HoldingItemCard(
                        holding = holding,
                        currency = currency,
                        onClick = { onEditHoldingClick(holding) },
                        onQuickUpdatePrice = { onQuickUpdatePriceClick(holding) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}
