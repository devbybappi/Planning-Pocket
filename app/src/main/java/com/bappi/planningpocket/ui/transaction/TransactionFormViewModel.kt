package com.bappi.planningpocket.ui.transaction

import android.app.Application
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.repository.Outcome
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.domain.transaction.TransactionError
import com.bappi.planningpocket.domain.transaction.TransactionInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import kotlinx.coroutines.launch

internal const val TransactionTypeArgument = "transactionType"

internal data class TransactionDraft(
    val amount: String = "",
    val currencyCode: String = Money.DEFAULT_CURRENCY,
    val categoryId: String? = null,
    val description: String = "",
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
)

internal sealed interface SaveTransactionState {
    data object Idle : SaveTransactionState
    data object Saving : SaveTransactionState
    data class OverBudget(val excess: Long, val currency: String) : SaveTransactionState
    data object Saved : SaveTransactionState
    data class Failed(@param:StringRes val message: Int) : SaveTransactionState
}

internal class TransactionFormViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    val type = TransactionType.valueOf(checkNotNull(savedStateHandle[TransactionTypeArgument]))
    private val transactionId: String? = savedStateHandle["transactionId"]
    val isEditing = transactionId != null
    private val container = (application as PlanningPocketApp).container
    fun newDraft() = TransactionDraft(currencyCode = container.settings.currency.value)
    val categories = container.categoryRepository.observeByType(type)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val original = transactionId?.let { id ->
        container.transactionRepository.observeById(id).map { true to it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false to null)
    }

    fun draftFor(transaction: com.bappi.planningpocket.data.local.entity.TransactionEntity) = TransactionDraft(
        amount = BigDecimal.valueOf(transaction.amountMinor, Money.fractionDigits(transaction.currencyCode)).toPlainString(),
        currencyCode = transaction.currencyCode,
        categoryId = transaction.categoryId,
        description = transaction.title,
        note = transaction.note.orEmpty(),
        dateMillis = transaction.transactionDate,
        paymentMethod = transaction.paymentMethod,
    )

    private val _saveState = MutableStateFlow<SaveTransactionState>(SaveTransactionState.Idle)
    val saveState = _saveState.asStateFlow()

    fun clearError() {
        if (_saveState.value is SaveTransactionState.Failed) {
            _saveState.value = SaveTransactionState.Idle
        }
    }

    fun save(draft: TransactionDraft) {
        if (_saveState.value == SaveTransactionState.Saving ||
            _saveState.value == SaveTransactionState.Saved || _saveState.value is SaveTransactionState.OverBudget
        ) return

        val amount = Money.parseToMinor(draft.amount, draft.currencyCode)
        if (amount == null) {
            _saveState.value = SaveTransactionState.Failed(R.string.transaction_error_amount)
            return
        }
        val categoryId = draft.categoryId
        if (categoryId == null) {
            _saveState.value = SaveTransactionState.Failed(R.string.transaction_error_category)
            return
        }
        val input = TransactionInput(
            type = type,
            amountMinor = amount,
            currencyCode = draft.currencyCode,
            categoryId = categoryId,
            title = draft.description,
            note = draft.note,
            transactionDate = draft.dateMillis,
            paymentMethod = draft.paymentMethod,
        )
        _saveState.value = SaveTransactionState.Saving
        viewModelScope.launch {
            _saveState.value = try {
                when (val result = container.saveTransaction(transactionId, input)) {
                    is Outcome.Failure -> SaveTransactionState.Failed(result.error.messageResource())
                    is Outcome.Success -> result.value?.let { SaveTransactionState.OverBudget(it, input.currencyCode) }
                        ?: SaveTransactionState.Saved
                }
            } catch (exception: SQLiteException) {
                Log.e("TransactionForm", "Could not save the transaction", exception)
                SaveTransactionState.Failed(R.string.transaction_error_save)
            }
        }
    }
}

@StringRes
private fun TransactionError.messageResource() = when (this) {
    TransactionError.AMOUNT_NOT_POSITIVE -> R.string.transaction_error_amount
    TransactionError.AMOUNT_TOO_LARGE -> R.string.transaction_error_amount_large
    TransactionError.INVALID_CURRENCY -> R.string.transaction_error_currency
    TransactionError.TITLE_TOO_LONG -> R.string.transaction_error_description
    TransactionError.NOTE_TOO_LONG -> R.string.transaction_error_note
    TransactionError.CATEGORY_NOT_FOUND, TransactionError.CATEGORY_TYPE_MISMATCH ->
        R.string.transaction_error_category
    TransactionError.TRANSACTION_NOT_FOUND -> R.string.transaction_error_save
}
