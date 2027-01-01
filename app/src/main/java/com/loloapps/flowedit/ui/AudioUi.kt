package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.BuiltinSound
import com.loloapps.flowedit.SoundKind
import com.loloapps.flowedit.render.BuiltinSounds
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.Scene
import com.loloapps.flowedit.SoundCue
import com.loloapps.flowedit.SoundRef
import com.loloapps.flowedit.displayName
import com.loloapps.flowedit.keepAccess
import com.loloapps.flowedit.render.SoundPreview
import java.util.Locale

/** A question "which sound?" waiting for an answer. */
class SoundPick(val title: String, val allowNone: Boolean, val kinds: Set<SoundKind>, val onResult: (SoundRef?) -> Unit)

/** Shows the sound list (built-in sounds and "from my phone") while [pick] is not null. */
@Composable
fun SoundPickHost(pick: SoundPick?, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val current = pick
        if (uri != null && current != null) {
            keepAccess(ctx, uri)
            current.onResult(SoundRef(uri.toString(), displayName(ctx, uri)))
        }
        SoundPreview.stop()
        onDone()
    }
    if (pick == null) return
    AlertDialog(
        onDismissRequest = { SoundPreview.stop(); onDone() },
        title = { Text(pick.title) },
        text = {
            var query by remember { mutableStateOf("") }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text("Search sounds") }, modifier = Modifier.fillMaxWidth()
                )
                val words = query.trim().lowercase().split(" ").filter { it.isNotEmpty() }
                val shown = BuiltinSounds.list.filter { b ->
                    b.kind in pick.kinds && words.all { w -> b.label.lowercase().contains(w) || b.group.lowercase().contains(w) }
                }
                var lastGroup = ""
                shown.forEach { b ->
                    if (b.group != lastGroup) {
                        lastGroup = b.group
                        Text(b.group, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge, color = Palette.Cyan)
                    }
                    val ref = SoundRef.builtin(b)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { SoundPreview.play(ctx, ref.source) }) { Text("▶") }
                        Text(b.label, Modifier.weight(1f).clickable { SoundPreview.stop(); pick.onResult(ref); onDone() }.padding(vertical = 10.dp))
                    }
                }
                TextButton(onClick = { launcher.launch(arrayOf("audio/*")) }) { Text("📁  From my phone…") }
                if (pick.allowNone) TextButton(onClick = { SoundPreview.stop(); pick.onResult(null); onDone() }) { Text("No sound") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { SoundPreview.stop(); onDone() }) { Text("Cancel") } }
    )
}

@Composable
private fun SoundRow(
    label: String, ref: SoundRef?, volume: Float,
    onChoose: () -> Unit, onVolume: (Float) -> Unit, onClear: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(ref?.name ?: "None", style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 1)
            }
            if (ref != null) TextButton(onClick = { SoundPreview.play(ctx, ref.source) }) { Text("▶") }
            OutlinedButton(onClick = onChoose) { Text(if (ref == null) "Choose" else "Change") }
            if (ref != null && onClear != null) TextButton(onClick = onClear) { Text("✕") }
        }
        if (ref != null) LabeledSlider("Volume", "${(volume * 100).toInt()}%", volume, 0.05f..1f, onVolume)
    }
}

