package com.bappi.planningpocket.ui.settings

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.export.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

internal class ExportViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as PlanningPocketApp).container.exportRepository
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<Int?>(null)
        private set
    fun export(uri: Uri, format: ExportFormat) {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val content = repository.render(format)
                    val stream = getApplication<Application>().contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(content) }
                }
                message = R.string.export_success
            } catch (e: IOException) { message = R.string.export_error }
            catch (e: SecurityException) { message = R.string.export_error }
            catch (e: android.database.SQLException) { message = R.string.export_error }
            catch (e: org.json.JSONException) { message = R.string.export_error }
            finally { busy = false }
        }
    }
}
