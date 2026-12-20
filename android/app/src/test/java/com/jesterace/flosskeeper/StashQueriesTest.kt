package com.jesterace.flosskeeper

import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.data.StashQueries
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StashQueriesTest {
    private val colors = DmcColors.parse(File("src/main/assets/dmc_colors.csv").readText())
    private val stash = mapOf(
        "310" to InventoryEntry(bobbins = 2),
        "666" to InventoryEntry(skeins = 1),
        "321" to InventoryEntry(bobbins = 1, skeins = 1, notes = "Christmas"),
        "550" to InventoryEntry(notes = "buy soon"),
    )

    private fun codes(mode: FilterMode, q: String = "") = StashQueries.filter(colors, stash, q, mode).map { it.code }

    @Test fun filters() {
        assertEquals(colors.size, codes(FilterMode.All).size)
        assertEquals(setOf("310", "666", "321"), codes(FilterMode.Owned).toSet())
        assertEquals(colors.size - 3, codes(FilterMode.Missing).size)
        assertEquals(listOf("310"), codes(FilterMode.BobbinsOnly))
        assertEquals(listOf("666"), codes(FilterMode.SkeinsOnly))
        assertEquals(listOf("666"), codes(FilterMode.LowStock))
        assertEquals(setOf("321", "550"), codes(FilterMode.WithNotes).toSet())
    }

    @Test fun searchMatchesCodeNameAndNotes() {
        assertEquals(listOf("321"), codes(FilterMode.All, "christmas"))
        assertTrue("310" in codes(FilterMode.Owned, "310"))
        assertTrue(codes(FilterMode.All, "Black").any { it == "310" })
    }

    @Test fun missingText() {
        val t = StashQueries.missingPlainText(colors, stash)
        assertTrue(t.startsWith("FlossKeeper Missing Colors Shopping List"))
        assertTrue(t.contains("Missing colors: ${colors.size - 3}"))
        assertTrue(t.contains("\nDMC 550 - "))
        assertTrue(!t.contains("\nDMC 310 - "))
        assertTrue(StashQueries.missingTsv(colors, stash).lines()[1].matches(Regex(".+\t.+\t#[0-9A-F]{6}")))
    }

    @Test fun plannerParsing() {
        val req = StashQueries.patternColors(colors, "0310, 666; white\nb5200 999999 666 Blanc")
        assertEquals(listOf("310", "666", "B5200", "Blanc").sorted(), req.map { it.code }.sorted())
        val buy = StashQueries.needToBuyText(colors, stash, "310 550")
        assertTrue(buy.startsWith("DMC 550 - "))
        assertEquals("Nothing to buy. You own every required color.", StashQueries.needToBuyText(colors, stash, "310 666"))
        val report = StashQueries.patternReport(colors, stash, "310 550")
        assertTrue(report.contains("Required colors: 2\nOwned colors: 1\nNeed to buy: 1"))
        assertTrue(report.contains("| OWNED | bobbins: 2 | skeins: 0"))
    }
}
