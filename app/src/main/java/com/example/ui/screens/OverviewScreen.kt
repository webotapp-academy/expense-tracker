package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.model.ChartTimeframe
import com.example.data.model.ExpenseCategory
import com.example.data.model.Formatters
import com.example.ui.components.DonutSliceData
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmptyLedgerHeroCard
import com.example.ui.components.ExpenseTransactionRow
import com.example.ui.components.GainLossPill
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.PortfolioLineChart
import com.example.ui.components.categoryColor
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularHeroNumberStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.ui.viewmodel.FinanceUiState

@Composable
fun OverviewScreen(
    uiState: FinanceUiState,
    onAddExpenseClick: () -> Unit,
    onAddHoldingClick: () -> Unit,
    onQuickUpdateAllPricesClick: () -> Unit,
    onEditExpenseClick: (ExpenseEntity) -> Unit,
    onNavigateToExpenses: () -> Unit,
    onNavigateToPortfolio: () -> Unit,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.preferences.currency
    val financeColors = LocalFinanceColors.current
    val hasNoData = uiState.allHoldings.isEmpty() && uiState.recentExpenses.isEmpty()
    var selectedDonutSlice by remember { mutableStateOf<String?>(null) }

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
            if (hasNoData && uiState.isReady) {
                item {
                    EmptyLedgerHeroCard(
                        title = "Your private wealth ledger",
                        subtitle = "Track daily spending against monthly category budgets and monitor your investment portfolio completely offline.",
                        primaryLabel = "Log First Expense",
                        onPrimaryClick = onAddExpenseClick,
                        secondaryLabel = "Explore with Sample Data",
                        onSecondaryClick = onLoadSampleData
                    )
                }
            }

            // Hero Editorial Summary Card
            item {
                val gradient = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.surface
                    )
                )
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overview_hero_card")
                ) {
                    Column(
                        modifier = Modifier
                            .background(gradient)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "PORTFOLIO VALUE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = Formatters.formatMoney(uiState.totalPortfolioValue, currency),
                            style = TabularHeroNumberStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GainLossPill(
                            amount = uiState.totalUnrealizedGain,
                            percent = uiState.totalUnrealizedGainPercent,
                            currency = currency
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = financeColors.subtleDivider)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${uiState.selectedMonthLabel.uppercase()} SPENT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = Formatters.formatMoney(uiState.totalMonthSpend, currency),
                                    style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                                    color = financeColors.loss
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "MONTHLY BUDGET",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = Formatters.formatMoney(uiState.totalMonthBudget, currency),
                                    style = TabularAmountStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val budgetProgress = if (uiState.totalMonthBudget > 0.0) {
                            (uiState.totalMonthSpend / uiState.totalMonthBudget).toFloat().coerceIn(0f, 1f)
                        } else 0f
                        val budgetBarColor = when {
                            uiState.totalMonthSpend > uiState.totalMonthBudget && uiState.totalMonthBudget > 0.0 -> financeColors.loss
                            budgetProgress >= 0.8f -> financeColors.warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        LinearProgressIndicator(
                            progress = { budgetProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = budgetBarColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Outlined.ReceiptLong,
                        label = "Log Expense",
                        onClick = onAddExpenseClick,
                        testTag = "quick_log_expense"
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Add,
                        label = "Add Holding",
                        onClick = onAddHoldingClick,
                        testTag = "quick_add_holding"
                    )
                    if (uiState.allHoldings.isNotEmpty()) {
                        QuickActionTile(
                            icon = Icons.Outlined.AttachMoney,
                            label = "Update Prices",
                            onClick = onQuickUpdateAllPricesClick,
                            testTag = "quick_update_all_prices"
                        )
                    }
                }
            }

            // Portfolio Trajectory Card
            if (uiState.allHoldings.isNotEmpty()) {
                item {
                    EditorialCard(modifier = Modifier.testTag("overview_portfolio_chart_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Portfolio Trajectory",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${Formatters.formatSignedMoney(uiState.periodChangeAmount, currency)} (${
                                        Formatters.formatPercent(uiState.periodChangePercent)
                                    })",
                                    style = TabularSmallStyle,
                                    color = if (uiState.periodChangeAmount >= 0) financeColors.gain else financeColors.loss
                                )
                            }
                            TextButton(onClick = onNavigateToPortfolio) {
                                Text("Holdings")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Open portfolio",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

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
            }

            // Spending Mix Donut Card
            if (uiState.totalMonthSpend > 0.0) {
                item {
                    val slices = uiState.categoryBreakdown.filter { it.spent > 0.0 }.map {
                        DonutSliceData(
                            id = it.category.name,
                            label = it.category.displayName,
                            amount = it.spent,
                            share = it.shareOfSpend,
                            color = categoryColor(it.category)
                        )
                    }
                    EditorialCard(modifier = Modifier.testTag("overview_spending_donut_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.selectedMonthLabel} Spending Mix",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = onNavigateToExpenses) {
                                Text("Budgets")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Open expenses",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveDonutChart(
                            slices = slices,
                            totalAmount = uiState.totalMonthSpend,
                            currency = currency,
                            centerTitle = uiState.selectedMonthLabel,
                            selectedId = selectedDonutSlice,
                            onSelectSlice = { selectedDonutSlice = it }
                        )
                    }
                }
            }

            // Budget Alerts Summary (if any category >= 75% or over budget)
            val alertCategories = uiState.categoryBreakdown.filter { it.utilizationRatio >= 0.75f }
            if (alertCategories.isNotEmpty()) {
                item {
                    EditorialCard(modifier = Modifier.testTag("overview_budget_alerts_card")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Assessment,
                                contentDescription = "Budget watch",
                                tint = financeColors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Budget Watch",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        alertCategories.take(3).forEach { item ->
                            val pct = (item.utilizationRatio * 100).toInt()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.category.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$pct% used (${Formatters.formatMoney(item.spent, currency)})",
                                    style = TabularSmallStyle,
                                    color = if (item.isOverBudget) financeColors.loss else financeColors.warning
                                )
                            }
                        }
                    }
                }
            }

            // Recent Activity
            if (uiState.recentExpenses.isNotEmpty()) {
                item {
                    EditorialCard(modifier = Modifier.testTag("overview_recent_expenses_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Activity",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = onNavigateToExpenses) {
                                Text("See All")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        uiState.recentExpenses.forEachIndexed { idx, expense ->
                            ExpenseTransactionRow(
                                expense = expense,
                                currency = currency,
                                onClick = { onEditExpenseClick(expense) }
                            )
                            if (idx < uiState.recentExpenses.lastIndex) {
                                HorizontalDivider(color = financeColors.subtleDivider)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun TimeframeRow(
    selected: ChartTimeframe,
    onSelect: (ChartTimeframe) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ChartTimeframe.entries.forEach { tf ->
            val isSelected = tf == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                    .clickable { onSelect(tf) }
                    .testTag("timeframe_${tf.label.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tf.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
