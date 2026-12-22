package com.jesterace.flosskeeper.data

/**
 * Reads and writes the stash in the a simple tab-separated text format:
 * "# code<TAB>bobbins<TAB>skeins<TAB>amount<TAB>notes", one row per DMC code.
 * Version 1 files (no amount column) still load; their amount is Full.
 * No Android dependencies, so it can be unit tested on the JVM.
 */
object StashTsv {
    const val HEADER_PREFIX = "# FlossKeeper collection v"
    const val HEADER_V2 = HEADER_PREFIX + "2"

    fun write(stash: Map<String, InventoryEntry>): String = buildString {
        append("$HEADER_V2\n")
        append("# code\tbobbins\tskeins\tamount\tnotes\n")
        for ((code, e) in stash.toSortedMap()) {
            if (e.isEmpty) continue
            val notes = e.notes.replace("\t", " ").replace("\r", " ").replace("\n", " ")
            append("$code\t${e.bobbins}\t${e.skeins}\t${e.amount.fileCode}\t$notes\n")
        }
    }

    fun read(text: String): Map<String, InventoryEntry> {
        val result = linkedMapOf<String, InventoryEntry>()
        var hasAmount = false
        for (raw in text.lineSequence()) {
            val line = raw.trimEnd('\r')
            if (line.trim() == HEADER_V2) hasAmount = true
            if (line.isBlank() || line.startsWith("#")) continue
            val parts = line.split('\t')
            val code = DmcColors.canonicalCode(parts[0])
            if (code.isEmpty()) continue
            val bobbins = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val skeins = parts.getOrNull(2)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val amount = if (hasAmount) Amount.fromFile(parts.getOrNull(3) ?: "") else Amount.Full
            val notes = parts.drop(if (hasAmount) 4 else 3).joinToString(" ").trim()
            val old = result[code]
            // Rows for the same code (for example "White" and "Blanc") are added together.
            result[code] = if (old == null) {
                InventoryEntry(bobbins, skeins, notes, amount)
            } else {
                InventoryEntry(
                    old.bobbins + bobbins,
                    old.skeins + skeins,
                    listOf(old.notes, notes).filter { it.isNotBlank() }.joinToString("; "),
                    maxOf(old.amount, amount),
                )
            }
        }
        return result
    }
}
