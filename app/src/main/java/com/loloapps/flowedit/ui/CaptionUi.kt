package com.loloapps.flowedit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.CaptionLook
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.PopFont
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.captionLook
import java.util.Locale

/** The words of one caption. They change the subtitle itself, so the caption track and the captions agree. */
@Composable
fun CaptionTextPanel(vm: FlowViewModel, p: Project, cue: Int) {
    if (cue !in p.cues.indices) return
    var t by remember(cue) { mutableStateOf(p.cues[cue].text) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = t, onValueChange = { v -> t = v.take(300); vm.setCueText(cue, t) },
            label = { Text("Caption words") }, modifier = Modifier.fillMaxWidth()
        )
        Text("This changes the subtitle text of this caption.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** Everything about how a caption looks. The first switch decides if a change is for this caption only or for all captions. */
@Composable
fun CaptionStylePanel(vm: FlowViewModel, p: Project, cue: Int) {
    if (cue !in p.cues.indices) return
    val look = p.captionLook(cue)
    val all = p.captions.applyAll
    fun edit(key: String? = null, f: (CaptionLook) -> CaptionLook) = vm.editCaption(cue, key, f)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Apply to all captions", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (all) "ON: everything you change here is given to every caption." else "OFF: changes are only for this caption.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
            }
            Switch(all, { on -> vm.setCaptionApplyAll(cue, on) })
        }
        Text("Lines shown at a time", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        ChoiceRow(listOf(0, 1, 2, 3), look.lines, { if (it == 0) "All" else "$it" }) { n -> edit { it.copy(lines = n) } }
        Text("A long caption then shows a few lines at a time, one after the other, inside the same scene.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        Text("Place", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        ChoiceRow(listOf(0, 1, 2), when { look.y < 0.3f -> 2; look.y < 0.7f -> 1; else -> 0 }, { listOf("Bottom", "Middle", "Top")[it] }) { pl ->
            edit { it.copy(x = 0.5f, y = when (pl) { 1 -> 0.5f; 2 -> 0.12f; else -> 0.86f }) }
        }
        Text("You can also drag the caption on the picture, and pinch to make it bigger.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        LabeledSlider("Letter size", "${(look.size * 100).toInt()}%", look.size.coerceIn(0.3f, 2f), 0.3f..2f) { v -> edit("capsize") { it.copy(size = v) } }
        Text("Letters", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        ChoiceRow(PopFont.values().toList(), look.font, { it.label }) { f -> edit { it.copy(font = f) } }
        ColourRow(look.colour, false) { c -> edit { it.copy(colour = c) } }

        SwitchRow("Colour the spoken word", look.hilite) { on -> edit { it.copy(hilite = on) } }
        if (look.hilite) {
            ColourRow(look.hiliteColour, false) { c -> edit { it.copy(hiliteColour = c) } }
            Text("The word being said turns this colour, word by word.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }

        SwitchRow("Outline around the letters", look.edge) { on -> edit { it.copy(edge = on) } }
        if (look.edge) ColourRow(look.edgeColour, false) { c -> edit { it.copy(edgeColour = c) } }

        SwitchRow("Soft shadow behind the letters", look.shadow) { on -> edit { it.copy(shadow = on) } }
        if (look.shadow) {
            ColourRow(look.shadowColour, false) { c -> edit { it.copy(shadowColour = c) } }
            LabeledSlider("Shadow softness", "${(look.shadowBlur * 100).toInt()}%", look.shadowBlur, 0f..1f) { v -> edit("capshb") { it.copy(shadowBlur = v) } }
        }

        SwitchRow("Box behind the words", look.box) { on -> edit { it.copy(box = on) } }
        if (look.box) {
            ColourRow(look.boxColour, false) { c -> edit { it.copy(boxColour = c) } }
            LabeledSlider("Box strength", "${(look.boxAlpha * 100).toInt()}%", look.boxAlpha, 0.1f..1f) { v -> edit("capboxa") { it.copy(boxAlpha = v) } }
        }
        Text(
            String.format(Locale.US, "Caption %d of %d", cue + 1, p.cues.size),
            style = MaterialTheme.typography.labelSmall, color = Palette.Muted
        )
    }
}

@Composable
private fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(on, onChange)
    }
}
