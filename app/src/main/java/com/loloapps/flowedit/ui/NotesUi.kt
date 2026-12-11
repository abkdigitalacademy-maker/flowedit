package com.loloapps.flowedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.CheckItem
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Project
import kotlinx.coroutines.delay

/** The project's own notes page: a free-text note and a checklist. Slides up over the bottom of the editor. */
@Composable
fun NotesOverlay(vm: FlowViewModel, p: Project, open: Boolean, onClose: () -> Unit, modifier: Modifier = Modifier) {
    if (!open) return
    var tab by remember { mutableIntStateOf(0) }
    var size by remember { mutableIntStateOf(1) }
    var off by remember { mutableStateOf(Offset.Zero) }
    val cfg = LocalConfiguration.current
    val dens = LocalDensity.current
    val heightDp = intArrayOf(170, 260, 420)[size]
    val maxUp = with(dens) { -(cfg.screenHeightDp - heightDp - 90).coerceAtLeast(0).dp.toPx() }
    val maxX = with(dens) { (cfg.screenWidthDp * 0.04f).dp.toPx() }
    Column(
        modifier.offset { IntOffset(off.x.roundToInt(), off.y.coerceIn(maxUp, 0f).roundToInt()) }
            .fillMaxWidth(0.92f).imePadding().height(heightDp.dp)
            .background(Color(0xF2171033), RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x66526BFF), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // the top bar moves the whole panel: drag it anywhere
        Box(
            Modifier.fillMaxWidth().height(34.dp).pointerInput(maxUp) {
                detectDragGestures { change, d ->
                    change.consume()
                    off = Offset((off.x + d.x).coerceIn(-maxX, maxX), (off.y.coerceIn(maxUp, 0f) + d.y).coerceIn(maxUp, 0f))
                }
            },
            contentAlignment = Alignment.Center
        ) {
            Text("⠿  hold and drag here to move  ⠿", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("📝 Notes") })
            Spacer(Modifier.width(6.dp))
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("☑ ${p.noteItems.count { it.done }}/${p.noteItems.size}") })
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { size = (size + 1) % 3 }) { Text("⤢ Size") }
            TextButton(onClick = onClose) { Text("✕") }
        }
        if (tab == 0) NoteTextTab(vm, p) else ChecklistTab(vm, p)
    }
}

/** The notes page shown inside another screen (a pop-up or an editor). */
@Composable
fun NotesInline(vm: FlowViewModel, p: Project, heightDp: Int = 200) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxWidth().height(heightDp.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("📝 Notes") })
            Spacer(Modifier.width(6.dp))
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("☑ ${p.noteItems.count { it.done }}/${p.noteItems.size}") })
        }
        if (tab == 0) NoteTextTab(vm, p) else ChecklistTab(vm, p)
    }
}

/** A button that opens and closes the notes page in place. */
@Composable
fun NotesToggle(vm: FlowViewModel, p: Project, heightDp: Int = 200) {
    var show by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        TextButton(onClick = { show = !show }) { Text(if (show) "📝 Hide my notes ▴" else "📝 Show my notes ▾") }
        if (show) NotesInline(vm, p, heightDp)
    }
}

@Composable
private fun ColumnScope.NoteTextTab(vm: FlowViewModel, p: Project) {
    var text by remember { mutableStateOf(p.noteText) }
    val latest by rememberUpdatedState(text)
    LaunchedEffect(text) { delay(600); vm.setNoteText(text) }
    DisposableEffect(Unit) { onDispose { vm.setNoteText(latest) } }
    // the whole page scrolls with your finger, so long notes are never cut off
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(), minLines = 4,
            placeholder = { Text("Paste or write notes for this project here. They stay with this project only.") }
        )
    }
}

