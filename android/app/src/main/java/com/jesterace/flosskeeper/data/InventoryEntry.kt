package com.jesterace.flosskeeper.data

/** How full the colour's floss is. One setting per colour (for the one in use). */
enum class Amount(val label: String, val fileCode: String) {
    Full("Full", "full"),
    PartlyUsed("Partly used", "partly-used"),
    NearlyEmpty("Nearly empty", "nearly-empty");

    companion object {
        fun fromFile(text: String): Amount =
            entries.firstOrNull { it.fileCode.equals(text.trim(), ignoreCase = true) } ?: Full
    }
}

/** How much of one DMC colour the user owns. */
data class InventoryEntry(
    val bobbins: Int = 0,
    val skeins: Int = 0,
    val notes: String = "",
    val amount: Amount = Amount.Full,
) {
    val total: Int get() = bobbins + skeins
    val isOwned: Boolean get() = total > 0
    val isEmpty: Boolean get() = bobbins == 0 && skeins == 0 && notes.isBlank()
}
