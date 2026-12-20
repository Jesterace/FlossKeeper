package com.jesterace.flosskeeper.data

/** One DMC floss colour from the bundled colour list. */
data class DmcColor(
    val code: String,
    val name: String,
    val hex: String,
) {
    /** Colour as 0xFFRRGGBB, ready for Compose's Color(Long). */
    val argb: Long = 0xFF000000L or hex.removePrefix("#").toLong(16)

    /** True when dark text reads better than white text on this swatch. */
    val isLight: Boolean
        get() {
            val r = (argb shr 16 and 0xFF) / 255.0
            val g = (argb shr 8 and 0xFF) / 255.0
            val b = (argb and 0xFF) / 255.0
            return 0.299 * r + 0.587 * g + 0.114 * b > 0.6
        }
}

object DmcColors {
    const val ASSET_NAME = "dmc_colors.csv"

    /** DMC "White" and "Blanc" are the same thread; the app always uses "Blanc". */
    fun canonicalCode(code: String): String {
        val trimmed = code.trim()
        return if (trimmed.equals("White", ignoreCase = true)) "Blanc" else trimmed
    }

    /** Parses the CSV (DMC_COLOR,COLOR_NAME,RGB_COLOR). Names may contain commas. */
    fun parse(csv: String): List<DmcColor> {
        val colors = csv.lineSequence()
            .drop(1)
            .mapNotNull { parseLine(it) }
            .distinctBy { it.code }
            .toList()
        return colors.sortedWith(compareBy({ sortGroup(it.code) }, { sortNumber(it.code) }, { it.code.lowercase() }))
    }

    private fun parseLine(line: String): DmcColor? {
        val first = line.indexOf(',')
        val last = line.lastIndexOf(',')
        if (first < 0 || first == last) return null
        val rawCode = line.substring(0, first).trim()
        if (rawCode.equals("White", ignoreCase = true)) return null
        val code = canonicalCode(rawCode)
        val name = if (code == "Blanc") "Blanc / White" else line.substring(first + 1, last).trim()
        val hex = line.substring(last + 1).trim().trim('"')
        if (!Regex("#?[0-9a-fA-F]{6}").matches(hex)) return null
        return DmcColor(code, name, if (hex.startsWith("#")) hex else "#$hex")
    }

    private fun sortGroup(code: String) = if (code.toIntOrNull() != null) 0 else 1
    private fun sortNumber(code: String) = code.toIntOrNull() ?: 0
}
