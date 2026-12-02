package com.bappi.planningpocket.ui.goals

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.GoalEntity
import com.bappi.planningpocket.domain.money.Money
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

internal class GoalsViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as PlanningPocketApp).container.goalDao
    val defaultCurrency get() = (getApplication<Application>() as PlanningPocketApp).container.settings.currency.value
    val goals = dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    fun clearError() { error = null }

    fun save(original: GoalEntity?, name: String, target: String, currency: String, date: Long?, note: String, icon: String, done: () -> Unit) {
        val code = original?.currencyCode ?: currency
        val amount = Money.parseToMinor(target, code)
        if (name.isBlank() || name.trim().length > 100 || note.length > 1000 || code !in Money.SUPPORTED_CURRENCIES || amount == null || amount !in 1..LIMIT) {
            error = R.string.goal_invalid
            return
        }
        perform(done) {
            val now = System.currentTimeMillis()
            if (original == null) dao.insert(GoalEntity(UUID.randomUUID().toString(), name.trim(), amount, 0, code, date, note.trim(), icon, now, now))
            else check(dao.edit(original.id, name.trim(), amount, date, note.trim(), icon, now) == 1)
        }
    }

    fun contribute(goal: GoalEntity, input: String, done: () -> Unit) {
        val amount = Money.parseToMinor(input, goal.currencyCode)
        if (amount == null || amount !in 1..LIMIT) { error = R.string.goal_invalid_amount; return }
        perform(done) {
            if (dao.contribute(goal.id, amount, System.currentTimeMillis(), LIMIT) == 0) error = R.string.goal_unavailable_funds
        }
    }

    fun delete(goal: GoalEntity, done: () -> Unit) = perform(done) { dao.delete(goal.id) }

    private fun perform(done: () -> Unit, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try { action(); if (error == null) done() }
            catch (e: android.database.SQLException) { error = R.string.goal_save_error }
            catch (e: IllegalStateException) { error = R.string.goal_save_error }
            finally { busy = false }
        }
    }
    companion object { const val LIMIT = 99_999_999_999_999L }
}
