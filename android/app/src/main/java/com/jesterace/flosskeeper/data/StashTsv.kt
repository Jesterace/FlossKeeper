package com.jesterace.flosskeeper.data

/**
 * Reads and writes the stash in the a simple tab-separated text format:
 * "# code<TAB>bobbins<TAB>skeins<TAB>notes", one row per DMC code.
 * No Android dependencies, so it can be unit tested on the JVM.
 */
object StashTsv {
    fun write(stash: Map<String, InventoryEntry>): String = buildString {
        append("# FlossKeeper collection v1\n")
        append("# code\tbobbins\tskeins\tnotes\n")
        for ((code, e) in stash.toSortedMap()) {
            if (e.isEmpty) continue
            val notes = e.notes.replace("\t", " ").replace("\r", " ").replace("\n", " ")
            append("$code\t${e.bobbins}\t${e.skeins}\t$notes\n")
        }
    }

    fun read(text: String): Map<String, InventoryEntry> {
        val result = linkedMapOf<String, InventoryEntry>()
        for (raw in text.lineSequence()) {
            val line = raw.trimEnd('\r')
            if (line.isBlank() || line.startsWith("#")) continue
            val parts = line.split('\t')
            val code = DmcColors.canonicalCode(parts[0])
            if (code.isEmpty()) continue
            val bobbins = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val skeins = parts.getOrNull(2)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val notes = parts.drop(3).joinToString(" ").trim()
            val old = result[code]
            // Rows for the same code (for example "White" and "Blanc") are added together.
            result[code] = if (old == null) {
                InventoryEntry(bobbins, skeins, notes)
            } else {
                InventoryEntry(
                    old.bobbins + bobbins,
                    old.skeins + skeins,
                    listOf(old.notes, notes).filter { it.isNotBlank() }.joinToString("; "),
                )
            }
        }
        return result
    }
}
