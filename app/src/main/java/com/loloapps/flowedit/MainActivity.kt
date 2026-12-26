package com.loloapps.flowedit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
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
import com.loloapps.flowedit.ui.HomeScreen
import com.loloapps.flowedit.ui.HelpDialog
import com.loloapps.flowedit.ui.HelpTexts
import com.loloapps.flowedit.ui.SettingsDialog
import com.loloapps.flowedit.ui.WelcomeTour
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalUriHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReport.install(this)
        com.loloapps.flowedit.ui.Themes.load(this)
        setContent {
            FlowTheme { FlowApp() }
        }
    }
}

/** Put the link to your tutorial video here (leave empty to hide the button). */
const val TUTORIAL_URL = ""

@Composable
fun FlowApp() {
    val ctx = LocalContext.current
    val vm: FlowViewModel = viewModel()
    val message by vm.message.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }
    var showExport by rememberSaveable { mutableStateOf(false) }
    var toolsPage by rememberSaveable { mutableStateOf(0) }
    val project by vm.project.collectAsState()
    val currentId by vm.currentId.collectAsState()
    val projectList by vm.projectList.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }
    var homeTools by rememberSaveable { mutableStateOf(false) }
    var homePhoto by rememberSaveable { mutableStateOf(false) }
    val photoVm: com.loloapps.flowedit.PhotoEditorViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val undoCount by vm.undoCount.collectAsState()
    val redoCount by vm.redoCount.collectAsState()
    val exportState by vm.exportState.collectAsState()
    var crash by remember { mutableStateOf(CrashReport.read(ctx)) }
    val clipboard = LocalClipboardManager.current
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    }

    val prefs = remember { ctx.getSharedPreferences("flowedit_prefs", android.content.Context.MODE_PRIVATE) }
    var showTour by remember { mutableStateOf(!prefs.getBoolean("tour_done", false)) }
    var helpAt by remember { mutableStateOf<Int?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Project?>(null) }
    val tutorialUrl = TUTORIAL_URL
    val uriHandler = LocalUriHandler.current
    val restorePick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val p = Backup.read(ctx, uri)
            if (p == null) vm.showMessage("That file is not a FlowEdit backup.") else pendingRestore = p
        }
    }

    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateSeen by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        update = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { UpdateCheck.fetch(ctx) }
    }
    update?.let { u ->
        if (!updateSeen) androidx.compose.material3.AlertDialog(
            onDismissRequest = { updateSeen = true },
            title = { Text("FlowEdit ${u.name} is available") },
            text = { Text(if (u.note.isNotEmpty()) u.note else "A newer version of FlowEdit is ready to download. Your projects stay safe: install it over this one.") },
            confirmButton = {
                if (u.url.isNotEmpty()) TextButton(onClick = { updateSeen = true; uriHandler.openUri(u.url) }) { Text("Get the update") }
            },
            dismissButton = { TextButton(onClick = { updateSeen = true }) { Text("Later") } }
        )
    }
    androidx.activity.compose.BackHandler(enabled = showExport) { showExport = false }
    androidx.compose.runtime.LaunchedEffect(currentId) {
        if (currentId != null) tab = if (vm.project.value.scenes.isNotEmpty()) 1 else 0
    }
    androidx.activity.compose.BackHandler(enabled = !showExport && currentId != null && tab != 1) { tab = 1 }
    androidx.activity.compose.BackHandler(enabled = !showExport && currentId != null && tab == 1) { vm.closeProject() }
    androidx.activity.compose.BackHandler(enabled = !showExport && currentId == null && homeTools) { homeTools = false }
    androidx.activity.compose.BackHandler(enabled = !showExport && currentId == null && homePhoto) { homePhoto = false }
    if (showExport) {
        Column(Modifier.fillMaxSize().background(com.loloapps.flowedit.ui.Palette.Screen)) {
            ExportScreen(vm, onBack = { showExport = false })
        }
    } else if (currentId == null) {
        Column(Modifier.fillMaxSize().background(com.loloapps.flowedit.ui.Palette.Screen).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("FlowEdit", style = MaterialTheme.typography.titleLarge)
                    Text("v$version", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                }
                TextButton(onClick = { helpAt = 0 }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("ⓘ") }
                TextButton(onClick = { showSettings = true }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("⚙") }
            }
            if (homePhoto) {
                com.loloapps.flowedit.ui.PhotoEditorScreen(photoVm, onBack = { homePhoto = false }, modifier = Modifier.weight(1f))
            } else if (homeTools) {
                TextButton(onClick = { homeTools = false; toolsPage = 0 }) { Text("‹ Home") }
                ToolsScreen(vm, toolsPage, { toolsPage = it }, modifier = Modifier.weight(1f))
            } else HomeScreen(vm, onTools = { homeTools = true }, onPhoto = { homePhoto = true }, modifier = Modifier.weight(1f))
        }
    } else Column(Modifier.fillMaxSize().background(com.loloapps.flowedit.ui.Palette.Screen).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (tab != 1) tab = 1 else vm.closeProject() }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("‹", style = MaterialTheme.typography.titleLarge) }
            Text(
                (projectList.firstOrNull { it.id == currentId }?.name ?: "FlowEdit") + when (tab) { 0 -> "  ·  Story"; 2 -> "  ·  Tools"; else -> "" },
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                TextButton(onClick = { menuOpen = true }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("☰", style = MaterialTheme.typography.titleLarge) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("🖼  Story (pictures and voice-over)") }, onClick = { menuOpen = false; tab = 0 })
                    DropdownMenuItem(text = { Text("🎞  Edit") }, onClick = { menuOpen = false; tab = 1 })
                    DropdownMenuItem(text = { Text("🧰  Tools") }, onClick = { menuOpen = false; tab = 2 })
                    DropdownMenuItem(
                        text = { Text(if (project.mode == ProjectMode.NORMAL) "⏱  Switch to SRT mode (subtitle timing)" else "⏱  Switch to Normal mode (set lengths yourself)") },
                        onClick = { menuOpen = false; vm.setMode(if (project.mode == ProjectMode.NORMAL) ProjectMode.SRT else ProjectMode.NORMAL) }
                    )
                    DropdownMenuItem(text = { Text("ⓘ  Help") }, onClick = { menuOpen = false; helpAt = listOf(HelpTexts.STORY, HelpTexts.EDIT, HelpTexts.TOOLS)[tab.coerceIn(0, 2)] })
                    DropdownMenuItem(text = { Text("⚙  Settings") }, onClick = { menuOpen = false; showSettings = true })
                }
            }
            TextButton(onClick = { vm.undo() }, enabled = undoCount > 0, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("↩ $undoCount") }
            TextButton(onClick = { vm.redo() }, enabled = redoCount > 0, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("↪ $redoCount") }
            GlossButton(onClick = { showExport = true }, enabled = project.scenes.isNotEmpty()) {
                Text(if (exportState is ExportState.Running) "Rendering…" else "Export")
            }
        }
        when (tab) {
            0 -> StoryScreen(vm, onOpenEditor = { tab = 1 }, modifier = Modifier.weight(1f))
            1 -> EditorScreen(vm, modifier = Modifier.weight(1f))
            else -> ToolsScreen(vm, toolsPage, { toolsPage = it }, modifier = Modifier.weight(1f))
        }
    }

    if (showTour) WelcomeTour(onDone = { prefs.edit().putBoolean("tour_done", true).apply(); showTour = false })
    helpAt?.let { at ->
        HelpDialog(at, tutorialUrl, onTutorial = { try { uriHandler.openUri(tutorialUrl) } catch (e: Exception) { } }, onClose = { helpAt = null })
    }
    if (showSettings) SettingsDialog(
        version = version, appId = ctx.packageName, unlocked = Unlock.isUnlocked(ctx), hasTutorial = tutorialUrl.isNotBlank(),
        onBackup = {
            val msg = if (currentId == null) "Open a project first, then save its backup." else try { "Saved: " + Backup.save(ctx, project) } catch (e: Exception) { "Could not save the backup: ${e.message}" }
            showSettings = false; vm.showMessage(msg)
        },
        onRestore = { showSettings = false; restorePick.launch(arrayOf("*/*")) },
        onTour = { showSettings = false; showTour = true },
        onTutorial = { try { uriHandler.openUri(tutorialUrl) } catch (e: Exception) { } },
        onClose = { showSettings = false }
    )
    pendingRestore?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore this backup?") },
            text = { Text("It replaces your current project (${p.scenes.size} scenes in the backup). You may need to pick your pictures and voice-over again.") },
            confirmButton = { TextButton(onClick = { vm.replaceProject(p); pendingRestore = null; tab = 0 }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
        )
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
