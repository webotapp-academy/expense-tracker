package com.example.data.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

enum class ExpenseCategory(
    val displayName: String,
    val defaultMonthlyBudget: Double
) {
    HOUSING("Housing", 1600.0),
    FOOD("Food & Dining", 600.0),
    TRANSPORT("Transport", 250.0),
    UTILITIES("Utilities", 220.0),
    ENTERTAINMENT("Entertainment", 180.0),
    HEALTH("Health", 150.0),
    SHOPPING("Shopping", 250.0),
    OTHER("Other", 150.0);

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class AssetClass(val displayName: String) {
    STOCKS("Stocks"),
    ETFS("ETFs"),
    CRYPTO("Crypto"),
    BONDS("Bonds"),
    CASH("Cash");

    companion object {
        fun fromName(name: String): AssetClass =
            entries.firstOrNull { it.name == name } ?: STOCKS
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String,
    val fractionDigits: Int
) {
    USD("USD", "$", "US Dollar ($)", 2),
    EUR("EUR", "€", "Euro (€)", 2),
    GBP("GBP", "£", "British Pound (£)", 2),
    JPY("JPY", "¥", "Japanese Yen (¥)", 0),
    INR("INR", "₹", "Indian Rupee (₹)", 2),
    CAD("CAD", "C$", "Canadian Dollar (C$)", 2),
    AUD("AUD", "A$", "Australian Dollar (A$)", 2);

    companion object {
        fun fromCode(code: String?): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: USD
    }
}

enum class ChartTimeframe(val label: String, val daysBack: Int?) {
    WEEK_1("1W", 7),
    MONTH_1("1M", 30),
    MONTH_3("3M", 90),
    YTD("YTD", null),
    ALL("ALL", null)
}

enum class HoldingSortOption(val label: String) {
    VALUE_DESC("Highest Value"),
    GAIN_DESC("Top Gainers"),
    NAME_ASC("Ticker A-Z")
}

object Formatters {
    fun formatMoney(amount: Double, currency: CurrencyOption, compact: Boolean = false): String {
        val sign = if (amount < 0) "-" else ""
        val absVal = abs(amount)
        if (compact && absVal >= 1_000_000) {
            return String.format(Locale.US, "%s%s%.1fM", sign, currency.symbol, absVal / 1_000_000.0)
        }
        if (compact && absVal >= 10_000) {
            return String.format(Locale.US, "%s%s%.1fk", sign, currency.symbol, absVal / 1_000.0)
        }
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = currency.fractionDigits
            maximumFractionDigits = currency.fractionDigits
        }
        return "$sign${currency.symbol}${nf.format(absVal)}"
    }

    fun formatSignedMoney(amount: Double, currency: CurrencyOption): String {
        val prefix = if (amount > 0) "+" else if (amount < 0) "-" else ""
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = currency.fractionDigits
            maximumFractionDigits = currency.fractionDigits
        }
        return "$prefix${currency.symbol}${nf.format(abs(amount))}"
    }

    fun formatPercent(pct: Double, includePlus: Boolean = true): String {
        val prefix = when {
            pct > 0.005 && includePlus -> "+"
            pct < -0.005 -> "-"
            else -> ""
        }
        return String.format(Locale.US, "%s%.2f%%", prefix, abs(pct))
    }

    fun formatQuantity(qty: Double): String {
        return if (qty % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", qty)
        } else if (qty < 1.0) {
            String.format(Locale.US, "%.4f", qty).trimEnd('0').trimEnd('.')
        } else {
            String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
        }
    }
}
