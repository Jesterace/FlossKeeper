package com.jesterace.flosskeeper.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext

/** Light / dark choice. System follows the phone's own dark-mode setting. */
enum class ThemeMode(val label: String) { System("Auto"), Light("Light"), Dark("Dark") }

/** Key colours for one palette, in light and dark form. */
private class Tones(
    val primary: Color, val onPrimary: Color, val container: Color, val onContainer: Color,
    val secondaryContainer: Color, val background: Color, val surfaceVariant: Color,
)

/**
 * Colour themes the user can pick. [swatch] is the dot shown in the theme picker.
 * Device = Android 12+ "Material You" colours taken from the wallpaper.
 */
enum class ThemeColor(val label: String, val swatch: Color) {
    Plum("Plum", Color(0xFF6B3E75)),
    Ocean("Ocean", Color(0xFF1F5F8B)),
    Forest("Forest", Color(0xFF2E6B3A)),
    Rose("Rose", Color(0xFFA23B5C)),
    Sunset("Sunset", Color(0xFFB4541A)),
    Slate("Slate", Color(0xFF4A5568)),
    Device("Device", Color(0xFF888888));

    companion object {
        /** Wallpaper colours only exist on Android 12 (API 31) and newer. */
        val available: List<ThemeColor>
            get() = entries.filter { it != Device || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    }
}

private fun light(c: ThemeColor): Tones = when (c) {
    ThemeColor.Plum -> Tones(Color(0xFF6B3E75), Color.White, Color(0xFFF3DAF8), Color(0xFF2B0C33), Color(0xFFEDDDEE), Color(0xFFFFF7FC), Color(0xFFECDFEB))
    ThemeColor.Ocean -> Tones(Color(0xFF1F5F8B), Color.White, Color(0xFFCDE5FF), Color(0xFF001D33), Color(0xFFD7E3F0), Color(0xFFF6FAFE), Color(0xFFDDE3EA))
    ThemeColor.Forest -> Tones(Color(0xFF2E6B3A), Color.White, Color(0xFFB6F2BC), Color(0xFF00210B), Color(0xFFD5E8D3), Color(0xFFF6FBF3), Color(0xFFDCE5D9))
    ThemeColor.Rose -> Tones(Color(0xFFA23B5C), Color.White, Color(0xFFFFD9E1), Color(0xFF3F0019), Color(0xFFF7DDE2), Color(0xFFFFF8F8), Color(0xFFF2DDE1))
    ThemeColor.Sunset -> Tones(Color(0xFFB4541A), Color.White, Color(0xFFFFDBCA), Color(0xFF370E00), Color(0xFFF8E1D4), Color(0xFFFFF8F5), Color(0xFFF4DED4))
    ThemeColor.Slate, ThemeColor.Device -> Tones(Color(0xFF4A5568), Color.White, Color(0xFFD8E2F2), Color(0xFF101C2B), Color(0xFFDDE1E8), Color(0xFFF8F9FB), Color(0xFFE0E2E8))
}

private fun dark(c: ThemeColor): Tones = when (c) {
    ThemeColor.Plum -> Tones(Color(0xFFE3C6EA), Color(0xFF3A1F41), Color(0xFF53305C), Color(0xFFF3DAF8), Color(0xFF4F4350), Color(0xFF18121A), Color(0xFF4C444D))
    ThemeColor.Ocean -> Tones(Color(0xFF95CCFF), Color(0xFF003352), Color(0xFF004B74), Color(0xFFCDE5FF), Color(0xFF3B4857), Color(0xFF101418), Color(0xFF41474D))
    ThemeColor.Forest -> Tones(Color(0xFF9BD5A1), Color(0xFF003916), Color(0xFF145225), Color(0xFFB6F2BC), Color(0xFF3B4B3B), Color(0xFF101510), Color(0xFF414941))
    ThemeColor.Rose -> Tones(Color(0xFFFFB1C4), Color(0xFF63002D), Color(0xFF842345), Color(0xFFFFD9E1), Color(0xFF5B3F45), Color(0xFF1A1113), Color(0xFF514347))
    ThemeColor.Sunset -> Tones(Color(0xFFFFB68F), Color(0xFF592000), Color(0xFF8A3D06), Color(0xFFFFDBCA), Color(0xFF5B4136), Color(0xFF1A120E), Color(0xFF52443C))
    ThemeColor.Slate, ThemeColor.Device -> Tones(Color(0xFFBCC7DB), Color(0xFF263141), Color(0xFF3C4758), Color(0xFFD8E2F2), Color(0xFF41474F), Color(0xFF111316), Color(0xFF44474E))
}

private fun scheme(c: ThemeColor, isDark: Boolean): ColorScheme {
    val t = if (isDark) dark(c) else light(c)
    return if (isDark) {
        darkColorScheme(
            primary = t.primary, onPrimary = t.onPrimary,
            primaryContainer = t.container, onPrimaryContainer = t.onContainer,
            secondaryContainer = t.secondaryContainer, onSecondaryContainer = t.onContainer,
            background = t.background, surface = t.background,
            surfaceContainer = t.surfaceVariant.copy(alpha = 0.45f).compositeOver(t.background),
            surfaceVariant = t.surfaceVariant,
        )
    } else {
        lightColorScheme(
            primary = t.primary, onPrimary = t.onPrimary,
            primaryContainer = t.container, onPrimaryContainer = t.onContainer,
            secondaryContainer = t.secondaryContainer, onSecondaryContainer = t.onContainer,
            background = t.background, surface = t.background,
            surfaceContainer = t.surfaceVariant.copy(alpha = 0.6f).compositeOver(t.background),
            surfaceVariant = t.surfaceVariant,
        )
    }
}

@Composable
fun FlossKeeperTheme(
    dark: Boolean = isSystemInDarkTheme(),
    color: ThemeColor = ThemeColor.Plum,
    content: @Composable () -> Unit,
) {
    val scheme = if (color == ThemeColor.Device && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val ctx = LocalContext.current
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        scheme(color, dark)
    }
    MaterialTheme(colorScheme = scheme, typography = StitchTypography, content = content)
}

/** Saves the theme choice on the phone so it is kept after closing the app. */
class ThemePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("theme", Context.MODE_PRIVATE)

    var mode: ThemeMode
        get() = ThemeMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: ThemeMode.System
        set(v) { prefs.edit().putString("mode", v.name).apply() }

    var color: ThemeColor
        get() = ThemeColor.entries.firstOrNull { it.name == prefs.getString("color", null) } ?: ThemeColor.Plum
        set(v) { prefs.edit().putString("color", v.name).apply() }
}
