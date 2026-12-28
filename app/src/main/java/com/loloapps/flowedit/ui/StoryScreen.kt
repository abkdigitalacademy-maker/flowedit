package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.ProjectMode
import com.loloapps.flowedit.clock

@Composable
fun StoryScreen(vm: FlowViewModel, onOpenEditor: () -> Unit, modifier: Modifier = Modifier) {
    val p by vm.project.collectAsState()
    var askPictures by remember { mutableStateOf(false) }
    var askNew by remember { mutableStateOf(false) }
    var showOrder by remember { mutableStateOf(false) }

    val pickPictures = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.addPictures(it) }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { vm.setFolder(it) }
    val pickVoice = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.setVoice(it) }
    val pickSrt = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.setSrt(it) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val normal = p.mode == ProjectMode.NORMAL
        Text("Your story", style = MaterialTheme.typography.headlineSmall)
        GlassCard {
            Text("How do you want to time it?", style = MaterialTheme.typography.titleMedium)
            ChoiceRow(ProjectMode.values().toList(), p.mode, { it.label }) { vm.setMode(it) }
            Text(
                if (normal) "Normal mode: you decide how long each picture stays. Subtitles are optional and only used as captions."
                else "SRT mode: every subtitle becomes one scene, and its length comes from the voice-over.",
                style = MaterialTheme.typography.bodySmall, color = Palette.Muted
            )
        }
        Text(
            if (normal) "Add your pictures. Add a voice-over or an SRT file if you want them."
            else "Add your pictures, your voice-over and your subtitle file (SRT). Every subtitle becomes one scene.",
            style = MaterialTheme.typography.bodyMedium, color = Palette.Muted
        )

        FileCard(
            icon = "🖼", title = "Pictures", value = p.pictureSource,
            hint = if (normal) "Pick pictures, or a whole folder. They are added at the end, in name order." else "Pick pictures, or a whole folder. They are put in name order. You can start with only some pictures and add the rest later: new pictures are added after the ones already used, and pictures you already added are skipped.",
            onPick = { askPictures = true }, onClear = if (p.pictures.isNotEmpty()) ({ vm.clearPictures() }) else null
        )
        FileCard(
            icon = "🎙", title = "Voice-over", value = p.voiceName,
            hint = if (normal) "Optional. Your narration as an audio file." else "Your narration as an audio file.",
            onPick = { pickVoice.launch(arrayOf("audio/*")) }, onClear = if (p.voiceUri != null) ({ vm.setVoice(null) }) else null
        )
        FileCard(
            icon = "📝", title = "Subtitles (SRT)", value = p.srtName,
            hint = if (normal) "Optional. Shown as captions on the video (switch them on in the editor)." else "One subtitle line for each picture.",
            onPick = { pickSrt.launch(arrayOf("*/*")) }, onClear = if (p.srtUri != null) ({ vm.setSrt(null) }) else null
        )

        GlassCard {
            Text("Summary", style = MaterialTheme.typography.titleMedium)
            if (normal) {
                Text("${p.pictures.size} pictures  ·  video ${clock(p.totalMs)}  ·  voice-over " + (if (p.voiceMs > 0) clock(p.voiceMs) else "not added"))
                val note = when {
                    p.pictures.isEmpty() -> "Still needed: pictures."
                    p.voiceMs > p.totalMs + 500 -> "Your voice-over is longer than the pictures. In the editor, use Length > Fit to the voice-over."
                    else -> "✓ Ready. Open the editor and set how long each picture stays."
                }
                Text(note, color = if (note.startsWith("✓")) Palette.Cyan else Palette.Muted)
            } else {
                Text("${p.pictures.size} pictures  ·  ${p.cues.size} subtitles  ·  voice-over " +
                    (if (p.voiceMs > 0) clock(p.voiceMs) else "not added"))
                val note = when {
                    p.pictures.isEmpty() -> "Still needed: pictures."
                    p.cues.isEmpty() -> "Still needed: the subtitle file (SRT)."
                    p.pictures.size < p.cues.size -> "You have ${p.pictures.size} pictures for ${p.cues.size} subtitles. You can open the editor now: the last ${p.cues.size - p.pictures.size} scenes show \"waiting for picture\" and you can add the rest later with the Add remaining pictures button."
                    p.pictures.size > p.cues.size -> "You have more pictures (${p.pictures.size}) than subtitles (${p.cues.size}). The extra pictures are not used."
                    else -> "✓ Every subtitle has its picture."
                }
                Text(note, color = if (note.startsWith("✓")) Palette.Cyan else Palette.Muted)
            }
        }

        OutlinedButton(onClick = { showOrder = true }, enabled = p.pictures.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("Check the order of my pictures")
        }
        GlossButton(onClick = onOpenEditor, enabled = if (normal) p.pictures.isNotEmpty() else p.cues.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("Open the editor")
        }
        TextButton(onClick = { askNew = true }, enabled = p.pictures.isNotEmpty() || p.cues.isNotEmpty() || p.voiceUri != null) {
            Text("Clear this project and start over")
        }
    }

    if (showOrder) OrderCheckDialog(vm, onClose = { showOrder = false })
    if (askPictures) {
        AlertDialog(
            onDismissRequest = { askPictures = false },
            title = { Text("Add pictures") },
            text = { Text("Pick pictures: opens Recent, Images (your gallery), Downloads and your phone's folders. Choose one picture or many" + (if (p.mode == ProjectMode.NORMAL) ", and they keep the order you tap them." else ", loaded in name order.") + "\n\nPick a folder: loads every picture of one folder in name order. This is Android's own folder screen, so it does not show the gallery.") },
            confirmButton = { TextButton(onClick = { askPictures = false; pickPictures.launch(arrayOf("image/*", "video/*")) }) { Text("Pick pictures") } },
            dismissButton = { TextButton(onClick = { askPictures = false; pickFolder.launch(null) }) { Text("Pick a folder") } }
        )
    }
    if (askNew) {
        AlertDialog(
            onDismissRequest = { askNew = false },
            title = { Text("Clear this project?") },
            text = { Text("This clears the pictures, voice-over and subtitles from THIS project (your other projects are not touched). Your original files are not touched.") },
            confirmButton = { TextButton(onClick = { askNew = false; vm.newProject() }) { Text("Yes, clear it") } },
            dismissButton = { TextButton(onClick = { askNew = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FileCard(
    icon: String, title: String, value: String?, hint: String,
    onPick: () -> Unit, onClear: (() -> Unit)?
) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(icon, style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(value ?: hint, style = MaterialTheme.typography.bodySmall, color = if (value == null) Palette.Muted else Palette.Cyan, maxLines = 2)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlossButton(onClick = onPick) { Text(if (value == null) "Choose" else "Change") }
            if (onClear != null) TextButton(onClick = onClear) { Text("Remove") }
        }
    }
}
