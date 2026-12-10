package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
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

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.large
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), content = content)
        }
    }
}

fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.HOUSING -> Icons.Outlined.Home
    ExpenseCategory.FOOD -> Icons.Outlined.Restaurant
    ExpenseCategory.TRANSPORT -> Icons.Outlined.DirectionsCar
    ExpenseCategory.UTILITIES -> Icons.Outlined.Bolt
    ExpenseCategory.ENTERTAINMENT -> Icons.Outlined.TheaterComedy
    ExpenseCategory.HEALTH -> Icons.Outlined.FavoriteBorder
    ExpenseCategory.SHOPPING -> Icons.Outlined.ShoppingBag
    ExpenseCategory.OTHER -> Icons.Outlined.MoreHoriz
}

@Composable
fun categoryColor(category: ExpenseCategory): Color {
    val palette = LocalFinanceColors.current.chartPalette
    return palette[category.ordinal % palette.size]
}

@Composable
fun assetClassColor(assetClass: AssetClass): Color {
    val palette = LocalFinanceColors.current.chartPalette
    return palette[assetClass.ordinal % palette.size]
}

@Composable
fun GainLossPill(
    amount: Double,
    percent: Double,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val isPositive = amount >= 0.0
    val fg = if (isPositive) financeColors.gain else financeColors.loss
    val bg = if (isPositive) financeColors.gainContainer else financeColors.lossContainer

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = "${Formatters.formatSignedMoney(amount, currency)} (${Formatters.formatPercent(percent)})",
            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyLedgerHeroCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    EditorialCard(modifier = modifier.testTag("empty_state_card")) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_ledger_1796904607196),
            contentDescription = stringResource(R.string.cd_empty_illustration),
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(MaterialTheme.shapes.medium),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onPrimaryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("empty_primary_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(text = primaryLabel, style = MaterialTheme.typography.labelLarge)
        }
        if (secondaryLabel != null && onSecondaryClick != null) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSecondaryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_secondary_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(text = secondaryLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun CategoryBudgetRow(
    summary: CategorySpendSummary,
    currency: CurrencyOption,
    onEditBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val catColor = categoryColor(summary.category)
    val barColor = when {
        summary.isOverBudget -> financeColors.loss
        summary.isWarning -> financeColors.warning
        else -> catColor
    }
    val progress = summary.utilizationRatio.coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onEditBudget)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("budget_row_${summary.category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(summary.category),
                    contentDescription = summary.category.displayName,
                    tint = catColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary.category.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${Formatters.formatMoney(summary.spent, currency)} / ${
                            Formatters.formatMoney(summary.budgetLimit, currency)
                        }",
                        style = TabularSmallStyle,
                        color = if (summary.isOverBudget) financeColors.loss else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }
        if (summary.isOverBudget || summary.isWarning) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (summary.isOverBudget) {
                    "Over budget by ${Formatters.formatMoney(summary.spent - summary.budgetLimit, currency)}"
                } else {
                    "${(summary.utilizationRatio * 100).toInt()}% of monthly limit used"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (summary.isOverBudget) financeColors.loss else financeColors.warning,
                modifier = Modifier.padding(start = 48.dp)
            )
        }
    }
}

@Composable
fun ExpenseTransactionRow(
    expense: ExpenseEntity,
    currency: CurrencyOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = ExpenseCategory.fromName(expense.categoryName)
    val catColor = categoryColor(category)
    val financeColors = LocalFinanceColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("expense_row_${expense.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(catColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.displayName,
                tint = catColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                append(category.displayName)
                append(" • ")
                append(FinanceViewModel.formatShortDate(expense.timestamp))
                if (expense.note.isNotBlank()) {
                    append(" • ")
                    append(expense.note)
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "-${Formatters.formatMoney(expense.amount, currency)}",
            style = TabularAmountStyle,
            color = financeColors.loss
        )
    }
}

@Composable
fun HoldingItemCard(
    holding: HoldingEntity,
    currency: CurrencyOption,
    onClick: () -> Unit,
    onQuickUpdatePrice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assetClass = AssetClass.fromName(holding.assetClassName)
    val badgeColor = assetClassColor(assetClass)
    val financeColors = LocalFinanceColors.current
    val isGain = holding.unrealizedGain >= 0.0
    val gainColor = if (isGain) financeColors.gain else financeColors.loss

    EditorialCard(
        modifier = modifier.testTag("holding_card_${holding.ticker.lowercase()}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeColor.copy(alpha = 0.15f)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 54.dp, height = 42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = holding.ticker.take(5),
                        style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = holding.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${assetClass.displayName} • ${Formatters.formatQuantity(holding.quantity)} @ ${
                        Formatters.formatMoney(holding.currentPrice, currency)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatMoney(holding.marketValue, currency),
                    style = TabularAmountStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${Formatters.formatSignedMoney(holding.unrealizedGain, currency)} (${
                        Formatters.formatPercent(holding.unrealizedGainPercent)
                    })",
                    style = TabularSmallStyle,
                    color = gainColor
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Avg Cost ${Formatters.formatMoney(holding.avgCostBasis, currency)}",
                style = TabularSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                onClick = onQuickUpdatePrice,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.testTag("quick_price_btn_${holding.ticker.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = stringResource(R.string.cd_update_price),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Update Price",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
