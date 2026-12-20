package com.jesterace.flosskeeper

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import com.jesterace.flosskeeper.ui.Look
import com.jesterace.flosskeeper.ui.ThemeColor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Off-screen renders of the whole app in each look (no emulator, no real display). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class LookScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun render(look: Look, dark: Boolean, name: String, search: String = "") {
        val vm = FlossViewModel(ApplicationProvider.getApplicationContext<Application>())
        if (vm.stash.value.isEmpty()) {
            vm.adjustBobbins("310", 2); vm.adjustSkeins("310", 1)
            vm.adjustBobbins("321", 1); vm.setNotes("321", "Winter fox border")
            vm.setAmount("321", Amount.PartlyUsed)
            vm.adjustBobbins("3843", 1)
            vm.adjustBobbins("745", 3); vm.adjustSkeins("745", 1)
            vm.adjustSkeins("909", 1); vm.setAmount("909", Amount.NearlyEmpty)
            vm.adjustBobbins("3608", 2)
        }
        vm.search.value = search
        vm.filter.value = if (search.isEmpty()) FilterMode.Owned else FilterMode.All
        compose.setContent {
            FlossKeeperTheme(dark = dark, color = ThemeColor.Plum) {
                FlossKeeperApp(vm, look = look)
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/looks/$name.png")
    }

    // A mixed bag of thread colours so light, dark and mid tones all show.
    private val mix = ""

    @Test fun classic() = render(Look.Classic, false, "classic", mix)
    @Test fun silk() = render(Look.Silk, false, "silk", mix)
    @Test fun bold() = render(Look.Bold, false, "bold", mix)
    @Test fun stitch() = render(Look.Stitch, false, "stitch", mix)
    @Test fun silkDark() = render(Look.Silk, true, "silk_dark", mix)
    @Test fun boldDark() = render(Look.Bold, true, "bold_dark", mix)
    @Test fun stitchDark() = render(Look.Stitch, true, "stitch_dark", mix)

    @Test fun silkSimilar() {
        render(Look.Silk, false, "silk_tmp", "3608")
        compose.onNodeWithContentDescription("DMC 3608. Tap to show closest colours.").performClick()
        compose.onRoot().captureRoboImage("screenshots/looks/silk_similar.png")
    }
}
