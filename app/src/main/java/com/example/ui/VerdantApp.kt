package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.data.local.HoldingEntity
import com.example.ui.components.BatchPriceUpdateSheet
import com.example.ui.components.CategoryBudgetDialog
import com.example.ui.components.ExpenseEditorSheet
import com.example.ui.components.HoldingEditorSheet
import com.example.ui.components.QuickSinglePriceSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.viewmodel.CategorySpendSummary
import com.example.ui.viewmodel.FinanceUiState
import com.example.ui.viewmodel.FinanceViewModel
import kotlinx.coroutines.launch

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_EXPENSES = "expenses"
const val ROUTE_PORTFOLIO = "portfolio"

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    TopDestination(
        route = ROUTE_OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_overview"
    ),
    TopDestination(
        route = ROUTE_EXPENSES,
        labelRes = R.string.nav_expenses,
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_tab_expenses"
    ),
    TopDestination(
        route = ROUTE_PORTFOLIO,
        labelRes = R.string.nav_portfolio,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_portfolio"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerdantApp(
    uiState: FinanceUiState,
    viewModel: FinanceViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var editingBudget by remember { mutableStateOf<CategorySpendSummary?>(null) }
    var showHoldingSheet by remember { mutableStateOf(false) }
    var editingHolding by remember { mutableStateOf<HoldingEntity?>(null) }
    var quickPriceHolding by remember { mutableStateOf<HoldingEntity?>(null) }
    var showBatchPriceSheet by remember { mutableStateOf(false) }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTop(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            val titleText = when (currentRoute) {
                                ROUTE_EXPENSES -> "Expenses & Budgets"
                                ROUTE_PORTFOLIO -> "Investment Portfolio"
                                else -> stringResource(R.string.app_name)
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            Destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            if (currentRoute == ROUTE_PORTFOLIO) {
                                editingHolding = null
                                showHoldingSheet = true
                            } else {
                                editingExpense = null
                                showExpenseSheet = true
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("primary_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.cd_add_action)
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_OVERVIEW
                    ) {
                        composable(ROUTE_OVERVIEW) {
                            OverviewScreen(
                                uiState = uiState,
                                onAddExpenseClick = {
                                    editingExpense = null
                                    showExpenseSheet = true
                                },
                                onAddHoldingClick = {
                                    editingHolding = null
                                    showHoldingSheet = true
                                },
                                onQuickUpdateAllPricesClick = {
                                    showBatchPriceSheet = true
                                },
                                onEditExpenseClick = { exp ->
                                    editingExpense = exp
                                    showExpenseSheet = true
                                },
                                onNavigateToExpenses = { navigateTop(ROUTE_EXPENSES) },
                                onNavigateToPortfolio = { navigateTop(ROUTE_PORTFOLIO) },
                                onSelectTimeframe = viewModel::selectTimeframe,
                                onLoadSampleData = {
                                    viewModel.loadSampleData()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Sample expenses and portfolio loaded")
                                    }
                                }
                            )
                        }

                        composable(ROUTE_EXPENSES) {
                            ExpensesScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::selectPreviousMonth,
                                onNextMonth = viewModel::selectNextMonth,
                                onToggleCategoryFilter = viewModel::toggleCategoryFilter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onAddExpenseClick = {
                                    editingExpense = null
                                    showExpenseSheet = true
                                },
                                onEditExpenseClick = { exp ->
                                    editingExpense = exp
                                    showExpenseSheet = true
                                },
                                onEditBudgetClick = { summary ->
                                    editingBudget = summary
                                },
                                onLoadSampleData = {
                                    viewModel.loadSampleData()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Sample data loaded")
                                    }
                                }
                            )
                        }

                        composable(ROUTE_PORTFOLIO) {
                            PortfolioScreen(
                                uiState = uiState,
                                onAddHoldingClick = {
                                    editingHolding = null
                                    showHoldingSheet = true
                                },
                                onEditHoldingClick = { holding ->
                                    editingHolding = holding
                                    showHoldingSheet = true
                                },
                                onQuickUpdatePriceClick = { holding ->
                                    quickPriceHolding = holding
                                },
                                onQuickUpdateAllPricesClick = {
                                    showBatchPriceSheet = true
                                },
                                onSelectTimeframe = viewModel::selectTimeframe,
                                onSelectSortOption = viewModel::selectHoldingSort,
                                onToggleAssetClassFilter = viewModel::toggleAssetClassFilter,
                                onLoadSampleData = {
                                    viewModel.loadSampleData()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Sample portfolio loaded")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExpenseSheet) {
        ExpenseEditorSheet(
            existingExpense = editingExpense,
            currency = uiState.preferences.currency,
            onDismiss = {
                showExpenseSheet = false
                editingExpense = null
            },
            onSave = { id, title, amount, category, timestamp, note ->
                viewModel.saveExpense(id, title, amount, category, timestamp, note)
                showExpenseSheet = false
                editingExpense = null
            },
            onDelete = { expense ->
                viewModel.deleteExpense(expense.id)
                showExpenseSheet = false
                editingExpense = null
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "Deleted \"${expense.title}\"",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreExpense(expense)
                    }
                }
            }
        )
    }

    editingBudget?.let { summary ->
        CategoryBudgetDialog(
            summary = summary,
            currency = uiState.preferences.currency,
            onDismiss = { editingBudget = null },
            onSave = { category, limit ->
                viewModel.setCategoryBudget(category, limit)
                editingBudget = null
                scope.launch {
                    snackbarHostState.showSnackbar("${category.displayName} budget updated")
                }
            }
        )
    }

    if (showHoldingSheet) {
        HoldingEditorSheet(
            existingHolding = editingHolding,
            currency = uiState.preferences.currency,
            onDismiss = {
                showHoldingSheet = false
                editingHolding = null
            },
            onSave = { id, ticker, name, assetClass, qty, cost, price ->
                viewModel.saveHolding(id, ticker, name, assetClass, qty, cost, price)
                showHoldingSheet = false
                editingHolding = null
            },
            onDelete = { holding ->
                viewModel.deleteHolding(holding.id)
                showHoldingSheet = false
                editingHolding = null
                scope.launch {
                    snackbarHostState.showSnackbar("Removed ${holding.ticker} from portfolio")
                }
            }
        )
    }

    quickPriceHolding?.let { holding ->
        QuickSinglePriceSheet(
            holding = holding,
            currency = uiState.preferences.currency,
            onDismiss = { quickPriceHolding = null },
            onSavePrice = { id, newPrice ->
                viewModel.updateHoldingPrice(id, newPrice)
                quickPriceHolding = null
                scope.launch {
                    snackbarHostState.showSnackbar("Updated ${holding.ticker} price & snapshot")
                }
            }
        )
    }

    if (showBatchPriceSheet && uiState.allHoldings.isNotEmpty()) {
        BatchPriceUpdateSheet(
            holdings = uiState.allHoldings,
            currency = uiState.preferences.currency,
            onDismiss = { showBatchPriceSheet = false },
            onSaveAll = { priceMap ->
                viewModel.updateMultiplePrices(priceMap)
                showBatchPriceSheet = false
                scope.launch {
                    snackbarHostState.showSnackbar("Updated ${priceMap.size} prices & saved snapshot")
                }
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            preferences = uiState.preferences,
            onSelectThemeMode = viewModel::setThemeMode,
            onSelectCurrency = viewModel::setCurrency,
            onLoadSampleData = {
                viewModel.loadSampleData()
                scope.launch {
                    snackbarHostState.showSnackbar("Sample expenses and portfolio loaded")
                }
            },
            onClearAllData = {
                viewModel.clearAllData()
                scope.launch {
                    snackbarHostState.showSnackbar("All local records cleared")
                }
            },
            onDismiss = { showSettingsSheet = false }
        )
    }
}
