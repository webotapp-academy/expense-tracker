package com.example

import com.example.data.local.HoldingEntity
import com.example.data.model.AssetClass
import com.example.data.model.CurrencyOption
import com.example.data.model.Formatters
import com.example.ui.viewmodel.YearMonthKey
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatMoney_respectsCurrencyAndDecimals() {
        assertEquals("$1,250.50", Formatters.formatMoney(1250.5, CurrencyOption.USD))
        assertEquals("¥12,500", Formatters.formatMoney(12500.0, CurrencyOption.JPY))
        assertEquals("+€42.10", Formatters.formatSignedMoney(42.1, CurrencyOption.EUR))
    }

    @Test
    fun holdingEntity_computesGainAndPercent() {
        val holding = HoldingEntity(
            ticker = "AAPL",
            name = "Apple Inc.",
            assetClassName = AssetClass.STOCKS.name,
            quantity = 10.0,
            avgCostBasis = 150.0,
            currentPrice = 180.0
        )
        assertEquals(1800.0, holding.marketValue, 0.001)
        assertEquals(1500.0, holding.totalCost, 0.001)
        assertEquals(300.0, holding.unrealizedGain, 0.001)
        assertEquals(20.0, holding.unrealizedGainPercent, 0.001)
    }

    @Test
    fun yearMonthKey_transitionsAcrossYearBoundary() {
        val jan = YearMonthKey(2026, 0)
        assertEquals(YearMonthKey(2025, 11), jan.previous())
        assertEquals(YearMonthKey(2026, 0), jan.previous().next())
    }
}
