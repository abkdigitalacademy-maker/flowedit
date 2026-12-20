package com.loloapps.flowedit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.Effect
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.PopFont
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.Scene
import com.loloapps.flowedit.SoundRef
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * The quick editing strip that replaces the timeline while a pop or an effect is chosen on the preview.
 * Everything here changes the thing at once; "More…" opens the full editor for the rare settings.
 */
@Composable
fun SelectionBar(
    vm: FlowViewModel, sceneIndex: Int, scene: Scene, pop: Pop?, effect: Effect?, editTick: Int, defaultSound: SoundRef?, nowSec: Float,
    onDone: () -> Unit, onMore: () -> Unit, onCopyScenes: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showHeader) Row(verticalAlignment = Alignment.CenterVertically) {
            val title = when {
                pop != null -> when (pop.kind) { PopKind.TEXT -> "Text"; PopKind.PICTURE -> "Overlay"; PopKind.ARROW -> "Sticker" }
                effect != null -> "Effect: " + com.loloapps.flowedit.EffectCatalog.title(effect)
                else -> ""
            }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Palette.Cyan)
            TextButton(onClick = onCopyScenes) { Text("Copy to scenes…") }
            TextButton(onClick = onMore) { Text("More…") }
            TextButton(onClick = onDone) { Text("Done") }
        }
        // pause the video where the voice says it, then press one of these
        val now = (nowSec.coerceAtLeast(0f) * 10f).toInt() / 10f
        val start = pop?.startSec ?: effect?.startSec ?: 0f
        val dur = pop?.durSec ?: effect?.durSec ?: 0f
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                if (pop != null) vm.updatePop(sceneIndex, pop.id) { x -> x.copy(startSec = now) }
                else if (effect != null) vm.updateEffect(sceneIndex, effect.id) { x -> x.copy(startSec = now) }
            }) { Text("▶| Starts here") }
            OutlinedButton(onClick = {
                val len = (now - start).coerceAtLeast(0.3f)
                if (pop != null) vm.updatePop(sceneIndex, pop.id) { x -> x.copy(durSec = len) }
                else if (effect != null) vm.updateEffect(sceneIndex, effect.id) { x -> x.copy(durSec = len) }
            }) { Text("|■ Ends here") }
            Text(
                String.format(Locale.US, "now %.1f s  ·  shows %.1f to %s", now, start, if (dur <= 0f) "end of scene" else String.format(Locale.US, "%.1f s", start + dur)),
                style = MaterialTheme.typography.labelSmall, color = Palette.Muted
            )
        }
        if (pop != null) PopBar(vm, sceneIndex, scene, pop, editTick, defaultSound)
        else if (effect != null) EffectBar(vm, sceneIndex, effect)
    }
}

@Composable
private fun PopBar(vm: FlowViewModel, idx: Int, scene: Scene, pop: Pop, editTick: Int, defaultSound: SoundRef?) {
    val total = (scene.durationMs / 1000f).coerceAtLeast(1f)
    val sizeRange = if (pop.kind == PopKind.TEXT) 0.2f..4f else 0.05f..1f
    if (pop.kind == PopKind.TEXT) {
        var t by remember(pop.id) { mutableStateOf(pop.text) }
        val focus = remember { FocusRequester() }
        LaunchedEffect(editTick) {
            if (editTick > 0) {
                delay(120)
                try { focus.requestFocus() } catch (e: Exception) { }
            }
        }
        OutlinedTextField(
            value = t,
            onValueChange = { v ->
                val clean = v.take(200)
                t = clean
                vm.updatePop(idx, pop.id, "poptext") { x -> x.copy(text = clean) }
            },
            label = { Text("Your text") }, modifier = Modifier.fillMaxWidth().focusRequester(focus)
        )
        Text("Text style", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        ChoiceRow(PopFont.values().toList(), pop.font, { it.label }) { f -> vm.updatePop(idx, pop.id) { x -> x.copy(font = f) } }
    }
    if (pop.kind != PopKind.PICTURE) {
        Text("Colour", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        ColourRow(pop.colour, allowOwn = false) { c -> vm.updatePop(idx, pop.id) { x -> x.copy(colour = c) } }
    }
    LabeledSlider("Size", String.format(Locale.US, "%.2f", pop.size), pop.size.coerceIn(sizeRange.start, sizeRange.endInclusive), sizeRange) { v ->
        vm.updatePop(idx, pop.id, "popsize") { x -> x.copy(size = v) }
    }
    LabeledSlider("Opacity", "${(pop.opacity * 100).toInt()}%", pop.opacity.coerceIn(0.1f, 1f), 0.1f..1f) { v ->
        vm.updatePop(idx, pop.id, "popopa") { x -> x.copy(opacity = v) }
    }
    LabeledSlider("Appears at", String.format(Locale.US, "%.1f s", pop.startSec), pop.startSec.coerceIn(0f, total), 0f..total) { v ->
        vm.updatePop(idx, pop.id, "popstart") { x -> x.copy(startSec = (v * 10).toInt() / 10f) }
    }
    LabeledSlider("Stays for", String.format(Locale.US, "%.1f s", pop.durSec), pop.durSec.coerceIn(0.3f, 10f), 0.3f..10f) { v ->
        vm.updatePop(idx, pop.id, "popdur") { x -> x.copy(durSec = (v * 10).toInt() / 10f) }
    }
    PopSoundRow(pop, defaultSound) { changed -> vm.updatePop(idx, pop.id) { _ -> changed } }
}

@Composable
private fun EffectBar(vm: FlowViewModel, idx: Int, e: Effect) {
    StyleRows(
        e,
        { st -> vm.updateEffect(idx, e.id) { x -> x.copy(style = st) } },
        { v -> vm.updateEffect(idx, e.id, "eflean") { x -> x.copy(lean = v) } }
    )
    LabeledSlider("Strength", "${(e.intensity * 100).toInt()}%", e.intensity, 0.05f..1f) { v ->
        vm.updateEffect(idx, e.id, "efstr") { x -> x.copy(intensity = v) }
    }
    LabeledSlider("Speed", "${(e.speed * 100).toInt()}%", e.speed, 0f..1f) { v ->
        vm.updateEffect(idx, e.id, "efspd") { x -> x.copy(speed = v) }
    }
    Text("Colour", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    ColourRow(e.colour, allowOwn = true) { c -> vm.updateEffect(idx, e.id) { x -> x.copy(colour = c) } }
    if (e.brush.isNotEmpty()) {
        OutlinedButton(onClick = { vm.updateEffect(idx, e.id) { x -> x.copy(brush = emptyList()) } }) { Text("Remove the drawn line (use the box again)") }
    }
    EffectSoundRow(e) { changed -> vm.updateEffect(idx, e.id) { _ -> changed } }
}
