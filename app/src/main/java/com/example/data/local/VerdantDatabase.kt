package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        CategoryBudgetEntity::class,
        HoldingEntity::class,
        PortfolioSnapshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VerdantDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: VerdantDatabase? = null

        fun getInstance(context: Context): VerdantDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VerdantDatabase::class.java,
                    "verdant_finance.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
