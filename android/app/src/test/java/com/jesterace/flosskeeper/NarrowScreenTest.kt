package com.jesterace.flosskeeper

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.takahirom.roborazzi.captureRoboImage
import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.InventoryEntry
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

/** Small phone (320dp wide) with large text: every counter button must still be usable. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.3f)
class NarrowScreenTest {
    @get:Rule val compose = createComposeRule()
    private val colors = DmcColors.parse(File("src/main/assets/dmc_colors.csv").readText())

    @Test fun countersFitOnSmallScreenWithLargeText() {
        var stash by mutableStateOf(mapOf("310" to InventoryEntry(2, 1)))
        compose.setContent {
            FlossKeeperTheme(dark = false) {
                CollectionScreen(colors, stash, "310", {},
                    { c, d -> stash = stash + (c to stash.getValue(c).copy(bobbins = stash.getValue(c).bobbins + d)) },
                    { c, d -> stash = stash + (c to stash.getValue(c).copy(skeins = stash.getValue(c).skeins + d)) },
                    { _, _ -> })
            }
        }
        compose.onNodeWithContentDescription("DMC 310 ", substring = true).performClick()
        compose.onRoot().captureRoboImage("screenshots/app/narrow_large_text.png")
        for (d in listOf("Add one Skeins, DMC 310", "Remove one Skeins, DMC 310", "Add one Bobbins, DMC 310")) {
            val size = compose.onNodeWithContentDescription(d).assertIsDisplayed().fetchSemanticsNode().size
            assertTrue("$d is squashed: $size", size.width >= 70)
        }
        compose.onNodeWithContentDescription("Add one Skeins, DMC 310").performClick()
        assertEquals(2, stash.getValue("310").skeins)
    }
}
