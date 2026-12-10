package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CategoryBudgetEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FinanceDao
import com.example.data.local.HoldingEntity
import com.example.data.local.PortfolioSnapshotEntity
import com.example.data.local.VerdantDatabase
import com.example.data.model.AssetClass
import com.example.data.model.ExpenseCategory
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.concurrent.TimeUnit

class FinanceRepository(
    private val database: VerdantDatabase,
    private val dao: FinanceDao = database.financeDao()
) {
    val expenses: Flow<List<ExpenseEntity>> = dao.observeAllExpenses()
    val categoryBudgets: Flow<List<CategoryBudgetEntity>> = dao.observeCategoryBudgets()
    val holdings: Flow<List<HoldingEntity>> = dao.observeAllHoldings()
    val portfolioSnapshots: Flow<List<PortfolioSnapshotEntity>> = dao.observePortfolioSnapshots()

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return if (expense.id == 0L) {
            dao.insertExpense(expense)
        } else {
            dao.updateExpense(expense)
            expense.id
        }
    }

    suspend fun deleteExpense(id: Long) {
        dao.deleteExpenseById(id)
    }

    suspend fun setCategoryBudget(category: ExpenseCategory, monthlyLimit: Double) {
        dao.upsertCategoryBudget(
            CategoryBudgetEntity(
                categoryName = category.name,
                monthlyLimit = monthlyLimit.coerceAtLeast(0.0)
            )
        )
    }

    suspend fun saveHolding(holding: HoldingEntity) {
        database.withTransaction {
            if (holding.id == 0L) {
                dao.insertHolding(holding)
            } else {
                dao.updateHolding(holding)
            }
            recordTodaySnapshotInternal()
        }
    }

    suspend fun updateHoldingPrice(holdingId: Long, newPrice: Double) {
        database.withTransaction {
            dao.updateHoldingPrice(
                id = holdingId,
                newPrice = newPrice.coerceAtLeast(0.0),
                updatedAt = System.currentTimeMillis()
            )
            recordTodaySnapshotInternal()
        }
    }

    suspend fun updateMultiplePrices(priceMap: Map<Long, Double>) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            priceMap.forEach { (id, price) ->
                dao.updateHoldingPrice(id = id, newPrice = price.coerceAtLeast(0.0), updatedAt = now)
            }
            recordTodaySnapshotInternal()
        }
    }

    suspend fun deleteHolding(id: Long) {
        database.withTransaction {
            dao.deleteHoldingById(id)
            recordTodaySnapshotInternal()
        }
    }

    private suspend fun recordTodaySnapshotInternal() {
        val currentHoldings = dao.getAllHoldingsOnce()
        val totalValue = currentHoldings.sumOf { it.marketValue }
        val totalCost = currentHoldings.sumOf { it.totalCost }
        val now = System.currentTimeMillis()
        val dayKey = epochDayForMillis(now)
        dao.upsertSnapshot(
            PortfolioSnapshotEntity(
                dayKey = dayKey,
                timestamp = now,
                totalValue = totalValue,
                totalCostBasis = totalCost
            )
        )
    }

    suspend fun clearAllData() {
        database.withTransaction {
            dao.clearExpenses()
            dao.clearCategoryBudgets()
            dao.clearHoldings()
            dao.clearSnapshots()
        }
    }

    suspend fun loadSampleData() {
        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)

        val cal = Calendar.getInstance()
        fun daysAgo(days: Int, hour: Int = 12): Long {
            val c = cal.clone() as Calendar
            c.timeInMillis = now - days * dayMs
            c.set(Calendar.HOUR_OF_DAY, hour)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            return c.timeInMillis
        }

        val sampleBudgets = ExpenseCategory.entries.map {
            CategoryBudgetEntity(it.name, it.defaultMonthlyBudget)
        }

        val sampleExpenses = listOf(
            ExpenseEntity(title = "City Loft Rent", amount = 1480.0, categoryName = ExpenseCategory.HOUSING.name, timestamp = daysAgo(8), note = "Monthly lease"),
            ExpenseEntity(title = "Green Valley Market", amount = 124.50, categoryName = ExpenseCategory.FOOD.name, timestamp = daysAgo(1), note = "Weekly groceries"),
            ExpenseEntity(title = "Bistro Marlowe", amount = 68.40, categoryName = ExpenseCategory.FOOD.name, timestamp = daysAgo(3), note = "Dinner with friends"),
            ExpenseEntity(title = "Roastery Coffee", amount = 16.80, categoryName = ExpenseCategory.FOOD.name, timestamp = daysAgo(0), note = "Beans & espresso"),
            ExpenseEntity(title = "Metro Transit Pass", amount = 78.00, categoryName = ExpenseCategory.TRANSPORT.name, timestamp = daysAgo(6), note = "Monthly pass"),
            ExpenseEntity(title = "City Electric & Fiber", amount = 142.30, categoryName = ExpenseCategory.UTILITIES.name, timestamp = daysAgo(5), note = "Auto-pay"),
            ExpenseEntity(title = "Art House Cinema", amount = 34.00, categoryName = ExpenseCategory.ENTERTAINMENT.name, timestamp = daysAgo(2), note = "Evening screening"),
            ExpenseEntity(title = "Wellness Pharmacy", amount = 46.20, categoryName = ExpenseCategory.HEALTH.name, timestamp = daysAgo(4), note = "Vitamins"),
            ExpenseEntity(title = "Linen Studio", amount = 112.00, categoryName = ExpenseCategory.SHOPPING.name, timestamp = daysAgo(7), note = "Home textiles"),
            ExpenseEntity(title = "Last Month Market", amount = 290.00, categoryName = ExpenseCategory.FOOD.name, timestamp = daysAgo(32), note = "Prior month groceries"),
            ExpenseEntity(title = "Last Month Rent", amount = 1480.00, categoryName = ExpenseCategory.HOUSING.name, timestamp = daysAgo(38), note = "Prior month lease")
        )

        val sampleHoldings = listOf(
            HoldingEntity(ticker = "VTI", name = "Vanguard Total Stock ETF", assetClassName = AssetClass.ETFS.name, quantity = 42.0, avgCostBasis = 248.50, currentPrice = 289.40, updatedAt = now),
            HoldingEntity(ticker = "AAPL", name = "Apple Inc.", assetClassName = AssetClass.STOCKS.name, quantity = 26.0, avgCostBasis = 184.00, currentPrice = 232.15, updatedAt = now),
            HoldingEntity(ticker = "MSFT", name = "Microsoft Corp.", assetClassName = AssetClass.STOCKS.name, quantity = 14.0, avgCostBasis = 372.00, currentPrice = 428.80, updatedAt = now),
            HoldingEntity(ticker = "BTC", name = "Bitcoin", assetClassName = AssetClass.CRYPTO.name, quantity = 0.085, avgCostBasis = 64500.0, currentPrice = 94200.0, updatedAt = now),
            HoldingEntity(ticker = "BND", name = "Total Bond Market ETF", assetClassName = AssetClass.BONDS.name, quantity = 55.0, avgCostBasis = 71.80, currentPrice = 73.10, updatedAt = now),
            HoldingEntity(ticker = "HYSA", name = "Treasury Money Reserve", assetClassName = AssetClass.CASH.name, quantity = 4500.0, avgCostBasis = 1.0, currentPrice = 1.0, updatedAt = now)
        )

        val currentTotalVal = sampleHoldings.sumOf { it.marketValue }
        val currentTotalCost = sampleHoldings.sumOf { it.totalCost }
        val curveMultipliers = listOf(
            0.865, 0.872, 0.869, 0.881, 0.888, 0.884, 0.896, 0.905,
            0.901, 0.914, 0.922, 0.919, 0.931, 0.938, 0.945, 0.941,
            0.954, 0.962, 0.959, 0.971, 0.978, 0.985, 0.991, 1.000
        )
        val sampleSnapshots = curveMultipliers.mapIndexed { index, factor ->
            val daysOffset = curveMultipliers.size - 1 - index
            val ts = daysAgo(daysOffset, hour = 16)
            PortfolioSnapshotEntity(
                dayKey = epochDayForMillis(ts),
                timestamp = ts,
                totalValue = currentTotalVal * factor,
                totalCostBasis = currentTotalCost * (0.94 + 0.06 * (index.toDouble() / (curveMultipliers.size - 1)))
            )
        }

        database.withTransaction {
            dao.clearExpenses()
            dao.clearCategoryBudgets()
            dao.clearHoldings()
            dao.clearSnapshots()
            dao.upsertCategoryBudgets(sampleBudgets)
            dao.insertExpenses(sampleExpenses)
            dao.insertHoldings(sampleHoldings)
            dao.upsertSnapshots(sampleSnapshots)
        }
    }

    companion object {
        fun epochDayForMillis(millis: Long): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = millis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)
        }
    }
}
