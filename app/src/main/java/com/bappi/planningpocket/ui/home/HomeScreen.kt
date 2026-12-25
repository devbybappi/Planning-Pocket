package com.bappi.planningpocket.ui.home

import com.bappi.planningpocket.ui.theme.animatedProgress
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.R
import androidx.compose.material3.IconButton
import com.bappi.planningpocket.ui.settings.ProfileDialog
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.local.entity.TransactionWithCategory
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme
import com.bappi.planningpocket.ui.transaction.CurrencyMenu
import com.bappi.planningpocket.ui.transaction.categoryName
import java.text.NumberFormat
import java.util.Calendar
import java.math.BigDecimal

@Composable
internal fun HomeScreen(onHistoryClick: () -> Unit, onTransactionClick: (String) -> Unit, viewModel: HomeViewModel = viewModel()) {
    val currency by viewModel.currency.collectAsState()
    val summary by viewModel.summary.collectAsState()
    val recent by viewModel.recent.collectAsState()
    val matchingSummary = summary?.takeIf { it.balance.currencyCode == currency }
    val profile by viewModel.profile.collectAsState()
    val name = profile.name
    var editProfile by rememberSaveable { mutableStateOf(false) }
    if (editProfile) ProfileDialog(onDismiss = { editProfile = false })
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshMonth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var budgetDialogOpen by rememberSaveable { mutableStateOf(false) }
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> R.string.home_good_morning
        in 12..17 -> R.string.home_good_afternoon
        else -> R.string.home_good_evening
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 20.dp, bottom = 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (name.isBlank()) stringResource(R.string.nav_home)
                            else stringResource(greeting, name),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = stringResource(R.string.home_overview),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { editProfile = true }) {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = stringResource(R.string.profile_edit),
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item {
            if (matchingSummary == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                BalanceCard(
                    matchingSummary,
                    onCurrencyChange = viewModel::selectCurrency,
                    onEditBudget = { budgetDialogOpen = true },
                )
            }
        }
        if (matchingSummary != null) {
            item { SpendingCard(matchingSummary.spending) }
        }
        item { RecentTransactionsCard(recent, onTransactionClick, onHistoryClick) }
    }
    if (viewModel.budgetSaveError) {
        AlertDialog(
            onDismissRequest = viewModel::clearBudgetError,
            title = { Text(stringResource(R.string.budget_save_error)) },
            confirmButton = { TextButton(onClick = viewModel::clearBudgetError) { Text(stringResource(R.string.transaction_cancel)) } },
        )
    }
    if (budgetDialogOpen && matchingSummary != null) {
        BudgetDialog(
            currency = currency,
            currentAmount = matchingSummary.monthlyBudget,
            onDismiss = { budgetDialogOpen = false },
            onSave = { amount ->
                viewModel.saveMonthlyBudget(currency, amount)
                budgetDialogOpen = false
            },
        )
    }
}

