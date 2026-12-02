package com.bappi.planningpocket.ui.transaction

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme
import java.util.Calendar
import java.util.Date

private val DraftSaver = listSaver<TransactionDraft, Any>(
    save = {
        listOf(
            it.amount, it.currencyCode, it.categoryId.orEmpty(), it.description,
            it.note, it.dateMillis, it.paymentMethod.name,
        )
    },
    restore = {
        TransactionDraft(
            amount = it[0] as String,
            currencyCode = it[1] as String,
            categoryId = (it[2] as String).ifEmpty { null },
            description = it[3] as String,
            note = it[4] as String,
            dateMillis = it[5] as Long,
            paymentMethod = PaymentMethod.valueOf(it[6] as String),
        )
    },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionFormScreen(
    onClosed: () -> Unit,
    viewModel: TransactionFormViewModel = viewModel(),
) {
    val categories by viewModel.categories.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(viewModel.newDraft()) }
    var initialized by rememberSaveable { mutableStateOf(!viewModel.isEditing) }
    val original by (viewModel.original ?: kotlinx.coroutines.flow.flowOf(true to null)).collectAsState(initial = false to null)
    LaunchedEffect(original) {
        val transaction = original.second?.transaction
        if (!initialized && transaction != null) {
            draft = viewModel.draftFor(transaction)
            initialized = true
        }
    }
    var showAllCategories by rememberSaveable { mutableStateOf(false) }
    val saving = saveState == SaveTransactionState.Saving
    val selectedId = draft.categoryId ?: categories.firstOrNull()?.id
    val isIncome = viewModel.type == TransactionType.INCOME

    if (!initialized) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (original.first && original.second == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.transaction_missing))
                    TextButton(onClick = onClosed) { Text(stringResource(R.string.action_close)) }
                }
            } else androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }

    fun updateDraft(updated: TransactionDraft) {
        draft = updated
        viewModel.clearError()
    }

    (saveState as? SaveTransactionState.OverBudget)?.let { warning ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onClosed,
            title = { Text(stringResource(R.string.monthly_limit_title)) },
            text = { Text(stringResource(R.string.monthly_limit_message, Money.format(warning.excess, warning.currency))) },
            confirmButton = { TextButton(onClick = onClosed) { Text(stringResource(android.R.string.ok)) } },
        )
    }
    BackHandler(enabled = saving) {}
    LaunchedEffect(saveState) {
        if (saveState == SaveTransactionState.Saved) onClosed()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (viewModel.isEditing) R.string.transaction_edit else if (isIncome) R.string.add_income else R.string.add_expense)) },
                navigationIcon = {
                    IconButton(onClick = onClosed, enabled = !saving) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                    }
                },
                actions = {
                    if (!viewModel.isEditing) TextButton(
                        onClick = {
                            updateDraft(viewModel.newDraft())
                            showAllCategories = false
                        },
                        enabled = !saving,
                    ) { Text(stringResource(R.string.transaction_clear)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 2.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val failure = saveState as? SaveTransactionState.Failed
                    if (failure != null) {
                        Text(
                            text = stringResource(failure.message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Button(
                        onClick = {
                            val categoryId = draft.categoryId ?: categories.firstOrNull()?.id
                            viewModel.save(draft.copy(categoryId = categoryId))
                        },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                        shape = PlanningPocketTheme.extendedShapes.pill,
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Text(
                            text = stringResource(
                                when {
                                    saving -> R.string.transaction_saving
                                    viewModel.isEditing -> R.string.transaction_save_changes
                                    isIncome -> R.string.transaction_save_income
                                    else -> R.string.transaction_save_expense
                                },
                            ),
                            modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AmountInput(
                amount = draft.amount,
                currencyCode = draft.currencyCode,
                enabled = !saving,
                onAmountChange = { updateDraft(draft.copy(amount = it)) },
                onCurrencyChange = { updateDraft(draft.copy(currencyCode = it)) },
            )
            CategoryPicker(
                categories = categories,
                selectedId = selectedId,
                expanded = showAllCategories,
                enabled = !saving,
                title = stringResource(if (isIncome) R.string.transaction_source else R.string.transaction_category),
                onToggleExpanded = { showAllCategories = !showAllCategories },
                onSelect = { updateDraft(draft.copy(categoryId = it)) },
            )
            TextField(
                value = draft.description,
                onValueChange = { updateDraft(draft.copy(description = it)) },
                label = { Text(stringResource(R.string.transaction_description)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
            DateAndTime(
                dateMillis = draft.dateMillis,
                enabled = !saving,
                onChange = { updateDraft(draft.copy(dateMillis = it)) },
            )
            PaymentMethodPicker(
                selected = draft.paymentMethod,
                enabled = !saving,
                onSelect = { updateDraft(draft.copy(paymentMethod = it)) },
            )
            TextField(
                value = draft.note,
                onValueChange = { updateDraft(draft.copy(note = it)) },
                label = { Text(stringResource(R.string.transaction_note)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                minLines = 2,
                shape = MaterialTheme.shapes.medium,
            )
        }
    }
}

@Composable
private fun AmountInput(
    amount: String,
    currencyCode: String,
    enabled: Boolean,
    onAmountChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
) {
    val amountLabel = stringResource(R.string.transaction_amount)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = PlanningPocketTheme.extendedColors.cardSurface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = amountLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextField(
                value = amount,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth()
                    .semantics { contentDescription = amountLabel },
                placeholder = {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("0", style = MaterialTheme.typography.displaySmall)
                    }
                },
                prefix = {
                    Text(
                        Money.symbol(currencyCode),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                textStyle = MaterialTheme.typography.displaySmall.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                enabled = enabled,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )
            CurrencyMenu(
                code = currencyCode,
                onChange = onCurrencyChange,
                enabled = enabled,
                showName = true,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPicker(
    categories: List<CategoryEntity>,
    selectedId: String?,
    expanded: Boolean,
    enabled: Boolean,
    title: String,
    onToggleExpanded: () -> Unit,
    onSelect: (String) -> Unit,
) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        val visible = if (expanded) categories else categories.filterIndexed { index, category ->
            index < 4 || category.id == selectedId
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            visible.forEach { category ->
                FilterChip(
                    selected = category.id == selectedId,
                    onClick = { onSelect(category.id) },
                    label = { Text(categoryName(category)) },
                    enabled = enabled,
                )
            }
            if (categories.size > 4) {
                FilterChip(
                    selected = false,
                    onClick = onToggleExpanded,
                    label = {
                        Text(stringResource(if (expanded) R.string.transaction_fewer_categories else R.string.nav_more))
                    },
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
private fun DateAndTime(dateMillis: Long, enabled: Boolean, onChange: (Long) -> Unit) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
    val dateLabel = DateFormat.getMediumDateFormat(context).format(Date(dateMillis))
    val timeLabel = DateFormat.getTimeFormat(context).format(Date(dateMillis))

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = {
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        calendar.set(year, month, day)
                        onChange(calendar.timeInMillis)
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH),
                ).show()
            },
            enabled = enabled,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column {
                Text(stringResource(R.string.transaction_date), style = MaterialTheme.typography.labelSmall)
                Text(dateLabel)
            }
        }
        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hour)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)
                        onChange(calendar.timeInMillis)
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    DateFormat.is24HourFormat(context),
                ).show()
            },
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
        ) {
            Column {
                Text(stringResource(R.string.transaction_time), style = MaterialTheme.typography.labelSmall)
                Text(timeLabel)
            }
        }
    }
}

@Composable
private fun PaymentMethodPicker(
    selected: PaymentMethod,
    enabled: Boolean,
    onSelect: (PaymentMethod) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.transaction_payment_method), style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            PaymentMethod.entries.forEachIndexed { index, method ->
                val label = when (method) {
                    PaymentMethod.CASH -> R.string.transaction_cash
                    PaymentMethod.CARD -> R.string.transaction_card
                    PaymentMethod.MOBILE -> R.string.transaction_mobile
                }
                SegmentedButton(
                    selected = method == selected,
                    onClick = { onSelect(method) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, PaymentMethod.entries.size),
                ) {
                    Text(stringResource(label))
                }
            }
        }
    }
}
