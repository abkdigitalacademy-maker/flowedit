package com.loloapps.flowedit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.PopFont
import com.loloapps.flowedit.SoundKind
import com.loloapps.flowedit.SoundRef
import com.loloapps.flowedit.render.SoundPreview

/** Which sound this pop plays when it appears, chosen right where the pop is made. */
@Composable
fun PopSoundRow(pop: Pop, defaultSound: SoundRef?, onChange: (Pop) -> Unit) {
    val ctx = LocalContext.current
    var pick by remember { mutableStateOf<SoundPick?>(null) }
    SoundPickHost(pick) { pick = null }
    val own = pop.sound
    val shown: SoundRef? = if (pop.mute) null else (own ?: defaultSound)
    val label = if (pop.mute) "No sound" else if (own != null) own.name else if (defaultSound != null) "Same as the project: " + defaultSound.name else "No sound"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Pop sound", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 1)
            if (shown != null) TextButton(onClick = { SoundPreview.play(ctx, shown.source) }) { Text("▶") }
            OutlinedButton(onClick = {
                pick = SoundPick("Pop sound", true, setOf(SoundKind.POP, SoundKind.SCENE)) { r ->
                    onChange(if (r == null) pop.copy(sound = null, mute = true) else pop.copy(sound = r, mute = false))
                }
            }) { Text("Choose") }
        }
        if (own != null || pop.mute) TextButton(onClick = { onChange(pop.copy(sound = null, mute = false)) }) { Text("Use the project's pop sound") }
    }
}

/** The look of pop text: letters, outline and a dark box behind. */
@Composable
fun PopStyleControls(pop: Pop, onChange: (Pop) -> Unit) {
    Text("Text style", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    ChoiceRow(PopFont.values().toList(), pop.font, { it.label }) { f -> onChange(pop.copy(font = f)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Black outline", Modifier.weight(1f))
        Switch(checked = pop.edge, onCheckedChange = { onChange(pop.copy(edge = it)) })
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Dark box behind the words", Modifier.weight(1f))
        Switch(checked = pop.box, onCheckedChange = { onChange(pop.copy(box = it)) })
    }
}
