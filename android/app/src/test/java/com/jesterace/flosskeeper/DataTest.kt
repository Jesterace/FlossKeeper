package com.jesterace.flosskeeper

import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.FlossRepository
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.data.StashTsv
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTest {
    private val csv = File("src/main/assets/dmc_colors.csv").readText()

    @Test fun parsesAllColours() {
        val colors = DmcColors.parse(csv)
        assertTrue("got ${colors.size}", colors.size >= 480)
        assertTrue(colors.any { it.code == "Blanc" && it.name == "Blanc / White" })
        assertFalse(colors.any { it.code.equals("White", true) })
        assertEquals("01", colors.first().code)
    }

    @Test fun tsvRoundTrip() {
        val stash = mapOf("310" to InventoryEntry(2, 1, "for border"), "666" to InventoryEntry(0, 3))
        assertEquals(stash, StashTsv.read(StashTsv.write(stash)))
    }

    @Test fun whiteBecomesBlanc() {
        val read = StashTsv.read("White\t1\t0\t\nBlanc\t0\t2\t\n")
        assertEquals(InventoryEntry(1, 2), read["Blanc"])
    }

    @Test fun repositorySavesAndNeverGoesNegative() {
        val dir = Files.createTempDirectory("fk").toFile()
        val file = File(dir, "stash.tsv")
        val repo = FlossRepository(file)
        repo.adjustBobbins("310", 1)
        repo.adjustSkeins("310", -1)
        repo.setNotes("310", "half used")
        assertEquals(InventoryEntry(1, 0, "half used"), FlossRepository(file).entry("310"))
        repo.adjustBobbins("310", -1)
        repo.setNotes("310", "")
        assertFalse(FlossRepository(file).stash.value.containsKey("310"))
    }
}
