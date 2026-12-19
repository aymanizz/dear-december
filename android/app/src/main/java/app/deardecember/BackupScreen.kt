package app.deardecember

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun BackupScreen(store: LocalStore) {
    Text("Save a copy of your goals, activity, preferences, letters and memories. Choose a private location in Files. Backups are manual and can be restored on Android only.")
    BackupActions(store, allowExport = true)
}

@Composable
fun DeleteData(store: LocalStore) {
    HorizontalDivider()
    Text("Start over", style = MaterialTheme.typography.titleMedium)
    Text("Remove the journal and reminders from this device. Any backup files you saved separately will remain.")
    var deleting by remember { mutableStateOf(false) }
    TextButton({ deleting = true }, enabled = !store.busy,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
        Text("Delete all data")
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Delete all local data?") },
        text = { Text("All goals, progress, letters, memories, preferences and reminders on this device will be lost. This cannot be undone.") },
        confirmButton = {
            TextButton({ deleting = false; store.replaceAll(null) }, enabled = !store.busy) {
                Text("Delete all data", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } }
    )
}

@Composable
fun BackupActions(store: LocalStore, allowExport: Boolean = false) {
    val resolver = LocalContext.current.contentResolver
    var saving by remember { mutableStateOf(false) }
    var candidate by remember { mutableStateOf<Journal?>(null) }
    var transferring by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun transfer(uri: Uri, export: Boolean) {
        if (transferring || store.busy) return
        transferring = true
        message = ""
        val current = store.data
        scope.launch {
            try {
                val imported = withContext(Dispatchers.IO) {
                    require(uri.scheme == "content")
                    if (export) {
                        val bytes = JournalBackup.export(requireNotNull(current))
                        checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                        null
                    } else {
                        checkNotNull(resolver.openInputStream(uri)).use(JournalBackup::read)
                    }
                }
                candidate = imported
                if (export) message = "Backup saved."
            } catch (e: CancellationException) {
                throw e
            } catch (e: JournalBackup.TooLarge) {
                message = "Backup exceeds the 16 MiB limit. Your journal is unchanged."
            } catch (e: JournalBackup.Incompatible) {
                message = "Choose a supported Dear December Android backup. Your journal is unchanged."
            } catch (e: Exception) {
                message = if (export) "Could not save the backup. Try another location."
                else "Could not read a valid Android backup. Your journal is unchanged."
            } finally { transferring = false }
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let { uri -> transfer(uri, true) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { uri -> transfer(uri, false) }
    }
    fun pick(action: () -> Unit) {
        message = ""
        try { action() } catch (_: ActivityNotFoundException) { message = "No file picker is available." }
    }
    if (allowExport) {
        Button({ saving = true }, wide, enabled = !store.busy) { Text("Save backup") }
    }
    OutlinedButton({ pick { open.launch(arrayOf("*/*")) } }, wide, enabled = !store.busy) {
        Text("Restore backup")
    }
    if (saving) AlertDialog(
        onDismissRequest = { saving = false },
        title = { Text("Save an unencrypted backup?") },
        text = { Text("Anyone with the JSON file can read your entire journal, including sealed letters. If you choose a cloud folder, its provider may upload this copy.") },
        confirmButton = {
            TextButton({ saving = false; pick { create.launch("Dear-December-${LocalDate.now()}.json") } }) {
                Text("Choose location")
            }
        },
        dismissButton = { TextButton({ saving = false }) { Text("Cancel") } }
    )
    candidate?.let { journal ->
        AlertDialog(
            onDismissRequest = { candidate = null },
            title = { Text("Replace your journal?") },
            text = { Text("This Android backup contains ${journal.goals.size} goals and ${journal.goals.sumOf { it.entries.size }} entries. It will replace all local data, including your letters, preferences and reminders. This cannot be undone.") },
            confirmButton = {
                TextButton({ candidate = null; store.replaceAll(journal) }, enabled = !store.busy) {
                    Text("Replace journal")
                }
            },
            dismissButton = { TextButton({ candidate = null }) { Text("Cancel") } }
        )
    }
    if (transferring || store.busy) Dialog(onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = MaterialTheme.shapes.large) { CircularProgressIndicator(Modifier.padding(24.dp)) }
    }
    if (message.isNotEmpty()) AlertDialog(onDismissRequest = { message = "" },
        text = { Text(message) }, confirmButton = { TextButton({ message = "" }) { Text("OK") } })
}