/** Music, voice loudness and the sounds that play on every transition or pop. */
@Composable
fun AudioPanel(vm: FlowViewModel, p: Project) {
    val a = p.audio
    var pick by remember { mutableStateOf<SoundPick?>(null) }
    SoundPickHost(pick) { pick = null }
    GlassCard {
        Text("Sound for the whole video", style = MaterialTheme.typography.titleMedium)
        LabeledSlider("Voice-over loudness", String.format(Locale.US, "x%.1f", a.voiceBoost), a.voiceBoost, 1f..2.5f) { v ->
            vm.setAudio { it.copy(voiceBoost = (Math.round(v * 10f) / 10f)) }
        }
        SoundRow(
            "Background music", a.music, a.musicVolume,
            onChoose = { pick = SoundPick("Background music", false, emptySet()) { r -> if (r != null) vm.setAudio { it.copy(music = r) } } },
            onVolume = { v -> vm.setAudio { it.copy(musicVolume = v) } },
            onClear = { vm.setAudio { it.copy(music = null) } }
        )
        if (a.music != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Lower the music when I speak")
                    Text("Keeps your voice clear.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                }
                Switch(a.duck, { on -> vm.setAudio { it.copy(duck = on) } })
            }
            Text("The music starts at the beginning and repeats if it is shorter than the video. It fades out at the end.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
    }
    GlassCard {
        Text("Sound on every…", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("A different sound on every transition")
                Text("The app picks one for each transition. Switch off to use the same sound every time.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            Switch(a.randomTransitionSound, { on -> vm.setAudio { it.copy(randomTransitionSound = on, transitionSound = if (on) null else it.transitionSound) } })
        }
        if (a.randomTransitionSound) {
            OutlinedButton(onClick = { vm.setSettings { it.copy(seed = it.seed + 1) } }) { Text("🎲 Pick different sounds") }
            var poolOpen by remember { mutableStateOf(false) }
            val ctxP = LocalContext.current
            OutlinedButton(onClick = { poolOpen = true }) {
                Text(if (p.settings.soundPool.isEmpty()) "Choose which sounds to use (gentle ones now)" else "Choose which sounds to use (${p.settings.soundPool.size} chosen)")
            }
            if (poolOpen) PoolDialog(
                "Transition sounds for all scenes",
                com.loloapps.flowedit.render.BuiltinSounds.list.filter { it.kind == SoundKind.TRANSITION }.map { Triple(it.id, it.label, it.group) },
                p.settings.soundPool,
                onPlay = { id -> SoundPreview.play(ctxP, SoundRef.PREFIX + id) },
                onSave = { set -> SoundPreview.stop(); vm.setSettings { it.copy(soundPool = set) }; poolOpen = false },
                onClose = { SoundPreview.stop(); poolOpen = false }
            )
            LabeledSlider("Transition volume", "${(a.transitionVolume * 100).toInt()}%", a.transitionVolume, 0.05f..1f) { v -> vm.setAudio { it.copy(transitionVolume = v) } }
        } else SoundRow(
            "Transition", a.transitionSound, a.transitionVolume,
            onChoose = { pick = SoundPick("Transition sound", true, setOf(SoundKind.TRANSITION)) { r -> vm.setAudio { it.copy(transitionSound = r) } } },
            onVolume = { v -> vm.setAudio { it.copy(transitionVolume = v) } },
            onClear = { vm.setAudio { it.copy(transitionSound = null) } }
        )
        SoundRow(
            "Pop", a.popSound, a.popVolume,
            onChoose = { pick = SoundPick("Pop sound", true, setOf(SoundKind.POP)) { r -> vm.setAudio { it.copy(popSound = r) } } },
            onVolume = { v -> vm.setAudio { it.copy(popVolume = v) } },
            onClear = { vm.setAudio { it.copy(popSound = null) } }
        )
        Text("Cuts make no sound. A pop sound plays the moment each pop appears.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** Sounds on this one scene. */
@Composable
fun SceneSoundsPanel(p: Project, index: Int, onAdd: (SoundRef) -> Unit, onEdit: (SoundCue) -> Unit, onRemove: (SoundCue) -> Unit, onCopy: (() -> Unit)? = null) {
    val list = p.sceneSounds[index] ?: emptyList()
    var pick by remember { mutableStateOf<SoundPick?>(null) }
    SoundPickHost(pick) { pick = null }
    val ctx = LocalContext.current
    GlassCard {
        Text("Sounds on scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
        if (list.isEmpty()) Text("No sound yet.", color = Palette.Muted)
        list.forEach { c ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { onEdit(c) }) {
                    Text(c.sound.name, maxLines = 1)
                    Text(
                        String.format(Locale.US, "at %.1f s · volume %d%%", c.atSec, (c.volume * 100).toInt()),
                        style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                    )
                }
                TextButton(onClick = { SoundPreview.play(ctx, c.sound.source) }) { Text("▶") }
                TextButton(onClick = { onRemove(c) }) { Text("✕") }
            }
        }
        OutlinedButton(onClick = { pick = SoundPick("Add a sound", false, setOf(SoundKind.SCENE, SoundKind.POP)) { r -> if (r != null) onAdd(r) } }) { Text("＋ Add a sound") }
        if (onCopy != null) OutlinedButton(onClick = onCopy, enabled = list.isNotEmpty()) { Text("Copy to other scenes…") }
    }
}

@Composable
fun SoundCueDialog(scene: Scene, initial: SoundCue, onSave: (SoundCue) -> Unit, onClose: () -> Unit, onVolumeForOthers: ((Float, Boolean) -> Unit)? = null) {
    var c by remember { mutableStateOf(initial) }
    var askVol by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val len = (scene.durationMs / 1000f).coerceAtLeast(0.5f)
    AlertDialog(
        onDismissRequest = { SoundPreview.stop(); onClose() },
        title = { Text(c.sound.name, maxLines = 1) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledSlider("Plays at", String.format(Locale.US, "%.1f s", c.atSec), c.atSec.coerceIn(0f, len), 0f..len) { v ->
                    c = c.copy(atSec = Math.round(v * 10f) / 10f)
                }
                LabeledSlider("Volume", "${(c.volume * 100).toInt()}%", c.volume, 0.05f..1f) { v -> c = c.copy(volume = v) }
                LabeledSlider("Fade in", if (c.fadeIn < 0.05f) "off" else String.format(Locale.US, "%.1f s", c.fadeIn), c.fadeIn, 0f..3f) { v -> c = c.copy(fadeIn = Math.round(v * 10f) / 10f) }
                LabeledSlider("Fade out", if (c.fadeOut < 0.05f) "off" else String.format(Locale.US, "%.1f s", c.fadeOut), c.fadeOut, 0f..3f) { v -> c = c.copy(fadeOut = Math.round(v * 10f) / 10f) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Fill the whole scene", Modifier.weight(1f))
                    Switch(checked = c.loop, onCheckedChange = { v -> c = c.copy(loop = v) })
                }
                if (!c.loop) {
                    val room = (len - c.atSec).coerceAtLeast(0.5f)
                    val shown = if (c.durSec <= 0f) room else minOf(c.durSec, room)
                    LabeledSlider("Length", String.format(Locale.US, "%.1f s", shown), shown.coerceIn(0.3f, room), 0.3f..maxOf(room, 0.4f)) { v -> c = c.copy(durSec = Math.round(v * 10f) / 10f) }
                } else Text("It plays from its start until the end of the scene, and repeats if it is short.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                Text("Fades are heard in the finished video, not in the live preview.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                OutlinedButton(onClick = { SoundPreview.play(ctx, c.sound.source) }) { Text("▶ Hear it") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                SoundPreview.stop()
                if (onVolumeForOthers != null && kotlin.math.abs(c.volume - initial.volume) > 0.004f) askVol = true
                else onSave(if (!c.loop && c.durSec > 0f) c.copy(durSec = minOf(c.durSec, (len - c.atSec).coerceAtLeast(0.5f))) else c)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { SoundPreview.stop(); onClose() }) { Text("Cancel") } }
    )
    if (askVol && onVolumeForOthers != null) {
        val done = if (!c.loop && c.durSec > 0f) c.copy(durSec = minOf(c.durSec, (len - c.atSec).coerceAtLeast(0.5f))) else c
        AlertDialog(
            onDismissRequest = { askVol = false },
            title = { Text("Use this volume for the other sounds too?") },
            text = { Text("You set the volume to ${(c.volume * 100).toInt()}%. Do you want the same volume on the sounds in the other scenes?") },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { onSave(done); onVolumeForOthers(c.volume, false) }) { Text("All sounds in all scenes") }
                    TextButton(onClick = { onSave(done); onVolumeForOthers(c.volume, true) }) { Text("Only sounds named “${c.sound.name}”") }
                    TextButton(onClick = { onSave(done) }) { Text("No, only this one") }
                }
            },
            dismissButton = { TextButton(onClick = { askVol = false }) { Text("Back") } }
        )
    }
}

/** Subtitles burned into the picture. */
@Composable
fun CaptionsPanel(vm: FlowViewModel, p: Project) {
    val c = p.captions
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Captions", style = MaterialTheme.typography.titleMedium)
                Text("Show the subtitle words on the video.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            Switch(c.on, { on -> vm.setCaptions { it.copy(on = on) } })
        }
        if (c.on) {
            Text(
                "Tap a caption on the picture (or the Captions button in the bar) to style it: move it, colours, outline, shadow, box and the spoken word.",
                style = MaterialTheme.typography.bodySmall, color = Palette.Muted
            )
        }
        if (p.cues.isEmpty()) Text("Captions come from your subtitle file. Add it in the Story tab.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** A small picture (your channel logo) in one corner. */
@Composable
fun LogoPanel(vm: FlowViewModel, p: Project) {
    val l = p.logo
    val ctx = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            keepAccess(ctx, uri)
            vm.setLogo { it.copy(uri = uri.toString(), name = displayName(ctx, uri)) }
        }
    }
    GlassCard {
        Text("Watermark and logo", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("“FlowEdit” watermark")
                Text("A small mark in the corner of your video.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            Switch(p.settings.watermark, { on -> vm.setSettings { it.copy(watermark = on) } })
        }
        if (p.settings.watermark) {
            ChoiceRow(listOf(-1, 0, 1, 2, 3), p.settings.watermarkCorner, { listOf("Automatic", "Top left", "Top right", "Bottom left", "Bottom right")[it + 1] }) { c -> vm.setSettings { it.copy(watermarkCorner = c) } }
        }
        Text("Your own logo", style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(l.name ?: "No logo chosen", Modifier.weight(1f), color = Palette.Muted, maxLines = 1)
            OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text(if (l.uri == null) "Choose" else "Change") }
            if (l.uri != null) TextButton(onClick = { vm.setLogo { it.copy(uri = null, name = null) } }) { Text("✕") }
        }
        if (l.uri != null) {
            ChoiceRow(listOf(0, 1, 2, 3), l.corner, { listOf("Top left", "Top right", "Bottom left", "Bottom right")[it] }) { c -> vm.setLogo { it.copy(corner = c) } }
            LabeledSlider("Size", "${(l.size * 100).toInt()}%", l.size, 0.05f..0.35f) { v -> vm.setLogo { it.copy(size = v) } }
            LabeledSlider("Strength", "${(l.opacity * 100).toInt()}%", l.opacity, 0.2f..1f) { v -> vm.setLogo { it.copy(opacity = v) } }
            Text("A PNG with a see-through background looks best.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
    }
}

@Composable
fun SharpenPanel(vm: FlowViewModel, p: Project) {
    val s = p.settings.sharpen
    GlassCard {
        Text("Sharpen", style = MaterialTheme.typography.titleMedium)
        LabeledSlider("Crispness", if (s <= 0f) "Off" else "${(s * 100).toInt()}%", s, 0f..1f) { v ->
            vm.setSettings { it.copy(sharpen = if (v < 0.05f) 0f else v) }
        }
        Text("Makes soft pictures look crisper in the finished video. You will not see it in the live preview, so try it on a test render.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}
