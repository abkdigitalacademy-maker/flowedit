package com.loloapps.flowedit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loloapps.flowedit.ui.EditorScreen
import com.loloapps.flowedit.ui.ExportScreen
import com.loloapps.flowedit.ui.GlossButton
import com.loloapps.flowedit.ui.FlowTheme
import com.loloapps.flowedit.ui.Palette
import com.loloapps.flowedit.ui.StoryScreen
import com.loloapps.flowedit.ui.ToolsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReport.install(this)
        setContent {
            FlowTheme { FlowApp() }
        }
    }
}

@Composable
fun FlowApp() {
    val ctx = LocalContext.current
    val vm: FlowViewModel = viewModel()
    val message by vm.message.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }
    var showExport by rememberSaveable { mutableStateOf(false) }
    val project by vm.project.collectAsState()
    val undoCount by vm.undoCount.collectAsState()
    val exportState by vm.exportState.collectAsState()
    var crash by remember { mutableStateOf(CrashReport.read(ctx)) }
    val clipboard = LocalClipboardManager.current
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    }

    if (showExport) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            ExportScreen(vm, onBack = { showExport = false })
        }
    } else Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("FlowEdit", style = MaterialTheme.typography.titleLarge)
                Text("v$version", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
            }
            TextButton(onClick = { vm.undo() }, enabled = undoCount > 0) { Text("↩ $undoCount") }
            GlossButton(onClick = { showExport = true }, enabled = project.scenes.isNotEmpty()) {
                Text(if (exportState is ExportState.Running) "Rendering…" else "Export")
            }
        }
        when (tab) {
            0 -> StoryScreen(vm, onOpenEditor = { tab = 1 }, modifier = Modifier.weight(1f))
            1 -> EditorScreen(vm, modifier = Modifier.weight(1f))
            else -> ToolsScreen(vm, modifier = Modifier.weight(1f))
        }
        NavigationBar {
            NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text("🖼") }, label = { Text("Story") })
            NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("🎞") }, label = { Text("Edit") })
            NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Text("🧰") }, label = { Text("Tools") })
        }
    }

    message?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.dismissMessage() },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { vm.dismissMessage() }) { Text("OK") } }
        )
    }
    crash?.let { txt ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("The app closed last time") },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text("Please tap Copy and send it to me, so I can fix it.", style = MaterialTheme.typography.bodySmall)
                    Text(txt, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { CrashReport.clear(ctx); crash = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { clipboard.setText(AnnotatedString(txt)) }) { Text("Copy") } }
        )
    }
}
