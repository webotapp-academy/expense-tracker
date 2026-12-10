package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CategoryBudgetEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.HoldingEntity
import com.example.data.local.PortfolioSnapshotEntity
import com.example.data.model.AssetClass
import com.example.data.model.ChartTimeframe
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.HoldingSortOption
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class YearMonthKey(
    val year: Int,
    val monthZeroBased: Int
) {
    fun previous(): YearMonthKey =
        if (monthZeroBased == 0) YearMonthKey(year - 1, 11) else YearMonthKey(year, monthZeroBased - 1)

    fun next(): YearMonthKey =
        if (monthZeroBased == 11) YearMonthKey(year + 1, 0) else YearMonthKey(year, monthZeroBased + 1)

    fun formatLabel(): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM yyyy", Locale.US).format(cal.time)
    }

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun matches(timestamp: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
    }

    companion object {
        fun current(): YearMonthKey {
            val cal = Calendar.getInstance()
            return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        }
    }
}

data class CategorySpendSummary(
    val category: ExpenseCategory,
    val spent: Double,
    val budgetLimit: Double,
    val shareOfSpend: Float
) {
    val utilizationRatio: Float
        get() = if (budgetLimit > 0.0) (spent / budgetLimit).toFloat() else 0f

    val isWarning: Boolean
        get() = budgetLimit > 0.0 && utilizationRatio >= 0.8f && utilizationRatio < 1.0f

    val isOverBudget: Boolean
        get() = budgetLimit > 0.0 && utilizationRatio >= 1.0f
}

data class DailySpendPoint(
    val dayOfMonth: Int,
    val amount: Double
)

data class AssetAllocationSlice(
    val assetClass: AssetClass,
    val value: Double,
    val share: Float
)

data class FinanceUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val selectedMonth: YearMonthKey = YearMonthKey.current(),
    val selectedMonthLabel: String = YearMonthKey.current().formatLabel(),
    val selectedCategoryFilter: ExpenseCategory? = null,
    val expenseSearchQuery: String = "",
    val monthExpenses: List<ExpenseEntity> = emptyList(),
    val filteredExpenses: List<ExpenseEntity> = emptyList(),
    val recentExpenses: List<ExpenseEntity> = emptyList(),
    val totalMonthSpend: Double = 0.0,
    val totalMonthBudget: Double = 0.0,
    val categoryBreakdown: List<CategorySpendSummary> = emptyList(),
    val dailySpendSeries: List<DailySpendPoint> = emptyList(),
    val allHoldings: List<HoldingEntity> = emptyList(),
    val displayedHoldings: List<HoldingEntity> = emptyList(),
    val selectedAssetClassFilter: AssetClass? = null,
    val holdingSortOption: HoldingSortOption = HoldingSortOption.VALUE_DESC,
    val totalPortfolioValue: Double = 0.0,
    val totalPortfolioCost: Double = 0.0,
    val totalUnrealizedGain: Double = 0.0,
    val totalUnrealizedGainPercent: Double = 0.0,
    val assetAllocation: List<AssetAllocationSlice> = emptyList(),
    val selectedTimeframe: ChartTimeframe = ChartTimeframe.MONTH_1,
    val chartSnapshots: List<PortfolioSnapshotEntity> = emptyList(),
    val periodChangeAmount: Double = 0.0,
    val periodChangePercent: Double = 0.0
)

