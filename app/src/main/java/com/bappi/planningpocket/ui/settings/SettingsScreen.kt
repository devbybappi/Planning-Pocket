package com.bappi.planningpocket.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.data.export.ExportFormat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.settings.Appearance
import com.bappi.planningpocket.ui.transaction.CurrencyMenu

@Composable
internal fun SettingsScreen(onHistory: () -> Unit, export: ExportViewModel = viewModel(), importer: ImportViewModel = viewModel()) {
    var showBudgets by rememberSaveable { mutableStateOf(false) }
    var showCategories by rememberSaveable { mutableStateOf(false) }
    if (showCategories) {
        com.bappi.planningpocket.ui.categories.CategoriesScreen(onClose = { showCategories = false })
        return
    }
    var showReminders by rememberSaveable { mutableStateOf(false) }
    if (showReminders) {
        com.bappi.planningpocket.ui.reminders.RemindersScreen(onClose = { showReminders = false })
        return
    }
    if (showBudgets) {
        com.bappi.planningpocket.ui.budgets.CategoryBudgetsScreen(onClose = { showBudgets = false })
        return
    }
    val context = LocalContext.current
    var editProfile by rememberSaveable { mutableStateOf(false) }
    if (editProfile) ProfileDialog(onDismiss = { editProfile = false })
    val settings = (context.applicationContext as PlanningPocketApp).container.settings
    val appearance by settings.appearance.collectAsState()
    val currency by settings.currency.collectAsState()
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val jsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { export.export(it, ExportFormat.JSON) } }
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> uri?.let { export.export(it, ExportFormat.CSV) } }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(importer::read) }
    importer.pending?.let { backup ->
        AlertDialog(onDismissRequest = importer::cancel,
            title = { Text(stringResource(R.string.import_title)) },
            text = { Text(stringResource(R.string.import_preview, backup.recordCount)) },
            confirmButton = { TextButton(enabled = !importer.busy, onClick = importer::restore) { Text(stringResource(R.string.import_restore)) } },
            dismissButton = { TextButton(enabled = !importer.busy, onClick = importer::cancel) { Text(stringResource(android.R.string.cancel)) } })
    }
    LazyColumn(contentPadding = PaddingValues(16.dp, 24.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text(stringResource(R.string.nav_more), style = MaterialTheme.typography.headlineLarge) }
        item {
            val profile by settings.profile.collectAsState()
            OutlinedButton(onClick = { editProfile = true }, modifier = Modifier.fillMaxWidth()) {
                Text(profile.name.ifBlank { stringResource(R.string.profile_edit) }, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.profile_edit))
            }
        }
        item {
            SettingsCard(R.string.settings_appearance) {
                Appearance.entries.forEach { option ->
                    val label = when (option) { Appearance.SYSTEM -> R.string.settings_system; Appearance.LIGHT -> R.string.settings_light; Appearance.DARK -> R.string.settings_dark }
                    SingleChoiceSegment(option == appearance, stringResource(label)) { settings.setAppearance(option) }
                }
            }
        }
        item {
            SettingsCard(R.string.settings_currency) {
                CurrencyMenu(currency, settings::setCurrency, showName = true)
                Text(stringResource(R.string.settings_currency_help), style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_history), Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
            }
        }
        item {
            SettingsCard(R.string.export_title) {
                Text(stringResource(R.string.export_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(enabled = !export.busy, onClick = { jsonPicker.launch("planning-pocket-${System.currentTimeMillis()}.json") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_json)) }
                OutlinedButton(enabled = !export.busy, onClick = { csvPicker.launch("planning-pocket-transactions-${System.currentTimeMillis()}.csv") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_csv)) }
                if (export.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                export.message?.let { Text(stringResource(it), color = if (it == R.string.export_error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        item {
            SettingsCard(R.string.import_title) {
                Text(stringResource(R.string.import_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(enabled = !importer.busy && !export.busy, onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_choose)) }
                if (importer.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                importer.message?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                importer.result?.let { Text(stringResource(R.string.import_success, it.added, it.skipped)) }
            }
        }
        item {
            OutlinedButton(onClick = { showBudgets = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cb_title), Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
            }
        }
        item {
            OutlinedButton(onClick = { showReminders = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rem_title), Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
            }
        }
        item {
            OutlinedButton(onClick = { showCategories = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cat_title), Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
            }
        }
        item {
            SettingsCard(R.string.settings_about) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.settings_version, version))
                Text(stringResource(R.string.settings_local_data), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SettingsCard(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SingleChoiceSegment(selected: Boolean, label: String, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 8.dp))
    }
}


@Composable
internal fun ProfileDialog(onDismiss: () -> Unit) {
    val settings = (LocalContext.current.applicationContext as PlanningPocketApp).container.settings
    val profile by settings.profile.collectAsState()
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.profile_optional))
                OutlinedTextField(
                    value = name, onValueChange = { if (it.length <= 60) name = it },
                    singleLine = true, label = { Text(stringResource(R.string.auth_name)) },
                )
                OutlinedTextField(
                    value = email, onValueChange = { if (it.length <= 254) email = it },
                    singleLine = true, label = { Text(stringResource(R.string.auth_email)) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { settings.setProfile(name, email); onDismiss() }) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.transaction_cancel)) }
        },
    )
}
