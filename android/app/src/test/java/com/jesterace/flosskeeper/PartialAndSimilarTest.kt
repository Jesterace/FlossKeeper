package com.jesterace.flosskeeper

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.ColorMatch
import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.data.StashQueries
import com.jesterace.flosskeeper.data.StashTsv
import com.jesterace.flosskeeper.ui.CollectionScreen
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Partial amounts and closest colours: data checks plus off-screen renders (no real display). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-mdpi")
class PartialAndSimilarTest {
    @get:Rule val compose = createComposeRule()
    private val colors = DmcColors.parse(File("src/main/assets/dmc_colors.csv").readText())

    @Test fun amountSavesAndOldFilesStillLoad() {
        val stash = mapOf(
            "310" to InventoryEntry(2, 0, "border", Amount.NearlyEmpty),
            "666" to InventoryEntry(0, 1, amount = Amount.PartlyUsed),
            "321" to InventoryEntry(1, 0),
        )
        assertEquals(stash, StashTsv.read(StashTsv.write(stash)))
        val v1 = "# FlossKeeper collection v1\n# code\tbobbins\tskeins\tnotes\n310\t1\t0\tpartly used one\n"
        assertEquals(InventoryEntry(1, 0, "partly used one", Amount.Full), StashTsv.read(v1)["310"])
        assertEquals(2, StashQueries.count(colors, stash, FilterMode.RunningLow))
    }

    @Test fun closestColoursMakeSense() {
        val m = ColorMatch(colors)
        val byCode = colors.associateBy { it.code }
        val near310 = m.closest(byCode.getValue("310")).map { it.code }
        assertTrue("310 -> $near310", near310.first() in setOf("3371", "939", "823", "934", "3021", "3799"))
        val near666 = m.closest(byCode.getValue("666")).map { it.code }
        println("310 -> $near310\n666 -> $near666\nBlanc -> ${m.closest(byCode.getValue("Blanc")).map { it.code }}")
        assertTrue("666 -> $near666", near666.any { it in setOf("321", "304", "349", "350", "817", "3801", "498") })
        assertEquals(6, near666.size)
        assertTrue(byCode.getValue("666") !in m.closest(byCode.getValue("666")))
    }

    @Test fun cardShowsAmountAndSimilar() {
        var stash by mutableStateOf(mapOf("310" to InventoryEntry(1, 1), "3371" to InventoryEntry(1, 0)))
        var search by mutableStateOf("310")
        compose.setContent {
            FlossKeeperTheme(dark = false) {
                Surface {
                    CollectionScreen(
                        colors, stash, search, { search = it }, { _, _ -> }, { _, _ -> }, { _, _ -> },
                        onAmount = { code, a -> stash = stash + (code to stash.getValue(code).copy(amount = a)) },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("DMC 310 ", substring = true).performClick()
        compose.onNodeWithText("Full").performClick()
        captureScreenRoboImage("screenshots/amount_menu.png")
        compose.onNodeWithText("Partly used").performClick()
        assertEquals(Amount.PartlyUsed, stash.getValue("310").amount)
        compose.onNodeWithContentDescription("DMC 310. Tap to show closest colours.").performClick()
        compose.onNodeWithText("Closest colours  (✓ = you own it)").assertExists()
        compose.onNodeWithText("✓3371").assertExists()
        compose.onRoot().captureRoboImage("screenshots/similar_open.png")
        compose.onNodeWithText("✓3371").performClick()
        assertEquals("3371", search)
    }
}
