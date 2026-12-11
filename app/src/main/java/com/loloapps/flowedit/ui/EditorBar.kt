package com.loloapps.flowedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.loloapps.flowedit.keepAccess
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loloapps.flowedit.FitBackground
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.VideoShape
import com.loloapps.flowedit.effectiveShape
import kotlin.math.roundToInt

/**
 * One row of the bottom bar. [backGlyph] is the small arrow on the left: "«" while you edit one
 * chosen item, "‹" one level up, nothing on the main row.
 */
@Composable
fun BarRow(backGlyph: String?, onBack: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (backGlyph != null) {
            Box(
                Modifier.padding(end = 6.dp).size(width = 40.dp, height = 54.dp).clip(RoundedCornerShape(12.dp))
                    .background(Palette.Card).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Text(backGlyph, fontSize = 22.sp, color = Palette.Cyan) }
        }
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/** A short panel at the bottom: the preview and the timeline stay on the screen above it. */
@Composable
fun ToolSheet(title: String, maxHeight: Dp, onDone: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().heightIn(max = maxHeight)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(Palette.Bar)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Palette.Cyan)
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onDone), contentAlignment = Alignment.Center) {
                Text("✓", fontSize = 24.sp, color = Palette.Cyan)
            }
        }
        content()
    }
}

/** Aspect ratio of the whole video. */
@Composable
fun ShapePanel(vm: FlowViewModel, p: Project) {
    GlassCard {
        Text("Aspect ratio", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(VideoShape.values().toList(), p.settings.shape, { it.label }) { v -> vm.setSettings { it.copy(shape = v) } }
        if (p.settings.shape == VideoShape.AUTO) {
            Text("Right now your video is: " + p.effectiveShape().label, style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
        } else {
            Text("Your video is made " + p.settings.shape.label + ", whatever the pictures are.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
    }
}

/** What fills the space around a picture that is not the shape of the video. */
@Composable
fun BackgroundPanel(vm: FlowViewModel, p: Project) {
    val s = p.settings
    GlassCard {
        Text("Background", style = MaterialTheme.typography.titleMedium)
        Text(
            if (s.fitBackground == FitBackground.FILL) "Every picture fills the whole screen (what sticks out is cut off)."
            else "A picture that is not the shape of the video is shown whole, in the middle. Around it:",
            style = MaterialTheme.typography.bodySmall, color = Palette.Muted
        )
        ChoiceRow(FitBackground.values().toList(), s.fitBackground, { it.label }) { v -> vm.setSettings { it.copy(fitBackground = v) } }
        if (s.fitBackground == FitBackground.BLUR) {
            LabeledSlider("Blur", if (s.blurAmount < 35) "light" else if (s.blurAmount < 70) "medium" else "strong",
                s.blurAmount.toFloat(), 0f..100f) { v -> vm.setSettings { it.copy(blurAmount = v.roundToInt()) } }
        }
        if (s.fitBackground == FitBackground.FILL) {
            LabeledSlider("Which part of the picture", if (s.focus < -15) "left" else if (s.focus > 15) "right" else "middle",
                s.focus.toFloat(), -100f..100f) { v -> vm.setSettings { it.copy(focus = v.roundToInt()) } }
        }
        BgExtras(vm, p)
    }
}

private val BgColours = listOf(
    0xFF000000, 0xFF17112F, 0xFF1E88E5, 0xFF00897B, 0xFF43A047, 0xFFFDD835, 0xFFFB8C00, 0xFFE53935,
    0xFFD81B60, 0xFF8E24AA, 0xFF5D4037, 0xFF607D8B, 0xFFFFFFFF
)

/** The colour swatches (Own colour) or the picture chooser (Own picture). Shows nothing for the other backgrounds. */
@Composable
fun BgExtras(vm: FlowViewModel, p: Project) {
    val s = p.settings
    val ctx = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            keepAccess(ctx, uri)
            vm.setSettings { it.copy(bgImage = uri.toString()) }
        }
    }
    if (s.fitBackground == FitBackground.COLOUR) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BgColours.forEach { c ->
                val col = c.toInt()
                val on = s.bgColour == col
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color(col))
                        .border(if (on) 3.dp else 1.dp, if (on) Palette.Cyan else Color.Gray, CircleShape)
                        .clickable { vm.setSettings { it.copy(bgColour = col) } }
                )
            }
        }
    }
    if (s.fitBackground == FitBackground.IMAGE) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (s.bgImage == null) "No picture chosen (the space stays black)" else "Picture chosen", Modifier.weight(1f), color = Palette.Muted, maxLines = 1)
            OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text(if (s.bgImage == null) "Choose" else "Change") }
            if (s.bgImage != null) TextButton(onClick = { vm.setSettings { it.copy(bgImage = null) } }) { Text("✕") }
        }
    }
}
