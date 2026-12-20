package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jesterace.flosskeeper.data.DmcColor
import com.jesterace.flosskeeper.data.InventoryEntry
import com.jesterace.flosskeeper.data.StashQueries

/** Every DMC colour the user does not own yet, with copy and share buttons. */
@Composable
fun ShoppingScreen(
    colors: List<DmcColor>,
    stash: Map<String, InventoryEntry>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val missing = StashQueries.missing(colors, stash)
    var status by remember { mutableStateOf("") }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Missing colours", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Owned: ${colors.size - missing.size}  ·  Missing: ${missing.size}  ·  Total DMC: ${colors.size}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(onClick = {
                        copyText(context, "FlossKeeper missing colours", StashQueries.missingPlainText(colors, stash))
                        status = "Missing colours list copied."
                    }) {
                        Text("Copy list")
                    }
                    OutlinedButton(
                        onClick = { shareText(context, "FlossKeeper missing colours", StashQueries.missingPlainText(colors, stash)) },
                        contentPadding = ButtonDefaults.ContentPadding,
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Share")
                    }
                }
                if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (missing.isEmpty()) {
            item { Text("You currently own every DMC colour in the app list.", style = MaterialTheme.typography.bodyLarge) }
        }
        items(missing, key = { it.code }) { ColorRow(it) }
    }
}
