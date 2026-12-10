package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.HoldingEntity
import com.example.data.model.AssetClass
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.Formatters
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.ui.viewmodel.CategorySpendSummary
import com.example.ui.viewmodel.FinanceViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditorSheet(
    existingExpense: ExpenseEntity?,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, amount: Double, category: ExpenseCategory, timestamp: Long, note: String) -> Unit,
    onDelete: ((ExpenseEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existingExpense?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            existingExpense?.amount?.let {
                if (currency.fractionDigits == 0) it.toLong().toString()
                else String.format(Locale.US, "%.2f", it)
            } ?: ""
        )
    }
    var selectedCategory by remember {
        mutableStateOf(
            existingExpense?.let { ExpenseCategory.fromName(it.categoryName) } ?: ExpenseCategory.FOOD
        )
    }
    var timestamp by remember { mutableLongStateOf(existingExpense?.timestamp ?: System.currentTimeMillis()) }
    var note by remember { mutableStateOf(existingExpense?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull()
    val isValid = title.trim().isNotEmpty() && parsedAmount != null && parsedAmount > 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = if (existingExpense == null) "Log Expense" else "Edit Expense",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Merchant or Description") },
                placeholder = { Text("e.g., Green Valley Market") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountText = input
                        }
                    },
                    label = { Text("Amount (${currency.symbol})") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_amount_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("expense_date_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Pick date",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(FinanceViewModel.formatShortDate(timestamp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayName) },
                        modifier = Modifier.testTag("expense_cat_chip_${cat.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_note_input")
            )

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingExpense != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(existingExpense) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("delete_expense_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = LocalFinanceColors.current.loss
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete expense",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        if (isValid && parsedAmount != null) {
                            onSave(
                                existingExpense?.id ?: 0L,
                                title,
                                parsedAmount,
                                selectedCategory,
                                timestamp,
                                note
                            )
                        }
                    },
                    enabled = isValid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_expense_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (existingExpense == null) "Save Expense" else "Update Expense")
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = it }
                    showDatePicker = false
                }) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun CategoryBudgetDialog(
    summary: CategorySpendSummary,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (ExpenseCategory, Double) -> Unit
) {
    var limitText by remember {
        mutableStateOf(
            if (currency.fractionDigits == 0) summary.budgetLimit.toLong().toString()
            else String.format(Locale.US, "%.0f", summary.budgetLimit)
        )
    }
    val parsedLimit = limitText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${summary.category.displayName} Budget",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column {
                Text(
                    text = "Set your monthly spending limit for ${summary.category.displayName}. Currently spent: ${
                        Formatters.formatMoney(summary.spent, currency)
                    }.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            limitText = input
                        }
                    },
                    label = { Text("Monthly Limit (${currency.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_limit_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedLimit != null && parsedLimit >= 0.0) {
                        onSave(summary.category, parsedLimit)
                    }
                },
                enabled = parsedLimit != null && parsedLimit >= 0.0,
                modifier = Modifier.testTag("save_budget_button")
            ) {
                Text("Save Limit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HoldingEditorSheet(
    existingHolding: HoldingEntity?,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        ticker: String,
        name: String,
        assetClass: AssetClass,
        quantity: Double,
        avgCostBasis: Double,
        currentPrice: Double
    ) -> Unit,
    onDelete: ((HoldingEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ticker by remember { mutableStateOf(existingHolding?.ticker ?: "") }
    var name by remember { mutableStateOf(existingHolding?.name ?: "") }
    var assetClass by remember {
        mutableStateOf(
            existingHolding?.let { AssetClass.fromName(it.assetClassName) } ?: AssetClass.STOCKS
        )
    }
    var qtyText by remember {
        mutableStateOf(existingHolding?.quantity?.let { Formatters.formatQuantity(it) } ?: "")
    }
    var costText by remember {
        mutableStateOf(existingHolding?.avgCostBasis?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var priceText by remember {
        mutableStateOf(existingHolding?.currentPrice?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }

    val qty = qtyText.toDoubleOrNull()
    val cost = costText.toDoubleOrNull()
    val price = priceText.toDoubleOrNull()
    val isValid = ticker.trim().isNotEmpty() &&
        name.trim().isNotEmpty() &&
        qty != null && qty > 0.0 &&
        cost != null && cost >= 0.0 &&
        price != null && price >= 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = if (existingHolding == null) "Add Holding" else "Edit Holding",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ticker,
                    onValueChange = { ticker = it.take(8).uppercase(Locale.US) },
                    label = { Text("Ticker") },
                    placeholder = { Text("VTI") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(0.36f)
                        .testTag("holding_ticker_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Asset Name") },
                    placeholder = { Text("Total Stock ETF") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .weight(0.64f)
                        .testTag("holding_name_input")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Asset Class",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssetClass.entries.forEach { ac ->
                    FilterChip(
                        selected = assetClass == ac,
                        onClick = { assetClass = ac },
                        label = { Text(ac.displayName) },
                        modifier = Modifier.testTag("holding_class_${ac.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = qtyText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,6}$"))) {
                        qtyText = input
                    }
                },
                label = { Text("Shares / Units") },
                placeholder = { Text("10") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("holding_qty_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,4}$"))) {
                            costText = input
                        }
                    },
                    label = { Text("Avg Cost (${currency.symbol})") },
                    placeholder = { Text("100.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("holding_cost_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,4}$"))) {
                            priceText = input
                        }
                    },
                    label = { Text("Current Price (${currency.symbol})") },
                    placeholder = { Text("115.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("holding_price_input")
                )
            }

            if (qty != null && cost != null && price != null) {
                Spacer(modifier = Modifier.height(12.dp))
                val previewVal = qty * price
                val previewGain = previewVal - (qty * cost)
                val previewPct = if (qty * cost > 0.0) (previewGain / (qty * cost)) * 100.0 else 0.0
                val financeColors = LocalFinanceColors.current
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Position Value",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatMoney(previewVal, currency),
                                style = TabularAmountStyle
                            )
                        }
                        Text(
                            text = "${Formatters.formatSignedMoney(previewGain, currency)} (${
                                Formatters.formatPercent(previewPct)
                            })",
                            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = if (previewGain >= 0) financeColors.gain else financeColors.loss
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingHolding != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(existingHolding) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("delete_holding_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = LocalFinanceColors.current.loss
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete holding",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        if (isValid && qty != null && cost != null && price != null) {
                            onSave(
                                existingHolding?.id ?: 0L,
                                ticker,
                                name,
                                assetClass,
                                qty,
                                cost,
                                price
                            )
                        }
                    },
                    enabled = isValid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_holding_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (existingHolding == null) "Save Holding" else "Update Holding")
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSinglePriceSheet(
    holding: HoldingEntity,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSavePrice: (Long, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var priceText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", holding.currentPrice))
    }
    val parsedPrice = priceText.toDoubleOrNull()
    val financeColors = LocalFinanceColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = "Update ${holding.ticker} Price",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${holding.name} • ${Formatters.formatQuantity(holding.quantity)} units",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = priceText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,4}$"))) {
                        priceText = input
                    }
                },
                label = { Text("New Price per Unit (${currency.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_single_price_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-0.05, -0.01, 0.01, 0.05).forEach { pctDelta ->
                    val label = if (pctDelta > 0) "+${(pctDelta * 100).toInt()}%" else "${(pctDelta * 100).toInt()}%"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable {
                                val base = parsedPrice ?: holding.currentPrice
                                val updated = (base * (1.0 + pctDelta)).coerceAtLeast(0.0)
                                priceText = String.format(Locale.US, "%.2f", updated)
                            }
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = if (pctDelta > 0) financeColors.gain else financeColors.loss
                            )
                        }
                    }
                }
            }

            if (parsedPrice != null) {
                Spacer(modifier = Modifier.height(12.dp))
                val newValue = holding.quantity * parsedPrice
                val newGain = newValue - holding.totalCost
                val newGainPct = if (holding.totalCost > 0.0) (newGain / holding.totalCost) * 100.0 else 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "New Value: ${Formatters.formatMoney(newValue, currency)}",
                        style = TabularAmountStyle
                    )
                    Text(
                        text = Formatters.formatPercent(newGainPct),
                        style = TabularAmountStyle,
                        color = if (newGain >= 0) financeColors.gain else financeColors.loss
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    if (parsedPrice != null && parsedPrice >= 0.0) {
                        onSavePrice(holding.id, parsedPrice)
                    }
                },
                enabled = parsedPrice != null && parsedPrice >= 0.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_quick_single_price_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Save & Record Snapshot")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchPriceUpdateSheet(
    holdings: List<HoldingEntity>,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSaveAll: (Map<Long, Double>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val priceInputs = remember(holdings) {
        mutableStateMapOf<Long, String>().apply {
            holdings.forEach { put(it.id, String.format(Locale.US, "%.2f", it.currentPrice)) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = "Quick Update All Prices",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Update market prices below to recalculate portfolio value and record today's valuation snapshot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            holdings.forEach { holding ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = holding.ticker,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${Formatters.formatQuantity(holding.quantity)} units",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = priceInputs[holding.id] ?: "",
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,4}$"))) {
                                priceInputs[holding.id] = input
                            }
                        },
                        label = { Text("Price (${currency.symbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .width(150.dp)
                            .testTag("batch_price_input_${holding.ticker.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    val parsed = holdings.mapNotNull { h ->
                        val p = priceInputs[h.id]?.toDoubleOrNull()
                        if (p != null && p >= 0.0) h.id to p else null
                    }.toMap()
                    onSaveAll(parsed)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_batch_prices_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Update All & Save Snapshot")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
