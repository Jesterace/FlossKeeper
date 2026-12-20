package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jesterace.flosskeeper.data.DmcColor
import com.jesterace.flosskeeper.data.FilterMode
import com.jesterace.flosskeeper.data.StashQueries
import com.jesterace.flosskeeper.data.InventoryEntry

/** Main list of DMC colours with bobbin/skein counters and notes. */
@Composable
fun CollectionScreen(
    colors: List<DmcColor>,
    stash: Map<String, InventoryEntry>,
    search: String,
    onSearchChange: (String) -> Unit,
    onBobbins: (code: String, delta: Int) -> Unit,
    onSkeins: (code: String, delta: Int) -> Unit,
    onNotes: (code: String, notes: String) -> Unit,
    modifier: Modifier = Modifier,
    filter: FilterMode = FilterMode.All,
    onFilterChange: (FilterMode) -> Unit = {},
) {
    // The colour whose notes box is open stays in the list even if editing its notes
    // means it no longer matches the search or filter.
    var notesOpenFor by rememberSaveable { mutableStateOf<String?>(null) }
    val matching = StashQueries.filter(colors, stash, search, filter).map { it.code }.toHashSet()
    val visible = colors.filter { it.code == notesOpenFor || it.code in matching }

    Column(modifier.fillMaxSize()) {
        SummaryLine(stash)
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search code, name or notes") },
        )
        FilterBar(colors, stash, filter, onFilterChange, shown = visible.size)
        if (visible.isEmpty()) {
            Text(
                "No colours match. Set the filter to \"All\" or clear the search.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(visible, key = { it.code }) { color ->
                FlossCard(
                    color = color,
                    entry = stash[color.code] ?: InventoryEntry(),
                    showNotes = notesOpenFor == color.code,
                    onToggleNotes = {
                        notesOpenFor = if (notesOpenFor == color.code) null else color.code
                    },
                    onBobbins = { onBobbins(color.code, it) },
                    onSkeins = { onSkeins(color.code, it) },
                    onNotes = { onNotes(color.code, it) },
                )
            }
        }
    }
}

/** One compact line: how many colours are shown, and a dropdown to pick the filter. */
@Composable
private fun FilterBar(
    colors: List<DmcColor>,
    stash: Map<String, InventoryEntry>,
    selected: FilterMode,
    onSelect: (FilterMode) -> Unit,
    shown: Int,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Showing $shown of ${colors.size} colours",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Box {
            TextButton(onClick = { open = true }) {
                Text("Filter: ${selected.label}")
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                FilterMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text("${mode.label} (${StashQueries.count(colors, stash, mode)})") },
                        onClick = { onSelect(mode); open = false },
                        leadingIcon = {
                            if (mode == selected) Icon(Icons.Filled.Check, contentDescription = "Selected")
                            else Spacer(Modifier.size(24.dp))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(stash: Map<String, InventoryEntry>) {
    val owned = stash.values.count { it.isOwned }
    val bobbins = stash.values.sumOf { it.bobbins }
    val skeins = stash.values.sumOf { it.skeins }
    Text(
        "Owned: $owned colours  ·  Bobbins: $bobbins  ·  Skeins: $skeins",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
    )
}

@Composable
fun FlossCard(
    color: DmcColor,
    entry: InventoryEntry,
    showNotes: Boolean,
    onToggleNotes: () -> Unit,
    onBobbins: (Int) -> Unit,
    onSkeins: (Int) -> Unit,
    onNotes: (String) -> Unit,
) {
    val owned = entry.isOwned
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (owned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Swatch(color)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "DMC ${color.code}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        color.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.notes.isNotBlank() && !showNotes) {
                        Text(
                            entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onToggleNotes) {
                    Icon(Icons.Filled.Edit, contentDescription = "Notes for DMC ${color.code}")
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Counter("Bobbins", entry.bobbins, color.code, onBobbins)
                Counter("Skeins", entry.skeins, color.code, onSkeins)
            }
            if (showNotes) {
                var text by remember(color.code) { mutableStateOf(entry.notes) }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onNotes(it) },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun Swatch(color: DmcColor) {
    val textColor = if (color.isLight) Color.Black else Color.White
    Box(
        Modifier
            .size(64.dp)
            .background(Color(color.argb), RoundedCornerShape(12.dp))
            .border(1.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(color.code, color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun Counter(label: String, count: Int, code: String, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = { onChange(-1) },
                enabled = count > 0,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Remove one $label, DMC $code" },
            ) { Text("−", fontSize = 24.sp) }
            Text(
                count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(48.dp).clickable(enabled = false) {},
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            FilledTonalButton(
                onClick = { onChange(1) },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Add one $label, DMC $code" },
            ) { Text("+", fontSize = 24.sp) }
        }
    }
}
