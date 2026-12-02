package com.loloapps.flowedit.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The FlowEdit colours: midnight purple, electric blue and cyan. */
object Palette {
    val Midnight = Color(0xFF17112F)
    val Electric = Color(0xFF526BFF)
    val Cyan = Color(0xFF00D4FF)
    val Card = Color(0xFF241B4A)
    val Text = Color(0xFFF1EFFF)
    val Muted = Color(0xFFB9B3DA)
    val Bar = Color(0xFF1D1540)
}

@Composable
fun FlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Electric,
            onPrimary = Color.White,
            secondary = Palette.Cyan,
            background = Palette.Midnight,
            surface = Palette.Midnight,
            onSurface = Palette.Text,
            onBackground = Palette.Text,
            surfaceVariant = Palette.Card,
            onSurfaceVariant = Palette.Muted,
            surfaceContainer = Palette.Bar,
            outline = Color(0xFF5B5290)
        ),
        content = content
    )
}
