package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExpenseEntity
import com.example.data.local.HoldingEntity
import com.example.data.local.VerdantDatabase
import com.example.data.model.AssetClass
import com.example.data.model.ExpenseCategory
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: VerdantDatabase
    private lateinit var repository: FinanceRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VerdantDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FinanceRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_isVerdant() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Verdant", appName)
    }

    @Test
    fun saveExpenseAndBudget_updatesFlows() = runTest {
        repository.saveExpense(
            ExpenseEntity(
                title = "Market Run",
                amount = 84.50,
                categoryName = ExpenseCategory.FOOD.name,
                timestamp = System.currentTimeMillis()
            )
        )
        repository.setCategoryBudget(ExpenseCategory.FOOD, 500.0)

        val expenses = repository.expenses.first()
        val budgets = repository.categoryBudgets.first()

        assertEquals(1, expenses.size)
        assertEquals("Market Run", expenses.first().title)
        assertEquals(500.0, budgets.first { it.categoryName == ExpenseCategory.FOOD.name }.monthlyLimit, 0.01)
    }

    @Test
    fun saveHoldingAndUpdatePrice_recordsSnapshot() = runTest {
        repository.saveHolding(
            HoldingEntity(
                ticker = "VTI",
                name = "Total Stock ETF",
                assetClassName = AssetClass.ETFS.name,
                quantity = 10.0,
                avgCostBasis = 200.0,
                currentPrice = 220.0
            )
        )

        val holdings = repository.holdings.first()
        assertEquals(1, holdings.size)
        val holdingId = holdings.first().id

        repository.updateHoldingPrice(holdingId, 250.0)

        val updatedHoldings = repository.holdings.first()
        val snapshots = repository.portfolioSnapshots.first()

        assertEquals(2500.0, updatedHoldings.first().marketValue, 0.01)
        assertEquals(1, snapshots.size)
        assertEquals(2500.0, snapshots.first().totalValue, 0.01)
        assertTrue(updatedHoldings.first().unrealizedGain > 0.0)
    }
}
