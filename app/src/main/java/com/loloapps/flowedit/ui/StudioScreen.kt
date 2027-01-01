package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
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
    val locked by studio.locked.collectAsState()
    val duration by studio.durationMs.collectAsState()
    val audioName by studio.audioName.collectAsState()
    val busy by studio.busy.collectAsState()
    val message by studio.message.collectAsState()
    val undoCount by studio.undoCount.collectAsState()
    val projects by studio.projects.collectAsState()
    val projectId by studio.projectId.collectAsState()
    val projectName by studio.projectName.collectAsState()
    val savedScript by studio.script.collectAsState()
    val savedCommas by studio.splitCommas.collectAsState()
    var projectsOpen by remember { mutableStateOf(false) }
    var goOpen by remember { mutableStateOf(false) }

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
    // the box the orange line is on is the chosen one (in a gap: none)
    LaunchedEffect(pos, cues) {
        val here = SubtitleOps.indexAt(cues, pos)
        if (here != selected) studio.select(here)
    }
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
                Text("Scene Studio", style = MaterialTheme.typography.titleMedium)
                Text(projectName + " · " + (audioName ?: "No voice-over yet"), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
            }
            TextButton(onClick = { projectsOpen = true }) { Text("📁 Projects") }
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
            OutlinedButton(onClick = { goOpen = true }, enabled = cues.isNotEmpty()) { Text("🔢 Go to…") }
            OutlinedButton(onClick = { studio.exportSrt { info = it } }, enabled = cues.isNotEmpty()) { Text("💾 Save SRT") }
            OutlinedButton(onClick = { askSend = true }, enabled = cues.isNotEmpty() && audioName != null) { Text("➡ Use in video") }
            OutlinedButton(onClick = { studio.rereadAudio() }, enabled = audioName != null) { Text("🔄 Re-read the sound") }
            OutlinedButton(onClick = { studio.removeAudio() }, enabled = audioName != null) { Text("✖ Remove voice-over") }
            OutlinedButton(onClick = { askClear = true }, enabled = cues.isNotEmpty()) { Text("✖ Remove SRT") }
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
            onDragBegin = { studio.dragBegin() }, onDragEdge = { i, isEnd, ms -> studio.dragEdge(i, isEnd, ms) }, onDragEnd = { studio.dragEnd() },
            modifier = Modifier.fillMaxWidth().height(140.dp)
        )

        Column(Modifier.weight(1f).then(if (showList) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
            Spacer(Modifier.height(6.dp))
            val has = selected in cues.indices
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolTile("✂", "Split", true, Modifier.weight(1f)) { studio.splitAtPlayhead() }
                ToolTile("＋", "Add", true, Modifier.weight(1f)) { studio.addAtPlayhead() }
                ToolTile("✕", "Delete", has, Modifier.weight(1f)) { studio.deleteSelected() }
                ToolTile("⤶", "Join next", has && selected < cues.lastIndex, Modifier.weight(1f)) { studio.joinNext() }
                ToolTile("↶", "Undo $undoCount", undoCount > 0, Modifier.weight(1f)) { studio.undo() }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable { studio.setLocked(!locked) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Switch(locked, { studio.setLocked(it) })
                Text(if (locked) "🔒 Times locked: only the text can change" else "Lock the times while I check the text", style = MaterialTheme.typography.bodySmall)
            }

            // player: play, time, a slim bar over the whole voice-over, total time
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossCircle(onClick = { studio.togglePlay() }) { Text(if (playing) "⏸" else "▶") }
                Text(stamp(pos), style = MaterialTheme.typography.labelSmall)
                ThinSeek(pos, duration, Modifier.weight(1f)) { studio.seek(it) }
                Text(stamp(duration), style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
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

            // the chosen subtitle: its number, time, and a text box to edit it right here
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SELECTED SUBTITLE", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                Text(
                    if (has) "#${selected + 1}  ·  ${stamp(cues[selected].startMs)} – ${stamp(cues[selected].endMs)}" else if (cues.isNotEmpty()) "NO SUBTITLE HERE" else "NO SUBTITLES",
                    style = MaterialTheme.typography.labelMedium, color = Palette.Cyan
                )
            }
            var text by remember(selected) { mutableStateOf(if (has) cues[selected].text else "") }
            LaunchedEffect(text, selected) {
                if (has && selected in cues.indices && cues[selected].text != text) studio.setText(selected, text)
            }
            OutlinedTextField(
                value = text, onValueChange = { if (has) text = it else if (it.isNotBlank()) studio.addTextAtPlayhead(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(124.dp),
                enabled = true,
                placeholder = { Text(if (cues.isNotEmpty()) "No subtitle here: type to add one" else "Tap a subtitle box to edit its text…") }
            )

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

    if (projectsOpen) ProjectsDialog(
        projects = projects, currentId = projectId,
        onClose = { projectsOpen = false },
        onOpen = { projectsOpen = false; studio.openProject(it) },
        onNew = { projectsOpen = false; studio.newProject(it) },
        onRename = { id, n -> studio.renameProject(id, n) },
        onDuplicate = { studio.duplicateProject(it) },
        onDelete = { studio.deleteProject(it) }
    )
    if (goOpen) {
        var num by remember { mutableStateOf("") }
        val n = num.trim().toIntOrNull()
        val ok = n != null && n in 1..cues.size
        AlertDialog(
            onDismissRequest = { goOpen = false },
            title = { Text("Go to subtitle number") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("This project has ${cues.size} subtitles. Type a number from 1 to ${cues.size}.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    OutlinedTextField(
                        num, { num = it.filter { c -> c.isDigit() }.take(6) }, singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = ok, onClick = {
                    goOpen = false
                    val i = (n ?: 1) - 1
                    studio.seek(cues[i].startMs + 1)
                    studio.select(i)
                    showList = true
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { goOpen = false }) { Text("Cancel") } }
        )
    }
    if (scriptOpen) ScriptDialog(initialText = savedScript, initialCommas = savedCommas,
        onText = { studio.setScript(it) }, onCommas = { studio.setSplitCommas(it) },
        onClose = { scriptOpen = false }, onMake = { s, c -> scriptOpen = false; studio.makeFromScript(s, c) }, hasSubtitles = cues.isNotEmpty())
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

/** A slim bar showing where you are in the whole voice-over. Tap or drag on it to jump. */
@Composable
private fun ThinSeek(pos: Long, total: Long, modifier: Modifier, onSeek: (Long) -> Unit) {
    val now by androidx.compose.runtime.rememberUpdatedState(onSeek)
    val tot by androidx.compose.runtime.rememberUpdatedState(total)
    androidx.compose.foundation.Canvas(
        modifier.height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { o -> now((o.x / size.width * tot).toLong()) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    now((change.position.x / size.width * tot).toLong().coerceIn(0L, tot))
                }
            }
    ) {
        val y = size.height / 2f
        val frac = if (total > 0) (pos.toFloat() / total).coerceIn(0f, 1f) else 0f
        drawLine(Color(0x44FFFFFF), Offset(0f, y), Offset(size.width, y), strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(Color(0xFF526BFF), Offset(0f, y), Offset(size.width * frac, y), strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(Color.White, 6.dp.toPx(), Offset(size.width * frac, y))
    }
}

@Composable
private fun ToolTile(icon: String, label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    Column(
        modifier.height(52.dp).clip(shape).background(Color(0x22526BFF))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text(icon, style = MaterialTheme.typography.titleLarge, color = if (enabled) Palette.Cyan else Palette.Muted.copy(alpha = 0.4f))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (enabled) Color.White else Palette.Muted.copy(alpha = 0.4f), maxLines = 1)
    }
}

@Composable
private fun ScriptDialog(initialText: String, initialCommas: Boolean, onText: (String) -> Unit, onCommas: (Boolean) -> Unit, onClose: () -> Unit, onMake: (String, Boolean) -> Unit, hasSubtitles: Boolean) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(initialText) }
    var commas by remember { mutableStateOf(initialCommas) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: text
                onText(text)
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
                    "Paste your script, or open it from a text file. I cut it at the full stops (and the commas, if you leave that switch on) and place each cut where those words are really spoken: the app listens to the voice-over on your phone. The first time it downloads a small speech model (about 40 MB, needs internet once). " +
                        "Then you check it by playing it through.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
                OutlinedButton(onClick = { pick.launch(arrayOf("text/*")) }) { Text("📁 Open a text file") }
                Row(Modifier.fillMaxWidth().clickable { commas = !commas; onCommas(commas) }, verticalAlignment = Alignment.CenterVertically) {
                    Switch(commas, { commas = it; onCommas(it) })
                    Column(Modifier.padding(start = 8.dp)) {
                        Text("Split at commas too", style = MaterialTheme.typography.bodyMedium)
                        Text(if (commas) "More, shorter subtitles (more pictures)." else "Only at full stops: fewer, longer subtitles (fewer pictures).", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                }
                OutlinedTextField(text, { text = it; onText(it) }, Modifier.fillMaxWidth().height(180.dp), placeholder = { Text("Your script…") })
                if (hasSubtitles) Text("This replaces the subtitles you have now (Undo brings them back).", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB74D))
            }
        },
        confirmButton = { TextButton(onClick = { onMake(text, commas) }, enabled = text.isNotBlank()) { Text("Make subtitles") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}


/** The list of studio projects: open one, start a new one, rename, copy, delete. */
@Composable
private fun ProjectsDialog(
    projects: List<com.loloapps.flowedit.StudioInfo>, currentId: String,
    onClose: () -> Unit, onOpen: (String) -> Unit, onNew: (String) -> Unit,
    onRename: (String, String) -> Unit, onDuplicate: (String) -> Unit, onDelete: (String) -> Unit
) {
    var newName by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<com.loloapps.flowedit.StudioInfo?>(null) }
    var deleting by remember { mutableStateOf<com.loloapps.flowedit.StudioInfo?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Studio projects") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Each project keeps its own voice-over, subtitles and script. Opening another one saves this one first.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                OutlinedButton(onClick = { newName = "" }, modifier = Modifier.fillMaxWidth()) { Text("＋ New project") }
                projects.forEach { p ->
                    val mine = p.id == currentId
                    Column(
                        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .border(1.dp, if (mine) Palette.Cyan else Palette.Muted, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .clickable { onOpen(p.id) }.padding(10.dp)
                    ) {
                        Text((if (mine) "● " else "") + p.name, style = MaterialTheme.typography.bodyLarge)
                        Text("${p.cues} subtitles · " + (p.audioName ?: "no voice-over"), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { renaming = p }) { Text("Rename") }
                            TextButton(onClick = { onDuplicate(p.id) }) { Text("Copy") }
                            TextButton(onClick = { deleting = p }) { Text("Delete") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
    newName?.let { n ->
        AlertDialog(
            onDismissRequest = { newName = null },
            title = { Text("New project") },
            text = { OutlinedTextField(n, { newName = it }, singleLine = true, placeholder = { Text("Name (or leave empty)") }) },
            confirmButton = { TextButton(onClick = { newName = null; onNew(n) }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { newName = null }) { Text("Cancel") } }
        )
    }
    renaming?.let { p ->
        var n by remember(p.id) { mutableStateOf(p.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename project") },
            text = { OutlinedTextField(n, { n = it }, singleLine = true) },
            confirmButton = { TextButton(enabled = n.isNotBlank(), onClick = { renaming = null; onRename(p.id, n) }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${p.name}\"?") },
            text = { Text("Its subtitles and script are removed. Your voice-over file is not touched. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { deleting = null; onDelete(p.id) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}
