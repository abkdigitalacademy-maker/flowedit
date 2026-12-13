package com.loloapps.flowedit.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.Scene
import com.loloapps.flowedit.SoundRef
import kotlinx.coroutines.delay
import java.util.Locale

/** Every scene in one list: add pop text (with its look and sound) to the scenes that need it, without going back to the timeline. */
@Composable
fun PopListDialog(vm: FlowViewModel, p: Project, onClose: () -> Unit) {
    var edit by remember { mutableStateOf<Triple<Int, Pop, Boolean>?>(null) }
    var last by remember { mutableStateOf<Pop?>(null) }
    val scenes = p.scenes
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text("Close") }
                    Text("Text list", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                }
                Box(Modifier.padding(horizontal = 12.dp)) { NotesToggle(vm, p, 170) }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(scenes.size) { i ->
                        val sc = scenes[i]
                        val pops = (p.scenePops[i] ?: emptyList()).filter { it.kind == PopKind.TEXT }
                        GlassCard {
                            Text(
                                "Scene ${i + 1}  ·  " + String.format(Locale.US, "%d:%02d", sc.startMs / 60000L, (sc.startMs / 1000L) % 60L),
                                style = MaterialTheme.typography.titleSmall, color = Palette.Cyan
                            )
                            if (sc.text.isNotBlank()) Text(sc.text, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                            pops.forEach { pop ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("💬 " + pop.text, Modifier.weight(1f).clickable { edit = Triple(i, pop, false) }, maxLines = 2)
                                    TextButton(onClick = { edit = Triple(i, pop, false) }) { Text("Edit") }
                                }
                            }
                            OutlinedButton(onClick = {
                                val base = last
                                val fresh = if (base != null) base.copy(id = System.nanoTime(), text = "", x = 0.5f, y = 0.5f, startSec = 0f)
                                else Pop(id = System.nanoTime(), kind = PopKind.TEXT, text = "", size = 1f, startSec = 0f)
                                edit = Triple(i, fresh, true)
                            }) { Text("＋ Text") }
                        }
                    }
                }
            }
        }
    }
    edit?.let { (i, start, isNew) ->
        val sc = scenes.getOrNull(i)
        if (sc != null) {
            androidx.compose.runtime.key(start.id) {
                PopQuickEditor(
                    scene = sc, initial = start, isNew = isNew, defaultSound = p.audio.popSound,
                    onSave = { saved ->
                        val now = p.scenePops[i] ?: emptyList()
                        val list = if (now.any { it.id == saved.id }) now.map { if (it.id == saved.id) saved else it } else now + saved
                        vm.setScenePops(i, list)
                        last = saved
                        edit = null
                    },
                    onDelete = if (isNew) null else ({
                        vm.setScenePops(i, (p.scenePops[i] ?: emptyList()).filter { it.id != start.id })
                        edit = null
                    }),
                    onClose = { edit = null }
                )
            }
        }
    }
}

@Composable
private fun PopQuickEditor(
    scene: Scene, initial: Pop, isNew: Boolean, defaultSound: SoundRef?,
    onSave: (Pop) -> Unit, onDelete: (() -> Unit)?, onClose: () -> Unit
) {
    var pop by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    val total = (scene.durationMs / 1000f).coerceAtLeast(1f)
    LaunchedEffect(Unit) {
        delay(250)
        try { focus.requestFocus() } catch (e: Exception) { }
    }
    // the small preview: still while you edit; if it glides, it travels from start to end over and over
    val clock by androidx.compose.runtime.produceState(0f) { while (true) androidx.compose.runtime.withFrameNanos { value = it / 1_000_000_000f } }
    val gliding = pop.toX != null
    val shown = if (gliding) pop.copy(startSec = 0.3f, durSec = 2f, anim = com.loloapps.flowedit.PopAnim.NONE)
        else pop.copy(startSec = 0f, durSec = 1000f, anim = com.loloapps.flowedit.PopAnim.NONE, toX = null, toY = null)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Scene ${scene.index + 1}: pop text") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LivePreview(
                pictureUri = scene.picture?.uri, effects = emptyList(), pops = listOf(shown),
                tSec = if (gliding) clock % 2.8f else 0f,
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            )
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (scene.text.isNotBlank()) Text(scene.text, style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 3)
                OutlinedTextField(
                    value = pop.text, onValueChange = { pop = pop.copy(text = it.take(200)) },
                    label = { Text("Your text") }, modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
                PopStyleControls(pop) { pop = it }
                Text("Colour", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ColourRow(pop.colour, allowOwn = false) { c -> pop = pop.copy(colour = c) }
                PopSoundRow(pop, defaultSound) { pop = it }
                LabeledSlider("Size", String.format(Locale.US, "%.2f", pop.size), pop.size.coerceIn(0.2f, 4f), 0.2f..4f) { pop = pop.copy(size = it) }
                LabeledSlider("Left to right", "${(pop.x * 100).toInt()}%", pop.x.coerceIn(0f, 1f), 0f..1f) { pop = pop.copy(x = it) }
                LabeledSlider("Up to down", "${(pop.y * 100).toInt()}%", pop.y.coerceIn(0f, 1f), 0f..1f) { pop = pop.copy(y = it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Glide to another spot", Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = pop.toX != null, onCheckedChange = { on ->
                        pop = if (on) pop.copy(toX = (pop.x + 0.2f).coerceIn(0f, 1f), toY = pop.y) else pop.copy(toX = null, toY = null)
                    })
                }
                if (pop.toX != null) {
                    LabeledSlider("Ends: left to right", "${((pop.toX ?: 0.5f) * 100).toInt()}%", (pop.toX ?: 0.5f).coerceIn(0f, 1f), 0f..1f) { pop = pop.copy(toX = it) }
                    LabeledSlider("Ends: up to down", "${((pop.toY ?: pop.y) * 100).toInt()}%", (pop.toY ?: pop.y).coerceIn(0f, 1f), 0f..1f) { pop = pop.copy(toY = it) }
                }
                LabeledSlider("Appears at", String.format(Locale.US, "%.1f s", pop.startSec), pop.startSec.coerceIn(0f, total), 0f..total) {
                    pop = pop.copy(startSec = (it * 10).toInt() / 10f)
                }
            }
            }
        },
        confirmButton = { TextButton(enabled = pop.text.isNotBlank(), onClick = { onSave(pop) }) { Text(if (isNew) "Add" else "Save") } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
                TextButton(onClick = onClose) { Text("Cancel") }
            }
        }
    )
}
