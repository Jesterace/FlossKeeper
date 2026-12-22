package com.jesterace.flosskeeper

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.Backup
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Saves and restores through the real menu; only the phone's file picker is faked. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class BackupTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val sample = mapOf(
        "310" to InventoryEntry(2, 1, "Zoë's border 🧵", Amount.PartlyUsed),
        "Blanc" to InventoryEntry(0, 3),
        "666" to InventoryEntry(notes = "buy this"),
    )

    private fun start(): FlossViewModel {
        val vm = FlossViewModel(app)
        vm.repository.replaceAll(sample)
        compose.setContent { FlossKeeperTheme(dark = false) { FlossKeeperApp(vm) } }
        return vm
    }

    private fun menu(item: String) {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText(item).performClick()
        compose.waitForIdle()
    }

    private fun pickerReturns(file: File): Intent {
        val shadow = shadowOf(compose.activity)
        val asked = shadow.nextStartedActivityForResult
        compose.runOnUiThread {
            shadow.receiveResult(asked.intent, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        }
        return asked.intent
    }

    private fun waitForText(text: String) = compose.waitUntil(5000) {
        compose.waitForIdle()
        runCatching { compose.onNodeWithText(text, substring = true).assertExists() }.isSuccess
    }

    @Test fun saveThenRestoreThenUndo() {
        val vm = start()
        val file = File(app.cacheDir, "backup.txt").apply { writeText("x".repeat(5000)) }

        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Restore backup").assertExists()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        captureScreenRoboImage("screenshots/app/backup_menu.png")
        compose.onNodeWithText("Save backup").performClick()
        val asked = pickerReturns(file)
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, asked.action)
        assertTrue(asked.getStringExtra(Intent.EXTRA_TITLE)!!.matches(Regex("FlossKeeper-backup-\\d{4}-\\d\\d-\\d\\d\\.txt")))
        waitForText("Backup saved.")
        assertEquals(sample, Backup.read(file.readText()))

        val changed = mapOf("321" to InventoryEntry(1, 0))
        vm.repository.replaceAll(changed)
        menu("Restore backup")
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, pickerReturns(file).action)
        waitForText("Restore this backup?")
        assertEquals(changed, vm.stash.value)
        captureScreenRoboImage("screenshots/app/backup_confirm.png")
        compose.onNodeWithText("Replace").performClick()
        waitForText("Backup restored.")
        captureScreenRoboImage("screenshots/app/backup_restored.png")
        assertEquals(sample, vm.stash.value)
        assertEquals(sample, FlossViewModel(app).stash.value) // still there after a restart

        compose.onNodeWithText("Undo").performClick()
        compose.waitUntil(5000) { vm.stash.value == changed }
    }

    @Test fun cancelAndWrongFileChangeNothing() {
        val vm = start()
        val good = File(app.cacheDir, "good.txt").apply { writeText(Backup.write(emptyMap())) }
        menu("Restore backup"); pickerReturns(good)
        waitForText("Restore this backup?")
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(sample, vm.stash.value)

        val wrong = File(app.cacheDir, "holiday.txt").apply { writeText("hello") }
        menu("Restore backup"); pickerReturns(wrong)
        waitForText("isn't a FlossKeeper backup")
        assertEquals(sample, vm.stash.value)

        vm.backupMessage.value = null
        menu("Restore backup"); pickerReturns(File(app.cacheDir, "gone.txt"))
        waitForText("Couldn't open that file")
        assertEquals(sample, vm.stash.value)
    }

    @Test fun rejectsEveryCutOffOrForeignFile() {
        val text = Backup.write(sample)
        for (end in text.indices) {
            assertThrows("cut at $end", Backup.BadBackup::class.java) { Backup.read(text.take(end)) }
        }
        assertThrows(Backup.BadBackup::class.java) { Backup.read(text.replace("v2", "v3")) }
        assertThrows(Backup.BadBackup::class.java) { Backup.read("# FlossKeeper stash\n310\t1\t0\t\n") }
        assertEquals(sample, Backup.read(text.replace("\n", "\r\n")))
    }
}
