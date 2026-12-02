package com.bappi.planningpocket.ui.settings

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.export.ImportRepository
import kotlinx.coroutines.*
import java.io.IOException

internal class ImportViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as PlanningPocketApp).container.importRepository
    var busy by mutableStateOf(false)
        private set
    var pending by mutableStateOf<ImportRepository.Backup?>(null)
        private set
    var message by mutableStateOf<Int?>(null)
        private set
    var result by mutableStateOf<ImportRepository.Result?>(null)
        private set

    fun cancel() { if (!busy) pending = null }
    fun read(uri: Uri) = perform {
        pending = null
        pending = withContext(Dispatchers.IO) {
            val input = getApplication<Application>().contentResolver.openInputStream(uri) ?: throw IOException()
            val text = input.bufferedReader(Charsets.UTF_8).use { reader ->
                val content = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    require(content.length + count <= 10_000_000)
                    content.append(buffer, 0, count)
                }
                content.toString()
            }
            repository.parse(text)
        }
    }
    fun restore() {
        val backup = pending ?: return
        perform {
            result = withContext(Dispatchers.IO) { repository.restore(backup) }
            pending = null
            // Restore is already committed; scheduling failure must not report a rolled-back import.
            try { (getApplication<Application>() as PlanningPocketApp).container.reminderManager.refresh() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* App startup and the reminders screen retry scheduling. */ }
        }
    }
    private fun perform(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        result = null
        viewModelScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { pending = null; message = R.string.import_error }
            finally { busy = false }
        }
    }
}
