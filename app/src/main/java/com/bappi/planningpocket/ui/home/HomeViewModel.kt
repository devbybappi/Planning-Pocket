package com.bappi.planningpocket.ui.home

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.data.local.entity.MonthlyBudgetEntity
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.repository.PeriodSummary
import com.bappi.planningpocket.domain.money.Money
import com.bappi.planningpocket.domain.time.TimeRange
import com.bappi.planningpocket.domain.time.DateRanges
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class SpendingSlice(val category: CategoryEntity?, val amountMinor: Long)

internal data class HomeSummary(
    val balance: PeriodSummary,
    val spending: List<SpendingSlice>,
    val monthlyExpense: Long,
    val monthlyBudget: Long?,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val container = (application as PlanningPocketApp).container
    private val repository = container.transactionRepository
    val profile = container.settings.profile
    val currency = savedStateHandle.getStateFlow("home_currency", Money.DEFAULT_CURRENCY)
    private val currentMonth = MutableStateFlow(DateRanges.month(System.currentTimeMillis()))
    var budgetSaveError by mutableStateOf(false)
        private set

    val summary = combine(currency, currentMonth) { code, month -> code to month }.flatMapLatest { (code, month) ->
        combine(
            repository.observeBalance(code),
            repository.observeTotalsByCategory(TransactionType.EXPENSE, code, TimeRange.ALL),
            container.categoryRepository.observeByType(TransactionType.EXPENSE),
            repository.observeSummary(code, month),
            container.monthlyBudgetDao.observe(code),
        ) { balance, totals, categories, monthlySummary, budget ->
            val categoriesById = categories.associateBy { it.id }
            val spending = if (totals.size > 4) {
                val namedTotals = totals.filter { it.categoryId != "default_expense_other" }
                val largest = namedTotals.take(3)
                val grouped = totals.filter { total -> largest.none { it.categoryId == total.categoryId } }
                largest.map { SpendingSlice(categoriesById[it.categoryId], it.totalMinor) } +
                    SpendingSlice(null, grouped.sumOf { it.totalMinor })
            } else {
                totals.map { SpendingSlice(categoriesById[it.categoryId], it.totalMinor) }
            }
            HomeSummary(balance, spending, monthlySummary.expenseMinor, budget?.amountMinor)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val recent = repository.observeRecent().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )

    fun selectCurrency(code: String) {
        savedStateHandle["home_currency"] = code
    }

    fun refreshMonth() {
        currentMonth.value = DateRanges.month(System.currentTimeMillis())
    }

    fun clearBudgetError() { budgetSaveError = false }

    fun saveMonthlyBudget(code: String, amountMinor: Long) {
        budgetSaveError = false
        viewModelScope.launch {
            try {
                container.monthlyBudgetDao.save(MonthlyBudgetEntity(code, amountMinor))
            } catch (_: SQLiteException) {
                budgetSaveError = true
            }
        }
    }
}
