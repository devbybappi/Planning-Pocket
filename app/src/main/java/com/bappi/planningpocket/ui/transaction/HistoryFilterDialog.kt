package com.bappi.planningpocket.ui.transaction

import android.app.DatePickerDialog
import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.domain.money.Money
import java.util.Calendar

internal val historyPeriods = listOf("ALL" to R.string.hf_all_dates, "TODAY" to R.string.hf_today,
    "WEEK" to R.string.hf_week, "MONTH" to R.string.hf_month, "CUSTOM" to R.string.hf_custom)

@Composable
internal fun HistoryFilterDialog(categories: List<CategoryEntity>, period: String, currency: String?, categoryId: String?,
    start: Long, end: Long, oldest: Boolean, onDismiss: () -> Unit,
    onApply: (String, String?, String?, Long, Long, Boolean) -> Unit) {
    var selectedPeriod by rememberSaveable { mutableStateOf(period) }
    var selectedCurrency by rememberSaveable { mutableStateOf(currency) }
    var selectedCategory by rememberSaveable { mutableStateOf(categoryId) }
    var first by rememberSaveable { mutableLongStateOf(start) }
    var last by rememberSaveable { mutableLongStateOf(end) }
    var ascending by rememberSaveable { mutableStateOf(oldest) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    fun chooseDate(current: Long, selected: (Long) -> Unit) {
        val c = Calendar.getInstance().apply { timeInMillis = current }
        DatePickerDialog(context, { _, y, m, d ->
            selected(Calendar.getInstance().apply { clear(); set(y, m, d) }.timeInMillis)
            invalid = false
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.hf_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceMenu(stringResource(R.string.hf_period), historyPeriods.map { it.first to stringResource(it.second) }, selectedPeriod) { selectedPeriod = it }
                if (selectedPeriod == "CUSTOM") {
                    TextButton(onClick = { chooseDate(first) { first = it } }) { Text(stringResource(R.string.hf_from, DateUtils.formatDateTime(context, first, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR))) }
                    TextButton(onClick = { chooseDate(last) { last = it } }) { Text(stringResource(R.string.hf_to, DateUtils.formatDateTime(context, last, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR))) }
                    if (invalid) Text(stringResource(R.string.hf_invalid_dates), color = MaterialTheme.colorScheme.error)
                }
                ChoiceMenu(stringResource(R.string.hf_currency), listOf("" to stringResource(R.string.hf_all_currencies)) + Money.SUPPORTED_CURRENCIES.map { it to it }, selectedCurrency.orEmpty()) { selectedCurrency = it.ifEmpty { null } }
                ChoiceMenu(stringResource(R.string.hf_category), listOf("" to stringResource(R.string.hf_all_categories)) + categories.map { it.id to categoryName(it) }, selectedCategory.orEmpty()) { selectedCategory = it.ifEmpty { null } }
                ChoiceMenu(stringResource(R.string.hf_sort), listOf("NEW" to stringResource(R.string.hf_newest), "OLD" to stringResource(R.string.hf_oldest)), if (ascending) "OLD" else "NEW") { ascending = it == "OLD" }
                TextButton(onClick = { selectedPeriod = "ALL"; selectedCurrency = null; selectedCategory = null; ascending = false; invalid = false }) { Text(stringResource(R.string.hf_reset)) }
            }
        },
        confirmButton = { TextButton(onClick = {
            invalid = selectedPeriod == "CUSTOM" && first > last
            if (!invalid) onApply(selectedPeriod, selectedCurrency, selectedCategory, first, last, ascending)
        }) { Text(stringResource(R.string.hf_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.transaction_cancel)) } })
}

@Composable
private fun ChoiceMenu(label: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Text(label, style = MaterialTheme.typography.labelLarge)
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(options.firstOrNull { it.first == selected }?.second ?: options.first().second) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (key, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(key); expanded = false }) }
        }
    }
}
