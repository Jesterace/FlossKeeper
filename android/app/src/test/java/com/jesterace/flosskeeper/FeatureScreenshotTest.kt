package com.jesterace.flosskeeper

import android.content.ClipboardManager
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.ui.CollectionScreen
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.PlannerScreen
import com.jesterace.flosskeeper.ui.ShoppingScreen
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Off-screen renders of filters, missing list and Pattern Planner (no emulator, no real display). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class FeatureScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val colors = DmcColors.parse(File("src/main/assets/dmc_colors.csv").readText())
    private val stash = mapOf(
        "310" to InventoryEntry(2, 0), "666" to InventoryEntry(0, 1),
        "321" to InventoryEntry(1, 1, "Christmas"), "01" to InventoryEntry(3, 2),
    )

    private fun clipboard() = ApplicationProvider.getApplicationContext<android.content.Context>()
        .getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text.toString()

    @Test fun filters() {
        var filter by mutableStateOf(FilterMode.All)
        compose.setContent {
            FlossKeeperTheme(dark = false) {
                Surface {
                    CollectionScreen(colors, stash, "", {}, { _, _ -> }, { _, _ -> }, { _, _ -> },
                        filter = filter, onFilterChange = { filter = it })
                }
            }
        }
        compose.onNodeWithText("Filter: All").performClick()
        compose.onNodeWithText("Owned (4)").performClick()
        compose.onNodeWithText("Filter: Owned").assertExists()
        compose.onNodeWithText("Showing 4 of ${colors.size} colours").assertExists()
        compose.onRoot().captureRoboImage("screenshots/filter_owned.png")
        filter = FilterMode.LowStock
        compose.onNodeWithText("Showing 1 of ${colors.size} colours").assertExists()
        compose.onRoot().captureRoboImage("screenshots/filter_low_stock.png")
    }

    /** Narrow window (like a 480 px Waydroid window): filter stays one line; every option is in the dropdown. */
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    @Test fun filtersWrapOnNarrowScreen() {
        compose.setContent {
            FlossKeeperTheme(dark = true) {
                Surface { CollectionScreen(colors, stash, "", {}, { _, _ -> }, { _, _ -> }, { _, _ -> }) }
            }
        }
        compose.onNodeWithText("Filter: All").assertIsDisplayed()
        compose.onRoot().captureRoboImage("screenshots/filters_narrow.png")
        compose.onNodeWithText("Filter: All").performClick()
        FilterMode.entries.forEach { mode ->
            compose.onNodeWithText("${mode.label} (", substring = true).assertIsDisplayed()
        }
        captureScreenRoboImage("screenshots/filters_menu_open.png")
    }

    @Test fun missingList() {
        compose.setContent { FlossKeeperTheme(dark = false) { Surface { ShoppingScreen(colors, stash) } } }
        compose.onNodeWithText("Owned: 4  ·  Missing: ${colors.size - 4}  ·  Total DMC: ${colors.size}").assertExists()
        compose.onNodeWithText("Copy list").performClick()
        compose.onNodeWithText("Missing colours list copied.").assertExists()
        assertTrue(clipboard().startsWith("FlossKeeper Missing Colors Shopping List"))
        compose.onRoot().captureRoboImage("screenshots/missing.png")
    }

    @Test fun planner() {
        var input by mutableStateOf("")
        compose.setContent {
            FlossKeeperTheme(dark = false) { Surface { PlannerScreen(colors, stash, input, { input = it }) } }
        }
        compose.onNodeWithText("No recognised DMC colours yet.").assertExists()
        compose.onRoot().captureRoboImage("screenshots/planner_empty.png")
        input = "310, 666, 550\nBlanc 3847"
        compose.onNodeWithText("Required: 5  ·  Owned: 2  ·  Need to buy: 3").assertExists()
        compose.onNodeWithText("Copy need-to-buy").performClick()
        assertTrue(clipboard().contains("DMC 550 - "))
        assertTrue(!clipboard().contains("DMC 310 - "))
        compose.onRoot().captureRoboImage("screenshots/planner.png")
    }
}
