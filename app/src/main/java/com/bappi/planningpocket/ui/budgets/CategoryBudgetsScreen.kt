package com.bappi.planningpocket.ui.budgets

import com.bappi.planningpocket.ui.theme.animatedProgress
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.CategoryBudgetEntity
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.domain.budget.*
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.domain.time.DateRanges
import com.bappi.planningpocket.ui.transaction.CurrencyMenu
import com.bappi.planningpocket.ui.transaction.categoryName
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.math.BigDecimal

internal data class BudgetRow(val budget: CategoryBudgetEntity, val category: CategoryEntity, val spent: Long)

@OptIn(ExperimentalCoroutinesApi::class)
internal class CategoryBudgetsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as PlanningPocketApp).container
    private val month = MutableStateFlow(DateRanges.month(System.currentTimeMillis()))
    val categories = container.categoryRepository.observeByType(TransactionType.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val defaultCurrency get() = container.settings.currency.value
    val rows = month.flatMapLatest { range ->
        combine(container.categoryBudgetDao.observeAll(), categories,
            container.transactionRepository.observe(com.bappi.planningpocket.data.repository.TransactionFilter(type = TransactionType.EXPENSE, range = range))) { budgets, cats, transactions ->
            val totals = transactions.groupBy { it.transaction.categoryId to it.transaction.currencyCode }
                .mapValues { (_, entries) -> entries.sumOf { it.transaction.amountMinor } }
            budgets.mapNotNull { budget -> cats.find { it.id == budget.categoryId }?.let {
                BudgetRow(budget, it, totals[budget.categoryId to budget.currencyCode] ?: 0)
            } }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    fun refresh() { month.value = DateRanges.month(System.currentTimeMillis()) }
    fun save(categoryId: String, currency: String, amount: Long, threshold: Int, done: () -> Unit) = change(done) {
        require(categories.value.any { it.id == categoryId })
        require(currency in Money.SUPPORTED_CURRENCIES && amount in 1..99_999_999_999_999L && threshold in listOf(50, 75, 90, 100))
        container.categoryBudgetDao.save(CategoryBudgetEntity("$categoryId:$currency", categoryId, currency, amount, threshold))
    }
    fun delete(id: String, done: () -> Unit) = change(done) { container.categoryBudgetDao.delete(id) }
    private fun change(done: () -> Unit, operation: suspend () -> Unit) {
        if (busy) return
        busy = true; failed = false
        viewModelScope.launch {
            try { operation(); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { busy = false }
        }
    }
}

@Composable
internal fun CategoryBudgetsScreen(onClose: () -> Unit, model: CategoryBudgetsViewModel = viewModel()) {
    val rows by model.rows.collectAsState()
    val categories by model.categories.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler { onClose() }
    LaunchedEffect(Unit) { while (true) { model.refresh(); delay(60_000) } }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cb_back)) }
            Text(stringResource(R.string.cb_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.cb_help), style = MaterialTheme.typography.bodyMedium)
            Button(enabled = categories.isNotEmpty() && !model.busy, onClick = { selectedId = null; editing = true }) { Text(stringResource(R.string.cb_add)) }
            if (model.failed) Text(stringResource(R.string.cb_error), color = MaterialTheme.colorScheme.error)
            if (rows.isEmpty()) Text(stringResource(R.string.cb_empty))
        }
        items(rows, key = { it.budget.id }) { row ->
            val b = row.budget
            val status = budgetStatus(row.spent, b.amountMinor, b.alertThreshold)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(categoryName(row.category), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.cb_spent, Money.format(row.spent, b.currencyCode), Money.format(b.amountMinor, b.currencyCode)))
                    val progressState = animatedProgress(row.spent.toFloat() / b.amountMinor)
                    LinearProgressIndicator(progress = { progressState.value }, modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    Text(stringResource(when (status) {
                        BudgetStatus.UNDER -> R.string.cb_under
                        BudgetStatus.NEAR -> R.string.cb_near
                        BudgetStatus.AT -> R.string.cb_at
                        BudgetStatus.OVER -> R.string.cb_over
                    }), color = if (status == BudgetStatus.UNDER) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    Text(stringResource(if (row.spent > b.amountMinor) R.string.cb_exceeded else R.string.cb_remaining,
                        Money.format(kotlin.math.abs(b.amountMinor - row.spent), b.currencyCode)))
                    Text(stringResource(R.string.cb_threshold_value, b.alertThreshold))
                    Row {
                        TextButton(enabled = !model.busy, onClick = { selectedId = b.id; editing = true }) { Text(stringResource(R.string.budget_edit)) }
                        TextButton(enabled = !model.busy, onClick = { deleting = b.id }) { Text(stringResource(R.string.cb_remove)) }
                    }
                }
            }
        }
    }
    if (editing) BudgetEditor(categories, rows.find { it.budget.id == selectedId }?.budget, model.defaultCurrency,
        model.busy, model.failed, onDismiss = { if (!model.busy) editing = false },
        onSave = { category, currency, amount, threshold -> model.save(category, currency, amount, threshold) { editing = false } })
    deleting?.let { id ->
        AlertDialog(onDismissRequest = { if (!model.busy) deleting = null },
            title = { Text(stringResource(R.string.cb_remove)) }, text = { Text(stringResource(R.string.cb_remove_help)) },
            confirmButton = { TextButton(enabled = !model.busy, onClick = { model.delete(id) { deleting = null } }) { Text(stringResource(R.string.cb_remove)) } },
            dismissButton = { TextButton(enabled = !model.busy, onClick = { deleting = null }) { Text(stringResource(R.string.transaction_cancel)) } })
    }
}

