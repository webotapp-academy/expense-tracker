package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Double,
    val categoryName: String,
    val timestamp: Long,
    val note: String = ""
)

@Entity(tableName = "category_budgets")
data class CategoryBudgetEntity(
    @PrimaryKey val categoryName: String,
    val monthlyLimit: Double
)

@Entity(tableName = "holdings")
data class HoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ticker: String,
    val name: String,
    val assetClassName: String,
    val quantity: Double,
    val avgCostBasis: Double,
    val currentPrice: Double,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val marketValue: Double get() = quantity * currentPrice
    val totalCost: Double get() = quantity * avgCostBasis
    val unrealizedGain: Double get() = marketValue - totalCost
    val unrealizedGainPercent: Double
        get() = if (totalCost > 0.0) (unrealizedGain / totalCost) * 100.0 else 0.0
}

@Entity(tableName = "portfolio_snapshots")
data class PortfolioSnapshotEntity(
    @PrimaryKey val dayKey: Long,
    val timestamp: Long,
    val totalValue: Double,
    val totalCostBasis: Double
)
