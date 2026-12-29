package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
    // One row is open at a time. It stays in the list even if changing its counts or
    // notes means it no longer matches; a new search or filter closes it.
    var openCode by rememberSaveable { mutableStateOf<String?>(null) }
    var similarOpen by rememberSaveable { mutableStateOf(false) }
    var notesOpen by rememberSaveable { mutableStateOf(false) }
    fun open(code: String?) {
        openCode = code
        similarOpen = false
        notesOpen = false
    }
    val changeSearch = { text: String -> open(null); onSearchChange(text) }
    val changeFilter = { mode: FilterMode -> open(null); onFilterChange(mode) }
    val matching = StashQueries.filter(colors, stash, search, filter).map { it.code }.toHashSet()
    val visible = colors.filter { it.code == openCode || it.code in matching }

    // A row opened near the edge of the screen scrolls until all of it shows.
    val listState = rememberLazyListState()
    LaunchedEffect(openCode, similarOpen, notesOpen) {
        val code = openCode ?: return@LaunchedEffect
        withFrameNanos { }
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.find { it.key == code } ?: return@LaunchedEffect
        val below = item.offset + item.size - (info.viewportEndOffset - info.afterContentPadding)
        val top = item.offset
        if (top < 0) listState.animateScrollBy(top.toFloat())
        else if (below > 0) listState.animateScrollBy(minOf(below, top).toFloat())
    }

    Column(modifier.fillMaxSize()) {
        SummaryLine(stash)
        OutlinedTextField(
            value = search,
            onValueChange = changeSearch,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { changeSearch("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search code, name or notes") },
            shape = FieldShape,
        )
        FilterBar(colors, stash, filter, changeFilter, shown = visible.size)
        if (visible.isEmpty()) {
            Text(
                "No colours match. Set the filter to \"All\" or clear the search.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(visible, key = { it.code }) { color ->
                val isOpen = openCode == color.code
                FlossCard(
                    color = color,
                    entry = stash[color.code] ?: InventoryEntry(),
                    isOpen = isOpen,
                    onToggleOpen = { open(if (isOpen) null else color.code) },
                    showNotes = isOpen && notesOpen,
                    onToggleNotes = { notesOpen = !notesOpen },
                    onBobbins = { onBobbins(color.code, it) },
                    onSkeins = { onSkeins(color.code, it) },
                    onNotes = { onNotes(color.code, it) },
                    onAmount = { onAmount(color.code, it) },
                    similar = if (isOpen && similarOpen) matcher.closest(color) else null,
                    stash = stash,
                    onToggleSimilar = { similarOpen = !similarOpen },
                    onPickSimilar = { code ->
                        onFilterChange(FilterMode.All)
                        onSearchChange(code)
                        open(code)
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
        StatChip(bobbins, "bobbins", Modifier.weight(1f)) { BobbinGlyph(it) }
        StatChip(skeins, "skeins", Modifier.weight(1f)) { SkeinGlyph(it) }
    }
}

/** Small "12 colours" tile in the summary row. Its picture is the key to the pictures in the slim rows. */
@Composable
private fun StatChip(value: Int, label: String, modifier: Modifier, glyph: (@Composable (Color) -> Unit)? = null) {
    val shape = RoundedCornerShape(12.dp)
    val bg = MaterialTheme.colorScheme.primaryContainer
    val fg = MaterialTheme.colorScheme.onPrimaryContainer
    BoxWithConstraints(modifier) { Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.35f), shape)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
    ) {
        // On small screens or with large text the word matters more than the picture.
        val roomy = this@BoxWithConstraints.maxWidth / LocalDensity.current.fontScale >= 108.dp
        if (glyph != null && roomy) Box(Modifier.align(Alignment.CenterVertically).padding(end = 4.dp)) { glyph(fg) }
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = fg)
        Text(" $label", style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1, modifier = Modifier.padding(bottom = 2.dp))
    } }
}

/** One colour: a slim row with code, name and counts. Tapping it opens the controls underneath. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlossCard(
    color: DmcColor,
    entry: InventoryEntry,
    isOpen: Boolean,
    onToggleOpen: () -> Unit,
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
    val ink = color.inkColor
    ThreadTile(color) {
        SlimRow(color, entry, isOpen, onToggleOpen)
        if (isOpen) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (entry.isOwned) AmountPicker(entry.amount, color.code, onAmount)
                Spacer(Modifier.weight(1f))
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
            if (entry.notes.isNotBlank() && !showNotes) {
                Text(entry.notes, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
            if (similar != null) SimilarStrip(similar, stash, onPickSimilar)
            // Both counters on one line when they fit; on small screens or with large text
            // the Skeins counter moves to its own line instead of being squashed.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CompactCounter("Bobbins", entry.bobbins, color.code, onBobbins)
                CompactCounter("Skeins", entry.skeins, color.code, onSkeins)
            }
            if (showNotes) {
                var text by remember(color.code) { mutableStateOf(entry.notes) }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onNotes(it) },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = FieldShape,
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

/** The part of a colour that always shows: "310 ✓ Black", then the bobbin and skein counts. */
@Composable
private fun SlimRow(color: DmcColor, entry: InventoryEntry, isOpen: Boolean, onClick: () -> Unit) {
    val type = MaterialTheme.typography
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "DMC ${color.code} ${color.name}. " +
                    "Bobbins: ${entry.bobbins}, skeins: ${entry.skeins}." +
                    (if (entry.isOwned && entry.amount != Amount.Full) " ${entry.amount.label}." else "") +
                    if (entry.notes.isNotBlank()) " Has notes." else ""
                stateDescription = if (isOpen) "Open" else "Closed"
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(color.code, style = type.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        if (entry.isOwned) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(start = 4.dp).size(18.dp))
        }
        Text(
            color.name,
            style = type.bodyMedium.copy(lineHeight = 17.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        if (entry.notes.isNotBlank()) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(14.dp))
        }
        if (entry.isOwned && entry.amount != Amount.Full) {
            AmountMeter(entry.amount)
            Spacer(Modifier.width(8.dp))
        }
        SlimCount(entry.bobbins) { BobbinGlyph(it) }
        Spacer(Modifier.width(8.dp))
        SlimCount(entry.skeins) { SkeinGlyph(it) }
    }
}

/** Little picture plus a number; faded when the number is 0. */
@Composable
private fun SlimCount(count: Int, glyph: @Composable (Color) -> Unit) {
    val ink = LocalContentColor.current.copy(alpha = if (count > 0) 1f else 0.6f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        glyph(ink)
        Text(
            count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
            modifier = Modifier.padding(start = 3.dp).widthIn(min = 12.dp),
        )
    }
}

/** Counter on one line: "Bobbins  − 2 +". */
@Composable
private fun CompactCounter(label: String, count: Int, code: String, onChange: (Int) -> Unit) {
    val ink = LocalContentColor.current
    @Composable
    fun Step(sign: String, delta: Int, enabled: Boolean, desc: String) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ink.copy(alpha = if (enabled) 0.18f else 0.07f))
                .clickable(enabled = enabled) { onChange(delta) }
                .semantics { contentDescription = desc },
            contentAlignment = Alignment.Center,
        ) {
            Text(sign, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ink.copy(alpha = if (enabled) 1f else 0.35f))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 6.dp))
        Step("−", -1, count > 0, "Remove one $label, DMC $code")
        Text(
            count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.widthIn(min = 28.dp),
        )
        Step("+", 1, true, "Add one $label, DMC $code")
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
    Column(Modifier.padding(bottom = 8.dp)) {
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
