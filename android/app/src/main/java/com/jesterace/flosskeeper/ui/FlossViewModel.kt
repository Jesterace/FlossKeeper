package com.jesterace.flosskeeper.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.DmcColor
import com.jesterace.flosskeeper.data.DmcColors
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.data.FlossRepository
import com.jesterace.flosskeeper.data.InventoryEntry
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FlossViewModel(app: Application) : AndroidViewModel(app) {
    val colors: List<DmcColor> =
        DmcColors.parse(app.assets.open(DmcColors.ASSET_NAME).bufferedReader().use { it.readText() })

    val repository = FlossRepository(File(app.filesDir, "stash.tsv"))
    val stash: StateFlow<Map<String, InventoryEntry>> = repository.stash

    val search = MutableStateFlow("")
    val filter = MutableStateFlow(FilterMode.All)
    val patternInput = MutableStateFlow("")

    fun adjustBobbins(code: String, delta: Int) = repository.adjustBobbins(code, delta)
    fun adjustSkeins(code: String, delta: Int) = repository.adjustSkeins(code, delta)
    fun setAmount(code: String, amount: Amount) = repository.setAmount(code, amount)
    fun setNotes(code: String, notes: String) = repository.setNotes(code, notes)
}
