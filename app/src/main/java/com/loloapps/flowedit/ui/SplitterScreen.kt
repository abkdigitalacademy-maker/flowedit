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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.SplitterViewModel

@Composable
fun SplitterScreen(split: SplitterViewModel, flow: FlowViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val sheets by split.sheets.collectAsState()
    val rows by split.rows.collectAsState()
    val cols by split.cols.collectAsState()
    val trim by split.trim.collectAsState()
    val png by split.png.collectAsState()
    val folder by split.folder.collectAsState()
    val progress by split.progress.collectAsState()
    val result by split.result.collectAsState()
    val made by split.made.collectAsState()

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { split.setSheets(it) }
    val running = progress != null
    val example = sheets.firstOrNull()?.name?.substringBeforeLast('.') ?: "a"

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Tools") }
            Text("Image splitter", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard {
                Text("1. Your sheets", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (sheets.isEmpty()) "Choose the big pictures, each holding several scenes."
                    else "${sheets.size} sheets: " + sheets.take(4).joinToString(", ") { it.name } + if (sheets.size > 4) "…" else "",
                    color = if (sheets.isEmpty()) Palette.Muted else Palette.Cyan, style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossButton(onClick = { pick.launch(arrayOf("image/*")) }, enabled = !running) { Text(if (sheets.isEmpty()) "Choose sheets" else "Change") }
                    if (sheets.isNotEmpty()) TextButton(onClick = { split.clearSheets() }, enabled = !running) { Text("Remove") }
                }
            }
            GlassCard {
                Text("2. How it is cut", style = MaterialTheme.typography.titleMedium)
                Text("Pictures across", style = MaterialTheme.typography.labelLarge)
                ChoiceRow((1..6).toList(), cols, { it.toString() }) { split.setCols(it) }
                Text("Pictures down", style = MaterialTheme.typography.labelLarge)
                ChoiceRow((1..6).toList(), rows, { it.toString() }) { split.setRows(it) }
                LabeledSlider("Cut off the inside edges", "$trim px", trim.toFloat(), 0f..60f) { split.setTrim(Math.round(it)) }
                Text("Raise this if thin lines or borders between the scenes show on the pieces.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(true, false), png, { if (it) "PNG (best quality)" else "JPG (smaller)" }) { split.setPng(it) }
            }
            GlassCard {
                Text("3. Where they go", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(folder, { split.setFolder(it) }, Modifier.fillMaxWidth(), label = { Text("Folder name inside Pictures") }, singleLine = true)
                Text(
                    "Each piece is named after its sheet: $example.png becomes $example-01 up to $example-" + (rows * cols).toString().padStart(2, '0') + ", left to right, top to bottom.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
            }
            GlossButton(onClick = { split.run() }, enabled = sheets.isNotEmpty() && !running, modifier = Modifier.fillMaxWidth()) {
                Text("Split into ${rows * cols} pictures per sheet")
            }
            progress?.let {
                Text(it, color = Palette.Cyan, style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(Modifier.fillMaxWidth())
                TextButton(onClick = { split.cancelRun() }) { Text("Stop") }
            }
            if (made.isNotEmpty() && !running) {
                GlassCard {
                    Text("${made.size} pictures are ready", style = MaterialTheme.typography.titleMedium)
                    GlossButton(onClick = { flow.addPictures(made) }) { Text("Use them as my story pictures") }
                    Text("They are put in name order, so sheet a comes before sheet b.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                }
            }
        }
    }
    result?.let {
        AlertDialog(
            onDismissRequest = { split.dismissResult() },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { split.dismissResult() }) { Text("OK") } }
        )
    }
}
