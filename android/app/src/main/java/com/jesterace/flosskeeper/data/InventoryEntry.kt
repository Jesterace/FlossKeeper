package com.jesterace.flosskeeper.data

/** How much of one DMC colour the user owns. */
data class InventoryEntry(
    val bobbins: Int = 0,
    val skeins: Int = 0,
    val notes: String = "",
) {
    val total: Int get() = bobbins + skeins
    val isOwned: Boolean get() = total > 0
    val isEmpty: Boolean get() = bobbins == 0 && skeins == 0 && notes.isBlank()
}
