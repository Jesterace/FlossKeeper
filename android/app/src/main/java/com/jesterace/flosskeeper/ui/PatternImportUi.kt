package com.jesterace.flosskeeper.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jesterace.flosskeeper.data.DmcColor
import com.jesterace.flosskeeper.data.PatternScan

/** A pattern that was read, waiting for the user to check its colours. */
data class PatternReview(val name: String, val scan: PatternScan, val ticked: Set<String>)

/** Opens the phone's own file picker, showing PDFs only. */
@Composable
fun rememberPatternPicker(viewModel: FlossViewModel): () -> Unit {
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importPattern(uri)
    }
    return {
        try {
            opener.launch(arrayOf("application/pdf"))
        } catch (e: ActivityNotFoundException) {
            viewModel.backupMessage.value = BackupMessage("This device has no file picker.")
        }
    }
}

/** "Check the colours": everything found in the pattern, with a tick box each. */
@Composable
fun PatternReviewDialog(viewModel: FlossViewModel) {
    val current by viewModel.patternReview.collectAsStateWithLifecycle()
    val review = current ?: return
    val scan = review.scan
    AlertDialog(
        onDismissRequest = viewModel::cancelPattern,
        title = { Text("Check the colours") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { Text(review.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                items(scan.sure, key = { it.code }) { ReviewRow(it, it.code in review.ticked, viewModel::togglePatternColor) }
                if (scan.unsure.isNotEmpty()) {
                    item {
                        Text(
                            "Not sure about these. Tick any that belong.",
                            modifier = Modifier.padding(top = 8.dp),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(scan.unsure, key = { it.code }) { ReviewRow(it, it.code in review.ticked, viewModel::togglePatternColor) }
                }
                if (scan.unknown.isNotEmpty()) {
                    item {
                        Text(
                            "In the pattern, but not in this app's colour list: ${scan.unknown.joinToString(", ")}",
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::usePattern, enabled = review.ticked.isNotEmpty()) {
                Text(if (review.ticked.size == 1) "Use 1 colour" else "Use ${review.ticked.size} colours")
            }
        },
        dismissButton = { TextButton(onClick = viewModel::cancelPattern) { Text("Cancel") } },
    )
}

@Composable
private fun ReviewRow(color: DmcColor, ticked: Boolean, onToggle: (String) -> Unit) {
    ThreadTile(color) {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(ticked, role = Role.Checkbox) { onToggle(color.code) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ink = color.inkColor
            Checkbox(
                ticked, onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = ink, uncheckedColor = ink,
                    checkmarkColor = Color(color.argb),
                ),
            )
            Text(color.code, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(color.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
