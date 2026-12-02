package com.bappi.planningpocket.ui.notes

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.NoteEntity

@Composable
internal fun NotesScreen(createRequested: Boolean, onCreateHandled: () -> Unit, model: NotesViewModel = viewModel()) {
    val notes by model.notes.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(createRequested) {
        if (createRequested) { model.clearError(); creating = true; onCreateHandled() }
    }
    val filtered = notes.orEmpty().filter { it.title.contains(query.trim(), ignoreCase = true) || it.body.contains(query.trim(), ignoreCase = true) }
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(stringResource(R.string.nav_notes), Modifier.padding(top = 24.dp), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.note_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = 16.dp), label = { Text(stringResource(R.string.note_search)) }, singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, null) }, trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, stringResource(R.string.note_clear_search)) }
            })
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (notes == null) item { CircularProgressIndicator() }
            else if (filtered.isEmpty()) item { Text(stringResource(if (query.isBlank()) R.string.note_empty else R.string.note_no_results), Modifier.padding(vertical = 24.dp)) }
            items(filtered, key = { it.id }) { note ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .3f))) {
                    Column(Modifier.fillMaxWidth().clickable { model.clearError(); editingId = note.id }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(note.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (note.body.isNotBlank()) Text(note.body, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(DateUtils.formatDateTime(context, note.updatedAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { model.clearError(); deleteId = note.id }) { Text(stringResource(R.string.note_delete), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    val original = notes?.find { it.id == editingId }
    if (creating || original != null) key(creating, editingId) {
        NoteEditor(original, model) { creating = false; editingId = null; query = "" }
    }
    notes?.find { it.id == deleteId }?.let { note ->
        AlertDialog(onDismissRequest = { if (!model.busy) deleteId = null }, title = { Text(stringResource(R.string.note_delete)) }, text = {
            Column { Text(stringResource(R.string.note_delete_confirm, note.title)); model.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) } }
        }, confirmButton = { TextButton(enabled = !model.busy, onClick = { model.delete(note) { deleteId = null } }) { Text(stringResource(R.string.transaction_delete_action)) } }, dismissButton = { TextButton(enabled = !model.busy, onClick = { deleteId = null }) { Text(stringResource(R.string.transaction_cancel)) } })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditor(original: NoteEntity?, model: NotesViewModel, onClose: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(original?.title.orEmpty()) }
    var body by rememberSaveable { mutableStateOf(original?.body.orEmpty()) }
    var discard by rememberSaveable { mutableStateOf(false) }
    val dirty = title != original?.title.orEmpty() || body != original?.body.orEmpty()
    fun close() { if (!model.busy) { if (dirty) discard = true else onClose() } }
    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, decorFitsSystemWindows = false)) {
        BackHandler { close() }
        Scaffold(modifier = Modifier.fillMaxSize().imePadding(), topBar = {
            TopAppBar(title = { Text(stringResource(if (original == null) R.string.note_create else R.string.note_edit)) }, navigationIcon = {
                IconButton(onClick = { close() }, enabled = !model.busy) { Icon(Icons.Outlined.Close, stringResource(R.string.action_close)) }
            }, actions = { TextButton(enabled = !model.busy, onClick = { model.save(original, title, body, onClose) }) { Text(stringResource(R.string.note_save)) } })
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(title, { title = it; model.clearError() }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.note_title)) }, enabled = !model.busy, singleLine = true)
                OutlinedTextField(body, { body = it; model.clearError() }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.note_body)) }, enabled = !model.busy, minLines = 10)
                model.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        }
        if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text(stringResource(R.string.note_discard_title)) }, text = { Text(stringResource(R.string.note_discard_body)) }, confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.note_discard)) }
        }, dismissButton = { TextButton(onClick = { discard = false }) { Text(stringResource(R.string.note_keep_editing)) } })
    }
}
