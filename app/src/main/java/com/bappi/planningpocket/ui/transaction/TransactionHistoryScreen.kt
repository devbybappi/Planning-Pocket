package com.bappi.planningpocket.ui.transaction

import android.app.Application
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.repository.TransactionFilter
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.domain.time.DateRanges
import com.bappi.planningpocket.domain.time.TimeRange
import com.bappi.planningpocket.domain.transaction.HistorySelection
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

internal class TransactionHistoryViewModel(app: Application) : AndroidViewModel(app) {
    val categories = (app as PlanningPocketApp).container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactions = (app as PlanningPocketApp).container.transactionRepository
        .observe(TransactionFilter()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionHistoryScreen(onBack: () -> Unit, onOpen: (String) -> Unit, model: TransactionHistoryViewModel = viewModel()) {
    val transactions by model.transactions.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val categories by model.categories.collectAsState()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var period by rememberSaveable { mutableStateOf("ALL") }
    var currency by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var start by rememberSaveable { mutableLongStateOf(DateRanges.day(System.currentTimeMillis()).startMillis) }
    var end by rememberSaveable { mutableLongStateOf(start) }
    var oldest by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(60_000) } }
    val range = when (period) {
        "TODAY" -> DateRanges.day(now)
        "WEEK" -> DateRanges.week(now)
        "MONTH" -> DateRanges.month(now)
        "CUSTOM" -> TimeRange(DateRanges.day(start).startMillis, DateRanges.day(end).endMillis)
        else -> TimeRange.ALL
    }
    val context = LocalContext.current
    val bangla = LocalConfiguration.current.locales[0].language == "bn"
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                navigationIcon = { IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_close))
                } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text(stringResource(R.string.history_search)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to R.string.history_all, "INCOME" to R.string.home_income,
                    "EXPENSE" to R.string.home_expenses).forEach { (key, label) ->
                    FilterChip(selected = filter == key, onClick = { filter = key; categoryId = null },
                        label = { Text(stringResource(label)) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showFilters = true }) { Text(stringResource(R.string.hf_title)) }
                if (period != "ALL" || currency != null || categoryId != null || oldest) {
                    TextButton(onClick = { period = "ALL"; currency = null; categoryId = null; oldest = false }) { Text(stringResource(R.string.hf_reset)) }
                }
            }
            if (period != "ALL" || currency != null || categoryId != null || oldest) {
                val summary = buildList {
                    if (period != "ALL") add(stringResource(historyPeriods.first { it.first == period }.second))
                    currency?.let { add(it) }
                    categories.find { it.id == categoryId }?.let { add(categoryName(it)) }
                    if (oldest) add(stringResource(R.string.hf_oldest))
                }
                Text(summary.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            val rows = transactions
            if (rows == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                val names = rows.associate { it.category.id to categoryName(it.category) }
                val matches = HistorySelection.select(rows, filter, query, currency, categoryId, range, oldest, names)
                Text(stringResource(R.string.hf_count, matches.size), style = MaterialTheme.typography.bodySmall)
                if (matches.isEmpty()) Text(stringResource(R.string.history_empty), modifier = Modifier.padding(vertical = 24.dp))
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    matches.groupBy { DateRanges.day(it.transaction.transactionDate).startMillis }.forEach { (day, entries) ->
                    item("day-$day") { Text(DateUtils.formatDateTime(context, day, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp)) }
                    items(entries, key = { it.transaction.id }) { item ->
                        val t = item.transaction
                        val category = names[item.category.id].orEmpty()
                        val signedAmount = if (t.type == TransactionType.EXPENSE) -t.amountMinor else t.amountMinor
                        val amount = Money.format(signedAmount, t.currencyCode, localizeDigits = bangla, showDecimalsForWholeAmounts = false)
                        Card(Modifier.fillMaxWidth().clickable { onOpen(t.id) }) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(t.title.ifBlank { category }, style = MaterialTheme.typography.titleMedium)
                                    Text(category + " · " + DateUtils.formatDateTime(context, t.transactionDate,
                                        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR),
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                Text(if (t.type == TransactionType.INCOME) "+$amount" else amount,
                                    color = if (t.type == TransactionType.INCOME) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    }
                }
            }
        }
    }
    if (showFilters) HistoryFilterDialog(categories.filter { filter == "ALL" || it.type.name == filter }, period, currency, categoryId,
        start, end, oldest, onDismiss = { showFilters = false }, onApply = { p, c, cat, from, to, ascending ->
            period = p; currency = c; categoryId = cat; start = from; end = to; oldest = ascending; showFilters = false
        })
}
