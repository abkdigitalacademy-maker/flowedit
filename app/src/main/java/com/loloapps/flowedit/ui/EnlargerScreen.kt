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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.EnlargerViewModel
import com.loloapps.flowedit.FlowViewModel

@Composable
fun EnlargerScreen(vm: EnlargerViewModel, flow: FlowViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val items by vm.items.collectAsState()
    val scale by vm.scale.collectAsState()
    val sharp by vm.sharp.collectAsState()
    val png by vm.png.collectAsState()
    val folder by vm.folder.collectAsState()
    val progress by vm.progress.collectAsState()
    val result by vm.result.collectAsState()
    val made by vm.made.collectAsState()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.setItems(it) }
    val running = progress != null

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Tools") }
            Text("Picture enlarger", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "A quick, basic way to make pictures bigger and crisper (smooth enlarge plus sharpening). It is not AI, so for the best quality use a dedicated AI upscaler.",
                style = MaterialTheme.typography.bodySmall, color = Palette.Muted
            )
            GlassCard {
                Text("1. Your pictures", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (items.isEmpty()) "Choose the pictures to enlarge."
                    else "${items.size} pictures: " + items.take(4).joinToString(", ") { it.name } + if (items.size > 4) "…" else "",
                    color = if (items.isEmpty()) Palette.Muted else Palette.Cyan, style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossButton(onClick = { pick.launch(arrayOf("image/*")) }, enabled = !running) { Text(if (items.isEmpty()) "Choose pictures" else "Change") }
                    if (items.isNotEmpty()) TextButton(onClick = { vm.clearItems() }, enabled = !running) { Text("Remove") }
                }
            }
            GlassCard {
                Text("2. How much", style = MaterialTheme.typography.titleMedium)
                ChoiceRow(listOf(1.5f, 2f, 3f), scale, { "${if (it == 1.5f) "1.5" else it.toInt().toString()}×" }) { vm.setScale(it) }
                LabeledSlider("Sharpening", if (sharp <= 0.01f) "Off" else "${(sharp * 100).toInt()}%", sharp, 0f..1f) { vm.setSharp(it) }
                ChoiceRow(listOf(true, false), png, { if (it) "PNG (best quality)" else "JPG (smaller)" }) { vm.setPng(it) }
                Text("Very large pictures are limited to about 24 megapixels, so they may come out a little smaller than asked.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            GlassCard {
                Text("3. Where they go", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(folder, { vm.setFolder(it) }, Modifier.fillMaxWidth(), label = { Text("Folder name inside Pictures") }, singleLine = true)
            }
            GlossButton(onClick = { vm.run() }, enabled = items.isNotEmpty() && !running, modifier = Modifier.fillMaxWidth()) { Text("Enlarge") }
            progress?.let {
                Text(it, color = Palette.Cyan, style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(Modifier.fillMaxWidth())
                TextButton(onClick = { vm.cancelRun() }) { Text("Stop") }
            }
            if (made.isNotEmpty() && !running) {
                GlassCard {
                    Text("${made.size} pictures are ready", style = MaterialTheme.typography.titleMedium)
                    GlossButton(onClick = { flow.addPictures(made) }) { Text("Use them as my story pictures") }
                }
            }
        }
    }
    result?.let {
        AlertDialog(
            onDismissRequest = { vm.dismissResult() },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { vm.dismissResult() }) { Text("OK") } }
        )
    }
}

/** Shown instead of a locked tool. */
@Composable
fun LockedScreen(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("‹ Tools") }
        GlassCard {
            Text("🔒  $title", style = MaterialTheme.typography.titleMedium)
            Text("This tool is part of the one-time unlock. Pay once and every locked tool is yours for good.", color = Palette.Muted)
            GlossButton(onClick = { }, enabled = false) { Text("Unlock (coming with the Play Store version)") }
        }
    }
}
