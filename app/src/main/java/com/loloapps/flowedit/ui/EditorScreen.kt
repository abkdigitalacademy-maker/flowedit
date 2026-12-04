package com.loloapps.flowedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.loloapps.flowedit.Effect
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.keepAccess
import com.loloapps.flowedit.SoundCue
import com.loloapps.flowedit.SceneLook
import com.loloapps.flowedit.ProjectMode
import com.loloapps.flowedit.SoundRef
import com.loloapps.flowedit.autoPops
import com.loloapps.flowedit.displayName
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.clock
import com.loloapps.flowedit.sceneIndexAt
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun EditorScreen(vm: FlowViewModel, modifier: Modifier = Modifier) {
    val p by vm.project.collectAsState()
    val pos by vm.posMs.collectAsState()
    val playing by vm.playing.collectAsState()
    val scenes = p.scenes

    if (scenes.isEmpty()) {
        Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nothing to edit yet", style = MaterialTheme.typography.titleMedium)
            Text(if (p.mode == ProjectMode.NORMAL) "Add your pictures in the Story tab. Each picture becomes a scene." else "Add your pictures and the subtitle file in the Story tab. Your scenes appear here.", color = Palette.Muted)
        }
        return
    }

    val current = sceneIndexAt(scenes, pos)
    var selected by remember { mutableIntStateOf(current) }
    LaunchedEffect(current) { selected = current }
    val shown = selected.coerceIn(0, scenes.lastIndex)
    val scene = scenes[shown]

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var askJump by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }
    var tool by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var effectDraft by remember { mutableStateOf<Effect?>(null) }
    var popDraft by remember { mutableStateOf<Pop?>(null) }
    var copyOpen by remember { mutableStateOf(false) }
    var cueDraft by remember { mutableStateOf<SoundCue?>(null) }
    val ctx = LocalContext.current
    val pickPopPicture = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            keepAccess(ctx, uri)
            popDraft = Pop(id = System.nanoTime(), kind = PopKind.PICTURE, imageUri = uri.toString(), imageName = displayName(ctx, uri), size = 0.35f)
        }
    }
    val sceneEffects = p.sceneEffects[shown] ?: emptyList()
    val scenePops = p.scenePops[shown] ?: emptyList()
    val sceneSounds = p.sceneSounds[shown] ?: emptyList()
    LaunchedEffect(shown) {
        val first = listState.firstVisibleItemIndex
        val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
        if (shown < first || shown > last) listState.animateScrollToItem(shown)
    }

    Column(modifier.fillMaxSize()) {
        // ---- preview
        Box(
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth()
                .aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black)
        ) {
            LivePreview(
                pictureUri = scene.picture?.uri,
                effects = p.sceneEffects[shown] ?: emptyList(),
                pops = (p.scenePops[shown] ?: emptyList()) + p.autoPops(scene),
                tSec = ((pos - scene.startMs) / 1000f).coerceAtLeast(0f),
                modifier = Modifier.fillMaxSize(),
                look = p.sceneLooks[shown] ?: SceneLook(),
                mask = p.sceneMasks[shown]
            )
            if (scene.picture == null) {
                Text("No picture for scene ${shown + 1}", Modifier.align(Alignment.Center), color = Palette.Muted)
            }
            Text(
                "Scene ${shown + 1} / ${scenes.size}",
                Modifier.align(Alignment.TopStart).padding(8.dp).background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall, color = Color.White
            )
        }

        // ---- play bar
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlossCircle(onClick = { vm.togglePlay() }) { Text(if (playing) "⏸" else "▶") }
            Column(Modifier.weight(1f)) {
                ThinSlider(
                    fraction = if (p.totalMs > 0) pos.toFloat() / p.totalMs else 0f,
                    onChange = { vm.seek((it * p.totalMs).toLong()) }
                )
                Text("${clock(pos)} / ${clock(p.totalMs)}", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
            }
        }

        // ---- scene strip
        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Scenes", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { askJump = true }) { Text("Go to…") }
        }
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(scenes) { i, sc ->
                val on = i == shown
                val shape = RoundedCornerShape(10.dp)
                Box(
                    Modifier.size(72.dp).clip(shape)
                        .border(if (on) 3.dp else 1.dp, if (on) Palette.Cyan else Color(0x55888888), shape)
                        .clickable { selected = i; vm.selectScene(i) }
                ) {
                    PictureView(sc.picture?.uri, Modifier.fillMaxSize(), maxPx = 200)
                    Column(Modifier.align(Alignment.BottomStart).background(Color(0xAA000000)).padding(horizontal = 4.dp)) {
                        Text("${i + 1}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Text(
                            String.format(Locale.US, "%.1fs", sc.durationMs / 1000f),
                            color = Color(0xFFFFE082), style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // ---- tool row: everything stays on this one page
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            if (p.mode == ProjectMode.NORMAL) {
                ToolChip("⏱", "Length", tool == 12) { tool = 12 }
                Box(Modifier.size(width = 1.dp, height = 36.dp).background(Color(0x55888888)))
            }
            ToolChip("🔀", "Transition", tool == 0) { tool = 0 }
            ToolChip("✨", "Effects", tool == 1) { tool = 1 }
            ToolChip("💬", "Pops", tool == 2) { tool = 2 }
            ToolChip("🔊", "Scene sound", tool == 3) { tool = 3 }
            ToolChip("⭐", "Mask", tool == 4) { tool = 4 }
            ToolChip("🎨", "Adjust", tool == 5) { tool = 5 }
            Box(Modifier.size(width = 1.dp, height = 36.dp).background(Color(0x55888888)))
            ToolChip("🎵", "Music & sound", tool == 6) { tool = 6 }
            ToolChip("🅰", "Captions", tool == 7) { tool = 7 }
            ToolChip("🖼", "Watermark", tool == 8) { tool = 8 }
            ToolChip("🎞", "All transitions", tool == 9) { tool = 9 }
            ToolChip("🔍", "Zoom", tool == 10) { tool = 10 }
            ToolChip("🔆", "Sharpen", tool == 11) { tool = 11 }
        }

        // ---- the tool panel (only this part scrolls)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassCard {
                Text(
                    "Scene ${shown + 1}  ·  ${clock(scene.startMs)} – ${clock(scene.endMs)}  ·  " +
                        String.format(Locale.US, "%.1f s", scene.durationMs / 1000f),
                    style = MaterialTheme.typography.titleSmall, color = Palette.Cyan
                )
                if (p.mode == ProjectMode.SRT) Text(scene.text.ifEmpty { "(empty subtitle)" }, style = MaterialTheme.typography.bodyLarge)
                Text(scene.picture?.name ?: "No picture for this scene", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            when (tool) {
                0 -> SceneTransitionPanel(vm, p, shown)
                1 -> EffectsPanel(
                    p, shown,
                    onAdd = { type -> effectDraft = Effect(id = System.nanoTime(), type = type) },
                    onEdit = { effectDraft = it },
                    onRemove = { e -> vm.setSceneEffects(shown, sceneEffects.filter { it.id != e.id }) },
                    onCopy = { copyOpen = true }
                )
                2 -> PopsPanel(
                    p, shown,
                    onAdd = { kind ->
                        when (kind) {
                            PopKind.TEXT -> popDraft = Pop(id = System.nanoTime(), kind = PopKind.TEXT, size = 1f)
                            PopKind.ARROW -> popDraft = Pop(id = System.nanoTime(), kind = PopKind.ARROW, size = 0.25f, colour = 0xFFD42020.toInt())
                            PopKind.PICTURE -> pickPopPicture.launch(arrayOf("image/*"))
                        }
                    },
                    onEdit = { popDraft = it },
                    onRemove = { pop -> vm.setScenePops(shown, scenePops.filter { it.id != pop.id }) },
                    onCopy = { copyOpen = true }
                )
                3 -> SceneSoundsPanel(
                    p, shown,
                    onAdd = { snd -> cueDraft = SoundCue(id = System.nanoTime(), sound = snd) },
                    onEdit = { cueDraft = it },
                    onRemove = { c -> vm.setSceneSounds(shown, sceneSounds.filter { it.id != c.id }) }
                )
                4 -> MaskPanel(vm, p, shown)
                5 -> LookPanel(vm, p, shown)
                6 -> AudioPanel(vm, p)
                7 -> CaptionsPanel(vm, p)
                8 -> LogoPanel(vm, p)
                9 -> AllTransitionsPanel(vm, p) { msg, action -> confirm = msg to action }
                10 -> ZoomPanel(vm, p)
                11 -> SharpenPanel(vm, p)
                else -> SceneLengthPanel(vm, p, shown) { msg, action -> confirm = msg to action }
            }
        }
    }

    effectDraft?.let { draft ->
        androidx.compose.runtime.key(draft.id) {
            EffectDialog(
                scene = scene, initial = draft, otherEffects = sceneEffects.filter { it.id != draft.id },
                onSave = { saved ->
                    val list = if (sceneEffects.any { it.id == saved.id }) sceneEffects.map { if (it.id == saved.id) saved else it } else sceneEffects + saved
                    vm.setSceneEffects(shown, list)
                    effectDraft = null
                },
                onClose = { effectDraft = null }
            )
        }
    }
    popDraft?.let { draft ->
        androidx.compose.runtime.key(draft.id) {
            PopDialog(
                scene = scene, initial = draft, sceneEffects = sceneEffects, otherPops = scenePops.filter { it.id != draft.id } + p.autoPops(scene),
                onSave = { saved ->
                    val list = if (scenePops.any { it.id == saved.id }) scenePops.map { if (it.id == saved.id) saved else it } else scenePops + saved
                    vm.setScenePops(shown, list)
                    popDraft = null
                },
                onClose = { popDraft = null }
            )
        }
    }
    cueDraft?.let { draft ->
        androidx.compose.runtime.key(draft.id) {
            SoundCueDialog(
                scene = scene, initial = draft,
                onSave = { saved ->
                    val list = if (sceneSounds.any { it.id == saved.id }) sceneSounds.map { if (it.id == saved.id) saved else it } else sceneSounds + saved
                    vm.setSceneSounds(shown, list)
                    cueDraft = null
                },
                onClose = { cueDraft = null }
            )
        }
    }
    if (copyOpen) {
        CopyDialog(
            from = shown, count = scenes.size,
            onApply = { first, last, effects, pops ->
                copyOpen = false
                val what = listOfNotNull(if (effects) "effects" else null, if (pops) "pops" else null).joinToString(" and ")
                confirm = ("Copy the $what of scene ${shown + 1} onto scenes ${first + 1} to ${last + 1}? " +
                    "This replaces what those scenes have now (you can Undo).") to { vm.copyScene(shown, first, last, effects, pops) }
            },
            onClose = { copyOpen = false }
        )
    }

    confirm?.let { (msg, action) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Are you sure?") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { confirm = null; action() }) { Text("Yes, do it") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } }
        )
    }

    if (askJump) {
        AlertDialog(
            onDismissRequest = { askJump = false },
            title = { Text("Go to scene") },
            text = {
                OutlinedTextField(
                    value = jumpText, onValueChange = { jumpText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Scene number (1 to ${scenes.size})") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val n = (jumpText.toIntOrNull() ?: 1).coerceIn(1, scenes.size) - 1
                    askJump = false
                    selected = n
                    vm.selectScene(n)
                    scope.launch { listState.animateScrollToItem(n) }
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { askJump = false }) { Text("Cancel") } }
        )
    }
}
