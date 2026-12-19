package com.loloapps.flowedit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.loloapps.flowedit.Effect
import com.loloapps.flowedit.MaskShape
import com.loloapps.flowedit.MaskSpec
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.PopAnim
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.Scene
import com.loloapps.flowedit.StickerArt
import java.util.Locale

/** The ready-made stickers: icon and name, in the order of Pop.shape. */
/** Name for a sticker in lists: ready shape, animated sticker or emoji. */
fun stickerLabel(p: Pop): String =
    StickerArt.nameOf(p) ?: StickerChoices.getOrNull(p.shape)?.let { it.first + " " + it.second } ?: "➜ Arrow"

val StickerChoices = listOf("➜" to "Arrow", "●" to "Circle", "■" to "Square", "★" to "Star", "♥" to "Heart", "💬" to "Bubble", "✕" to "Cross", "✓" to "Tick", "◯" to "Ring")

/** The list of text, overlay pictures or stickers on one scene ([kinds] picks which of the three this panel shows). */
@Composable
fun PopsPanel(
    p: Project, index: Int,
    onAdd: (PopKind) -> Unit, onEdit: (Pop) -> Unit, onRemove: (Pop) -> Unit, onCopy: () -> Unit, onList: (() -> Unit)? = null,
    onSticker: ((Int) -> Unit)? = null, onDraw: (() -> Unit)? = null,
    kinds: Set<PopKind> = setOf(PopKind.TEXT, PopKind.PICTURE, PopKind.ARROW)
) {
    val all = p.scenePops[index] ?: emptyList()
    val list = all.filter { it.kind in kinds }
    val what = when {
        kinds == setOf(PopKind.TEXT) -> "Text"
        kinds == setOf(PopKind.PICTURE) -> "Overlays"
        kinds == setOf(PopKind.ARROW) -> "Stickers"
        else -> "Text, overlays and stickers"
    }
    val hint = when {
        kinds == setOf(PopKind.TEXT) -> "Words that appear on the scene."
        kinds == setOf(PopKind.PICTURE) -> "A picture that appears on top of the scene."
        kinds == setOf(PopKind.ARROW) -> "Arrows that point at something on the scene."
        else -> "Words, pictures or arrows that appear on the scene."
    }
    GlassCard {
        Text("$what on scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        list.forEach { pop ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val name = when (pop.kind) {
                    PopKind.TEXT -> "🅰 " + pop.text.take(22)
                    PopKind.PICTURE -> "🖼 " + (pop.imageName ?: "picture")
                    PopKind.ARROW -> if (pop.path.isNotEmpty()) "✏ Drawing" else stickerLabel(pop)
                }
                Text(name + "  @ " + String.format(Locale.US, "%.1f s", pop.startSec), Modifier.weight(1f), maxLines = 1)
                TextButton(onClick = { onEdit(pop) }) { Text("Edit") }
                TextButton(onClick = { onRemove(pop) }) { Text("Remove") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (PopKind.TEXT in kinds) OutlinedButton(onClick = { onAdd(PopKind.TEXT) }) { Text("+ Text") }
            if (PopKind.PICTURE in kinds) OutlinedButton(onClick = { onAdd(PopKind.PICTURE) }) { Text("+ Overlay picture") }
            if (PopKind.ARROW in kinds && onSticker == null) OutlinedButton(onClick = { onAdd(PopKind.ARROW) }) { Text("+ Arrow") }
        }
        if (PopKind.ARROW in kinds && onSticker != null) {
            var tab by remember { mutableStateOf(0) }
            ChoiceRow(listOf(0, 1), tab, { if (it == 0) "Animated" else "Still" }) { tab = it }
            if (tab == 0) {
                Text("They move by themselves. After adding one, open it to change how it moves.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerArt.animated.forEach { d -> OutlinedButton(onClick = { onSticker(d.id) }) { Text(d.icon + " " + d.name) } }
                }
            } else {
                Text("Shapes and emoji that stay still (you can still give them a motion).", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerChoices.forEachIndexed { i, ch -> OutlinedButton(onClick = { onSticker(i) }) { Text(ch.first + " " + ch.second) } }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerArt.emojis.forEachIndexed { i, e -> OutlinedButton(onClick = { onSticker(100 + i) }) { Text(e) } }
                }
            }
            if (onDraw != null) OutlinedButton(onClick = onDraw) { Text("✏ Draw with your finger") }
        }
        if (onList != null) OutlinedButton(onClick = onList) { Text("📋 Text list (all scenes)") }
        OutlinedButton(onClick = onCopy, enabled = all.isNotEmpty() || (p.sceneEffects[index]?.isNotEmpty() == true)) {
            Text("Copy to other scenes…")
        }
    }
}

