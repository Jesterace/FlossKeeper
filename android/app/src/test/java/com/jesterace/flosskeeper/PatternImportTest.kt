package com.jesterace.flosskeeper

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jesterace.flosskeeper.data.PatternKeyFinder
import com.jesterace.flosskeeper.data.PatternPdf
import com.jesterace.flosskeeper.data.PatternScan
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Makes real PDFs in the layouts patterns use, then reads them back. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PatternImportTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm by lazy { FlossViewModel(app) }

    @Before fun fonts() = PDFBoxResourceLoader.init(app)

    /** Each row is a list of (x position, text); rows are 16 points apart. */
    private fun pdf(vararg pages: List<List<Pair<Int, String>>>, scale: Float = 1f, password: String? = null): File {
        val file = File.createTempFile("test", ".pdf", app.cacheDir)
        PDDocument().use { doc ->
            for (rows in pages) {
                val page = PDPage()
                doc.addPage(page)
                PDPageContentStream(doc, page).use { out ->
                    if (scale != 1f) out.transform(Matrix.getScaleInstance(scale, scale))
                    rows.forEachIndexed { i, row ->
                        for ((x, text) in row) {
                            out.beginText()
                            out.setFont(PDType1Font.HELVETICA, 10f / scale)
                            out.newLineAtOffset(x / scale, (740f - 16 * i) / scale)
                            out.showText(text)
                            out.endText()
                        }
                    }
                }
            }
            if (password != null) doc.protect(StandardProtectionPolicy("owner", password, AccessPermission()))
            doc.save(file)
        }
        return file
    }

    private fun row(vararg cells: Pair<Int, String>) = cells.toList()
    private fun scan(file: File): PatternScan = PatternKeyFinder(vm.colors).find(PatternPdf.read(app, file))
    private fun PatternScan.codes() = sure.map { it.code }
    private fun PatternScan.maybe() = unsure.map { it.code }

    private val chart = listOf(
        row(200 to "Fox Pattern"),
        row(100 to "10", 200 to "20", 300 to "30"),
        row(100 to "A", 110 to "3", 120 to "3", 130 to "7", 140 to "B"),
        row(100 to "3", 110 to "3", 120 to "A", 130 to "7", 140 to "B"),
        row(80 to "310", 100 to "7", 110 to "3"),
    )
    private val key = listOf(
        row(50 to "Fabric:", 150 to "14 count Aida"),
        row(50 to "Stitches:", 150 to "150 x 210"),
        row(50 to "Colours:", 150 to "DMC"),
        row(50 to "Use 2 strands of thread"),
        row(50 to "Sym", 100 to "No.", 300 to "Colour Name"),
        row(50 to "3", 100 to "307", 300 to "Lemon"),
        row(50 to "7", 100 to "321", 300 to "Christmas"),
        row(50 to "A", 100 to "White", 300 to "Snow"),
        row(50 to "B", 100 to "B5200", 300 to "Snow White"),
        row(50 to "Page 2 of 2"),
    )

    @Test fun keyWithNames() {
        for (scale in listOf(1f, 0.24f)) {
            val scan = scan(pdf(chart, key, scale = scale))
            assertEquals(listOf("307", "321", "B5200", "Blanc"), scan.codes().sorted())
        }
    }

    @Test fun numbersThatAreNotColours() {
        val scan = scan(pdf(chart, key))
        // "310" beside the chart and the 150 x 210 size might be codes, so they're offered but not ticked.
        assertEquals(listOf("150", "210", "310"), scan.maybe().sorted())
    }

    @Test fun otherBrandsAndStitchCounts() {
        val scan = scan(pdf(listOf(
            row(50 to "DMC", 100 to "Anchor", 160 to "Name", 300 to "Stitches"),
            row(50 to "310", 100 to "403", 160 to "Black", 300 to "444"),
            row(50 to "666", 100 to "46", 160 to "Bright Red", 300 to "321"),
            row(50 to "01", 100 to "234", 160 to "White Tin", 300 to "15"),
            row(50 to "3865", 100 to "2", 160 to "Winter White", 300 to "1200"),
        )))
        assertEquals(listOf("01", "310", "666", "3865"), scan.codes().sorted().sortedBy { it.length })
        assertEquals(listOf("321", "444"), scan.maybe())
    }

    @Test fun twoColumnsWithoutNames() {
        val scan = scan(pdf(listOf(
            row(50 to "DMC", 100 to "Count", 250 to "DMC", 300 to "Count"),
            row(50 to "310", 100 to "150", 250 to "15", 300 to "300"),
            row(50 to "4010", 100 to "88", 250 to "Ecru", 300 to "12"),
            row(50 to "815", 100 to "700", 250 to "3371", 300 to "9"),
        )))
        assertEquals(setOf("310", "815", "15", "Ecru", "3371"), scan.codes().toSet())
        assertEquals(listOf("4010"), scan.unknown)
    }

    @Test fun plainSentenceAndBlend() {
        assertEquals(setOf("310", "321", "Blanc", "3371"), scan(pdf(listOf(
            row(50 to "You need DMC colours: 310, 321, 3371 and Blanc."),
            row(50 to "Stitch with DMC 2 strands over 14 count."),
        ))).codes().toSet())
        assertEquals(setOf("310", "815"), scan(pdf(listOf(row(50 to "DMC 310/815 blended")))).codes().toSet())
    }

    @Test fun listsWithoutSpaces() {
        val scan = scan(pdf(listOf(row(50 to "DMC: 310,321,15,B5200,Blanc"), row(50 to "Stitches: 1,200 and 12,310"))))
        assertEquals(setOf("310", "321", "15", "B5200", "Blanc"), scan.codes().toSet())
        assertEquals(emptyList<String>(), scan.maybe())
        assertEquals(PatternScan(), scan(pdf(listOf(row(50 to "DMC 1,200 stitches")))))
        assertEquals(listOf("310", "321", "666"), scan(pdf(listOf(row(50 to "Colours: 310,321,666")))).maybe().sorted())
    }

    @Test fun stitchCountThatFitsTheName() {
        // 150 is a DMC red too, and 666 only ever appears as a count.
        val rows = listOf(
            row(50 to "310", 100 to "666", 160 to "Black"),
            row(50 to "321", 100 to "150", 160 to "Red"),
        )
        for (page in listOf(rows, listOf(row(50 to "DMC", 100 to "Stitches", 160 to "Name")) + rows)) {
            val scan = scan(pdf(page))
            assertEquals(listOf("310", "321"), scan.codes().sorted())
            assertEquals(listOf("150", "666"), scan.maybe().sorted())
        }
        // The heading settles it even when the only name match is the count.
        assertEquals(listOf("816"), scan(pdf(listOf(
            row(50 to "DMC", 100 to "Stitches", 160 to "Name"),
            row(50 to "816", 100 to "321", 160 to "Red Dark"),
        ))).codes())
    }

    @Test fun noColoursScansAndLockedFiles() {
        assertEquals(PatternScan(), scan(pdf(listOf(row(50 to "Hello, 3 cats and 14 dogs")))))
        assertEquals(PatternScan(hasText = false), scan(pdf(emptyList())))
        // Sold patterns are often protected against editing only. Those open without a password.
        assertEquals(4, scan(pdf(key, password = "")).sure.size)
        assertThrows(PatternPdf.Locked::class.java) { scan(pdf(key, password = "secret")) }
    }

    /** Extra check against patterns kept outside the project: PATTERN_PDFS=folder, results are printed. */
    @Test fun ownPatterns() {
        val folder = System.getenv("PATTERN_PDFS")
        assumeTrue(folder != null)
        for (f in File(folder!!).listFiles()!!.filter { it.extension == "pdf" }) {
            val s = scan(f)
            println("OWN ${f.name}: sure=${s.codes()} unsure=${s.maybe()} unknown=${s.unknown}")
        }
    }

    private fun pick(file: File) {
        compose.onNodeWithText("Import PDF").performClick()
        val shadow = shadowOf(compose.activity)
        val asked = shadow.nextStartedActivityForResult.intent
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, asked.action)
        compose.runOnUiThread { shadow.receiveResult(asked, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file))) }
    }

    private fun waitForText(text: String) = compose.waitUntil(20000) {
        compose.waitForIdle()
        runCatching { compose.onNodeWithText(text, substring = true).assertExists() }.isSuccess
    }

    @Test fun importCheckUseUndo() {
        vm.adjustBobbins("307", 1)
        vm.patternInput.value = "666"
        compose.setContent { FlossKeeperTheme(dark = false) { FlossKeeperApp(vm) } }
        compose.onNodeWithText("Planner").performClick()
        val own = System.getenv("PATTERN_PDFS")?.let { File(it, "angrysun.pdf") }
        if (own != null) {
            pick(own); waitForText("Check the colours")
            captureScreenRoboImage("build/own_review.png")
            compose.onNodeWithText("Use 7 colours").performClick()
            compose.waitForIdle()
            captureScreenRoboImage("build/own_planner.png")
            compose.runOnUiThread { vm.backupMessage.value = null; vm.patternInput.value = "666" }
            compose.waitForIdle()
        }

        pick(pdf(chart, key).copyTo(File(app.cacheDir, "fox pattern.pdf"), overwrite = true))
        waitForText("Check the colours")
        captureScreenRoboImage("screenshots/app/pattern_review.png")
        compose.onNodeWithText("307").assertIsOn().performClick()
        compose.onNodeWithText("307").assertIsOff().performClick()
        compose.onNodeWithText("321").performClick()
        assertEquals("666", vm.patternInput.value) // nothing changes before the user agrees
        compose.onNodeWithText("Use 3 colours").performClick()
        waitForText("Required: 3")
        compose.onNodeWithText("Required: 3  ·  Owned: 1  ·  Need to buy: 2").assertExists()
        captureScreenRoboImage("screenshots/app/pattern_imported.png")
        waitForText("Undo")
        compose.onNodeWithText("Undo").performClick()
        compose.waitUntil(5000) { vm.patternInput.value == "666" }
    }

    @Test fun badFilesSaySo() {
        compose.setContent { FlossKeeperTheme(dark = false) { FlossKeeperApp(vm) } }
        compose.onNodeWithText("Planner").performClick()
        val cases = listOf(
            File(app.cacheDir, "notes.pdf").apply { writeText("hello") } to "Couldn't read that PDF",
            pdf(emptyList()) to "scan or picture",
            pdf(key, password = "secret") to "needs a password",
            pdf(listOf(row(50 to "Hello"))) to "No DMC colours found",
        )
        for ((file, message) in cases) {
            pick(file); waitForText(message)
            compose.runOnUiThread { vm.backupMessage.value = null }
            compose.waitForIdle()
        }
        assertEquals("", vm.patternInput.value)
    }
}
