package com.bappi.planningpocket.ui.calendar

import android.app.Application
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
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
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme
import com.bappi.planningpocket.ui.transaction.CurrencyMenu
import com.bappi.planningpocket.ui.transaction.categoryName
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
internal class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as PlanningPocketApp).container.transactionRepository
    private val month = MutableStateFlow(DateRanges.month(System.currentTimeMillis()))
    val transactions = month.flatMapLatest { range ->
        repository.observe(TransactionFilter(range = range))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun showMonth(dateMillis: Long) {
        month.value = DateRanges.month(dateMillis)
    }
}

@Composable
internal fun CalendarScreen(onTransactionClick: (String) -> Unit, model: CalendarViewModel = viewModel()) {
    var selectedDate by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var currency by rememberSaveable { mutableStateOf(Money.DEFAULT_CURRENCY) }
    LaunchedEffect(selectedDate) { model.showMonth(selectedDate) }
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val monthTransactions by model.transactions.collectAsState()
    val selectedDayRange = DateRanges.day(selectedDate)
    val monthRange = DateRanges.month(selectedDate)
    val rows = monthTransactions?.filter {
        it.transaction.transactionDate >= monthRange.startMillis &&
            it.transaction.transactionDate < monthRange.endMillis
    }.orEmpty()
    val dayRows = rows.filter {
        it.transaction.transactionDate >= selectedDayRange.startMillis &&
            it.transaction.transactionDate < selectedDayRange.endMillis
    }
    val currencyRows = dayRows.filter { it.transaction.currencyCode == currency }
    val income = currencyRows.filter { it.transaction.type == TransactionType.INCOME }
        .sumOf { it.transaction.amountMinor }
    val expense = currencyRows.filter { it.transaction.type == TransactionType.EXPENSE }
        .sumOf { it.transaction.amountMinor }
    val localizeDigits = locale.language == "bn"
    fun amount(value: Long) = Money.format(value, currency, localizeDigits = localizeDigits, showDecimalsForWholeAmounts = false)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                stringResource(R.string.nav_calendar),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().background(
                    MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.large,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    selectedDate = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, -1)
                    }.timeInMillis
                    model.showMonth(selectedDate)
                }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous_month))
                }
                Text(
                    SimpleDateFormat("MMMM yyyy", locale).format(Date(selectedDate)),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = {
                    selectedDate = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, 1)
                    }.timeInMillis
                    model.showMonth(selectedDate)
                }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next_month))
                }
            }
        }
        item {
            val calendar = Calendar.getInstance(locale).apply {
                timeInMillis = selectedDate
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val offset = (calendar.get(Calendar.DAY_OF_WEEK) - calendar.firstDayOfWeek + 7) % 7
            val days = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val selectedDay = Calendar.getInstance(locale).apply { timeInMillis = selectedDate }.get(Calendar.DAY_OF_MONTH)
            val weekdayNames = DateFormatSymbols(locale).shortWeekdays
            Card(
                colors = CardDefaults.cardColors(containerColor = PlanningPocketTheme.extendedColors.cardSurface),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.padding(8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { index ->
                            val weekday = (calendar.firstDayOfWeek - 1 + index) % 7 + 1
                            Text(
                                weekdayNames[weekday],
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    val weekCount = (offset + days + 6) / 7
                    repeat(weekCount) { week ->
                        Row(Modifier.fillMaxWidth()) {
                            repeat(7) { dayIndex ->
                                val day = week * 7 + dayIndex - offset + 1
                                if (day !in 1..days) {
                                    Box(Modifier.weight(1f).height(48.dp))
                                } else {
                                    val date = (calendar.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
                                    val range = DateRanges.day(date.timeInMillis)
                                    val hasIncome = rows.any { it.transaction.type == TransactionType.INCOME && it.transaction.transactionDate in range.startMillis until range.endMillis }
                                    val hasExpense = rows.any { it.transaction.type == TransactionType.EXPENSE && it.transaction.transactionDate in range.startMillis until range.endMillis }
                                    val isSelected = day == selectedDay
                                    val description = DateUtils.formatDateTime(context, date.timeInMillis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)
                                    Column(
                                        modifier = Modifier.weight(1f).height(48.dp)
                                            .clickable { selectedDate = date.timeInMillis }
                                            .semantics {
                                                contentDescription = description
                                                selected = isSelected
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(30.dp).background(
                                                if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                                CircleShape,
                                            ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                java.text.NumberFormat.getIntegerInstance(locale).format(day),
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (hasIncome) Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
                                            if (hasExpense) Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PlanningPocketTheme.extendedColors.cardSurface),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            DateUtils.formatDateTime(context, selectedDate, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        CurrencyMenu(currency, onChange = { currency = it })
                    }
                    CalendarAmount(stringResource(R.string.home_income), amount(income), MaterialTheme.colorScheme.secondary)
                    CalendarAmount(stringResource(R.string.home_expenses), amount(expense), MaterialTheme.colorScheme.error)
                    HorizontalDivider()
                    CalendarAmount(stringResource(R.string.calendar_net), amount(income - expense), MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PlanningPocketTheme.extendedColors.cardSurface),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.calendar_transactions), style = MaterialTheme.typography.titleMedium)
                    if (monthTransactions == null) {
                        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else if (dayRows.isEmpty()) {
                        Text(stringResource(R.string.calendar_no_transactions), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        dayRows.forEach { item ->
                            val transaction = item.transaction
                            val isIncome = transaction.type == TransactionType.INCOME
                            val category = categoryName(item.category)
                            val money = Money.format(
                                if (isIncome) transaction.amountMinor else -transaction.amountMinor,
                                transaction.currencyCode,
                                localizeDigits = localizeDigits,
                                showDecimalsForWholeAmounts = false,
                            )
                            Row(
                                Modifier.fillMaxWidth().clickable { onTransactionClick(transaction.id) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(category, style = MaterialTheme.typography.titleMedium)
                                    if (transaction.title.isNotBlank()) Text(transaction.title, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    if (isIncome) "+$money" else money,
                                    color = if (isIncome) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarAmount(label: String, amount: String, color: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(amount, color = color, style = MaterialTheme.typography.labelLarge)
    }
}
