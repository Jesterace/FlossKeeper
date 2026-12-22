package com.jesterace.flosskeeper.data

/**
 * Backup files: the saved collection plus a colour count, so a cut-off file is noticed
 * before it replaces anything. Only files written by this app are accepted.
 */
object Backup {
    const val MAX_BYTES = 2_000_000
    private const val COUNT = "# backup colours: "

    class BadBackup(message: String) : Exception(message)

    fun fileName(date: String) = "FlossKeeper-backup-$date.txt"

    fun write(stash: Map<String, InventoryEntry>): String {
        val lines = StashTsv.write(stash).lines()
        val count = stash.values.count { !it.isEmpty }
        return (listOf(lines.first(), "$COUNT$count") + lines.drop(1)).joinToString("\n")
    }

    /** Returns the collection in [text], or throws [BadBackup] with a message for the user. */
    fun read(text: String): Map<String, InventoryEntry> {
        val lines = text.removePrefix("\uFEFF").lines()
        val header = lines.first().trim()
        val count = lines.getOrNull(1)?.trim()?.takeIf { it.startsWith(COUNT) }?.removePrefix(COUNT)?.toIntOrNull()
        if (!header.startsWith(StashTsv.HEADER_PREFIX) || count == null) {
            throw BadBackup("That isn't a FlossKeeper backup. Nothing was changed.")
        }
        if (header != StashTsv.HEADER_V2) {
            throw BadBackup("That backup is from a newer FlossKeeper. Update the app first.")
        }
        val rows = lines.filter { it.isNotBlank() && !it.startsWith("#") }
        val rowsOk = rows.all { row ->
            val p = row.split('\t')
            p.size >= 5 && p[1].toIntOrNull() != null && p[2].toIntOrNull() != null
        }
        val stash = StashTsv.read(lines.joinToString("\n"))
        // A complete file ends with a line break, so a last note cut short is caught too.
        if (!rowsOk || rows.size != count || stash.size != count || lines.last().isNotEmpty()) {
            throw BadBackup("That backup is damaged or incomplete. Nothing was changed.")
        }
        return stash
    }
}
