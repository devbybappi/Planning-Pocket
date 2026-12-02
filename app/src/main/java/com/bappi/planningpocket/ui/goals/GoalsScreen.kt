package com.bappi.planningpocket.ui.goals

import android.app.DatePickerDialog
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.GoalEntity
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.ui.transaction.CurrencyMenu
import com.bappi.planningpocket.ui.navigation.MainTab
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Calendar

@Composable
internal fun GoalsScreen(createRequested: Boolean, onCreateHandled: () -> Unit, onNavigate: (MainTab) -> Unit, model: GoalsViewModel = viewModel()) {
    val goals by model.goals.collectAsState()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var contributionId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(createRequested) {
        if (createRequested) { model.clearError(); creating = true; onCreateHandled() }
    }
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    fun money(value: Long, code: String) = Money.format(value, code, localizeDigits = locale.language == "bn", showDecimalsForWholeAmounts = false)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            var navigationOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { navigationOpen = true }) { Icon(Icons.Outlined.Menu, stringResource(R.string.goal_navigation)) }
                DropdownMenu(expanded = navigationOpen, onDismissRequest = { navigationOpen = false }) {
                    MainTab.entries.filter { it != MainTab.GOALS }.forEach { tab ->
                        DropdownMenuItem(text = { Text(stringResource(tab.label)) }, onClick = { navigationOpen = false; onNavigate(tab) })
                    }
                }
            }
            Text(stringResource(R.string.app_name), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { onNavigate(MainTab.MORE) }) { Icon(Icons.Outlined.AccountCircle, stringResource(R.string.nav_more)) }
        }
    LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 24.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text(stringResource(R.string.goal_title), style = MaterialTheme.typography.displayLarge)
            Text(stringResource(R.string.goal_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (goals == null) item { CircularProgressIndicator() }
        else if (goals!!.isEmpty()) item { Text(stringResource(R.string.goal_empty), modifier = Modifier.padding(vertical = 24.dp)) }
        items(goals.orEmpty(), key = { it.id }) { goal ->
            val color = if (goal.iconKey == "fund") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
            var menu by remember { mutableStateOf(false) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .3f))) {
                Box(Modifier.fillMaxWidth().height(4.dp).background(color))
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Surface(color = color.copy(alpha = .15f), shape = RoundedCornerShape(12.dp)) {
                            if (goal.iconKey == "laptop") Icon(painterResource(R.drawable.ic_goal_laptop), null, Modifier.padding(12.dp).size(30.dp), tint = color)
                            else if (goal.iconKey == "fund") Icon(painterResource(R.drawable.ic_goal_fund), null, Modifier.padding(12.dp).size(30.dp), tint = color)
                            else Icon(Icons.Outlined.Place, null, Modifier.padding(12.dp).size(30.dp), tint = color)
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.goal_options, goal.name)) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.goal_contribute)) }, onClick = { menu = false; model.clearError(); contributionId = goal.id })
                                DropdownMenuItem(text = { Text(stringResource(R.string.goal_edit)) }, onClick = { menu = false; model.clearError(); editingId = goal.id })
                                DropdownMenuItem(text = { Text(stringResource(R.string.goal_delete)) }, onClick = { menu = false; model.clearError(); deleteId = goal.id })
                            }
                        }
                    }
                    Text(goal.name, modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleLarge)
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.goal_saved, money(goal.currentAmountMinor, goal.currencyCode)), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.goal_target, money(goal.targetAmountMinor, goal.currencyCode)), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                    val ratio = goal.currentAmountMinor.toDouble() / goal.targetAmountMinor
                    LinearProgressIndicator(progress = { ratio.toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp), color = color, trackColor = color.copy(alpha = .15f), gapSize = 0.dp, drawStopIndicator = {})
                    Text(NumberFormat.getPercentInstance(locale).apply { roundingMode = java.math.RoundingMode.HALF_UP }.format(ratio), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.End), color = color)
                    goal.targetDate?.let { Text(DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR), style = MaterialTheme.typography.bodySmall) }
                    if (goal.note.isNotBlank()) Text(goal.note, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().heightIn(min = 200.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .2f), contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                        Icon(painterResource(R.drawable.ic_goal_trophy), null, Modifier.padding(12.dp).size(40.dp))
                    }
                    Text(stringResource(R.string.goal_encouragement), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.goal_encouragement_body), modifier = Modifier.widthIn(max = 200.dp), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
    }
    val original = goals?.find { it.id == editingId }
    if (creating || original != null) key(editingId, creating) {
        GoalEditor(original, model, onClose = { creating = false; editingId = null })
    }
    goals?.find { it.id == contributionId }?.let { goal ->
        var amount by rememberSaveable(goal.id) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { if (!model.busy) contributionId = null }, title = { Text(stringResource(R.string.goal_contribute)) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(goal.name)
                Text(stringResource(R.string.goal_allocation_info))
                OutlinedTextField(amount, { amount = it; model.clearError() }, label = { Text(stringResource(R.string.goal_contribution_amount, goal.currencyCode)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), enabled = !model.busy)
                GoalError(model.error)
            }
        }, confirmButton = { TextButton(enabled = !model.busy, onClick = { model.contribute(goal, amount) { contributionId = null } }) { Text(stringResource(R.string.goal_save)) } }, dismissButton = { TextButton(enabled = !model.busy, onClick = { contributionId = null }) { Text(stringResource(R.string.transaction_cancel)) } })
    }
    goals?.find { it.id == deleteId }?.let { goal ->
        AlertDialog(onDismissRequest = { if (!model.busy) deleteId = null }, title = { Text(stringResource(R.string.goal_delete)) }, text = { Column { Text(stringResource(R.string.goal_delete_confirm, goal.name)); GoalError(model.error) } }, confirmButton = { TextButton(enabled = !model.busy, onClick = { model.delete(goal) { deleteId = null } }) { Text(stringResource(R.string.transaction_delete_action)) } }, dismissButton = { TextButton(enabled = !model.busy, onClick = { deleteId = null }) { Text(stringResource(R.string.transaction_cancel)) } })
    }
}

