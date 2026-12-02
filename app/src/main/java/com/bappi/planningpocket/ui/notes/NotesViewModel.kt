package com.bappi.planningpocket.ui.notes

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

internal class NotesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as PlanningPocketApp).container.noteDao
    val notes = dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    fun clearError() { error = null }
    fun save(original: NoteEntity?, title: String, body: String, done: () -> Unit) {
        if (title.isBlank() || title.trim().length > 100 || body.length > 10000) {
            error = R.string.note_invalid
            return
        }
        perform(done) {
            val now = System.currentTimeMillis()
            if (original == null) dao.insert(NoteEntity(UUID.randomUUID().toString(), title.trim(), body.trim(), now, now))
            else check(dao.edit(original.id, title.trim(), body.trim(), now) == 1)
        }
    }
    fun delete(note: NoteEntity, done: () -> Unit) = perform(done) { dao.delete(note.id) }
    private fun perform(done: () -> Unit, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try { action(); done() }
            catch (e: android.database.SQLException) { error = R.string.note_save_error }
            catch (e: IllegalStateException) { error = R.string.note_save_error }
            finally { busy = false }
        }
    }
}
