package com.jesterace.flosskeeper.data

/** Desktop-parity logic for filters, missing list and Pattern Planner. Pure Kotlin, no Android deps. */


enum class FilterMode(val label: String) {
    All("All"),
    Owned("Owned"),
    Missing("Missing"),
    BobbinsOnly("Bobbins only"),
    SkeinsOnly("Skeins only"),
    LowStock("Low stock"),
    RunningLow("Partly used or nearly empty"),
    WithNotes("With notes");

    fun matches(e: InventoryEntry): Boolean = when (this) {
        All -> true
        Owned -> e.isOwned
        Missing -> !e.isOwned
        BobbinsOnly -> e.bobbins > 0 && e.skeins == 0
        SkeinsOnly -> e.skeins > 0 && e.bobbins == 0
        LowStock -> e.isOwned && e.total <= 1
        RunningLow -> e.isOwned && e.amount != Amount.Full
        WithNotes -> e.notes.isNotBlank()
    }
}

private val EMPTY = InventoryEntry()

object StashQueries {
    fun entry(stash: Map<String, InventoryEntry>, code: String) = stash[code] ?: EMPTY

    fun filter(
        colors: List<DmcColor>, stash: Map<String, InventoryEntry>,
        query: String, mode: FilterMode,
    ): List<DmcColor> {
        val q = query.trim().lowercase()
        return colors.filter { c ->
            val e = entry(stash, c.code)
            val matchesQuery = q.isEmpty() || c.code.lowercase().contains(q) ||
                c.name.lowercase().contains(q) || e.notes.trim().lowercase().contains(q)
            matchesQuery && mode.matches(e)
        }
    }

    fun count(colors: List<DmcColor>, stash: Map<String, InventoryEntry>, mode: FilterMode) =
        colors.count { mode.matches(entry(stash, it.code)) }

    fun missing(colors: List<DmcColor>, stash: Map<String, InventoryEntry>) =
        colors.filter { !entry(stash, it.code).isOwned }

    fun missingPlainText(colors: List<DmcColor>, stash: Map<String, InventoryEntry>): String {
        val miss = missing(colors, stash)
        val sb = StringBuilder()
        sb.append("FlossKeeper Missing Colors Shopping List\n")
        sb.append("=======================================\n\n")
        sb.append("Owned colors: ${colors.size - miss.size}\n")
        sb.append("Missing colors: ${miss.size}\n")
        sb.append("Total DMC colors in app: ${colors.size}\n\n")
        if (miss.isEmpty()) {
            sb.append("You currently own every DMC color in the app list.\n"); return sb.toString()
        }
        sb.append("Missing DMC Colors\n------------------\n")
        miss.forEach { sb.append("DMC ${it.code} - ${it.name}\n") }
        return sb.toString()
    }

    fun missingTsv(colors: List<DmcColor>, stash: Map<String, InventoryEntry>): String {
        val sb = StringBuilder("Code\tName\tHex\n")
        missing(colors, stash).forEach {
            val hex = "#" + it.hex.removePrefix("#").uppercase()
            sb.append("${it.code}\t${it.name}\t$hex\n")
        }
        return sb.toString()
    }

    private fun canonical(code: String): String = DmcColors.canonicalCode(code)

    fun findColor(colors: List<DmcColor>, raw: String): DmcColor? {
        val cand = canonical(raw)
        if (cand.isEmpty()) return null
        val candNum = if (cand.all { it.isDigit() }) cand.trimStart('0').ifEmpty { "0" } else null
        for (c in colors) {
            val cc = canonical(c.code)
            if (cc.equals(cand, ignoreCase = true)) return c
            if (candNum != null && cc.all { it.isDigit() } && cc.trimStart('0').ifEmpty { "0" } == candNum) return c
        }
        return null
    }

    /** Unique recognised colours from pasted pattern text, in the app's colour-list order. */
    fun patternColors(colors: List<DmcColor>, input: String): List<DmcColor> =
        input.split(Regex("[^A-Za-z0-9]+"))
            .filter { it.isNotBlank() }
            .mapNotNull { findColor(colors, it) }
            .distinctBy { it.code }
            .sortedBy { colors.indexOf(it) }

    fun needToBuyText(colors: List<DmcColor>, stash: Map<String, InventoryEntry>, input: String): String {
        val lines = patternColors(colors, input).filter { !entry(stash, it.code).isOwned }
            .joinToString("") { "DMC ${it.code} - ${it.name}\n" }
        return lines.ifBlank { "Nothing to buy. You own every required color." }
    }

    fun patternReport(colors: List<DmcColor>, stash: Map<String, InventoryEntry>, input: String): String {
        val req = patternColors(colors, input)
        val owned = req.count { entry(stash, it.code).isOwned }
        val sb = StringBuilder()
        sb.append("FlossKeeper Pattern Planner Report\n==================================\n\n")
        sb.append("Required colors: ${req.size}\nOwned colors: $owned\nNeed to buy: ${req.size - owned}\n\n")
        if (req.isEmpty()) { sb.append("No recognized DMC colors were entered.\n"); return sb.toString() }
        sb.append("Need to Buy\n-----------\n")
        val miss = req.filter { !entry(stash, it.code).isOwned }
        if (miss.isEmpty()) sb.append("Nothing. You own every required color.\n")
        else miss.forEach { sb.append("DMC ${it.code} - ${it.name}\n") }
        sb.append("\nFull Detail\n-----------\n")
        req.forEach {
            val e = entry(stash, it.code)
            sb.append("DMC ${it.code} - ${it.name} | ${if (e.isOwned) "OWNED" else "MISSING"} | bobbins: ${e.bobbins} | skeins: ${e.skeins}${if (e.isOwned && e.amount != Amount.Full) " | ${e.amount.label.lowercase()}" else ""}\n")
        }
        return sb.toString()
    }
}