@Composable
private fun GoalEditor(original: GoalEntity?, model: GoalsViewModel, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(original?.name.orEmpty()) }
    var currency by rememberSaveable { mutableStateOf(original?.currencyCode ?: model.defaultCurrency) }
    var target by rememberSaveable { mutableStateOf(original?.let { BigDecimal.valueOf(it.targetAmountMinor, Money.fractionDigits(it.currencyCode)).toPlainString() }.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(original?.targetDate) }
    var note by rememberSaveable { mutableStateOf(original?.note.orEmpty()) }
    var icon by rememberSaveable { mutableStateOf(original?.iconKey ?: "laptop") }
    val context = LocalContext.current
    AlertDialog(onDismissRequest = { if (!model.busy) onClose() }, title = { Text(stringResource(if (original == null) R.string.goal_create else R.string.goal_edit)) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it; model.clearError() }, label = { Text(stringResource(R.string.goal_name)) }, singleLine = true, enabled = !model.busy)
            CurrencyMenu(currency, { currency = it; model.clearError() }, enabled = original == null && !model.busy)
            OutlinedTextField(target, { target = it; model.clearError() }, label = { Text(stringResource(R.string.goal_target_amount)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), enabled = !model.busy)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("laptop" to R.string.goal_icon_laptop, "fund" to R.string.goal_icon_fund, "trip" to R.string.goal_icon_trip).forEach { (key, label) ->
                    FilterChip(selected = icon == key, onClick = { icon = key }, enabled = !model.busy, label = { Text(stringResource(label)) })
                }
            }
            TextButton(enabled = !model.busy, onClick = {
                val calendar = Calendar.getInstance().apply { timeInMillis = date ?: System.currentTimeMillis() }
                DatePickerDialog(context, { _, year, month, day -> date = Calendar.getInstance().apply { clear(); set(year, month, day) }.timeInMillis }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
            }) { Text(date?.let { DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR) } ?: stringResource(R.string.goal_target_date)) }
            if (date != null) TextButton(enabled = !model.busy, onClick = { date = null }) { Text(stringResource(R.string.goal_clear_date)) }
            OutlinedTextField(note, { note = it; model.clearError() }, label = { Text(stringResource(R.string.transaction_note)) }, enabled = !model.busy)
            GoalError(model.error)
        }
    }, confirmButton = { TextButton(enabled = !model.busy, onClick = { model.save(original, name, target, currency, date, note, icon, onClose) }) { Text(stringResource(R.string.goal_save)) } }, dismissButton = { TextButton(enabled = !model.busy, onClick = onClose) { Text(stringResource(R.string.transaction_cancel)) } })
}

@Composable
private fun GoalError(error: Int?) { error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) } }
