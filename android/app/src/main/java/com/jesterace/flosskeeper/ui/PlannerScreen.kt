package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jesterace.flosskeeper.data.DmcColor
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.data.StashQueries

/** Paste a pattern's DMC codes and see what you own and what you need to buy. */
@Composable
fun PlannerScreen(
    colors: List<DmcColor>,
    stash: Map<String, InventoryEntry>,
    input: String,
    onInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    reading: Boolean = false,
    onImport: () -> Unit = {},
) {
    val context = LocalContext.current
    val required = StashQueries.patternColors(colors, input)
    val owned = required.count { stash[it.code]?.isOwned == true }
    var status by remember { mutableStateOf("") }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pattern Planner", style = MaterialTheme.typography.headlineSmall)
                Text("Import a pattern PDF, or paste its DMC colours.")
                OutlinedTextField(
                    value = input,
                    onValueChange = { onInputChange(it); status = "" },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    placeholder = { Text("310\n666\nBlanc\nB5200\n3847") },
                    label = { Text("Pattern colours") },
                    shape = FieldShape,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        copyText(context, "FlossKeeper need to buy", StashQueries.needToBuyText(colors, stash, input))
                        status = "Need-to-buy list copied."
                    }, enabled = required.isNotEmpty()) {
                        Text("Copy need-to-buy")
                    }
                    OutlinedButton(
                        onClick = { shareText(context, "FlossKeeper pattern report", StashQueries.patternReport(colors, stash, input)) },
                        enabled = required.isNotEmpty(),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Share report")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { status = ""; onImport() }, enabled = !reading) {
                        Text(if (reading) "Reading…" else "Import PDF")
                    }
                    TextButton(onClick = { onInputChange(""); status = "" }, enabled = input.isNotEmpty()) { Text("Clear") }
                }
                if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodyMedium)
                if (required.isEmpty()) {
                    Text("No recognised DMC colours yet.", style = MaterialTheme.typography.bodyLarge)
                    Text("Tip: paste codes like 310, 666, Blanc, B5200, 3847.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        "Required: ${required.size}  ·  Owned: $owned  ·  Need to buy: ${required.size - owned}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        items(required, key = { it.code }) { color ->
            val entry = stash[color.code] ?: InventoryEntry()
            ColorRow(color, detail = "Bobbins: ${entry.bobbins}  ·  Skeins: ${entry.skeins}") {
                StatusBadge(entry.isOwned)
            }
        }
    }
}

@Composable
private fun StatusBadge(owned: Boolean) {
    Surface(
        color = if (owned) Color(0xFF2E7D32) else Color(0xFFC62828),
        contentColor = Color.White,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            if (owned) "OWNED" else "MISSING",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}
