package com.jesterace.flosskeeper.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jesterace.flosskeeper.data.DmcColor

/** Copies plain text to the system clipboard. */
fun copyText(context: Context, label: String, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** Opens the Android share sheet (email, messages, notes, Drive...) with plain text. */
fun shareText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** One compact colour row, filled with the thread colour: code, name, and an optional line under the name. */
/** Black or white text, whichever reads best on this thread colour. */
val DmcColor.inkColor: Color get() = if (isLight) Color.Black else Color.White

@Composable
fun ColorRow(color: DmcColor, detail: String? = null, badge: @Composable (() -> Unit)? = null) {
    val ink = color.inkColor
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, ink.copy(alpha = 0.3f), CardDefaults.shape),
        colors = CardDefaults.cardColors(containerColor = Color(color.argb), contentColor = ink),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text("DMC ${color.code}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(color.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
            }
            if (badge != null) badge()
        }
    }
}
