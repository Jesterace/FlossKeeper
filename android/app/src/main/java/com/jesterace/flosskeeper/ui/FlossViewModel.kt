package com.jesterace.flosskeeper.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.Backup
import com.jesterace.flosskeeper.data.DmcColor
import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.data.FlossRepository
import com.jesterace.flosskeeper.data.InventoryEntry
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FlossViewModel(app: Application) : AndroidViewModel(app) {
    val colors: List<DmcColor> =
        DmcColors.parse(app.assets.open(DmcColors.ASSET_NAME).bufferedReader().use { it.readText() })

    val repository = FlossRepository(File(app.filesDir, "stash.tsv"))
    val stash: StateFlow<Map<String, InventoryEntry>> = repository.stash

    val search = MutableStateFlow("")
    val filter = MutableStateFlow(FilterMode.All)
    val patternInput = MutableStateFlow("")

    fun adjustBobbins(code: String, delta: Int) = repository.adjustBobbins(code, delta)
    fun adjustSkeins(code: String, delta: Int) = repository.adjustSkeins(code, delta)
    fun setAmount(code: String, amount: Amount) = repository.setAmount(code, amount)
    fun setNotes(code: String, notes: String) = repository.setNotes(code, notes)

    /** A backup that was opened and checked, waiting for the user to confirm. */
    val pendingRestore = MutableStateFlow<Map<String, InventoryEntry>?>(null)
    val backupMessage = MutableStateFlow<BackupMessage?>(null)

    fun saveBackup(uri: Uri) {
        val text = Backup.write(stash.value)
        fileJob("Couldn't save the backup. Try another place.") {
            withContext(Dispatchers.IO) {
                // "wt" clears an older, longer backup when the user picks the same file.
                val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("no output")
                out.use { it.write(text.toByteArray()) }
            }
            backupMessage.value = BackupMessage("Backup saved.")
        }
    }

    fun openBackup(uri: Uri) = fileJob("Couldn't open that file. Nothing was changed.") {
        pendingRestore.value = withContext(Dispatchers.IO) { Backup.read(readText(uri)) }
    }

    fun confirmRestore() {
        val backup = pendingRestore.value ?: return
        val before = stash.value
        pendingRestore.value = null
        repository.replaceAll(backup)
        backupMessage.value = BackupMessage("Backup restored.", undo = before)
    }

    fun cancelRestore() { pendingRestore.value = null }

    private val resolver get() = getApplication<Application>().contentResolver

    /** Reads a little past the limit at most, so picking a video by mistake can't fill the memory. */
    private fun readText(uri: Uri): String {
        val input = resolver.openInputStream(uri) ?: throw IOException("no input")
        val bytes = ByteArrayOutputStream()
        input.use {
            val buffer = ByteArray(8192)
            while (bytes.size() <= Backup.MAX_BYTES) {
                val n = it.read(buffer)
                if (n < 0) break
                bytes.write(buffer, 0, n)
            }
        }
        if (bytes.size() > Backup.MAX_BYTES) {
            throw Backup.BadBackup("That isn't a FlossKeeper backup. Nothing was changed.")
        }
        return bytes.toString("UTF-8")
    }

    private fun fileJob(failure: String, work: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Backup.BadBackup) {
                backupMessage.value = BackupMessage(e.message ?: failure)
            } catch (e: Exception) {
                // File apps can throw almost anything (no network, no permission, file gone).
                backupMessage.value = BackupMessage(failure)
            }
        }
    }
}
