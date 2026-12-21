package com.loloapps.flowedit.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.ProjectInfo
import com.loloapps.flowedit.clock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The first page: all your projects, like the home page of a video editor. */
@Composable
fun HomeScreen(vm: FlowViewModel, onTools: () -> Unit, onPhoto: () -> Unit, modifier: Modifier = Modifier) {
    val list by vm.projectList.collectAsState()
    var rename by remember { mutableStateOf<ProjectInfo?>(null) }
    var delete by remember { mutableStateOf<ProjectInfo?>(null) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigTile("🖼", "Photo editor", Modifier.weight(1f), onPhoto)
            BigTile("🧰", "Tools", Modifier.weight(1f), onTools)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 0.dp)) {
            BigTile("＋", "New project", Modifier.weight(1f)) { vm.createProject() }
        }
        Text("Projects", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.titleMedium)
        if (list.isEmpty()) {
            Text(
                "Your projects will appear here. Tap “New project” to start. Every project is saved by itself, so you can leave one half-done and start another.",
                Modifier.padding(horizontal = 16.dp), color = Palette.Muted
            )
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
            items(list, key = { it.id }) { info ->
                ProjectRow(info, onOpen = { vm.openProject(info.id) }, onRename = { rename = info }, onCopy = { vm.duplicateProject(info.id) }, onDelete = { delete = info })
            }
        }
    }

    rename?.let { info ->
        var text by remember(info.id) { mutableStateOf(info.name) }
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Rename project") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.renameProject(info.id, text); rename = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Cancel") } }
        )
    }
    delete?.let { info ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete “${info.name}”?") },
            text = { Text("The project is removed from the app. Your pictures and audio files are not deleted. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { vm.deleteProject(info.id); delete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BigTile(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier.clickable(onClick = onClick)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ProjectRow(info: ProjectInfo, onOpen: () -> Unit, onRename: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    GlassCard(Modifier.clickable(onClick = onOpen)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PictureView(info.thumb, Modifier.size(width = 96.dp, height = 60.dp).clip(RoundedCornerShape(10.dp)), maxPx = 240)
            Column(Modifier.weight(1f)) {
                Text(info.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(info.modified)),
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
                Text(
                    "${info.scenes} scenes  ·  ${clock(info.durationMs)}",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Cyan
                )
            }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋯", style = MaterialTheme.typography.titleLarge) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text("Make a copy") }, onClick = { menu = false; onCopy() })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}
