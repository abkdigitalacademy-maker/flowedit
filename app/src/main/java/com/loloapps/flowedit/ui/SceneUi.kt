package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.MaskShape
import com.loloapps.flowedit.MaskSpec
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.ProjectMode
import com.loloapps.flowedit.SceneLook
import java.util.Locale

/** Normal mode: how long this picture stays, and moving, copying and removing scenes. */
/** Speed, reverse and start point of a video clip used as a scene. */
@Composable
fun ClipPanel(vm: FlowViewModel, p: Project, index: Int) {
    val pic = p.pictures.getOrNull(index) ?: return
    if (!pic.video || pic.clipMs <= 0L) {
        GlassCard { Text("This scene is a still picture. Pick a video clip for the scene to use these tools.", style = MaterialTheme.typography.bodyMedium) }
        return
    }
    val played = com.loloapps.flowedit.VideoFrames.playedMs(pic)
    GlassCard {
        Text("Video clip", style = MaterialTheme.typography.titleMedium)
        Text(
            "Clip is ${String.format(Locale.US, "%.1f", pic.clipMs / 1000f)} s long. At this setting it plays for ${String.format(Locale.US, "%.1f", played / 1000f)} s; the scene lasts ${String.format(Locale.US, "%.1f", pic.durationMs / 1000f)} s. " +
                if (pic.durationMs > played) "After the clip ends, the last picture stays on screen." else "The scene is shorter than the clip, so the end is cut off.",
            style = MaterialTheme.typography.bodySmall, color = Palette.Muted
        )
        LabeledSlider("Speed", String.format(Locale.US, "%.2f×", pic.speed), pic.speed.coerceIn(0.25f, 4f), 0.25f..4f) {
            vm.setClip(index) { c -> c.copy(speed = Math.round(it * 20f) / 20f) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Play backwards", Modifier.weight(1f))
            androidx.compose.material3.Switch(checked = pic.reverse, onCheckedChange = { on -> vm.setClip(index) { c -> c.copy(reverse = on) } })
        }
        val maxStart = (pic.clipMs - 300L).coerceAtLeast(0L) / 1000f
        if (maxStart > 0.1f) {
            LabeledSlider("Start at", String.format(Locale.US, "%.1f s", pic.startMs / 1000f), (pic.startMs / 1000f).coerceIn(0f, maxStart), 0f..maxStart) {
                vm.setClip(index) { c -> c.copy(startMs = Math.round(it * 10f) * 100L) }
            }
        }
        if (p.mode == ProjectMode.NORMAL) {
            OutlinedButton(onClick = { vm.setDuration(index, played) }) { Text("Make the scene as long as the clip") }
        }
        OutlinedButton(onClick = { vm.setClip(index) { c -> c.copy(speed = 1f, reverse = false, startMs = 0L) } }) { Text("Reset clip") }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Keep this clip's own sound", Modifier.weight(1f))
            androidx.compose.material3.Switch(checked = !pic.mute, onCheckedChange = { on -> vm.setClip(index) { c -> c.copy(mute = !on) } })
        }
        Text("It gets softer while your voice-over speaks. It only plays at normal speed, going forwards. The Export page has a switch for all clips.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

@Composable
fun SceneLengthPanel(vm: FlowViewModel, p: Project, index: Int, onConfirm: (String, () -> Unit) -> Unit) {
    val pic = p.pictures.getOrNull(index) ?: return
    val seconds = pic.durationMs / 1000f
    val pickPictures = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.addPictures(it) }
    GlassCard {
        Text("Length of scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
        LabeledSlider("Stays for", String.format(Locale.US, "%.1f s", seconds), seconds.coerceIn(0.5f, 20f), 0.5f..20f) {
            vm.setDuration(index, Math.round(it * 10f) * 100L)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { vm.setDuration(index, pic.durationMs - 500L) }) { Text("− 0.5 s") }
            OutlinedButton(onClick = { vm.setDuration(index, pic.durationMs + 500L) }) { Text("+ 0.5 s") }
            OutlinedButton(onClick = { vm.setDuration(index, pic.durationMs + 5000L) }) { Text("+ 5 s") }
        }
        Text("This scene", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { vm.moveScene(index, -1) }, enabled = index > 0) { Text("◀ Earlier") }
            OutlinedButton(onClick = { vm.moveScene(index, 1) }, enabled = index < p.pictures.lastIndex) { Text("Later ▶") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { vm.splitScene(index) }, enabled = pic.durationMs >= 800L) { Text("✂ Split here") }
            OutlinedButton(onClick = { vm.duplicateScene(index) }) { Text("⧉ Copy scene") }
            OutlinedButton(onClick = {
                onConfirm("Remove scene ${index + 1} (${pic.name}) from the video? Your picture file is not deleted. You can Undo.") { vm.deleteScene(index) }
            }) { Text("🗑 Remove") }
        }
    }
    GlassCard {
        Text("All scenes", style = MaterialTheme.typography.titleMedium)
        var all by remember { mutableFloatStateOf(3f) }
        LabeledSlider("Every scene stays for", String.format(Locale.US, "%.1f s", all), all, 0.5f..20f) { all = Math.round(it * 10f) / 10f }
        OutlinedButton(onClick = {
            onConfirm("Make every scene ${String.format(Locale.US, "%.1f", all)} seconds long? This replaces the length of all ${p.pictures.size} scenes (you can Undo).") { vm.setAllDurations((all * 1000f).toLong()) }
        }) { Text("Apply to all scenes") }
        if (p.voiceMs > 0L) {
            OutlinedButton(onClick = {
                onConfirm("Share the voice-over (${com.loloapps.flowedit.clock(p.voiceMs)}) equally between all ${p.pictures.size} scenes? This replaces their lengths (you can Undo).") { vm.fitToVoice() }
            }) { Text("Fit to the voice-over") }
        }
        Text("Total video length: ${com.loloapps.flowedit.clock(p.totalMs)}", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        OutlinedButton(onClick = { pickPictures.launch(arrayOf("image/*", "video/*")) }) { Text("＋ Add more pictures at the end") }
    }
}

/** Flip, turn, see-through and colour changes for one scene picture. */
@Composable
fun LookPanel(vm: FlowViewModel, p: Project, index: Int, onConfirm: (String, () -> Unit) -> Unit = { _, a -> a() }) {
    val look = p.sceneLooks[index] ?: SceneLook()
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Adjust scene ${index + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { vm.setLook(index, SceneLook()) }, enabled = !look.isDefault) { Text("Reset") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Flip left ↔ right", Modifier.weight(1f))
            Switch(look.flipH, { vm.setLook(index, look.copy(flipH = it)) })
        }
        LabeledSlider("Turn", "${look.rotate.toInt()}°", look.rotate, -180f..180f) { vm.setLook(index, look.copy(rotate = Math.round(it).toFloat())) }
        LabeledSlider("Strength (see-through)", "${(look.opacity * 100).toInt()}%", look.opacity, 0.1f..1f) { vm.setLook(index, look.copy(opacity = it)) }
        LabeledSlider("Brightness", "${(look.brightness * 100).toInt()}", look.brightness, -0.5f..0.5f) { vm.setLook(index, look.copy(brightness = it)) }
        LabeledSlider("Contrast", "${(look.contrast * 100).toInt()}%", look.contrast, 0.5f..1.5f) { vm.setLook(index, look.copy(contrast = it)) }
        LabeledSlider("Colour", "${(look.saturation * 100).toInt()}%", look.saturation, 0f..2f) { vm.setLook(index, look.copy(saturation = it)) }
        androidx.compose.material3.OutlinedButton(onClick = {
            onConfirm("Give every scene the same Adjust settings as scene ${index + 1}? This replaces what other scenes have now (you can Undo).") { vm.applyLookToAll(index) }
        }) { Text("Apply to all scenes") }
        Text("A turned picture shows black corners. Raise the Zoom or use a mask to hide them.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** A shape that hides the rest of the scene picture. */
@Composable
fun MaskPanel(vm: FlowViewModel, p: Project, index: Int) {
    val mask = p.sceneMasks[index]
    GlassCard {
        Text("Mask on scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(listOf<MaskShape?>(null) + MaskShape.values().toList(), mask?.shape, { it?.label ?: "None" }) { s ->
            vm.setMask(index, if (s == null) null else (mask ?: MaskSpec()).copy(shape = s))
        }
        if (mask != null) MaskControls(mask, true) { vm.setMask(index, it) }
        else Text("Pick a shape. Only the inside of the shape shows; the rest of the picture is hidden.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** Size, softness, invert and (for scene masks) position of a mask. */
@Composable
fun MaskControls(mask: MaskSpec, withPosition: Boolean, onChange: (MaskSpec) -> Unit) {
    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LabeledSlider("Size", "${(mask.size * 100).toInt()}%", mask.size, 0.1f..1.5f) { onChange(mask.copy(size = it)) }
        LabeledSlider("Soft edge", "${(mask.feather * 100).toInt()}%", mask.feather, 0f..1f) { onChange(mask.copy(feather = it)) }
        if (withPosition) {
            LabeledSlider("Left ↔ right", "${(mask.x * 100).toInt()}%", mask.x, 0f..1f) { onChange(mask.copy(x = it)) }
            LabeledSlider("Up ↕ down", "${(mask.y * 100).toInt()}%", mask.y, 0f..1f) { onChange(mask.copy(y = it)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hide the inside instead", Modifier.weight(1f))
            Switch(mask.invert, { onChange(mask.copy(invert = it)) })
        }
    }
}
