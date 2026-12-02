package com.bappi.planningpocket.ui.reminders

import android.Manifest
import android.app.*
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.ReminderEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.Calendar
import java.util.UUID

internal class RemindersViewModel(app: Application) : AndroidViewModel(app) {
    private val manager = (app as PlanningPocketApp).container.reminderManager
    val rows = manager.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var allowed by mutableStateOf(manager.notificationsAllowed())
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    fun refresh() {
        allowed = manager.notificationsAllowed()
        viewModelScope.launch { try { manager.refresh() } catch (_: Exception) { failed = true } }
    }
    fun save(row: ReminderEntity, done: () -> Unit) = change(done) { manager.save(row) }
    fun delete(id: String, done: () -> Unit) = change(done) { manager.delete(id) }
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
internal fun RemindersScreen(onClose: () -> Unit, model: RemindersViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val rows by model.rows.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { model.refresh() }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) model.refresh() }
        lifecycle.addObserver(observer)
        model.refresh()
        onDispose { lifecycle.removeObserver(observer) }
    }
    BackHandler(onBack = onClose)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cb_back)) }
            Text(stringResource(R.string.rem_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.rem_help), style = MaterialTheme.typography.bodyMedium)
            if (!model.allowed) {
                Text(stringResource(R.string.rem_permission_help), color = MaterialTheme.colorScheme.error)
                if (Build.VERSION.SDK_INT >= 33) TextButton(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text(stringResource(R.string.rem_enable_notifications)) }
                TextButton(onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent)
                }) { Text(stringResource(R.string.rem_notification_settings)) }
            }
            Button(enabled = !model.busy, onClick = { selectedId = null; editing = true }) { Text(stringResource(R.string.rem_add)) }
            if (rows.isEmpty()) Text(stringResource(R.string.rem_empty))
            if (model.failed) Text(stringResource(R.string.rem_error), color = MaterialTheme.colorScheme.error)
        }
        items(rows, key = { it.id }) { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.title, style = MaterialTheme.typography.titleMedium)
                    if (row.description.isNotEmpty()) Text(row.description)
                    Text(DateUtils.formatDateTime(context, row.scheduledAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME))
                    Text(stringResource(repeatLabel(row.repeatRule)))
                    Text(stringResource(if (row.enabled) R.string.rem_active else R.string.rem_inactive))
                    Row {
                        TextButton(enabled = !model.busy, onClick = { selectedId = row.id; editing = true }) { Text(stringResource(R.string.budget_edit)) }
                        if (row.enabled) TextButton(enabled = !model.busy, onClick = { model.save(row.copy(enabled = false, updatedAt = System.currentTimeMillis())) {} }) { Text(stringResource(R.string.rem_pause)) }
                        TextButton(enabled = !model.busy, onClick = { deleting = row.id }) { Text(stringResource(R.string.rem_delete)) }
                    }
                }
            }
        }
    }
    if (editing) ReminderEditor(rows.find { it.id == selectedId }, model.busy, model.failed,
        onDismiss = { if (!model.busy) editing = false }, onSave = { model.save(it) { editing = false } })
    deleting?.let { id ->
        AlertDialog(onDismissRequest = { if (!model.busy) deleting = null }, title = { Text(stringResource(R.string.rem_delete_title)) },
            text = { Text(stringResource(R.string.rem_delete_help)) },
            confirmButton = { TextButton(enabled = !model.busy, onClick = { model.delete(id) { deleting = null } }) { Text(stringResource(R.string.rem_delete)) } },
            dismissButton = { TextButton(enabled = !model.busy, onClick = { deleting = null }) { Text(stringResource(R.string.transaction_cancel)) } })
    }
}

private fun repeatLabel(rule: String) = when (rule) { "DAILY" -> R.string.rem_daily; "WEEKLY" -> R.string.rem_weekly; else -> R.string.rem_once }

@Composable
private fun ReminderEditor(original: ReminderEntity?, busy: Boolean, failed: Boolean, onDismiss: () -> Unit, onSave: (ReminderEntity) -> Unit) {
    val context = LocalContext.current
    val id = rememberSaveable { original?.id ?: UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf(original?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(original?.description.orEmpty()) }
    var date by rememberSaveable { mutableLongStateOf(original?.scheduledAt ?: System.currentTimeMillis() + 3_600_000) }
    var rule by rememberSaveable { mutableStateOf(original?.repeatRule ?: "NONE") }
    var enabled by rememberSaveable { mutableStateOf(original?.enabled ?: true) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val valid = title.isNotBlank() && title.trim().length <= 100 && description.length <= 1000 && (!enabled || date > System.currentTimeMillis())
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.rem_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, enabled = !busy, label = { Text(stringResource(R.string.rem_name)) }, singleLine = true)
                OutlinedTextField(description, { description = it }, enabled = !busy, label = { Text(stringResource(R.string.rem_description)) }, maxLines = 3)
                Text(DateUtils.formatDateTime(context, date, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME))
                Row {
                    TextButton(enabled = !busy, onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = date }
                        DatePickerDialog(context, { _, y, m, d ->
                            date = Calendar.getInstance().apply { timeInMillis = date; set(y, m, d); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }) { Text(stringResource(R.string.rem_date)) }
                    TextButton(enabled = !busy, onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = date }
                        TimePickerDialog(context, { _, h, m -> date = Calendar.getInstance().apply {
                            timeInMillis = date; set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        }.timeInMillis }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(context)).show()
                    }) { Text(stringResource(R.string.rem_time)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("NONE", "DAILY", "WEEKLY").forEach { value -> FilterChip(selected = rule == value, enabled = !busy, onClick = { rule = value }, label = { Text(stringResource(repeatLabel(value))) }) }
                }
                Row { Checkbox(checked = enabled, enabled = !busy, onCheckedChange = { enabled = it }); Text(stringResource(R.string.rem_active), Modifier.padding(top = 12.dp)) }
                if (submitted && !valid) Text(stringResource(R.string.rem_validation), color = MaterialTheme.colorScheme.error)
                if (failed) Text(stringResource(R.string.rem_error), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(enabled = !busy, onClick = {
            submitted = true
            if (valid) {
                val now = System.currentTimeMillis()
                onSave(ReminderEntity(id, title.trim(), description.trim(), date, rule, enabled, original?.createdAt ?: now, now))
            }
        }) { Text(stringResource(R.string.budget_save)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.transaction_cancel)) } })
}
