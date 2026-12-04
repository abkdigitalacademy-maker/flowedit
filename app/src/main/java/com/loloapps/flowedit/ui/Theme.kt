package com.loloapps.flowedit.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** One colour theme. It has a dark and a light version. */
class Accent(
    val name: String, val primary: Color, val secondary: Color, val secondaryLight: Color,
    val darkBg: Color, val darkCard: Color, val darkBar: Color, val lightBg: Color
)

/** The chosen theme and light / dark mode. Saved on the phone. */
object Themes {
    val accents = listOf(
        Accent("Midnight", Color(0xFF526BFF), Color(0xFF00D4FF), Color(0xFF0079A8), Color(0xFF17112F), Color(0xFF241B4A), Color(0xFF1D1540), Color(0xFFF3F4FF)),
        Accent("Ocean", Color(0xFF1E88E5), Color(0xFF4DD0E1), Color(0xFF00838F), Color(0xFF0B1B2B), Color(0xFF14304A), Color(0xFF102538), Color(0xFFF0F7FC)),
        Accent("Forest", Color(0xFF2E9E5B), Color(0xFF9BE15D), Color(0xFF4C8A1F), Color(0xFF0F1F17), Color(0xFF1B3626), Color(0xFF142A1D), Color(0xFFF1F8F3)),
        Accent("Sunset", Color(0xFFE8553D), Color(0xFFFFB347), Color(0xFFB36200), Color(0xFF241018), Color(0xFF3C1B28), Color(0xFF2E1520), Color(0xFFFFF4F0)),
        Accent("Royal", Color(0xFF8E5CFF), Color(0xFFFF7ACB), Color(0xFFB0307F), Color(0xFF1A1033), Color(0xFF2C1B55), Color(0xFF221445), Color(0xFFF7F2FF)),
        Accent("Charcoal", Color(0xFF4F8CFF), Color(0xFF8AE6FF), Color(0xFF00789A), Color(0xFF121212), Color(0xFF222222), Color(0xFF1A1A1A), Color(0xFFF5F5F5))
    )

    /** 0 = follow the phone, 1 = light, 2 = dark */
    var mode by mutableIntStateOf(0)
    var accent by mutableIntStateOf(0)
    var systemDark by mutableStateOf(true)

    val isDark: Boolean get() = when (mode) { 1 -> false; 2 -> true; else -> systemDark }

    private const val PREFS = "flowedit_prefs"

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        mode = p.getInt("theme_mode", 0).coerceIn(0, 2)
        accent = p.getInt("theme_accent", 0).coerceIn(0, accents.lastIndex)
        systemDark = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun setMode(ctx: Context, m: Int) {
        mode = m
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("theme_mode", m).apply()
    }

    fun setAccent(ctx: Context, a: Int) {
        accent = a
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("theme_accent", a).apply()
    }
}

/** The FlowEdit colours. They follow the chosen theme and light / dark mode. */
object Palette {
    private val a: Accent get() = Themes.accents[Themes.accent]
    private val dark: Boolean get() = Themes.isDark

    val Midnight: Color get() = if (dark) a.darkBg else a.lightBg
    val Electric: Color get() = a.primary
    val Cyan: Color get() = if (dark) a.secondary else a.secondaryLight
    val Card: Color get() = if (dark) a.darkCard else Color.White
    val Text: Color get() = if (dark) Color(0xFFF1EFFF) else Color(0xFF1B1830)
    val Muted: Color get() = if (dark) Color(0xFFB9B3DA) else Color(0xFF5E5A80)
    val Bar: Color get() = if (dark) a.darkBar else Color(0xFFE6E9F7)
}

@Composable
fun FlowTheme(content: @Composable () -> Unit) {
    val sys = isSystemInDarkTheme()
    SideEffect { if (Themes.systemDark != sys) Themes.systemDark = sys }
    val scheme = if (Themes.isDark) {
        darkColorScheme(
            primary = Palette.Electric, onPrimary = Color.White, secondary = Palette.Cyan,
            background = Palette.Midnight, surface = Palette.Midnight, onSurface = Palette.Text, onBackground = Palette.Text,
            surfaceVariant = Palette.Card, onSurfaceVariant = Palette.Muted, surfaceContainer = Palette.Bar,
            surfaceContainerHigh = Palette.Card, outline = Color(0xFF5B5290)
        )
    } else {
        lightColorScheme(
            primary = Palette.Electric, onPrimary = Color.White, secondary = Palette.Cyan,
            background = Palette.Midnight, surface = Palette.Midnight, onSurface = Palette.Text, onBackground = Palette.Text,
            surfaceVariant = Palette.Card, onSurfaceVariant = Palette.Muted, surfaceContainer = Palette.Bar,
            surfaceContainerHigh = Color.White, outline = Color(0xFF9A96BC)
        )
    }
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect {
        (view.context as? android.app.Activity)?.window?.let { w ->
            val c = androidx.core.view.WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !Themes.isDark
            c.isAppearanceLightNavigationBars = !Themes.isDark
        }
    }
    MaterialTheme(colorScheme = scheme) {
        androidx.compose.material3.Surface(color = scheme.background, contentColor = scheme.onBackground, content = content)
    }
}