@Composable
private fun ColumnScope.ChecklistTab(vm: FlowViewModel, p: Project) {
    var newText by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CheckItem?>(null) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newText, onValueChange = { newText = it }, singleLine = true,
            modifier = Modifier.weight(1f), placeholder = { Text("New item…") }
        )
        TextButton(onClick = {
            if (newText.isNotBlank()) { vm.setNoteItems(p.noteItems + CheckItem(System.nanoTime(), newText.trim())); newText = "" }
        }) { Text("Add") }
    }
    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
        items(p.noteItems, key = { it.id }) { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(item.done, { vm.setNoteItems(p.noteItems.map { x -> if (x.id == item.id) x.copy(done = !x.done) else x }) })
                Text(
                    item.text, Modifier.weight(1f).clickable { editing = item },
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.done) Palette.Muted else Color.White
                )
                TextButton(onClick = { vm.setNoteItems(p.noteItems.filter { x -> x.id != item.id }) }) { Text("✕") }
            }
        }
        if (p.noteItems.any { it.done }) item {
            TextButton(onClick = { vm.setNoteItems(p.noteItems.filter { x -> !x.done }) }) { Text("Remove the ticked ones") }
        }
    }
    editing?.let { item ->
        var t by remember(item.id) { mutableStateOf(item.text) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit item") },
            text = { OutlinedTextField(value = t, onValueChange = { t = it }) },
            confirmButton = {
                TextButton(onClick = {
                    if (t.isNotBlank()) vm.setNoteItems(p.noteItems.map { x -> if (x.id == item.id) x.copy(text = t.trim()) else x })
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

/** Tap the scenes that should get a copy. [has] says which kinds the source scene has (these start ticked). */
@Composable
fun CopyDialog(from: Int, count: Int, has: Set<String>, onApply: (Set<Int>, Set<String>) -> Unit, onClose: () -> Unit, vm: FlowViewModel? = null, project: Project? = null) {
    var notesOpen by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<Int>()) }
    var what by remember { mutableStateOf(has) }
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    val kinds = listOf("effects" to "Effects", "pops" to "Text & overlays", "sounds" to "Sounds", "transition" to "Transition", "look" to "Adjust", "mask" to "Shape")
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Copy scene ${from + 1} to…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("What to copy", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    kinds.forEach { (k, label) ->
                        FilterChip(selected = k in what, onClick = { what = if (k in what) what - k else what + k }, label = { Text(label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { picked = (0 until count).filter { it != from }.toSet() }) { Text("All") }
                    TextButton(onClick = { picked = emptySet() }) { Text("Clear") }
                    OutlinedTextField(
                        value = a, onValueChange = { a = it.filter(Char::isDigit).take(5) }, singleLine = true, placeholder = { Text("from") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = b, onValueChange = { b = it.filter(Char::isDigit).take(5) }, singleLine = true, placeholder = { Text("to") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val first = a.toIntOrNull()
                        if (first != null) {
                            val x = first.coerceIn(1, count) - 1
                            val y = (b.toIntOrNull() ?: (x + 1)).coerceIn(1, count) - 1
                            picked = picked + (minOf(x, y)..maxOf(x, y)).filter { it != from }
                        }
                    }) { Text("Add") }
                }
                Text("${picked.size} scenes ticked. Tap a scene to tick it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                if (vm != null && project != null) {
                    TextButton(onClick = { notesOpen = !notesOpen }) { Text(if (notesOpen) "📝 Hide my notes ▴" else "📝 Show my notes ▾") }
                    if (notesOpen) NotesInline(vm, project, 150)
                }
                LazyVerticalGrid(
                    GridCells.Adaptive(54.dp), Modifier.fillMaxWidth().height(if (notesOpen) 110.dp else 230.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(count) { i ->
                        val sel = i in picked
                        val me = i == from
                        Box(
                            Modifier.height(42.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (sel) Color(0xFF3A5BFF) else if (me) Color(0x22FFFFFF) else Color(0x22526BFF))
                                .border(1.dp, if (sel) Color(0xFF00D4FF) else Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                                .clickable(enabled = !me) { picked = if (sel) picked - i else picked + i },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (me) "this" else if (sel) "✓ ${i + 1}" else "${i + 1}", style = MaterialTheme.typography.labelLarge, color = if (me) Palette.Muted else Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = picked.isNotEmpty() && what.isNotEmpty(), onClick = { onApply(picked, what) }) { Text("Next") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
