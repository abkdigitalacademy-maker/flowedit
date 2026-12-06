package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.StudioViewModel
import com.loloapps.flowedit.SubtitleOps
import java.util.Locale

private fun stamp(ms: Long): String {
    val t = ms.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d.%03d", t / 60_000, (t / 1000) % 60, t % 1000)
}

@Composable
fun StudioScreen(studio: StudioViewModel, flow: FlowViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cues by studio.cues.collectAsState()
    val wave by studio.wave.collectAsState()
    val pos by studio.pos.collectAsState()
    val playing by studio.playing.collectAsState()
    val selected by studio.selected.collectAsState()
    val duration by studio.durationMs.collectAsState()
    val audioName by studio.audioName.collectAsState()
    val busy by studio.busy.collectAsState()
    val message by studio.message.collectAsState()
    val undoCount by studio.undoCount.collectAsState()

    var editText by remember { mutableStateOf<String?>(null) }
    var scriptOpen by remember { mutableStateOf(false) }
    var longOpen by remember { mutableStateOf(false) }
    var askClear by remember { mutableStateOf(false) }
    var askSend by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    var showList by remember { mutableStateOf(false) }

    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { studio.loadAudio(it) }
    val pickSrt = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { studio.loadSrt(it) }

    val listState = rememberLazyListState()
    LaunchedEffect(selected, showList) {
        if (selected >= 0 && showList) {
            val first = listState.firstVisibleItemIndex
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
            if (selected < first || selected > last) listState.animateScrollToItem(selected)
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Tools") }
            Column(Modifier.weight(1f)) {
                Text("Subtitle studio", style = MaterialTheme.typography.titleMedium)
                Text(audioName ?: "No voice-over yet", style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
            }
            TextButton(onClick = { studio.undo() }, enabled = undoCount > 0) { Text("↩ $undoCount") }
        }

        // files and big actions
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = { pickAudio.launch(arrayOf("audio/*")) }) { Text("🎙 Voice-over") }
            OutlinedButton(onClick = { pickSrt.launch(arrayOf("*/*")) }) { Text("📝 Open SRT") }
            OutlinedButton(onClick = { scriptOpen = true }, enabled = wave != null) { Text("📜 From script") }
            OutlinedButton(onClick = { studio.closeGaps() }, enabled = cues.isNotEmpty()) { Text("Close gaps") }
            OutlinedButton(onClick = { longOpen = true }, enabled = cues.isNotEmpty()) { Text("Long scenes") }
            OutlinedButton(onClick = { studio.exportSrt { info = it } }, enabled = cues.isNotEmpty()) { Text("💾 Save SRT") }
            OutlinedButton(onClick = { askSend = true }, enabled = cues.isNotEmpty() && audioName != null) { Text("➡ Use in video") }
            OutlinedButton(onClick = { askClear = true }, enabled = cues.isNotEmpty()) { Text("Clear") }
        }

        busy?.let {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }

        StudioTimeline(
            cues = cues, wave = wave, durationMs = duration, posMs = pos, selected = selected, playing = playing,
            onSeek = { studio.seek(it) }, onSelect = { studio.select(it) },
            onDragBegin = { studio.dragBegin() }, onDragStart = { i, ms -> studio.dragStart(i, ms) }, onDragEnd = { studio.dragEnd() },
            modifier = Modifier.fillMaxWidth().height(250.dp)
        )

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("SUBTITLE TOOLS", Modifier.padding(start = 14.dp, top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
            val has = selected in cues.indices
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolTile("✂", "Split", true, Modifier.weight(1f)) { studio.splitAtPlayhead() }
                ToolTile("＋", "Add", true, Modifier.weight(1f)) { studio.addAtPlayhead() }
                ToolTile("✕", "Delete", has, Modifier.weight(1f)) { studio.deleteSelected() }
                ToolTile("⤶", "Join next", has && selected < cues.lastIndex, Modifier.weight(1f)) { studio.joinNext() }
                ToolTile("↶", "Undo $undoCount", undoCount > 0, Modifier.weight(1f)) { studio.undo() }
            }

            // player: play, time, seek bar, total time
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossCircle(onClick = { studio.togglePlay() }) { Text(if (playing) "⏸" else "▶") }
                Text(stamp(pos), style = MaterialTheme.typography.labelMedium)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Slider(
                    value = pos.toFloat().coerceIn(0f, maxOf(1f, duration.toFloat())),
                    onValueChange = { studio.seek(it.toLong()) },
                    valueRange = 0f..maxOf(1f, duration.toFloat()),
                    modifier = Modifier.weight(1f)
                )
                Text(stamp(duration), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = { studio.seek(pos - 2000) }) { Text("−2s") }
                OutlinedButton(onClick = { studio.seek(pos + 2000) }) { Text("+2s") }
                OutlinedButton(onClick = { studio.playSelected() }, enabled = has) { Text("▶ Play this one") }
                OutlinedButton(onClick = { showList = !showList }, enabled = cues.isNotEmpty()) { Text(if (showList) "Hide list" else "☰ Show all subtitles") }
            }

            Text(
                "Drag the orange line (or the slider) to move around. Tap a box to choose it. Drag the thick left edge of a box to change where it starts. Drag empty space to slide, pinch to zoom.",
                Modifier.padding(horizontal = 14.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = Palette.Muted
            )

            // the chosen subtitle: its number, time, and a text box to edit it right here
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SELECTED SUBTITLE", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                Text(
                    if (has) "#${selected + 1}  ·  ${stamp(cues[selected].startMs)} – ${stamp(cues[selected].endMs)}" else "NO SELECTION",
                    style = MaterialTheme.typography.labelMedium, color = Palette.Cyan
                )
            }
            var text by remember(selected) { mutableStateOf(if (has) cues[selected].text else "") }
            LaunchedEffect(text, selected) {
                if (has) {
                    kotlinx.coroutines.delay(500)
                    if (selected in cues.indices && cues[selected].text != text) studio.setText(selected, text)
                }
            }
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(130.dp),
                enabled = has,
                placeholder = { Text("Tap a subtitle box to edit its text…") }
            )
            Text("Changes show on the timeline right away.", Modifier.padding(horizontal = 14.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = Palette.Muted)

            if (cues.isEmpty()) {
                Text(
                    "No subtitles yet. Choose your voice-over, then open an SRT file, or make subtitles from your script.",
                    Modifier.padding(16.dp), color = Palette.Muted
                )
            }
            if (showList && cues.isNotEmpty()) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    itemsIndexed(cues) { i, c ->
                        val on = i == selected
                        val seconds = (c.endMs - c.startMs) / 1000f
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (on) Color(0x33526BFF) else Color.Transparent)
                                .clickable { studio.select(i); studio.seek(c.startMs) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.padding(top = 2.dp)) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Palette.Cyan)
                                Text(
                                    String.format(Locale.US, "%.1fs", seconds), style = MaterialTheme.typography.labelSmall,
                                    color = if (seconds > 8f) Color(0xFFFFB74D) else Palette.Muted
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(stamp(c.startMs) + "  →  " + stamp(c.endMs), style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                                Text(c.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (scriptOpen) ScriptDialog(onClose = { scriptOpen = false }, onMake = { s, c -> scriptOpen = false; studio.makeFromScript(s, c) }, hasSubtitles = cues.isNotEmpty())
    if (longOpen) {
        var limit by remember { mutableFloatStateOf(6f) }
        val found = SubtitleOps.longer(cues, limit)
        AlertDialog(
            onDismissRequest = { longOpen = false },
            title = { Text("Long scenes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledSlider("Longer than", String.format(Locale.US, "%.0f s", limit), limit, 2f..20f) { limit = Math.round(it).toFloat() }
                    Text("${found.size} subtitles found. Tap one to go there.", color = Palette.Muted)
                    Column(Modifier.height(200.dp).verticalScroll(rememberScrollState())) {
                        found.forEach { i ->
                            Text(
                                "#${i + 1}   " + String.format(Locale.US, "%.1f s", (cues[i].endMs - cues[i].startMs) / 1000f) + "   " + cues[i].text.take(40),
                                Modifier.fillMaxWidth().clickable { studio.select(i); studio.seek(cues[i].startMs); longOpen = false }.padding(vertical = 8.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { longOpen = false }) { Text("Close") } }
        )
    }
    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            title = { Text("Remove all subtitles?") },
            text = { Text("You can bring them back with Undo.") },
            confirmButton = { TextButton(onClick = { askClear = false; studio.clearAll() }) { Text("Remove all") } },
            dismissButton = { TextButton(onClick = { askClear = false }) { Text("Cancel") } }
        )
    }
    if (askSend) {
        AlertDialog(
            onDismissRequest = { askSend = false },
            title = { Text("Use in your video?") },
            text = { Text("This puts this voice-over and these ${cues.size} subtitles into your video project. Your pictures stay as they are.") },
            confirmButton = {
                TextButton(onClick = {
                    askSend = false
                    studio.audioUri.value?.let { flow.setVoice(android.net.Uri.parse(it)) }
                    flow.useSubtitles(cues, (audioName ?: "subtitles").substringBeforeLast('.') + " (studio)")
                    info = "Done. Open the Story tab to see them."
                }) { Text("Yes, use them") }
            },
            dismissButton = { TextButton(onClick = { askSend = false }) { Text("Cancel") } }
        )
    }
    (message ?: info)?.let { msg ->
        AlertDialog(
            onDismissRequest = { studio.dismissMessage(); info = null },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { studio.dismissMessage(); info = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun ToolTile(icon: String, label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    Column(
        modifier.height(64.dp).clip(shape).background(Color(0x22526BFF))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text(icon, style = MaterialTheme.typography.titleLarge, color = if (enabled) Palette.Cyan else Palette.Muted.copy(alpha = 0.4f))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (enabled) Color.White else Palette.Muted.copy(alpha = 0.4f), maxLines = 1)
    }
}

@Composable
private fun ScriptDialog(onClose: () -> Unit, onMake: (String, Boolean) -> Unit, hasSubtitles: Boolean) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var commas by remember { mutableStateOf(true) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: text
            } catch (e: Exception) {
            }
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Make subtitles from your script") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste your script, or open it from a text file. I cut it at the full stops (and the commas, if you leave that switch on) and place each cut on a real pause in the voice-over. " +
                        "Then you check it by playing it through.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
                OutlinedButton(onClick = { pick.launch(arrayOf("text/*")) }) { Text("📁 Open a text file") }
                Row(Modifier.fillMaxWidth().clickable { commas = !commas }, verticalAlignment = Alignment.CenterVertically) {
                    Switch(commas, { commas = it })
                    Column(Modifier.padding(start = 8.dp)) {
                        Text("Split at commas too", style = MaterialTheme.typography.bodyMedium)
                        Text(if (commas) "More, shorter subtitles (more pictures)." else "Only at full stops: fewer, longer subtitles (fewer pictures).", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                }
                OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().height(180.dp), placeholder = { Text("Your script…") })
                if (hasSubtitles) Text("This replaces the subtitles you have now (Undo brings them back).", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB74D))
            }
        },
        confirmButton = { TextButton(onClick = { onMake(text, commas) }, enabled = text.isNotBlank()) { Text("Make subtitles") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
