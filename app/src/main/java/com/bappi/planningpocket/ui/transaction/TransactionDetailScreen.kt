package com.bappi.planningpocket.ui.transaction

import android.app.Application
import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.repository.Outcome
import com.bappi.planningpocket.domain.money.Money
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class TransactionDetailViewModel(application: Application, state: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = (application as PlanningPocketApp).container.transactionRepository
    private val id: String = checkNotNull(state["transactionId"])
    val transaction = repository.observeById(id).map { true to it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false to null)
    var deleting by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set
    var deleted by mutableStateOf(false)
        private set

    fun delete() {
        if (deleting) return
        deleting = true
        error = false
        viewModelScope.launch {
            try {
                when (repository.delete(id)) {
                    is Outcome.Success -> deleted = true
                    is Outcome.Failure -> error = true
                }
            } catch (exception: android.database.SQLException) {
                error = true
            } finally {
                deleting = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionDetailScreen(onBack: () -> Unit, onEdit: (String, TransactionType) -> Unit, viewModel: TransactionDetailViewModel = viewModel()) {
    val detail by viewModel.transaction.collectAsState()
    val item = detail.second
    var confirming by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel.deleted) { if (viewModel.deleted) onBack() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.transaction_details), style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(titleContentColor = MaterialTheme.colorScheme.primary),
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !viewModel.deleting) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_close))
                    }
                },
                actions = {
                    IconButton(onClick = { confirming = true }, enabled = item != null && !viewModel.deleting) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.transaction_delete), tint = MaterialTheme.colorScheme.error)
                    }
                },
            )
        },
        bottomBar = {
            item?.transaction?.let { transaction ->
                Surface(tonalElevation = 1.dp) {
                    Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                        Button(
                            onClick = { onEdit(transaction.id, transaction.type) },
                            enabled = !viewModel.deleting,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.transaction_edit))
                        }
                    }
                }
            }
        },
    ) { padding ->
        val current = item
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (detail.first) Text(stringResource(R.string.transaction_missing)) else CircularProgressIndicator()
            }
        } else {
            val transaction = current.transaction
            val category = categoryName(current.category)
            val context = LocalContext.current
            val date = DateUtils.formatDateTime(context, transaction.transactionDate,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_TIME)
            val bangla = LocalConfiguration.current.locales[0].language == "bn"
            val amount = Money.format(transaction.amountMinor, transaction.currencyCode, localizeDigits = bangla, showDecimalsForWholeAmounts = false)
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val income = transaction.type == TransactionType.INCOME
                    Surface(
                        modifier = Modifier.size(64.dp), shape = CircleShape,
                        color = if (income) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        contentColor = if (income) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) { CategorySymbol(current.category, Modifier.size(32.dp)) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(amount, style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center)
                    Text(stringResource(if (transaction.type == TransactionType.INCOME) R.string.home_income else R.string.transaction_expense_label),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DetailCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        DetailContent(stringResource(R.string.transaction_description), transaction.title.ifBlank { category })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.transaction_category), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { CategorySymbol(current.category, Modifier.size(18.dp)) }
                                }
                                Text(category, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    DetailValue(stringResource(R.string.transaction_date_time), date, Modifier.weight(1f))
                    DetailValue(stringResource(R.string.transaction_payment_method), stringResource(when (transaction.paymentMethod) {
                        PaymentMethod.CASH -> R.string.transaction_cash
                        PaymentMethod.CARD -> R.string.transaction_card
                        PaymentMethod.MOBILE -> R.string.transaction_mobile
                    }), Modifier.weight(1f))
                }
                if (!transaction.note.isNullOrBlank()) DetailCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.transaction_note), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(transaction.note, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (viewModel.error) Text(stringResource(R.string.transaction_error_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirming && item != null) {
        val transaction = item.transaction
        val amount = Money.format(transaction.amountMinor, transaction.currencyCode,
            localizeDigits = LocalConfiguration.current.locales[0].language == "bn", showDecimalsForWholeAmounts = false)
        Dialog(onDismissRequest = { confirming = false }) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Column(
                    Modifier.widthIn(max = 340.dp).verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Warning, contentDescription = null)
                        }
                    }
                    Text(stringResource(R.string.transaction_delete_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        stringResource(if (transaction.type == TransactionType.EXPENSE) R.string.transaction_delete_expense_effect else R.string.transaction_delete_income_effect, amount),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirming = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.transaction_cancel))
                        }
                        Button(
                            onClick = { confirming = false; viewModel.delete() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                        ) { Text(stringResource(R.string.transaction_delete_action)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailValue(label: String, value: String, modifier: Modifier = Modifier) {
    DetailCard(modifier) {
        Box(Modifier.padding(16.dp)) { DetailContent(label, value) }
    }
}

@Composable
private fun DetailCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)),
        content = content,
    )
}

@Composable
private fun DetailContent(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
