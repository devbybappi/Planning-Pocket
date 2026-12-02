package com.bappi.planningpocket.ui.categories

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.repository.CategoryError
import com.bappi.planningpocket.data.repository.Outcome
import com.bappi.planningpocket.ui.transaction.categoryName
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal class CategoriesViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as PlanningPocketApp).container.categoryRepository
    val rows = repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    fun clearError() { error = null }
    fun save(id: String?, name: String, type: TransactionType, done: () -> Unit) = change(done) {
        if (id == null) repository.addCustom(name, type) else repository.rename(id, name)
    }
    fun delete(id: String, done: () -> Unit) = change(done) { repository.delete(id) }
    private fun change(done: () -> Unit, action: suspend () -> Outcome<*, CategoryError>) {
        if (busy) return
        busy = true; error = null
        viewModelScope.launch {
            try {
                when (val result = action()) {
                    is Outcome.Success -> done()
                    is Outcome.Failure -> error = when (result.error) {
                        CategoryError.NAME_BLANK, CategoryError.NAME_TOO_LONG -> R.string.cat_invalid
                        CategoryError.NAME_DUPLICATE -> R.string.cat_duplicate
                        CategoryError.DEFAULT_PROTECTED -> R.string.cat_default
                        CategoryError.IN_USE -> R.string.cat_in_use
                        CategoryError.NOT_FOUND -> R.string.cat_missing
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = R.string.cat_error }
            finally { busy = false }
        }
    }
}

@Composable
internal fun CategoriesScreen(onClose: () -> Unit, model: CategoriesViewModel = viewModel()) {
    val rows by model.rows.collectAsState()
    var typeName by rememberSaveable { mutableStateOf(TransactionType.EXPENSE.name) }
    val type = TransactionType.valueOf(typeName)
    var editing by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(onBack = onClose)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cb_back)) }
            Text(stringResource(R.string.cat_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.cat_help), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { option ->
                    FilterChip(selected = option == type, onClick = { typeName = option.name; model.clearError() }, label = {
                        Text(stringResource(if (option == TransactionType.EXPENSE) R.string.cat_expense else R.string.cat_income))
                    })
                }
            }
            Button(enabled = !model.busy, onClick = { selectedId = null; name = ""; model.clearError(); editing = true }) { Text(stringResource(R.string.cat_add)) }
        }
        items(rows.filter { it.type == type }.sortedBy { it.isDefault }, key = { it.id }) { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(categoryName(row), style = MaterialTheme.typography.titleMedium)
                    if (row.isDefault) Text(stringResource(R.string.cat_default), style = MaterialTheme.typography.bodySmall)
                    else Row {
                        TextButton(enabled = !model.busy, onClick = { selectedId = row.id; name = row.name; model.clearError(); editing = true }) { Text(stringResource(R.string.cat_rename)) }
                        TextButton(enabled = !model.busy, onClick = { deleting = row.id; model.clearError() }) { Text(stringResource(R.string.rem_delete)) }
                    }
                }
            }
        }
    }
    if (editing) AlertDialog(onDismissRequest = { if (!model.busy) editing = false },
        title = { Text(stringResource(if (selectedId == null) R.string.cat_add else R.string.cat_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; model.clearError() }, enabled = !model.busy, singleLine = true,
                    label = { Text(stringResource(R.string.cat_name)) }, isError = model.error != null)
                model.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.save(selectedId, name, type) { editing = false } }) { Text(stringResource(R.string.budget_save)) } },
        dismissButton = { TextButton(enabled = !model.busy, onClick = { editing = false }) { Text(stringResource(R.string.transaction_cancel)) } })
    deleting?.let { id ->
        AlertDialog(onDismissRequest = { if (!model.busy) deleting = null }, title = { Text(stringResource(R.string.cat_delete_title)) },
            text = { Column { Text(stringResource(R.string.cat_delete_help)); model.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) } } },
            confirmButton = { TextButton(enabled = !model.busy, onClick = { model.delete(id) { deleting = null } }) { Text(stringResource(R.string.rem_delete)) } },
            dismissButton = { TextButton(enabled = !model.busy, onClick = { deleting = null }) { Text(stringResource(R.string.transaction_cancel)) } })
    }
}
