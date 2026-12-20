package com.jesterace.flosskeeper.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Plum = Color(0xFF6B3E75)
private val PlumLight = Color(0xFFE3C6EA)

@Composable
fun FlossKeeperTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val scheme = if (dark) {
        darkColorScheme(primary = PlumLight, onPrimary = Color(0xFF3A1F41))
    } else {
        lightColorScheme(primary = Plum, onPrimary = Color.White, primaryContainer = PlumLight)
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
