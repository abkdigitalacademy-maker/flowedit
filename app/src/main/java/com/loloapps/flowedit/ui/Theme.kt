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

/** One accent colour: used for buttons, sliders and highlights. */
class Accent(val name: String, val primary: Color, val secondary: Color, val secondaryLight: Color)

/** One background: the colour behind everything, the cards on it and the bars. */
class Backdrop(val name: String, val dark: Boolean, val bg: Color, val card: Color, val bar: Color, val phone: Boolean = false)

/** The chosen accent and background. Saved on the phone. New installs start with the light (white) background and the purple accent. */
object Themes {
    val accents = listOf(
        Accent("Purple", Color(0xFF8E5CFF), Color(0xFF22D3C5), Color(0xFF00897B)),
        Accent("Blue", Color(0xFF3D7BFF), Color(0xFF7CC4FF), Color(0xFF1B5FCC)),
        Accent("Sky", Color(0xFF1FA8F0), Color(0xFF8FE0FF), Color(0xFF0079A8)),
        Accent("Teal", Color(0xFF13A89A), Color(0xFF7CF0E2), Color(0xFF00786E)),
        Accent("Green", Color(0xFF2E9E5B), Color(0xFF9BE15D), Color(0xFF4C8A1F)),
        Accent("Gold", Color(0xFFE0A800), Color(0xFFFFE08A), Color(0xFF9A6F00)),
        Accent("Orange", Color(0xFFF2751A), Color(0xFFFFB347), Color(0xFFB36200)),
        Accent("Red", Color(0xFFE5393A), Color(0xFFFF8A80), Color(0xFFB02020)),
        Accent("Pink", Color(0xFFEC4899), Color(0xFFFF9BD0), Color(0xFFB0307F))
    )

    val backdrops = listOf(
        Backdrop("Light", false, Color(0xFFF5F6FB), Color.White, Color(0xFFE6E9F7)),
        Backdrop("Black", true, Color(0xFF000000), Color(0xFF161616), Color(0xFF0B0B0B)),
        Backdrop("Dark grey", true, Color(0xFF121212), Color(0xFF242424), Color(0xFF1A1A1A)),
        Backdrop("Navy", true, Color(0xFF0A1630), Color(0xFF14264A), Color(0xFF101E3D)),
        Backdrop("Forest", true, Color(0xFF0F1F17), Color(0xFF1B3626), Color(0xFF142A1D)),
        Backdrop("Wine", true, Color(0xFF241018), Color(0xFF3C1B28), Color(0xFF2E1520)),
        Backdrop("Brown", true, Color(0xFF1F1510), Color(0xFF36261B), Color(0xFF2B1D15)),
        Backdrop("Midnight purple", true, Color(0xFF17112F), Color(0xFF241B4A), Color(0xFF1D1540)),
        Backdrop("Match phone", false, Color(0xFFF5F6FB), Color.White, Color(0xFFE6E9F7), phone = true)
    )

    var accent by mutableIntStateOf(0)
    var backdrop by mutableIntStateOf(0)
    var systemDark by mutableStateOf(true)

    /** The background really in use ("Match phone" turns into dark grey or light, following the phone). */
    val current: Backdrop get() {
        val b = backdrops[backdrop]
        return if (b.phone && systemDark) backdrops[2] else b
    }
    val isDark: Boolean get() = current.dark

    private const val PREFS = "flowedit_prefs"

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        accent = p.getInt("theme_acc", 0).coerceIn(0, accents.lastIndex)
        backdrop = p.getInt("theme_bg", 0).coerceIn(0, backdrops.lastIndex)
        systemDark = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun setBackdrop(ctx: Context, i: Int) {
        backdrop = i
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("theme_bg", i).apply()
    }

    fun setAccent(ctx: Context, a: Int) {
        accent = a
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("theme_acc", a).apply()
    }
}

/** The FlowEdit colours. They follow the chosen accent and background. */
object Palette {
    private val a: Accent get() = Themes.accents[Themes.accent]
    private val b: Backdrop get() = Themes.current
    private val dark: Boolean get() = Themes.isDark

    val Midnight: Color get() = b.bg
    val Electric: Color get() = a.primary
    val Cyan: Color get() = if (dark) a.secondary else a.secondaryLight
    /** Cards are glossy: a touch of the accent shines through at the top. */
    val Card: Color get() = b.card
    val Text: Color get() = if (dark) Color(0xFFF1EFFF) else Color(0xFF1B1830)
    val Muted: Color get() = if (dark) Color(0xFFB9B3DA) else Color(0xFF5E5A80)
    val Bar: Color get() = b.bar
    /** The picture behind every screen: the background colour with a soft glow of the accent at the top. */
    val Screen: androidx.compose.ui.graphics.Brush get() = androidx.compose.ui.graphics.Brush.verticalGradient(
        listOf(androidx.compose.ui.graphics.lerp(b.bg, a.primary, if (dark) 0.16f else 0.10f), b.bg, b.bg)
    )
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
            surfaceContainerHigh = Palette.Card, outline = Color(0xFF9A96BC)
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
