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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import com.jesterace.flosskeeper.data.Amount
import com.jesterace.flosskeeper.data.ColorMatch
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
    onAmount: (code: String, amount: Amount) -> Unit = { _, _ -> },
) {
    val matcher = remember(colors) { ColorMatch(colors) }
    var similarOpenFor by rememberSaveable { mutableStateOf<String?>(null) }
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
            shape = LocalLook.current.fieldShape,
            colors = if (LocalLook.current == Look.Silk) {
                OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = Color.Transparent,
                )
            } else OutlinedTextFieldDefaults.colors(),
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
                    onAmount = { onAmount(color.code, it) },
                    similar = if (similarOpenFor == color.code) matcher.closest(color) else null,
                    stash = stash,
                    onToggleSimilar = {
                        similarOpenFor = if (similarOpenFor == color.code) null else color.code
                    },
                    onPickSimilar = { code ->
                        similarOpenFor = null
                        onFilterChange(FilterMode.All)
                        onSearchChange(code)
                    },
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
    val look = LocalLook.current
    if (look == Look.Classic) {
        Text(
            "Owned: $owned colours  ·  Bobbins: $bobbins  ·  Skeins: $skeins",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Owned: $owned colours, Bobbins: $bobbins, Skeins: $skeins"
            },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatChip(owned, "colours", Modifier.weight(1f))
        StatChip(bobbins, "bobbins", Modifier.weight(1f))
        StatChip(skeins, "skeins", Modifier.weight(1f))
    }
}

/** Small "12 colours" tile in the summary row. */
@Composable
private fun StatChip(value: Int, label: String, modifier: Modifier) {
    val look = LocalLook.current
    val scheme = MaterialTheme.colorScheme
    val shape = when (look) {
        Look.Bold -> RoundedCornerShape(6.dp)
        Look.Stitch -> RoundedCornerShape(12.dp)
        else -> RoundedCornerShape(50)
    }
    val bg = if (look == Look.Bold) scheme.primary else scheme.primaryContainer
    val fg = if (look == Look.Bold) scheme.onPrimary else scheme.onPrimaryContainer
    Row(
        modifier
            .clip(shape)
            .background(bg)
            .then(
                if (look == Look.Stitch) Modifier.border(1.dp, fg.copy(alpha = 0.35f), shape) else Modifier,
            )
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = fg)
        Text(" $label", style = MaterialTheme.typography.labelMedium, color = fg, modifier = Modifier.padding(bottom = 2.dp))
    }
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
    onAmount: (Amount) -> Unit = {},
    similar: List<DmcColor>? = null,
    stash: Map<String, InventoryEntry> = emptyMap(),
    onToggleSimilar: () -> Unit = {},
    onPickSimilar: (String) -> Unit = {},
) {
    val owned = entry.isOwned
    val ink = color.inkColor
    val look = LocalLook.current
    val classic = look == Look.Classic
    ThreadTile(color) {
        Column(Modifier.padding(if (classic) 12.dp else 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CodeTitle(color.code)
                        if (owned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Filled.Check, contentDescription = "Owned", modifier = Modifier.size(22.dp))
                        }
                    }
                    Text(
                        color.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = if (classic) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (owned) AmountPicker(entry.amount, color.code, onAmount)
                    if (entry.notes.isNotBlank() && !showNotes) {
                        Text(
                            entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TextButton(
                    onClick = onToggleSimilar,
                    colors = ButtonDefaults.textButtonColors(contentColor = ink),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.semantics { contentDescription = "DMC ${color.code}. Tap to show closest colours." },
                ) { Text(if (similar != null) "Similar ▴" else "Similar ▾", fontWeight = FontWeight.Bold) }
                IconButton(onClick = onToggleNotes) {
                    Icon(Icons.Filled.Edit, contentDescription = "Notes for DMC ${color.code}")
                }
            }
            if (similar != null) SimilarStrip(similar, stash, onPickSimilar)
            Row(
                Modifier.fillMaxWidth().padding(top = if (classic) 8.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (classic) {
                    Counter("Bobbins", entry.bobbins, color.code, onBobbins)
                    Counter("Skeins", entry.skeins, color.code, onSkeins)
                } else {
                    CompactCounter("Bobbins", entry.bobbins, color.code, onBobbins)
                    CompactCounter("Skeins", entry.skeins, color.code, onSkeins)
                }
            }
            if (showNotes) {
                var text by remember(color.code) { mutableStateOf(entry.notes) }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onNotes(it) },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = look.fieldShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ink, unfocusedTextColor = ink, cursorColor = ink,
                        focusedBorderColor = ink, unfocusedBorderColor = ink.copy(alpha = 0.6f),
                        focusedLabelColor = ink, unfocusedLabelColor = ink.copy(alpha = 0.8f),
                    ),
                )
            }
        }
    }
}

