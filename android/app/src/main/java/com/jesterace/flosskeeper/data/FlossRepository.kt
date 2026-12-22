package com.jesterace.flosskeeper.data

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The user's floss stash, keyed by DMC code. Saved to [file] (desktop-compatible TSV)
 * after every change. Codes with nothing owned and no notes are not stored.
 */
class FlossRepository(private val file: File) {
    private val _stash = MutableStateFlow(load())
    val stash: StateFlow<Map<String, InventoryEntry>> = _stash.asStateFlow()

    fun entry(code: String): InventoryEntry = _stash.value[code] ?: InventoryEntry()

    fun adjustBobbins(code: String, delta: Int) =
        edit(code) { it.copy(bobbins = (it.bobbins + delta).coerceAtLeast(0)) }

    fun adjustSkeins(code: String, delta: Int) =
        edit(code) { it.copy(skeins = (it.skeins + delta).coerceAtLeast(0)) }

    fun setAmount(code: String, amount: Amount) = edit(code) { it.copy(amount = amount) }

    fun setNotes(code: String, notes: String) = edit(code) { it.copy(notes = notes) }

    /** Swaps the whole collection, for restoring a backup. */
    fun replaceAll(stash: Map<String, InventoryEntry>) {
        _stash.value = stash.filterValues { !it.isEmpty }
        save()
    }

    private fun edit(code: String, change: (InventoryEntry) -> InventoryEntry) {
        _stash.update { current ->
            val updated = change(current[code] ?: InventoryEntry())
            if (updated.isEmpty) current - code else current + (code to updated)
        }
        save()
    }

    private fun load(): Map<String, InventoryEntry> =
        if (file.exists()) StashTsv.read(file.readText()) else emptyMap()

    private fun save() {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(StashTsv.write(_stash.value))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }
}
