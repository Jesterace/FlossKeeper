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
/**
 * Black or white text, whichever has more contrast on this thread colour
 * (WCAG relative luminance, so mid-tones like DMC 372 get black text).
 */
val DmcColor.inkColor: Color
    get() {
        fun lin(c: Long): Double {
            val v = c / 255.0
            return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        val l = 0.2126 * lin(argb shr 16 and 0xFF) + 0.7152 * lin(argb shr 8 and 0xFF) + 0.0722 * lin(argb and 0xFF)
        val onBlack = (l + 0.05) / 0.05
        val onWhite = 1.05 / (l + 0.05)
        return if (onBlack >= onWhite) Color.Black else Color.White
    }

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
