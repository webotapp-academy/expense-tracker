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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.Formatters
import com.example.ui.components.CategoryBudgetRow
import com.example.ui.components.DailySpendingBarChart
import com.example.ui.components.DonutSliceData
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmptyLedgerHeroCard
import com.example.ui.components.ExpenseTransactionRow
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.categoryColor
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularHeroNumberStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.ui.viewmodel.CategorySpendSummary
import com.example.ui.viewmodel.FinanceUiState

@Composable
fun ExpensesScreen(
    uiState: FinanceUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleCategoryFilter: (ExpenseCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddExpenseClick: () -> Unit,
    onEditExpenseClick: (ExpenseEntity) -> Unit,
    onEditBudgetClick: (CategorySpendSummary) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.preferences.currency
    val financeColors = LocalFinanceColors.current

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
            // Month Navigator & Monthly Summary Header
            item {
                EditorialCard(modifier = Modifier.testTag("expenses_month_header")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prev_month_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_month)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.selectedMonthLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.monthExpenses.size} transactions",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("next_month_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_month)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "TOTAL SPENT",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatMoney(uiState.totalMonthSpend, currency),
                                style = TabularHeroNumberStyle,
                                color = if (uiState.totalMonthSpend > uiState.totalMonthBudget && uiState.totalMonthBudget > 0.0) {
                                    financeColors.loss
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        val remaining = (uiState.totalMonthBudget - uiState.totalMonthSpend)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (remaining >= 0) financeColors.gainContainer else financeColors.lossContainer
                        ) {
                            Text(
                                text = if (remaining >= 0) {
                                    "${Formatters.formatMoney(remaining, currency)} left"
                                } else {
                                    "${Formatters.formatMoney(-remaining, currency)} over"
                                },
                                style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = if (remaining >= 0) financeColors.gain else financeColors.loss,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.monthExpenses.isEmpty()) {
                item {
                    EmptyLedgerHeroCard(
                        title = "No expenses in ${uiState.selectedMonthLabel}",
                        subtitle = "Log purchases to unlock category breakdowns, daily pace bars, and monthly budget tracking.",
                        primaryLabel = "Add Expense",
                        onPrimaryClick = onAddExpenseClick,
                        secondaryLabel = if (uiState.allHoldings.isEmpty() && uiState.recentExpenses.isEmpty()) "Load Sample Data" else null,
                        onSecondaryClick = if (uiState.allHoldings.isEmpty() && uiState.recentExpenses.isEmpty()) onLoadSampleData else null
                    )
                }
            } else {
                // Category Donut Chart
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
                    EditorialCard(modifier = Modifier.testTag("expenses_donut_card")) {
                        Text(
                            text = "Category Breakdown",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveDonutChart(
                            slices = slices,
                            totalAmount = uiState.totalMonthSpend,
                            currency = currency,
                            centerTitle = "Month Total",
                            selectedId = uiState.selectedCategoryFilter?.name,
                            onSelectSlice = { id ->
                                val cat = id?.let { ExpenseCategory.fromName(it) }
                                onToggleCategoryFilter(cat)
                            }
                        )
                    }
                }

                // Daily Spending Pace Bar Chart
                item {
                    EditorialCard(modifier = Modifier.testTag("expenses_daily_chart_card")) {
                        Text(
                            text = "Daily Spending Pace",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        DailySpendingBarChart(
                            series = uiState.dailySpendSeries,
                            currency = currency
                        )
                    }
                }
            }

            // Monthly Category Budgets Card
            item {
                EditorialCard(modifier = Modifier.testTag("expenses_budgets_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Category Budgets",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap any category to adjust its monthly limit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Budget settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    uiState.categoryBreakdown.forEach { summary ->
                        CategoryBudgetRow(
                            summary = summary,
                            currency = currency,
                            onEditBudget = { onEditBudgetClick(summary) }
                        )
                    }
                }
            }

            // Search & Filter Bar + Transaction List
            if (uiState.monthExpenses.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = uiState.expenseSearchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Search merchant or note") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = "Search expenses")
                            },
                            trailingIcon = {
                                if (uiState.expenseSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_search_input")
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = uiState.selectedCategoryFilter == null,
                                    onClick = { onToggleCategoryFilter(null) },
                                    label = { Text("All") },
                                    modifier = Modifier.testTag("filter_chip_all")
                                )
                            }
                            items(ExpenseCategory.entries) { cat ->
                                FilterChip(
                                    selected = uiState.selectedCategoryFilter == cat,
                                    onClick = { onToggleCategoryFilter(cat) },
                                    label = { Text(cat.displayName) },
                                    modifier = Modifier.testTag("filter_chip_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                item {
                    EditorialCard(modifier = Modifier.testTag("expenses_ledger_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ledger (${uiState.filteredExpenses.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (uiState.selectedCategoryFilter != null || uiState.expenseSearchQuery.isNotBlank()) {
                                TextButton(onClick = {
                                    onToggleCategoryFilter(null)
                                    onSearchQueryChange("")
                                }) {
                                    Text("Reset")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (uiState.filteredExpenses.isEmpty()) {
                            Text(
                                text = "No matching transactions for the active filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            uiState.filteredExpenses.forEachIndexed { idx, expense ->
                                ExpenseTransactionRow(
                                    expense = expense,
                                    currency = currency,
                                    onClick = { onEditExpenseClick(expense) }
                                )
                                if (idx < uiState.filteredExpenses.lastIndex) {
                                    HorizontalDivider(color = financeColors.subtleDivider)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}