/** "DMC 310" heading, styled for the current look. */
@Composable
private fun CodeTitle(code: String) {
    when (LocalLook.current) {
        Look.Classic -> Text("DMC $code", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Look.Silk -> Row(verticalAlignment = Alignment.Bottom) {
            Text("DMC ", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 3.dp))
            Text(code, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Look.Bold -> Row(verticalAlignment = Alignment.Bottom) {
            Text(code, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
            Text(" DMC", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.5.sp, modifier = Modifier.padding(bottom = 5.dp))
        }
        Look.Stitch -> Text("DMC $code", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
    }
}

/** Counter on one line ("Bobbins  − 2 +"), shaped for the current look. */
@Composable
private fun CompactCounter(label: String, count: Int, code: String, onChange: (Int) -> Unit) {
    val look = LocalLook.current
    val ink = LocalContentColor.current
    val btn = if (look == Look.Bold) 36.dp else 40.dp
    @Composable
    fun Step(sign: String, delta: Int, enabled: Boolean, desc: String) {
        val shape = when (look) {
            Look.Stitch -> RoundedCornerShape(10.dp)
            else -> RoundedCornerShape(50)
        }
        val bg = when (look) {
            Look.Bold -> Color.Transparent
            else -> ink.copy(alpha = if (enabled) 0.18f else 0.07f)
        }
        Box(
            Modifier
                .size(btn)
                .clip(shape)
                .background(bg)
                .clickable(enabled = enabled) { onChange(delta) }
                .semantics { contentDescription = desc },
            contentAlignment = Alignment.Center,
        ) {
            Text(sign, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ink.copy(alpha = if (enabled) 1f else 0.35f))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (look == Look.Bold) label.uppercase() else label,
            style = if (look == Look.Bold) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            letterSpacing = if (look == Look.Bold) 1.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
            modifier = Modifier.padding(end = 6.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = if (look == Look.Bold) Modifier.clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.13f)) else Modifier,
        ) {
            Step("−", -1, count > 0, "Remove one $label, DMC $code")
            Text(
                count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.width(if (look == Look.Bold) 28.dp else 34.dp),
            )
            Step("+", 1, true, "Add one $label, DMC $code")
        }
    }
}

/** Small "Full / Partly used / Nearly empty" line under the name; tap to change. */
@Composable
private fun AmountPicker(amount: Amount, code: String, onAmount: (Amount) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clickable { open = true }
                .padding(vertical = 2.dp)
                .semantics { contentDescription = "Amount for DMC $code: ${amount.label}. Tap to change." },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AmountMeter(amount)
            Spacer(Modifier.width(6.dp))
            Text(amount.label, style = MaterialTheme.typography.labelLarge)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Amount.entries.forEach { a ->
                DropdownMenuItem(
                    text = { Text(a.label) },
                    leadingIcon = { AmountMeter(a) },
                    onClick = { onAmount(a); open = false },
                )
            }
        }
    }
}

/** Three little bars, like a battery: 3 = full, 2 = partly used, 1 = nearly empty. */
@Composable
private fun AmountMeter(amount: Amount) {
    val filled = when (amount) { Amount.Full -> 3; Amount.PartlyUsed -> 2; Amount.NearlyEmpty -> 1 }
    val on = LocalContentColor.current
    val off = on.copy(alpha = 0.3f)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 1..3) {
            Box(Modifier.size(width = 5.dp, height = (4 + i * 3).dp).background(if (i <= filled) on else off, RoundedCornerShape(1.dp)))
        }
    }
}

/** Row of the closest-looking DMC colours. A tick means you own it. Tap one to search for it. */
@Composable
private fun SimilarStrip(similar: List<DmcColor>, stash: Map<String, InventoryEntry>, onPick: (String) -> Unit) {
    Column(Modifier.padding(top = 8.dp)) {
        Text("Closest colours  (✓ = you own it)", style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            similar.forEach { c ->
                val owned = stash[c.code]?.isOwned == true
                val textColor = c.inkColor
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .background(Color(c.argb), RoundedCornerShape(8.dp))
                        .border(
                            if (owned) 3.dp else 1.dp,
                            if (owned) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.4f),
                            RoundedCornerShape(8.dp),
                        )
                        .clickable { onPick(c.code) }
                        .semantics { contentDescription = "DMC ${c.code} ${c.name}${if (owned) ", owned" else ""}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (if (owned) "✓" else "") + c.code,
                        color = textColor, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun Counter(label: String, count: Int, code: String, onChange: (Int) -> Unit) {
    val ink = LocalContentColor.current
    val buttonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = ink.copy(alpha = 0.16f), contentColor = ink,
        disabledContainerColor = ink.copy(alpha = 0.06f), disabledContentColor = ink.copy(alpha = 0.35f),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = { onChange(-1) },
                enabled = count > 0,
                colors = buttonColors,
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
                colors = buttonColors,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Add one $label, DMC $code" },
            ) { Text("+", fontSize = 24.sp) }
        }
    }
}