@Composable
private fun BalanceCard(
    home: HomeSummary,
    onCurrencyChange: (String) -> Unit,
    onEditBudget: () -> Unit,
) {
    val summary = home.balance
    DashboardCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.home_total_balance),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            CurrencyMenu(code = summary.currencyCode, onChange = onCurrencyChange)
        }
        Text(
            text = displayMoney(summary.balanceMinor, summary.currencyCode),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        if (summary.reservedMinor > 0) {
            Text(stringResource(R.string.goal_reserved_total, displayMoney(summary.reservedMinor, summary.currencyCode)),
                style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryTile(
                label = stringResource(R.string.home_income),
                amount = displayMoney(summary.incomeMinor, summary.currencyCode),
                labelColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
            SummaryTile(
                label = stringResource(R.string.home_expenses),
                amount = displayMoney(summary.expenseMinor, summary.currencyCode),
                labelColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_monthly_budget), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onEditBudget) { Text(stringResource(if (home.monthlyBudget == null) R.string.budget_set else R.string.budget_edit)) }
        }
        val budget = home.monthlyBudget
        if (budget == null) {
            Text(stringResource(R.string.home_budget_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } else {
            val progress = home.monthlyExpense.toFloat() / budget.toFloat()
            Text(
                stringResource(
                    R.string.budget_used,
                    NumberFormat.getPercentInstance(LocalConfiguration.current.locales[0]).format(progress),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End),
            )
            val progressState = animatedProgress(progress)
            LinearProgressIndicator(
                progress = { progressState.value },
                modifier = Modifier.fillMaxWidth(),
                color = if (progress > 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.budget_spent, displayMoney(home.monthlyExpense, summary.currencyCode), displayMoney(budget, summary.currencyCode)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun BudgetDialog(currency: String, currentAmount: Long?, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var amount by rememberSaveable(currency) {
        mutableStateOf(currentAmount?.let { BigDecimal.valueOf(it, Money.fractionDigits(currency)).toPlainString() }.orEmpty())
    }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val parsed = Money.parseToMinor(amount, currency)
    val valid = parsed != null && parsed > 0 && parsed <= com.bappi.planningpocket.domain.transaction.TransactionValidator.MAX_AMOUNT_MINOR
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_monthly_budget)) },
        text = {
            OutlinedTextField(
                value = amount, onValueChange = { amount = it },
                label = { Text(stringResource(R.string.budget_amount, currency)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, isError = submitted && !valid,
                supportingText = if (submitted && !valid) ({ Text(stringResource(R.string.transaction_error_amount)) }) else null,
            )
        },
        confirmButton = { TextButton(onClick = { submitted = true; if (valid) onSave(checkNotNull(parsed)) }) { Text(stringResource(R.string.budget_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.transaction_cancel)) } },
    )
}

@Composable
private fun SummaryTile(label: String, amount: String, labelColor: Color, modifier: Modifier) {
    Column(
        modifier.background(
            MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
        ).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = labelColor, style = MaterialTheme.typography.labelLarge)
        Text(amount, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SpendingCard(spending: List<SpendingSlice>) {
    DashboardCard {
        Text(stringResource(R.string.home_spending_breakdown), style = MaterialTheme.typography.titleMedium)
        if (spending.isEmpty()) {
            Text(
                stringResource(R.string.home_spending_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            // Money stays in minor units. Fractions are only used to draw the chart and label its slices.
            val total = spending.sumOf { it.amountMinor }
            val shares = spending.map { it.amountMinor.toFloat() / total.toFloat() }
            val colors = PlanningPocketTheme.extendedColors.chartPalette
            val percent = NumberFormat.getPercentInstance(LocalConfiguration.current.locales[0])
            Canvas(Modifier.align(Alignment.CenterHorizontally).padding(12.dp).size(108.dp)) {
                var start = -90f
                shares.forEachIndexed { index, fraction ->
                    val sweep = fraction * 360f
                    drawArc(
                        color = colors[index],
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(20.dp.toPx()),
                    )
                    start += sweep
                }
            }
            spending.forEachIndexed { index, slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(10.dp).background(colors[index], CircleShape))
                    Text(
                        text = slice.category?.let { categoryName(it) } ?: stringResource(R.string.category_other),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(percent.format(shares[index]), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsCard(recent: List<TransactionWithCategory>?, onTransactionClick: (String) -> Unit, onHistoryClick: () -> Unit) {
    DashboardCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_recent_transactions), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onHistoryClick) { Text(stringResource(R.string.history_see_all)) }
        }
        when {
            recent == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            recent.isEmpty() -> Text(
                text = stringResource(R.string.home_recent_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> recent.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RecentTransactionRow(item, onTransactionClick)
            }
        }
    }
}

@Composable
private fun RecentTransactionRow(item: TransactionWithCategory, onTransactionClick: (String) -> Unit) {
    val transaction = item.transaction
    val category = categoryName(item.category)
    val isIncome = transaction.type == TransactionType.INCOME
    val date = DateUtils.formatDateTime(
        LocalContext.current,
        transaction.transactionDate,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_TIME,
    )
    val amount = displayMoney(
        if (isIncome) transaction.amountMinor else -transaction.amountMinor,
        transaction.currencyCode,
    )
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onTransactionClick(transaction.id) }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconColor = if (isIncome) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier.size(48.dp).background(iconColor.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when (item.category.iconKey) {
                "restaurant" -> Icon(painterResource(R.drawable.ic_category_food), null, tint = iconColor)
                "commute" -> Icon(painterResource(R.drawable.ic_category_transport), null, tint = iconColor)
                "work", "storefront" -> Icon(painterResource(R.drawable.ic_category_income), null, tint = iconColor)
                else -> {
                    val icon = when (item.category.iconKey) {
                        "computer" -> Icons.Outlined.Build
                        "school" -> Icons.Outlined.Create
                        "subscriptions" -> Icons.Outlined.DateRange
                        "bolt" -> Icons.Outlined.Email
                        "health_and_safety", "redeem" -> Icons.Outlined.FavoriteBorder
                        "flight" -> Icons.Outlined.Place
                        "movie" -> Icons.Outlined.PlayArrow
                        "trending_up" -> Icons.Outlined.Star
                        "shopping_bag" -> Icons.Outlined.ShoppingCart
                        else -> Icons.Outlined.MoreVert
                    }
                    Icon(icon, contentDescription = null, tint = iconColor)
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(transaction.title.ifBlank { category }, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (transaction.title.isBlank()) date
                    else stringResource(R.string.home_transaction_meta, category, date),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = if (isIncome) "+$amount" else amount,
            style = MaterialTheme.typography.labelLarge,
            color = if (isIncome) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun DashboardCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = PlanningPocketTheme.extendedColors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun displayMoney(amount: Long, currencyCode: String): String = Money.format(
    amountMinor = amount,
    currencyCode = currencyCode,
    localizeDigits = LocalConfiguration.current.locales[0].language == "bn",
    showDecimalsForWholeAmounts = false,
)
