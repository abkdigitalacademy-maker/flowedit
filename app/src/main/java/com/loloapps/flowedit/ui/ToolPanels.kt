package com.loloapps.flowedit.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.TransitionType
import com.loloapps.flowedit.ZoomMode
import java.util.Locale
import kotlin.math.roundToInt

/** A row of choices; the chosen one is lit. */
@Composable
fun <T> ChoiceRow(options: List<T>, selected: T, labelOf: (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o ->
            FilterChip(selected = o == selected, onClick = { onPick(o) }, label = { Text(labelOf(o)) })
        }
    }
}

/** How the chosen scene comes in. */
@Composable
fun SceneTransitionPanel(vm: FlowViewModel, p: Project, index: Int) {
    GlassCard {
        Text("Transition into scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
        if (index == 0) {
            Text("The first scene starts the video, so nothing comes before it.", color = Palette.Muted)
        } else if (!p.settings.transitionsOn) {
            Text("Transitions are switched off. Turn them on in “All transitions”.", color = Palette.Muted)
        } else {
            val own = p.sceneTransitions[index]
            val options = listOf<TransitionType?>(null) + TransitionType.values().toList()
            ChoiceRow(options, own, { it?.label ?: "Default" }) { vm.setSceneTransition(index, it) }
            val short = p.scenes.getOrNull(index)?.let { it.durationMs < p.settings.minSceneMs } ?: false
            Text(
                when {
                    own != null -> "You chose “${own.label}” for this scene."
                    short -> "This scene is very short, so it gets a plain cut. Pick a transition to override that."
                    else -> "This scene uses the default: ${p.settings.defaultTransition.label}."
                },
                style = MaterialTheme.typography.bodySmall, color = Palette.Muted
            )
        }
    }
}

/** Transition settings for the whole video. */
@Composable
fun AllTransitionsPanel(vm: FlowViewModel, p: Project, onConfirm: (String, () -> Unit) -> Unit) {
    val s = p.settings
    GlassCard {
        Text("All transitions", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Use transitions", Modifier.weight(1f))
            Switch(checked = s.transitionsOn, onCheckedChange = { on -> vm.setSettings { it.copy(transitionsOn = on) } })
        }
        if (s.transitionsOn) {
            Text("Default for every scene", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            ChoiceRow(TransitionType.values().toList(), s.defaultTransition, { it.label }) { t ->
                vm.setSettings { it.copy(defaultTransition = t) }
            }
            LabeledSlider("Length", "${s.transitionMs} ms", s.transitionMs / 1000f, 0.2f..2f) { v ->
                vm.setSettings { it.copy(transitionMs = (v * 10).roundToInt() * 100) }
            }
            LabeledSlider(
                "Very short scenes get a plain cut below", if (s.minSceneMs <= 0) "off" else String.format(Locale.US, "%.1f s", s.minSceneMs / 1000f),
                s.minSceneMs / 1000f, 0f..3f
            ) { v -> vm.setSettings { it.copy(minSceneMs = (v * 10).roundToInt() * 100) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    onConfirm("Give every scene a random transition? This replaces the ones you chose by hand (you can Undo).") { vm.shuffleTransitions() }
                }) { Text("Shuffle all") }
                OutlinedButton(onClick = {
                    onConfirm("Remove the transitions you chose by hand? Every scene goes back to the default (you can Undo).") { vm.clearTransitions() }
                }, enabled = p.sceneTransitions.isNotEmpty()) { Text("Reset my choices") }
            }
        }
    }
}

/** The slow zoom on every picture. */
@Composable
fun ZoomPanel(vm: FlowViewModel, p: Project) {
    GlassCard {
        Text("Zoom", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(ZoomMode.values().toList(), p.settings.zoom, { it.label }) { z -> vm.setSettings { it.copy(zoom = z) } }
        Text("A slow zoom keeps still pictures alive. It applies to every scene.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** Asks which scenes should get a copy of this scene's effects and pops. */
@Composable
fun CopyDialog(from: Int, count: Int, onApply: (Int, Int, Boolean, Boolean) -> Unit, onClose: () -> Unit) {
    var first by remember { mutableStateOf((from + 2).coerceAtMost(count).toString()) }
    var last by remember { mutableStateOf((from + 2).coerceAtMost(count).toString()) }
    var effects by remember { mutableStateOf(true) }
    var pops by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Copy scene ${from + 1} to other scenes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = first, onValueChange = { first = it.filter(Char::isDigit).take(5) }, label = { Text("From scene") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = last, onValueChange = { last = it.filter(Char::isDigit).take(5) }, label = { Text("To scene") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(effects, { effects = it }); Text("Effects") }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(pops, { pops = it }); Text("Pops") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = ((first.toIntOrNull() ?: 1).coerceIn(1, count)) - 1
                val b = ((last.toIntOrNull() ?: (a + 1)).coerceIn(1, count)) - 1
                if (effects || pops) onApply(minOf(a, b), maxOf(a, b), effects, pops)
            }) { Text("Next") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
