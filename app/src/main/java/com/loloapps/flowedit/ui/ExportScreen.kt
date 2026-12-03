package com.loloapps.flowedit.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.loloapps.flowedit.ExportState
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Quality
import kotlin.math.roundToInt

@Composable
fun ExportScreen(vm: FlowViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val p by vm.project.collectAsState()
    val state by vm.exportState.collectAsState()
    var from by remember { mutableStateOf("1") }
    var to by remember { mutableStateOf("5") }
    var pending by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    BackHandler { onBack() }

    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { vm.startExport(it.first, it.second) }
        pending = null
    }
    fun start(first: Int, last: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pending = first to last
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else vm.startExport(first, last)
    }

    val busy = state is ExportState.Running
    val ready = p.scenes.isNotEmpty() && p.pictures.isNotEmpty()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("◀ Back") }
            Text("Export", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard {
                Text("Video", style = MaterialTheme.typography.titleMedium)
                Text("Size", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(Quality.values().toList(), p.settings.quality, { it.label }) { q -> vm.setSettings { it.copy(quality = q) } }
                Text("Frame rate (24 renders faster)", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(24, 30), p.settings.fps, { "$it fps" }) { f -> vm.setSettings { it.copy(fps = f) } }
            }

            if (ready) {
                GlassCard {
                    Text("Quick test render", style = MaterialTheme.typography.titleMedium)
                    Text("Make only a few scenes, to check how they look in a minute.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = from, onValueChange = { from = it.filter(Char::isDigit).take(5) }, label = { Text("From scene") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = to, onValueChange = { to = it.filter(Char::isDigit).take(5) }, label = { Text("To scene") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(onClick = {
                        val a = ((from.toIntOrNull() ?: 1).coerceIn(1, p.scenes.size)) - 1
                        val b = ((to.toIntOrNull() ?: (a + 1)).coerceIn(1, p.scenes.size)) - 1
                        start(minOf(a, b), maxOf(a, b))
                    }, enabled = !busy) { Text("Render this test") }
                }
            }

            GlassCard {
                Text("Make the video", style = MaterialTheme.typography.titleMedium)
                if (!ready) Text("Add your pictures and subtitles first (Story tab).", color = Palette.Muted)
                when (val s = state) {
                    is ExportState.Running -> {
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                        Text("${(s.progress * 100).roundToInt()}%  ${s.text}")
                        OutlinedButton(onClick = { vm.cancelExport() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                        Text("You can leave the app. The progress shows in the notification.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    is ExportState.Done -> {
                        Text("✓ Done. Saved in Movies/FlowEdit.", color = Palette.Cyan)
                        GlossButton(onClick = {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW).setDataAndType(s.uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            )
                        }, modifier = Modifier.fillMaxWidth()) { Text("Play the video") }
                        OutlinedButton(onClick = { vm.clearExportResult() }, modifier = Modifier.fillMaxWidth()) { Text("Make another") }
                    }
                    is ExportState.Failed -> {
                        Text("It did not work:", color = MaterialTheme.colorScheme.error)
                        Text(s.message, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { vm.clearExportResult() }, modifier = Modifier.fillMaxWidth()) { Text("OK") }
                    }
                    ExportState.Idle -> {
                        GlossButton(onClick = { start(0, p.scenes.lastIndex) }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
                            Text("Make the whole video")
                        }
                    }
                }
            }
        }
    }
}
