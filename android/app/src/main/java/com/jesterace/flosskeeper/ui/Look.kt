package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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

/**
 * Overall visual style of the app. Classic = the original stock Material look.
 * The others are style directions with their own fonts, tile shapes and counters.
 */
enum class Look(val label: String) {
    Classic("Classic"),
    Silk("Silk"),
    Bold("Bold"),
    Stitch("Stitch"),
}

val LocalLook = staticCompositionLocalOf { Look.Classic }

/** Fonts bundled with the app (all SIL Open Font License, licences in app/src/main/assets/licenses/). */
object LookFonts {
    val nunito = FontFamily(
        Font(R.font.nunito_regular, FontWeight.Normal),
        Font(R.font.nunito_semibold, FontWeight.Medium),
        Font(R.font.nunito_semibold, FontWeight.SemiBold),
        Font(R.font.nunito_extrabold, FontWeight.Bold),
        Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    )
    val fraunces = FontFamily(
        Font(R.font.fraunces_semibold, FontWeight.Normal),
        Font(R.font.fraunces_semibold, FontWeight.SemiBold),
        Font(R.font.fraunces_bold, FontWeight.Bold),
    )
    val grotesk = FontFamily(
        Font(R.font.space_grotesk_regular, FontWeight.Normal),
        Font(R.font.space_grotesk_medium, FontWeight.Medium),
        Font(R.font.space_grotesk_medium, FontWeight.SemiBold),
        Font(R.font.space_grotesk_bold, FontWeight.Bold),
    )
}

private fun Typography.withFonts(body: FontFamily, display: FontFamily): Typography {
    fun TextStyle.b() = copy(fontFamily = body)
    fun TextStyle.d() = copy(fontFamily = display)
    return copy(
        displayLarge = displayLarge.d(), displayMedium = displayMedium.d(), displaySmall = displaySmall.d(),
        headlineLarge = headlineLarge.d(), headlineMedium = headlineMedium.d(), headlineSmall = headlineSmall.d(),
        titleLarge = titleLarge.d(), titleMedium = titleMedium.b(), titleSmall = titleSmall.b(),
        bodyLarge = bodyLarge.b(), bodyMedium = bodyMedium.b(), bodySmall = bodySmall.b(),
        labelLarge = labelLarge.b(), labelMedium = labelMedium.b(), labelSmall = labelSmall.b(),
    )
}

fun Look.typography(): Typography = when (this) {
    Look.Classic -> Typography()
    Look.Silk -> Typography().withFonts(LookFonts.nunito, LookFonts.fraunces)
    Look.Bold -> Typography().withFonts(LookFonts.grotesk, LookFonts.grotesk)
    Look.Stitch -> Typography().withFonts(LookFonts.nunito, LookFonts.nunito)
}

/** Corner shape of the colour tiles. */
val Look.tileShape: Shape
    get() = when (this) {
        Look.Classic -> RoundedCornerShape(12.dp)
        Look.Silk -> RoundedCornerShape(22.dp)
        Look.Bold -> RoundedCornerShape(6.dp)
        Look.Stitch -> RoundedCornerShape(14.dp)
    }

/** Corner shape for the search box. */
val Look.fieldShape: Shape
    get() = when (this) {
        Look.Classic -> RoundedCornerShape(4.dp)
        Look.Silk -> RoundedCornerShape(50)
        Look.Bold -> RoundedCornerShape(6.dp)
        Look.Stitch -> RoundedCornerShape(14.dp)
    }

/** Wraps app content so every screen picks up the chosen look's fonts. */
@Composable
fun ProvideLook(look: Look, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLook provides look) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = look.typography(),
            content = content,
        )
    }
}

/**
 * A tile filled with the thread colour, decorated for the current look:
 * Silk = soft shadow and a satin sheen with fine strand lines,
 * Bold = flat with a thin edge, Stitch = dashed "running stitch" inside the edge.
 */
@Composable
fun ThreadTile(color: DmcColor, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val look = LocalLook.current
    val fill = Color(color.argb)
    val ink = color.inkColor
    val shape = look.tileShape
    val decorated = when (look) {
        Look.Classic -> modifier.border(1.dp, ink.copy(alpha = 0.3f), shape).clip(shape).background(fill)
        Look.Silk -> modifier
            .shadow(5.dp, shape, ambientColor = fill, spotColor = fill)
            .clip(shape)
            .background(fill)
            .drawWithContent {
                // Satin sheen: light at the top, slightly deeper at the bottom.
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.16f),
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.10f),
                    ),
                )
                // Fine diagonal strands, like the twist in a length of floss.
                val step = 5.dp.toPx()
                val strand = ink.copy(alpha = 0.05f)
                var x = -size.height
                while (x < size.width) {
                    drawLine(strand, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.dp.toPx())
                    x += step
                }
                drawContent()
            }
        Look.Bold -> modifier.clip(shape).background(fill).border(1.dp, ink.copy(alpha = 0.14f), shape)
        Look.Stitch -> modifier
            .shadow(2.dp, shape)
            .clip(shape)
            .background(fill)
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

/** Light dashed line used under the header in the Stitch look. */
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
