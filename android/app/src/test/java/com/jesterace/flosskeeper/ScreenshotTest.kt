package com.jesterace.flosskeeper

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.takahirom.roborazzi.captureRoboImage
import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.ui.CollectionScreen
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the Collection screen off-screen (no emulator, no real display) and saves PNGs. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val colors = DmcColors.parse(File("src/main/assets/dmc_colors.csv").readText())

    @Test fun collectionScreen() {
        var stash by mutableStateOf(
            mapOf("01" to InventoryEntry(2, 1, "Project: winter fox"), "03" to InventoryEntry(0, 1)),
        )
        var search by mutableStateOf("")
        compose.setContent {
            FlossKeeperTheme(dark = false) {
                CollectionScreen(
                    colors = colors, stash = stash, search = search,
                    onSearchChange = { search = it },
                    onBobbins = { c, d -> val e = stash[c] ?: InventoryEntry(); stash = stash + (c to e.copy(bobbins = (e.bobbins + d).coerceAtLeast(0))) },
                    onSkeins = { c, d -> val e = stash[c] ?: InventoryEntry(); stash = stash + (c to e.copy(skeins = (e.skeins + d).coerceAtLeast(0))) },
                    onNotes = { _, _ -> },
                )
            }
        }
        compose.onRoot().captureRoboImage("screenshots/collection.png")
        compose.onNodeWithContentDescription("DMC 02 ", substring = true).performClick()
        compose.onNodeWithContentDescription("Add one Bobbins, DMC 02").performClick()
        compose.onNodeWithContentDescription("Add one Bobbins, DMC 02").performClick()
        compose.onNodeWithContentDescription("Owned: 3 colours, Bobbins: 4, Skeins: 2").assertExists()
        compose.onNodeWithContentDescription("DMC 01 ", substring = true).performClick()
        compose.onNodeWithContentDescription("Notes for DMC 01").performClick()
        compose.onRoot().captureRoboImage("screenshots/notes_open.png")
        search = "red"
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/search_red.png")
    }

    @Test fun notesEditStaysVisibleDuringNoteSearch() {
        var stash by mutableStateOf(mapOf("310" to InventoryEntry(1, 0, "border")))
        compose.setContent {
            FlossKeeperTheme(dark = false) {
                CollectionScreen(colors, stash, "border", {}, { _, _ -> }, { _, _ -> },
                    { c, n -> stash = stash + (c to stash.getValue(c).copy(notes = n)) })
            }
        }
        compose.onNodeWithContentDescription("DMC 310 ", substring = true).performClick()
        compose.onNodeWithContentDescription("Notes for DMC 310").performClick()
        compose.onNodeWithText("Notes").performTextReplacement("x")
        compose.onNodeWithContentDescription("Notes for DMC 310").assertExists()
        org.junit.Assert.assertEquals("x", stash.getValue("310").notes)
    }

    @Test fun darkTheme() {
        compose.setContent {
            FlossKeeperTheme(dark = true) {
                androidx.compose.material3.Surface {
                    CollectionScreen(colors.drop(100), mapOf("310" to InventoryEntry(1, 1)), "", {}, { _, _ -> }, { _, _ -> }, { _, _ -> })
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/dark.png")
    }
}