/** Full-screen editor for one pop, with a live preview pinned on top. */
@Composable
fun PopDialog(
    scene: Scene, initial: Pop, sceneEffects: List<Effect>, otherPops: List<Pop>,
    onSave: (Pop) -> Unit, onClose: () -> Unit,
    vm: com.loloapps.flowedit.FlowViewModel? = null, project: Project? = null, defaultSound: com.loloapps.flowedit.SoundRef? = null
) {
    var pop by remember { mutableStateOf(initial) }
    // while you edit, the pop just stays on the screen; press Play to see how it comes in and goes out
    var playing by remember { mutableStateOf(false) }
    var placeEnd by remember { mutableStateOf(false) }
    val clock by produceState(0f) { while (true) androidx.compose.runtime.withFrameNanos { value = it / 1_000_000_000f } }
    val loop = (pop.startSec + pop.durSec + 0.8f).coerceAtLeast(1.5f)
    val endX = pop.toX
    val endY = pop.toY
    val holdOrPlay = if (playing) pop else pop.copy(
        startSec = 0f, durSec = 1000f, anim = PopAnim.NONE, toX = null, toY = null,
        x = if (placeEnd && endX != null) endX else pop.x,
        y = if (placeEnd && endX != null) (endY ?: pop.y) else pop.y
    )
    val total = (scene.durationMs / 1000f).coerceAtLeast(1f)
    val sizeRange = if (pop.kind == PopKind.TEXT) 0.2f..4f else 0.05f..1f
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text("Cancel") }
                    Text(
                        when (pop.kind) { PopKind.TEXT -> "Text"; PopKind.PICTURE -> "Overlay"; PopKind.ARROW -> "Sticker" },
                        Modifier.weight(1f), style = MaterialTheme.typography.titleMedium
                    )
                    GlossButton(onClick = { onSave(pop) }) { Text("Save") }
                }
                LivePreview(
                    pictureUri = scene.picture?.uri, effects = sceneEffects, pops = otherPops + holdOrPlay, tSec = clock % loop,
                    modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)),
                    onDrag = { dx, dy ->
                        pop = if (placeEnd && pop.toX != null) {
                            pop.copy(toX = ((pop.toX ?: 0.5f) + dx).coerceIn(0f, 1f), toY = ((pop.toY ?: 0.5f) + dy).coerceIn(0f, 1f))
                        } else pop.copy(x = (pop.x + dx).coerceIn(0f, 1f), y = (pop.y + dy).coerceIn(0f, 1f))
                    },
                    onPinch = { z -> pop = pop.copy(size = (pop.size * z).coerceIn(sizeRange.start, sizeRange.endInclusive)) }
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Drag to place it. Pinch to resize. It stays still while you edit.",
                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                    )
                    OutlinedButton(onClick = { playing = !playing }) { Text(if (playing) "■ Stop" else "▶ Play it") }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (vm != null && project != null) NotesToggle(vm, project, 180)
                    GlassCard {
                        if (pop.kind == PopKind.TEXT) {
                            OutlinedTextField(
                                value = pop.text, onValueChange = { pop = pop.copy(text = it.take(200)) },
                                label = { Text("Your text") }, modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (pop.kind != PopKind.PICTURE) {
                            Text("Colour", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                            ColourRow(pop.colour, allowOwn = false) { c -> pop = pop.copy(colour = c) }
                        }
                        LabeledSlider("Size", String.format(Locale.US, "%.2f", pop.size), pop.size.coerceIn(sizeRange.start, sizeRange.endInclusive), sizeRange) {
                            pop = pop.copy(size = it)
                        }
                        LabeledSlider("Opacity (see-through)", "${(pop.opacity * 100).toInt()}%", pop.opacity.coerceIn(0.05f, 1f), 0.05f..1f) { pop = pop.copy(opacity = it) }
                        LabeledSlider("Turn", "${pop.angle.toInt()}°", pop.angle, -180f..180f) { pop = pop.copy(angle = (it / 5).toInt() * 5f) }
                    }
                    if (pop.kind == PopKind.TEXT) GlassCard { PopStyleControls(pop) { pop = it } }
                    GlassCard { PopSoundRow(pop, defaultSound) { pop = it } }
                    if (pop.kind == PopKind.PICTURE) {
                        GlassCard {
                            Text("Shape", style = MaterialTheme.typography.titleSmall)
                            ChoiceRow(listOf<MaskShape?>(null) + MaskShape.values().toList(), pop.mask?.shape, { it?.label ?: "None" }) { s ->
                                pop = pop.copy(mask = if (s == null) null else (pop.mask ?: MaskSpec()).copy(shape = s))
                            }
                            pop.mask?.let { m -> MaskControls(m, false) { pop = pop.copy(mask = it) } }
                        }
                    }
                    GlassCard {
                        Text("When", style = MaterialTheme.typography.titleSmall)
                        LabeledSlider("Appears at", String.format(Locale.US, "%.1f s", pop.startSec), pop.startSec.coerceIn(0f, total), 0f..total) {
                            pop = pop.copy(startSec = (it * 10).toInt() / 10f)
                        }
                        LabeledSlider("Stays for", String.format(Locale.US, "%.1f s", pop.durSec), pop.durSec.coerceIn(0.3f, 10f), 0.3f..10f) {
                            pop = pop.copy(durSec = (it * 10).toInt() / 10f)
                        }
                        Text("How it comes in", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        ChoiceRow(PopAnim.values().toList(), pop.anim, { it.label }) { a -> pop = pop.copy(anim = a) }
                        if (pop.kind == PopKind.ARROW && pop.path.isEmpty()) {
                            Text("How it moves while it stays", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                            ChoiceRow(StickerArt.motions.indices.toList(), pop.live, { StickerArt.motions[it] }) { m -> pop = pop.copy(live = m) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Glide to another spot", Modifier.weight(1f))
                            Switch(checked = pop.toX != null, onCheckedChange = { on ->
                                pop = if (on) pop.copy(toX = (pop.x + 0.2f).coerceIn(0f, 1f), toY = pop.y) else pop.copy(toX = null, toY = null)
                                placeEnd = on
                            })
                        }
                        if (pop.toX != null) {
                            Text("What does dragging move?", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                            ChoiceRow(listOf(false, true), placeEnd, { if (it) "Where it ends" else "Where it starts" }) { placeEnd = it }
                        }
                    }
                }
            }
        }
    }
}
