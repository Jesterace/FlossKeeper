package com.jesterace.flosskeeper

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import com.jesterace.flosskeeper.ui.ThemeColor
import com.jesterace.flosskeeper.ui.ThemeMode
import com.jesterace.flosskeeper.ui.ThemePrefs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Off-screen renders of the theme picker and each colour theme (no emulator, no real display). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ThemeScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun pickerChangesTheme() {
        val vm = FlossViewModel(app)
        vm.adjustBobbins("310", 1)
        vm.adjustSkeins("321", 2)
        var mode by mutableStateOf(ThemeMode.Light)
        var color by mutableStateOf(ThemeColor.Plum)
        compose.setContent {
            FlossKeeperTheme(dark = mode == ThemeMode.Dark, color = color) {
                FlossKeeperApp(vm, mode, color, { mode = it }, { color = it })
            }
        }
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Theme").performClick()
        compose.onNodeWithText("Light or dark").assertExists()
        compose.onNodeWithText("Ocean").performClick()
        assertEquals(ThemeColor.Ocean, color)
        captureScreenRoboImage("screenshots/theme_picker.png")
        compose.onNodeWithText("Dark").performClick()
        assertEquals(ThemeMode.Dark, mode)
        captureScreenRoboImage("screenshots/theme_picker_dark.png")
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Light or dark").assertDoesNotExist()
    }

    @Test fun everyTheme() {
        val vm = FlossViewModel(app)
        vm.adjustBobbins("310", 1)
        vm.adjustSkeins("321", 2)
        var dark by mutableStateOf(false)
        var color by mutableStateOf(ThemeColor.Plum)
        compose.setContent { FlossKeeperTheme(dark = dark, color = color) { FlossKeeperApp(vm) } }
        for (c in ThemeColor.entries.filter { it != ThemeColor.Device }) {
            for (d in listOf(false, true)) {
                color = c; dark = d
                compose.waitForIdle()
                compose.onRoot().captureRoboImage("screenshots/theme_${c.name.lowercase()}_${if (d) "dark" else "light"}.png")
            }
        }
    }

    @Config(qualifiers = "w891dp-h411dp-xxhdpi")
    @Test fun pickerScrollsInLandscape() {
        var color by mutableStateOf(ThemeColor.Plum)
        compose.setContent {
            FlossKeeperTheme(dark = false, color = color) {
                com.jesterace.flosskeeper.ui.ThemePickerDialog(ThemeMode.Light, color, {}, { color = it }, {})
            }
        }
        compose.onNodeWithText("Slate").performScrollTo().performClick()
        assertEquals(ThemeColor.Slate, color)
        captureScreenRoboImage("screenshots/theme_picker_landscape.png")
    }

    @Test fun choiceIsSaved() {
        ThemePrefs(app).apply { mode = ThemeMode.Dark; color = ThemeColor.Forest }
        val again = ThemePrefs(app)
        assertEquals(ThemeMode.Dark, again.mode)
        assertEquals(ThemeColor.Forest, again.color)
    }
}