private data class FilterState(
    val selectedMonth: YearMonthKey = YearMonthKey.current(),
    val selectedCategoryFilter: ExpenseCategory? = null,
    val expenseSearchQuery: String = "",
    val selectedTimeframe: ChartTimeframe = ChartTimeframe.MONTH_1,
    val holdingSortOption: HoldingSortOption = HoldingSortOption.VALUE_DESC,
    val selectedAssetClassFilter: AssetClass? = null
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    private val dbFlows = combine(
        repository.expenses,
        repository.categoryBudgets,
        repository.holdings,
        repository.portfolioSnapshots
    ) { expenses, budgets, holdings, snapshots ->
        DbPayload(expenses, budgets, holdings, snapshots)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        dbFlows,
        preferencesRepository.preferencesFlow,
        filterState
    ) { db, prefs, filters ->
        buildUiState(db, prefs, filters)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState(isReady = false)
    )

    private fun buildUiState(
        db: DbPayload,
        prefs: UserPreferences,
        filters: FilterState
    ): FinanceUiState {
        val monthExpenses = db.expenses.filter { filters.selectedMonth.matches(it.timestamp) }
        val totalMonthSpend = monthExpenses.sumOf { it.amount }

        val budgetMap = ExpenseCategory.entries.associateWith { cat ->
            db.budgets.firstOrNull { it.categoryName == cat.name }?.monthlyLimit ?: cat.defaultMonthlyBudget
        }
        val totalMonthBudget = budgetMap.values.sum()

        val spendByCategory = ExpenseCategory.entries.associateWith { cat ->
            monthExpenses.filter { it.categoryName == cat.name }.sumOf { it.amount }
        }

        val categoryBreakdown = ExpenseCategory.entries.map { cat ->
            val spent = spendByCategory[cat] ?: 0.0
            val limit = budgetMap[cat] ?: cat.defaultMonthlyBudget
            val share = if (totalMonthSpend > 0.0) (spent / totalMonthSpend).toFloat() else 0f
            CategorySpendSummary(
                category = cat,
                spent = spent,
                budgetLimit = limit,
                shareOfSpend = share
            )
        }.sortedByDescending { it.spent }

        val daysInMonth = filters.selectedMonth.daysInMonth()
        val dailyTotals = DoubleArray(daysInMonth)
        val cal = Calendar.getInstance()
        monthExpenses.forEach { expense ->
            cal.timeInMillis = expense.timestamp
            val dayIdx = (cal.get(Calendar.DAY_OF_MONTH) - 1).coerceIn(0, daysInMonth - 1)
            dailyTotals[dayIdx] += expense.amount
        }
        val dailySeries = dailyTotals.mapIndexed { idx, amt ->
            DailySpendPoint(dayOfMonth = idx + 1, amount = amt)
        }

        val query = filters.expenseSearchQuery.trim().lowercase(Locale.US)
        val filteredExpenses = monthExpenses.filter { exp ->
            val matchesCat = filters.selectedCategoryFilter == null ||
                exp.categoryName == filters.selectedCategoryFilter.name
            val matchesQuery = query.isEmpty() ||
                exp.title.lowercase(Locale.US).contains(query) ||
                exp.note.lowercase(Locale.US).contains(query)
            matchesCat && matchesQuery
        }

        val totalPortfolioValue = db.holdings.sumOf { it.marketValue }
        val totalPortfolioCost = db.holdings.sumOf { it.totalCost }
        val totalGain = totalPortfolioValue - totalPortfolioCost
        val totalGainPct = if (totalPortfolioCost > 0.0) (totalGain / totalPortfolioCost) * 100.0 else 0.0

        val allocation = AssetClass.entries.mapNotNull { assetClass ->
            val classValue = db.holdings.filter { it.assetClassName == assetClass.name }.sumOf { it.marketValue }
            if (classValue > 0.0) {
                val share = if (totalPortfolioValue > 0.0) (classValue / totalPortfolioValue).toFloat() else 0f
                AssetAllocationSlice(assetClass, classValue, share)
            } else {
                null
            }
        }.sortedByDescending { it.value }

        val filteredByClass = if (filters.selectedAssetClassFilter == null) {
            db.holdings
        } else {
            db.holdings.filter { it.assetClassName == filters.selectedAssetClassFilter.name }
        }
        val displayedHoldings = when (filters.holdingSortOption) {
            HoldingSortOption.VALUE_DESC -> filteredByClass.sortedByDescending { it.marketValue }
            HoldingSortOption.GAIN_DESC -> filteredByClass.sortedByDescending { it.unrealizedGainPercent }
            HoldingSortOption.NAME_ASC -> filteredByClass.sortedBy { it.ticker }
        }

        val filteredSnapshots = filterSnapshots(db.snapshots, filters.selectedTimeframe)
        val (periodDelta, periodDeltaPct) = if (filteredSnapshots.size >= 2) {
            val first = filteredSnapshots.first().totalValue
            val last = filteredSnapshots.last().totalValue
            val delta = last - first
            val pct = if (first > 0.0) (delta / first) * 100.0 else 0.0
            delta to pct
        } else {
            totalGain to totalGainPct
        }

        return FinanceUiState(
            isReady = true,
            preferences = prefs,
            selectedMonth = filters.selectedMonth,
            selectedMonthLabel = filters.selectedMonth.formatLabel(),
            selectedCategoryFilter = filters.selectedCategoryFilter,
            expenseSearchQuery = filters.expenseSearchQuery,
            monthExpenses = monthExpenses,
            filteredExpenses = filteredExpenses,
            recentExpenses = db.expenses.take(5),
            totalMonthSpend = totalMonthSpend,
            totalMonthBudget = totalMonthBudget,
            categoryBreakdown = categoryBreakdown,
            dailySpendSeries = dailySeries,
            allHoldings = db.holdings,
            displayedHoldings = displayedHoldings,
            selectedAssetClassFilter = filters.selectedAssetClassFilter,
            holdingSortOption = filters.holdingSortOption,
            totalPortfolioValue = totalPortfolioValue,
            totalPortfolioCost = totalPortfolioCost,
            totalUnrealizedGain = totalGain,
            totalUnrealizedGainPercent = totalGainPct,
            assetAllocation = allocation,
            selectedTimeframe = filters.selectedTimeframe,
            chartSnapshots = filteredSnapshots,
            periodChangeAmount = periodDelta,
            periodChangePercent = periodDeltaPct
        )
    }

    private fun filterSnapshots(
        snapshots: List<PortfolioSnapshotEntity>,
        timeframe: ChartTimeframe
    ): List<PortfolioSnapshotEntity> {
        if (snapshots.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val cutoff = when (timeframe) {
            ChartTimeframe.WEEK_1 -> now - TimeUnit.DAYS.toMillis(7)
            ChartTimeframe.MONTH_1 -> now - TimeUnit.DAYS.toMillis(30)
            ChartTimeframe.MONTH_3 -> now - TimeUnit.DAYS.toMillis(90)
            ChartTimeframe.YTD -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                cal.timeInMillis
            }
            ChartTimeframe.ALL -> 0L
        }
        val matching = snapshots.filter { it.timestamp >= cutoff }
        return if (matching.size >= 2) matching else snapshots
    }

    fun selectPreviousMonth() {
        filterState.value = filterState.value.copy(selectedMonth = filterState.value.selectedMonth.previous())
    }

    fun selectNextMonth() {
        filterState.value = filterState.value.copy(selectedMonth = filterState.value.selectedMonth.next())
    }

    fun toggleCategoryFilter(category: ExpenseCategory?) {
        val current = filterState.value.selectedCategoryFilter
        filterState.value = filterState.value.copy(
            selectedCategoryFilter = if (current == category) null else category
        )
    }

    fun updateSearchQuery(query: String) {
        filterState.value = filterState.value.copy(expenseSearchQuery = query)
    }

    fun selectTimeframe(timeframe: ChartTimeframe) {
        filterState.value = filterState.value.copy(selectedTimeframe = timeframe)
    }

    fun selectHoldingSort(sortOption: HoldingSortOption) {
        filterState.value = filterState.value.copy(holdingSortOption = sortOption)
    }

    fun toggleAssetClassFilter(assetClass: AssetClass?) {
        val current = filterState.value.selectedAssetClassFilter
        filterState.value = filterState.value.copy(
            selectedAssetClassFilter = if (current == assetClass) null else assetClass
        )
    }

    fun saveExpense(
        id: Long = 0L,
        title: String,
        amount: Double,
        category: ExpenseCategory,
        timestamp: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveExpense(
                ExpenseEntity(
                    id = id,
                    title = title.trim(),
                    amount = amount,
                    categoryName = category.name,
                    timestamp = timestamp,
                    note = note.trim()
                )
            )
        }
    }

    fun restoreExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.saveExpense(expense.copy(id = 0L))
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
        }
    }

    fun setCategoryBudget(category: ExpenseCategory, limit: Double) {
        viewModelScope.launch {
            repository.setCategoryBudget(category, limit)
        }
    }

    fun saveHolding(
        id: Long = 0L,
        ticker: String,
        name: String,
        assetClass: AssetClass,
        quantity: Double,
        avgCostBasis: Double,
        currentPrice: Double
    ) {
        viewModelScope.launch {
            repository.saveHolding(
                HoldingEntity(
                    id = id,
                    ticker = ticker.trim().uppercase(Locale.US),
                    name = name.trim(),
                    assetClassName = assetClass.name,
                    quantity = quantity,
                    avgCostBasis = avgCostBasis,
                    currentPrice = currentPrice,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateHoldingPrice(holdingId: Long, newPrice: Double) {
        viewModelScope.launch {
            repository.updateHoldingPrice(holdingId, newPrice)
        }
    }

    fun updateMultiplePrices(priceMap: Map<Long, Double>) {
        viewModelScope.launch {
            repository.updateMultiplePrices(priceMap)
        }
    }

    fun deleteHolding(id: Long) {
        viewModelScope.launch {
            repository.deleteHolding(id)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            preferencesRepository.setCurrency(currency)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleData()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
        }
    }

    private data class DbPayload(
        val expenses: List<ExpenseEntity>,
        val budgets: List<CategoryBudgetEntity>,
        val holdings: List<HoldingEntity>,
        val snapshots: List<PortfolioSnapshotEntity>
    )

    companion object {
        fun formatShortDate(timestamp: Long): String {
            return SimpleDateFormat("MMM d", Locale.US).format(Date(timestamp))
        }

        fun formatFullDate(timestamp: Long): String {
            return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestamp))
        }
    }
}

class FinanceViewModelFactory(
    private val repository: FinanceRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            return FinanceViewModel(repository, preferencesRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
