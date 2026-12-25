package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.AutoEdit
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Project

/** Auto-edit: effects and scene sounds placed for you, from your chatbot's edit plan and/or from keywords. */
@Composable
fun AutoEditPanel(vm: FlowViewModel, p: Project) {
    val ctx = LocalContext.current
    var plan by remember { mutableStateOf("") }
    var usePlan by remember { mutableStateOf(true) }
    var useKw by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<AutoEdit.Result?>(null) }
    var note by remember { mutableStateOf("") }
    var vol by remember { mutableStateOf(0.35f) }
    var len by remember { mutableStateOf(3f) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val t = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                plan = t
                note = if (t.isBlank()) "That file is empty." else "File loaded."
            } catch (e: Throwable) { note = "Could not read that file." }
        }
    }
    GlassCard {
        Text("Auto-edit", style = MaterialTheme.typography.titleMedium)
        Text(
            "Puts effects and scene sounds in your scenes for you. It never touches your music, captions, stickers, text or transitions. One Undo takes everything back.",
            style = MaterialTheme.typography.bodySmall, color = Palette.Muted
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Switch(usePlan, { usePlan = it })
            Text("Use my chatbot's edit plan", Modifier.weight(1f))
        }
        if (usePlan) {
            OutlinedTextField(
                value = plan, onValueChange = { plan = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp, max = 220.dp),
                label = { Text("Paste the edit plan here") }
            )
            OutlinedButton(onClick = { pick.launch(arrayOf("text/*")) }) { Text("📂 Pick the plan file") }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Switch(useKw, { useKw = it })
            Text("Fill the empty scenes by keywords", Modifier.weight(1f))
        }
        Text(
            if (usePlan && useKw) "The plan is placed first. Keywords only fill scenes the plan left empty."
            else if (usePlan) "Only what the plan says is placed."
            else if (useKw) "A quick first draft from words in your subtitles (rain, storm, night, fear…)."
            else "Switch at least one on.",
            style = MaterialTheme.typography.bodySmall, color = Palette.Cyan
        )
        LabeledSlider("Sound volume", "${(vol * 100).toInt()}%", vol, 0.05f..1f) { v -> vol = v }
        LabeledSlider("Sound length", String.format(java.util.Locale.US, "%.1f s", len), len, 1f..6f) { v -> len = Math.round(v * 2f) / 2f }
        Text("Each sound is this long at most, and never longer than its own scene. To make one sound fill its whole scene, open it and switch on “Fill the whole scene”.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        GlossButton(
            onClick = {
                note = ""
                if (usePlan && plan.isBlank() && !useKw) { note = "Paste your plan or pick the file first."; return@GlossButton }
                result = vm.autoEdit(plan, usePlan, useKw, vol, len)
            },
            enabled = (usePlan || useKw) && p.scenes.isNotEmpty(), modifier = Modifier.fillMaxWidth()
        ) { Text("✨ Run Auto-edit") }
        if (note.isNotEmpty()) Text(note, color = Palette.Muted)
        result?.let { r ->
            Text(
                if (r.effects + r.sounds + r.stickers == 0) "Nothing was added."
                else "Done: ${r.effects} effects, ${r.sounds} sounds and ${r.stickers} stickers placed in ${r.scenes} scenes (${r.fromPlan} from the plan, ${r.fromKeywords} from keywords). Press Undo (top) to take it all back.",
                color = Palette.Cyan
            )
            if (r.notFound.isNotEmpty()) {
                Text("Not found (skipped): " + r.notFound.take(12).joinToString("; ") + if (r.notFound.size > 12) " … and ${r.notFound.size - 12} more" else "",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
        }
    }
}

/** Changes the volume of every scene sound in the video at once. */
@Composable
fun AllSceneSoundsCard(vm: FlowViewModel) {
    var allVol by remember { mutableStateOf(0.35f) }
    var allLen by remember { mutableStateOf(3f) }
    GlassCard {
        Text("Adjust all scene sounds", style = MaterialTheme.typography.titleMedium)
        Text("Sets the volume of every scene sound in the whole video. You can still change a single sound later.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        LabeledSlider("Volume for all", "${(allVol * 100).toInt()}%", allVol, 0.05f..1f) { v -> allVol = v }
        OutlinedButton(onClick = { vm.setAllSceneSoundVolume(allVol) }) { Text("Apply volume to all scenes") }
        LabeledSlider("Length for all", String.format(java.util.Locale.US, "%.1f s", allLen), allLen, 1f..6f) { v -> allLen = Math.round(v * 2f) / 2f }
        Text("Never longer than each scene itself. Sounds set to fill the whole scene stay as they are.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        OutlinedButton(onClick = { vm.setAllSceneSoundLength(allLen) }) { Text("Apply length to all scenes") }
    }
}
