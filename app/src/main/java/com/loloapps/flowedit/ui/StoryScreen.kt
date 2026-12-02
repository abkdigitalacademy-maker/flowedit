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
import com.loloapps.flowedit.clock

@Composable
fun StoryScreen(vm: FlowViewModel, onOpenEditor: () -> Unit, modifier: Modifier = Modifier) {
    val p by vm.project.collectAsState()
    var askPictures by remember { mutableStateOf(false) }
    var askNew by remember { mutableStateOf(false) }

    val pickPictures = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.addPictures(it) }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { vm.setFolder(it) }
    val pickVoice = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.setVoice(it) }
    val pickSrt = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.setSrt(it) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Your story", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Add your pictures, your voice-over and your subtitle file (SRT). Every subtitle becomes one scene.",
            style = MaterialTheme.typography.bodyMedium, color = Palette.Muted
        )

        FileCard(
            icon = "🖼", title = "Pictures", value = p.pictureSource,
            hint = "Pick pictures, or a whole folder. They are put in name order.",
            onPick = { askPictures = true }, onClear = if (p.pictures.isNotEmpty()) ({ vm.clearPictures() }) else null
        )
        FileCard(
            icon = "🎙", title = "Voice-over", value = p.voiceName,
            hint = "Your narration as an audio file.",
            onPick = { pickVoice.launch(arrayOf("audio/*")) }, onClear = if (p.voiceUri != null) ({ vm.setVoice(null) }) else null
        )
        FileCard(
            icon = "📝", title = "Subtitles (SRT)", value = p.srtName,
            hint = "One subtitle line for each picture.",
            onPick = { pickSrt.launch(arrayOf("*/*")) }, onClear = if (p.srtUri != null) ({ vm.setSrt(null) }) else null
        )

        GlassCard {
            Text("Summary", style = MaterialTheme.typography.titleMedium)
            Text("${p.pictures.size} pictures  ·  ${p.cues.size} subtitles  ·  voice-over " +
                (if (p.voiceMs > 0) clock(p.voiceMs) else "not added"))
            val note = when {
                p.pictures.isEmpty() -> "Still needed: pictures."
                p.cues.isEmpty() -> "Still needed: the subtitle file (SRT)."
                p.pictures.size < p.cues.size -> "You have fewer pictures (${p.pictures.size}) than subtitles (${p.cues.size}). The last ${p.cues.size - p.pictures.size} scenes will have no picture."
                p.pictures.size > p.cues.size -> "You have more pictures (${p.pictures.size}) than subtitles (${p.cues.size}). The extra pictures are not used."
                else -> "✓ Every subtitle has its picture."
            }
            Text(note, color = if (note.startsWith("✓")) Palette.Cyan else Palette.Muted)
        }

        GlossButton(onClick = onOpenEditor, enabled = p.cues.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("Open the editor")
        }
        TextButton(onClick = { askNew = true }, enabled = p.pictures.isNotEmpty() || p.cues.isNotEmpty() || p.voiceUri != null) {
            Text("Start a new project")
        }
    }

    if (askPictures) {
        AlertDialog(
            onDismissRequest = { askPictures = false },
            title = { Text("Add pictures") },
            text = { Text("Pick single pictures, or a whole folder (loaded in name order).") },
            confirmButton = { TextButton(onClick = { askPictures = false; pickPictures.launch(arrayOf("image/*")) }) { Text("Pick pictures") } },
            dismissButton = { TextButton(onClick = { askPictures = false; pickFolder.launch(null) }) { Text("Pick a folder") } }
        )
    }
    if (askNew) {
        AlertDialog(
            onDismissRequest = { askNew = false },
            title = { Text("Start a new project?") },
            text = { Text("This clears your pictures, voice-over and subtitles from the app. Your original files are not touched.") },
            confirmButton = { TextButton(onClick = { askNew = false; vm.newProject() }) { Text("Yes, start new") } },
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