@Composable
private fun BudgetEditor(categories: List<CategoryEntity>, existing: CategoryBudgetEntity?, defaultCurrency: String,
    busy: Boolean, failed: Boolean, onDismiss: () -> Unit, onSave: (String, String, Long, Int) -> Unit) {
    var categoryId by rememberSaveable { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var currency by rememberSaveable { mutableStateOf(existing?.currencyCode ?: defaultCurrency) }
    var amount by rememberSaveable { mutableStateOf(existing?.let { BigDecimal.valueOf(it.amountMinor, Money.fractionDigits(it.currencyCode)).toPlainString() }.orEmpty()) }
    var threshold by rememberSaveable { mutableIntStateOf(existing?.alertThreshold ?: 90) }
    var expanded by remember { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val parsed = Money.parseToMinor(amount, currency)
    val valid = parsed != null && parsed in 1..99_999_999_999_999L && categories.any { it.id == categoryId }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.cb_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(enabled = existing == null && !busy, onClick = { expanded = true }) { Text(categories.find { it.id == categoryId }?.let { categoryName(it) }.orEmpty()) }
                    DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                        categories.forEach { category -> DropdownMenuItem(text = { Text(categoryName(category)) }, onClick = { categoryId = category.id; expanded = false }) }
                    }
                }
                CurrencyMenu(currency, { currency = it }, enabled = existing == null && !busy)
                OutlinedTextField(amount, { amount = it }, enabled = !busy, label = { Text(stringResource(R.string.budget_amount, currency)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = submitted && !valid)
                if (submitted && !valid) Text(stringResource(R.string.transaction_error_amount), color = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.cb_threshold))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(50, 75, 90, 100).forEach { value -> FilterChip(selected = threshold == value, enabled = !busy, onClick = { threshold = value }, label = { Text("$value%") }) }
                }
                Text(stringResource(R.string.cb_replace), style = MaterialTheme.typography.bodySmall)
                if (failed) Text(stringResource(R.string.cb_error), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(enabled = !busy, onClick = { submitted = true; if (valid) onSave(categoryId, currency, parsed!!, threshold) }) { Text(stringResource(R.string.budget_save)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.transaction_cancel)) } })
}
