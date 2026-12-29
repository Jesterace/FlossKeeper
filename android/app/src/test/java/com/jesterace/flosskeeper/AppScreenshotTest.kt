package com.jesterace.flosskeeper

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import com.jesterace.flosskeeper.ui.ThemeColor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Off-screen renders of the whole app with its header and tabs (no emulator, no real display). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun app(dark: Boolean, color: ThemeColor = ThemeColor.Plum, owned: Boolean = true): FlossViewModel {
        val vm = FlossViewModel(ApplicationProvider.getApplicationContext<Application>())
        if (vm.stash.value.isEmpty()) {
            vm.adjustBobbins("310", 2); vm.adjustSkeins("310", 1)
            vm.adjustBobbins("321", 1); vm.setNotes("321", "Winter fox border"); vm.setAmount("321", Amount.PartlyUsed)
            vm.adjustBobbins("3843", 1)
            vm.adjustBobbins("745", 3); vm.adjustSkeins("745", 1)
            vm.adjustSkeins("909", 1); vm.setAmount("909", Amount.NearlyEmpty)
            vm.adjustBobbins("3608", 2)
        }
        if (owned) vm.filter.value = FilterMode.Owned
        compose.setContent {
            FlossKeeperTheme(dark = dark, color = color) { FlossKeeperApp(vm, themeColor = color) }
        }
        compose.waitForIdle()
        return vm
    }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("screenshots/app/$name.png")

    @Test fun ownedLight() { app(false); shot("owned_light") }
    @Test fun ownedDark() { app(true); shot("owned_dark") }
    @Test fun allColours() { app(false, owned = false); shot("all_light") }
    @Test fun oceanDark() { app(true, ThemeColor.Ocean, owned = false); shot("all_ocean_dark") }

    /** About the size of Jesterace's phone. */
    @Config(qualifiers = "w382dp-h850dp-xxhdpi")
    @Test fun slimRows() {
        val vm = app(true, owned = false)
        // A realistic mix: three-digit totals, notes and partly used amounts.
        vm.adjustBobbins("02", 1); vm.adjustSkeins("03", 337); vm.adjustBobbins("05", 1); vm.adjustSkeins("05", 2)
        vm.setNotes("05", "Winter fox border"); vm.setAmount("05", Amount.PartlyUsed); vm.adjustBobbins("08", 348)
        shot("slim_closed")
        compose.onNodeWithContentDescription("DMC 05 ", substring = true).performClick()
        shot("slim_open")
        compose.onNodeWithContentDescription("Add one Skeins, DMC 05").performClick()
        compose.onNodeWithContentDescription("DMC 05 ", substring = true).performClick()
        compose.onNodeWithContentDescription("Add one Skeins, DMC 05").assertDoesNotExist()
        // Opening the last row on screen scrolls it fully into view.
        compose.onNodeWithContentDescription("DMC 10 ", substring = true).performClick()
        compose.onNodeWithContentDescription("Add one Skeins, DMC 10").assertIsDisplayed()
        shot("slim_open_last")
    }

    @Test fun tabs() {
        app(false)
        compose.onNodeWithText("Missing").performClick()
        shot("missing")
        compose.onNodeWithText("Planner").performClick()
        shot("planner")
    }

    @Test fun summaryAndCounters() {
        app(false)
        compose.onNodeWithContentDescription("Owned: 6 colours, Bobbins: 9, Skeins: 3").assertExists()
        compose.onNodeWithContentDescription("DMC 310 ", substring = true).performClick()
        compose.onNodeWithContentDescription("Add one Skeins, DMC 310").performClick()
        compose.onNodeWithContentDescription("Owned: 6 colours, Bobbins: 9, Skeins: 4").assertExists()
    }

    @Test fun themeDialog() {
        app(false)
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Theme").performClick()
        captureScreenRoboImage("screenshots/app/theme_dialog.png")
    }
}
