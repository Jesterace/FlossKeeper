package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jesterace.flosskeeper.R
import com.jesterace.flosskeeper.data.DmcColor

/** Nunito, bundled with the app (SIL Open Font License, see assets/licenses/). */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

/** Material type scale, all in Nunito. */
val StitchTypography: Typography = Typography().let { t ->
    fun TextStyle.n() = copy(fontFamily = Nunito)
    t.copy(
        displayLarge = t.displayLarge.n(), displayMedium = t.displayMedium.n(), displaySmall = t.displaySmall.n(),
        headlineLarge = t.headlineLarge.n(), headlineMedium = t.headlineMedium.n(), headlineSmall = t.headlineSmall.n(),
        titleLarge = t.titleLarge.n(), titleMedium = t.titleMedium.n(), titleSmall = t.titleSmall.n(),
        bodyLarge = t.bodyLarge.n(), bodyMedium = t.bodyMedium.n(), bodySmall = t.bodySmall.n(),
        labelLarge = t.labelLarge.n(), labelMedium = t.labelMedium.n(), labelSmall = t.labelSmall.n(),
    )
}

/** Corner shape of the colour tiles. */
val TileShape: Shape = RoundedCornerShape(14.dp)

/** Corner shape for text boxes and small controls. */
val FieldShape: Shape = RoundedCornerShape(14.dp)

/**
 * A tile filled with the thread colour, with a dashed "running stitch" just inside
 * the edge in the tile's text colour (black or white, whichever reads better).
 */
@Composable
fun ThreadTile(color: DmcColor, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val ink = color.inkColor
    val decorated = modifier
        .shadow(2.dp, TileShape)
        .clip(TileShape)
        .background(Color(color.argb))
        .drawWithContent {
            val inset = 5.dp.toPx()
            drawRoundRect(
                color = ink.copy(alpha = 0.5f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(10.dp.toPx()),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 4.dp.toPx())),
                ),
            )
            drawContent()
        }
    CompositionLocalProvider(LocalContentColor provides ink) {
        Column(decorated.fillMaxWidth(), content = content)
    }
}

/**
 * Small drawing of a floss bobbin (a flat card with thread wound round the middle),
 * used next to the app name.
 */
@Composable
fun BobbinMark(size: Dp = 26.dp, tint: Color = MaterialTheme.colorScheme.primary) {
    val threads = listOf(Color(0xFFC72B3B), Color(0xFFE6A23C), Color(0xFF3F8F5A), Color(0xFF3A6FB0))
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cardW = w * 0.62f
        val left = (w - cardW) / 2
        // Card.
        drawRoundRect(tint, Offset(left, 0f), Size(cardW, h), CornerRadius(w * 0.08f))
        // Wound thread in the middle, as coloured bands.
        val bandTop = h * 0.26f
        val bandH = h * 0.48f
        val bandW = cardW + w * 0.14f
        val bandLeft = (w - bandW) / 2
        threads.forEachIndexed { i, c ->
            drawRoundRect(
                c,
                Offset(bandLeft, bandTop + i * bandH / threads.size),
                Size(bandW, bandH / threads.size + 0.5f),
                CornerRadius(w * 0.05f),
            )
        }
        // Holes punched in the card above and below the thread.
        drawCircle(Color.White.copy(alpha = 0.85f), w * 0.06f, Offset(w / 2, h * 0.13f))
        drawCircle(Color.White.copy(alpha = 0.85f), w * 0.06f, Offset(w / 2, h * 0.87f))
    }
}

/** One-colour bobbin picture for counts: a card with thread wound round the middle. */
@Composable
fun BobbinGlyph(ink: Color) {
    Canvas(Modifier.size(width = 13.dp, height = 16.dp)) {
        val w = size.width
        val h = size.height
        val line = 1.5.dp.toPx()
        drawRoundRect(
            ink, Offset(w * 0.12f + line / 2, line / 2), Size(w * 0.76f - line, h - line),
            CornerRadius(2.dp.toPx()), style = Stroke(line),
        )
        drawRoundRect(ink, Offset(0f, h * 0.28f), Size(w, h * 0.44f), CornerRadius(1.5.dp.toPx()))
    }
}

/** One-colour skein picture for counts: a long loop of thread held by two paper bands. */
@Composable
fun SkeinGlyph(ink: Color) {
    Canvas(Modifier.size(width = 9.dp, height = 18.dp)) {
        val w = size.width
        val h = size.height
        val line = 1.5.dp.toPx()
        drawRoundRect(
            ink, Offset(line, line / 2), Size(w - line * 2, h - line),
            CornerRadius(w / 2), style = Stroke(line),
        )
        drawLine(ink, Offset(w / 2, h * 0.12f), Offset(w / 2, h * 0.88f), line * 0.7f)
        for (y in listOf(0.24f, 0.6f)) drawRect(ink, Offset(0f, h * y), Size(w, h * 0.16f))
    }
}

/** Dashed "stitched" line, used under the header. */
@Composable
fun StitchLine(color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
    Box(
        Modifier.fillMaxWidth().size(height = 2.dp, width = 0.dp).drawWithContent {
            drawLine(
                color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())),
            )
        },
    )
}
