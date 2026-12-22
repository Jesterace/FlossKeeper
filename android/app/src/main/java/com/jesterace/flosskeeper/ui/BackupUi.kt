package com.jesterace.flosskeeper.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jesterace.flosskeeper.data.Backup
import com.jesterace.flosskeeper.data.InventoryEntry
import java.time.LocalDate

/** Something to tell the user at the bottom of the screen; [undo] adds an Undo button. */
class BackupMessage(val text: String, val undo: Map<String, InventoryEntry>? = null)

class BackupActions(val save: () -> Unit, val restore: () -> Unit)

/** Hooks up the phone's own "save file" and "open file" screens. */
@Composable
fun rememberBackupActions(viewModel: FlossViewModel): BackupActions {
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.saveBackup(uri)
    }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.openBackup(uri)
    }
    fun launch(start: () -> Unit) = try {
        start()
    } catch (e: ActivityNotFoundException) {
        viewModel.backupMessage.value = BackupMessage("This device has no file picker.")
    }
    return BackupActions(
        save = {
            if (viewModel.stash.value.isEmpty()) {
                viewModel.backupMessage.value = BackupMessage("Nothing to back up yet.")
            } else {
                launch { saver.launch(Backup.fileName(LocalDate.now().toString())) }
            }
        },
        // Cloud apps label text files differently, so every file is offered and then checked.
        restore = { launch { opener.launch(arrayOf("*/*")) } },
    )
}

/** The "replace your collection?" question and the result messages. */
@Composable
fun BackupFeedback(viewModel: FlossViewModel, snackbar: SnackbarHostState) {
    val pending by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val stash by viewModel.stash.collectAsStateWithLifecycle()
    val message by viewModel.backupMessage.collectAsStateWithLifecycle()

    pending?.let { backup ->
        AlertDialog(
            onDismissRequest = viewModel::cancelRestore,
            title = { Text("Restore this backup?") },
            text = {
                Text("Backup: ${summary(backup)}\nIn the app now: ${summary(stash)}\n\nThe backup replaces what's in the app now.")
            },
            confirmButton = { TextButton(onClick = viewModel::confirmRestore) { Text("Replace") } },
            dismissButton = { TextButton(onClick = viewModel::cancelRestore) { Text("Cancel") } },
        )
    }
    LaunchedEffect(message) {
        val m = message ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(
            m.text,
            actionLabel = if (m.undo != null) "Undo" else null,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed && m.undo != null) viewModel.repository.replaceAll(m.undo)
        viewModel.backupMessage.compareAndSet(m, null)
    }
}

private fun summary(stash: Map<String, InventoryEntry>): String {
    fun n(count: Int, word: String) = "$count $word" + if (count == 1) "" else "s"
    return listOf(
        n(stash.values.count { it.isOwned }, "colour"),
        n(stash.values.sumOf { it.bobbins }, "bobbin"),
        n(stash.values.sumOf { it.skeins }, "skein"),
    ).joinToString(", ")
}
