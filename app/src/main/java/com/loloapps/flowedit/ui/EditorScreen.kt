package com.loloapps.flowedit.ui

import com.loloapps.flowedit.VideoShape
import com.loloapps.flowedit.effectiveShape
import com.loloapps.flowedit.canvasAspect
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
import com.loloapps.flowedit.transitionInto
import androidx.compose.ui.graphics.asImageBitmap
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
    val shown = current.coerceIn(0, scenes.lastIndex)
    val scene = scenes[shown]
    var section by remember { mutableIntStateOf(0) }
    var askJump by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }
    var tool by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = open) { open = false }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var effectDraft by remember { mutableStateOf<Effect?>(null) }
    var popDraft by remember { mutableStateOf<Pop?>(null) }
    var copyOpen by remember { mutableStateOf(false) }
    var notesOpen by remember { mutableStateOf(false) }
    var popListOpen by remember { mutableStateOf(false) }
    var selPop by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var selEffect by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var editTick by remember { mutableIntStateOf(0) }
    var drawFirst by remember { mutableStateOf(false) }
    var popBoxes by remember { mutableStateOf<List<PopBox>>(emptyList()) }
    var cueDraft by remember { mutableStateOf<SoundCue?>(null) }
    val ctx = LocalContext.current
    fun playheadOffset(): Float {
        val off = (pos - scene.startMs) / 1000f
        return if (off < 0.1f) 0.5f else Math.round(off.coerceAtMost(maxOf(0f, scene.durationMs / 1000f - 0.5f)) * 10f) / 10f
    }
    val pickPopPicture = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            keepAccess(ctx, uri)
            popDraft = Pop(id = System.nanoTime(), kind = PopKind.PICTURE, imageUri = uri.toString(), imageName = displayName(ctx, uri), size = 0.35f, startSec = playheadOffset())
        }
    }
    val voiceWave by androidx.compose.runtime.produceState<com.loloapps.flowedit.Wave?>(null, p.voiceUri) {
        val u = p.voiceUri
        value = if (u == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { com.loloapps.flowedit.WaveAnalysis.analyze(ctx, android.net.Uri.parse(u), ctx.cacheDir, { }, { false }) } catch (e: Exception) { null }
        }
    }
    val tp = remember { com.loloapps.flowedit.render.TransitionPreview(ctx) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { tp.release() } }
    var tFrame by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    val inChange = transitionWindow(p, pos)
    LaunchedEffect(pos, inChange, p) {
        if (inChange != null) tp.request(p, inChange, pos) { bmp -> tFrame = bmp.asImageBitmap() }
        else {
            tFrame = null
            val nextScene = shown + 1
            if (nextScene <= scenes.lastIndex && transitionWindowStart(p, nextScene) - pos in 0L..2500L) tp.warm(p, nextScene)
        }
    }
    val clipPic = scene.picture?.takeIf { it.video && it.clipMs > 0L }
    val clipSrc = if (clipPic == null) -1L else com.loloapps.flowedit.VideoFrames.sourceMs(clipPic, (pos - scene.startMs).coerceAtLeast(0L)) / 80L
    val vReader = remember(clipPic?.uri) { clipPic?.let { com.loloapps.flowedit.VideoFrames.Reader(ctx, it.uri) } }
    androidx.compose.runtime.DisposableEffect(vReader) { onDispose { vReader?.close() } }
    val videoFrame by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, clipPic?.uri, clipSrc) {
        val r = vReader
        value = if (r == null || clipPic == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { r.frameAt(clipSrc * 80L, 960, false)?.asImageBitmap() } catch (e: Throwable) { null }
        } ?: value
    }
    val sceneEffects = p.sceneEffects[shown] ?: emptyList()
    val scenePops = p.scenePops[shown] ?: emptyList()
    val sceneSounds = p.sceneSounds[shown] ?: emptyList()
    val selPopObj = selPop?.takeIf { it.first == shown }?.let { sp -> scenePops.firstOrNull { it.id == sp.second } }
    val selEffectObj = selEffect?.takeIf { it.first == shown }?.let { se -> sceneEffects.firstOrNull { it.id == se.second } }
    // while one is chosen it stays on the screen, so you can see what you are editing
    val previewPops = scenePops.map { q ->
        if (!playing && q.id == selPopObj?.id) q.copy(startSec = 0f, durSec = 1000f, anim = com.loloapps.flowedit.PopAnim.NONE, toX = null, toY = null) else q
    } + p.autoPops(scene)

    val canvasA = remember(p) { p.canvasAspect() }
    Box(modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        // ---- preview
        Box(
            Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 24.dp, vertical = 2.dp)
                .fillMaxWidth(if (canvasA < 0.9f) 0.38f else if (canvasA < 1.2f) 0.55f else 1f)
                .aspectRatio(canvasA).clip(RoundedCornerShape(14.dp)).background(Color.Black)
        ) {
            LivePreview(
                pictureUri = scene.picture?.uri,
                effects = p.sceneEffects[shown] ?: emptyList(),
                pops = previewPops,
                tSec = ((pos - scene.startMs) / 1000f).coerceAtLeast(0f),
                modifier = Modifier.fillMaxSize(),
                look = p.sceneLooks[shown] ?: SceneLook(),
                mask = p.sceneMasks[shown],
                videoFrame = if (clipPic != null) videoFrame else null,
                onBoxes = { b -> if (b != popBoxes) popBoxes = b }
            )
            val frame = tFrame
            if (inChange != null && frame != null) {
                androidx.compose.foundation.Image(
                    bitmap = frame, contentDescription = null, modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
            }
            if (scene.picture == null) {
                Text("No picture for scene ${shown + 1}", Modifier.align(Alignment.Center), color = Palette.Muted)
            }
            Text(
                "Scene ${shown + 1} / ${scenes.size}",
                Modifier.align(Alignment.TopStart).padding(8.dp).background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall, color = Color.White
            )
            var shapeMenu by remember { mutableStateOf(false) }
            Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                Text(
                    p.effectiveShape().label + " ▾",
                    Modifier.background(Color(0x99000000), RoundedCornerShape(8.dp)).clickable { shapeMenu = true }.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall, color = Color.White
                )
                androidx.compose.material3.DropdownMenu(expanded = shapeMenu, onDismissRequest = { shapeMenu = false }) {
                    VideoShape.values().forEach { sh ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (sh == VideoShape.AUTO) "Auto (shape of the first scene)" else sh.label) },
                            onClick = { shapeMenu = false; vm.setSettings { it.copy(shape = sh) } }
                        )
                    }
                }
            }
            if (!playing) {
                val sp = selPopObj
                val se = selEffectObj
                SelectionLayer(
                    boxes = popBoxes.filter { b -> scenePops.any { it.id == b.id } },
                    effects = sceneEffects,
                    selPop = sp?.id, selEffect = se?.id,
                    isText = sp?.kind == PopKind.TEXT,
                    canScale = sp != null || (se != null && se.brush.isEmpty()),
                    onSelectPop = { id -> selPop = shown to id; selEffect = null },
                    onSelectEffect = { id -> selEffect = shown to id; selPop = null },
                    onClear = { selPop = null; selEffect = null },
                    onTapSelectedText = { editTick++ },
                    onMove = { dx, dy ->
                        if (sp != null) vm.updatePop(shown, sp.id, "popmove") { q -> q.copy(x = (q.x + dx).coerceIn(0f, 1f), y = (q.y + dy).coerceIn(0f, 1f)) }
                        else if (se != null) vm.updateEffect(shown, se.id, "efmove") { q ->
                            if (q.brush.isEmpty()) q.copy(x = (q.x + dx).coerceIn(0f, 1f), y = (q.y + dy).coerceIn(0f, 1f))
                            else q.copy(brush = q.brush.mapIndexed { k, v -> if (k % 2 == 0) (v + dx).coerceIn(0f, 1f) else (v + dy).coerceIn(0f, 1f) })
                        }
                    },
                    onScaleTurn = { f, deg ->
                        if (sp != null) vm.updatePop(shown, sp.id, "popscale") { q ->
                            val range = if (q.kind == PopKind.TEXT) 0.2f..4f else 0.05f..1f
                            var a = q.angle + deg
                            while (a > 180f) a -= 360f
                            while (a < -180f) a += 360f
                            q.copy(size = (q.size * f).coerceIn(range.start, range.endInclusive), angle = a)
                        } else if (se != null) vm.updateEffect(shown, se.id, "efscale") { q ->
                            q.copy(w = (q.w * f).coerceIn(0.1f, 1.5f), h = (q.h * f).coerceIn(0.1f, 1.5f), rot = (q.rot + deg).coerceIn(-45f, 45f))
                        }
                    },
                    onDelete = {
                        if (sp != null) vm.setScenePops(shown, scenePops.filter { it.id != sp.id })
                        else if (se != null) vm.setSceneEffects(shown, sceneEffects.filter { it.id != se.id })
                        selPop = null; selEffect = null
                    },
                    onDuplicate = {
                        if (sp != null) {
                            val twin = sp.copy(id = System.nanoTime(), x = (sp.x + 0.04f).coerceIn(0f, 1f), y = (sp.y + 0.05f).coerceIn(0f, 1f))
                            vm.setScenePops(shown, scenePops + twin)
                            selPop = shown to twin.id
                        } else if (se != null) {
                            val twin = se.copy(id = System.nanoTime(), x = (se.x + 0.04f).coerceIn(0f, 1f), y = (se.y + 0.05f).coerceIn(0f, 1f))
                            vm.setSceneEffects(shown, sceneEffects + twin)
                            selEffect = shown to twin.id
                        }
                    },
                    onEdit = {
                        if (sp != null) { if (sp.kind == PopKind.TEXT) editTick++ else popDraft = sp }
                        else if (se != null) { drawFirst = se.type == com.loloapps.flowedit.EffectType.WOBBLE; effectDraft = se }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // ---- play bar
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${clock(pos)} / ${clock(p.totalMs)}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
            GlossCircle(onClick = { vm.togglePlay() }) { Text(if (playing) "⏸" else "▶") }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { notesOpen = !notesOpen }) { Text("📝 Notes") }
                TextButton(onClick = { askJump = true }) { Text("Go to…") }
            }
        }

        if (!open && (selPopObj != null || selEffectObj != null)) {
        SelectionBar(
            vm = vm, sceneIndex = shown, scene = scene, pop = selPopObj, effect = selEffectObj, editTick = editTick, defaultSound = p.audio.popSound,
            nowSec = (pos - scene.startMs) / 1000f,
            onDone = { selPop = null; selEffect = null },
            onMore = {
                val sp = selPopObj
                val se = selEffectObj
                if (sp != null) popDraft = sp else if (se != null) { drawFirst = false; effectDraft = se }
            },
            onCopyScenes = { copyOpen = true },
            modifier = Modifier.weight(1f)
        )
        } else if (!open) {
        // ---- the timeline
        EditorTimeline(
            p = p, posMs = pos, current = shown,
            onSeek = { vm.seek(it) },
            onPause = { if (playing) vm.togglePlay() },
            voiceWave = voiceWave,
            onMoveBlock = { lane, sc, id, off ->
                when (lane) {
                    Lane.SOUNDS -> vm.setSceneSounds(sc, (p.sceneSounds[sc] ?: emptyList()).map { if (it.id == id) it.copy(atSec = off) else it })
                    Lane.POPS, Lane.TEXT -> vm.setScenePops(sc, (p.scenePops[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off) else it })
                    Lane.EFFECTS -> vm.setSceneEffects(sc, (p.sceneEffects[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off) else it })
                    else -> Unit
                }
            },
            onResizeBlock = { lane, sc, id, off, len ->
                when (lane) {
                    Lane.SOUNDS -> vm.setSceneSounds(sc, (p.sceneSounds[sc] ?: emptyList()).map { if (it.id == id) it.copy(atSec = off, durSec = len) else it })
                    Lane.POPS, Lane.TEXT -> vm.setScenePops(sc, (p.scenePops[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off, durSec = len) else it })
                    Lane.EFFECTS -> vm.setSceneEffects(sc, (p.sceneEffects[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off, durSec = len) else it })
                    else -> Unit
                }
            },
            onTapBlock = { lane, sc, id ->
                if (sc != shown) vm.selectScene(sc)
                when (lane) {
                    Lane.SOUNDS -> {
                        open = true; section = 3; tool = 3
                        (p.sceneSounds[sc] ?: emptyList()).firstOrNull { it.id == id }?.let { cueDraft = it }
                    }
                    Lane.POPS, Lane.TEXT -> { selPop = sc to id; selEffect = null }
                    Lane.EFFECTS -> { selEffect = sc to id; selPop = null }
                    else -> Unit
                }
            },
            onPick = { lane, sc, junction ->
                if (sc != shown) vm.selectScene(sc)
                open = true
                if (junction) { section = 0; tool = 0 }
                else when (lane) {
                    Lane.PICTURES -> { section = 0; tool = if (p.mode == ProjectMode.NORMAL) 12 else 0 }
                    Lane.EFFECTS -> { section = 1; tool = 1 }
                    Lane.POPS -> { section = 2; tool = 2 }
                    Lane.TEXT -> { section = 4; tool = 7 }
                    Lane.VOICE -> { section = 3; tool = 6 }
                    Lane.SOUNDS -> { section = 3; tool = 3 }
                    else -> Unit
                }
            }
        )

        // ---- sections, like the bottom bar of a video editor
        val subTools: List<Int> = when (section) {
            0 -> (if (p.mode == ProjectMode.NORMAL) listOf(12) else emptyList()) + (if (clipPic != null) listOf(13) else emptyList()) + listOf(0, 4, 5)
            3 -> listOf(6, 3)
            4 -> listOf(7, 2, 8)
            5 -> listOf(10, 11)
            else -> emptyList()
        }
        fun pickSection(s: Int, first: Int) {
            val again = section == s
            section = s; tool = first
            val many = when (s) { 0, 3, 4, 5 -> true; else -> false }
            if (!many || again) open = true
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            ToolChip("🖼", "Picture", section == 0) { pickSection(0, if (p.mode == ProjectMode.NORMAL) 12 else 0) }
            ToolChip("✨", "Effects", section == 1) { pickSection(1, 1) }
            ToolChip("💬", "Pops", section == 2) { pickSection(2, 2) }
            ToolChip("🔊", "Audio", section == 3) { pickSection(3, 6) }
            ToolChip("🅰", "Text", section == 4) { pickSection(4, 7) }
            ToolChip("🎬", "Video", section == 5) { pickSection(5, 10) }
        }
        if (subTools.size > 1) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                ChoiceRow(subTools, tool, { toolName(it) }) { tool = it; open = true }
            }
        }
        GlassCard(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            Text(
                "Scene ${shown + 1}  ·  ${clock(scene.startMs)} – ${clock(scene.endMs)}  ·  " +
                    String.format(Locale.US, "%.1f s", scene.durationMs / 1000f),
                style = MaterialTheme.typography.titleSmall, color = Palette.Cyan
            )
            if (p.mode == ProjectMode.SRT) Text(scene.text.ifEmpty { "(empty subtitle)" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            Text(scene.picture?.name ?: "No picture for this scene", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
        } else {
        // ---- the tool panel: opens over the timeline and the buttons, under the main preview
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { open = false }) { Text("‹ Back") }
            Text(toolName(tool), style = MaterialTheme.typography.titleMedium, color = Palette.Cyan)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tool) {
                0 -> {
                    SceneTransitionPanel(vm, p, shown)
                    AllTransitionsPanel(vm, p) { msg, action -> confirm = msg to action }
                }
                1 -> EffectsPanel(
                    p, shown,
                    onAdd = { type -> drawFirst = false; effectDraft = Effect(id = System.nanoTime(), type = type) },
                    onEdit = { drawFirst = false; effectDraft = it },
                    onRemove = { e -> vm.setSceneEffects(shown, sceneEffects.filter { it.id != e.id }) },
                    onCopy = { copyOpen = true }
                )
                2 -> PopsPanel(
                    p, shown,
                    onAdd = { kind ->
                        when (kind) {
                            PopKind.TEXT -> popDraft = Pop(id = System.nanoTime(), kind = PopKind.TEXT, size = 1f, startSec = playheadOffset())
                            PopKind.ARROW -> popDraft = Pop(id = System.nanoTime(), kind = PopKind.ARROW, size = 0.25f, colour = 0xFFD42020.toInt(), startSec = playheadOffset())
                            PopKind.PICTURE -> pickPopPicture.launch(arrayOf("image/*"))
                        }
                    },
                    onEdit = { popDraft = it },
                    onRemove = { pop -> vm.setScenePops(shown, scenePops.filter { it.id != pop.id }) },
                    onCopy = { copyOpen = true },
                    onList = { popListOpen = true }
                )
                3 -> SceneSoundsPanel(
                    p, shown,
                    onAdd = { snd ->
                        val off = ((pos - scene.startMs) / 1000f).coerceIn(0f, maxOf(0f, scene.durationMs / 1000f - 0.2f))
                        cueDraft = SoundCue(id = System.nanoTime(), sound = snd, atSec = Math.round(off * 10f) / 10f)
                    },
                    onEdit = { cueDraft = it },
                    onRemove = { c -> vm.setSceneSounds(shown, sceneSounds.filter { it.id != c.id }) },
                    onCopy = { copyOpen = true }
                )
                4 -> MaskPanel(vm, p, shown)
                5 -> LookPanel(vm, p, shown) { msg, action -> confirm = msg to action }
                6 -> AudioPanel(vm, p)
                7 -> CaptionsPanel(vm, p)
                8 -> LogoPanel(vm, p)
                13 -> ClipPanel(vm, p, shown)
                10 -> ZoomPanel(vm, p)
                11 -> SharpenPanel(vm, p)
                else -> SceneLengthPanel(vm, p, shown) { msg, action -> confirm = msg to action }
            }
        }
        }
    }
    NotesOverlay(vm, p, notesOpen, { notesOpen = false }, Modifier.align(Alignment.BottomCenter))
    }

    effectDraft?.let { draft ->
        androidx.compose.runtime.key(draft.id) {
            EffectDialog(
                scene = scene, initial = draft, otherEffects = sceneEffects.filter { it.id != draft.id },
                onSave = { saved ->
                    val list = if (sceneEffects.any { it.id == saved.id }) sceneEffects.map { if (it.id == saved.id) saved else it } else sceneEffects + saved
                    vm.setSceneEffects(shown, list)
                    effectDraft = null
                    drawFirst = false
                },
                onClose = { effectDraft = null; drawFirst = false },
                vm = vm, project = p, startDrawing = drawFirst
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
                onClose = { popDraft = null },
                vm = vm, project = p, defaultSound = p.audio.popSound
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
    if (popListOpen) PopListDialog(vm, p) { popListOpen = false }
    if (copyOpen) {
        val hasKinds = buildSet {
            if (sceneEffects.isNotEmpty()) add("effects")
            if (scenePops.isNotEmpty()) add("pops")
            if (sceneSounds.isNotEmpty()) add("sounds")
        }
        CopyDialog(
            from = shown, count = scenes.size, has = hasKinds,
            onApply = { targets, what ->
                copyOpen = false
                val names = mapOf("effects" to "effects", "pops" to "pops", "sounds" to "sounds", "transition" to "transition", "look" to "Adjust settings", "mask" to "shape")
                val list = what.mapNotNull { names[it] }.joinToString(", ")
                val which = targets.sorted().joinToString(", ") { (it + 1).toString() }
                confirm = ("Copy the $list of scene ${shown + 1} onto scene(s) $which? " +
                    "This replaces what those scenes have now (you can Undo).") to { vm.copyToScenes(shown, targets, what) }
            },
            onClose = { copyOpen = false },
            vm = vm, project = p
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
                    vm.selectScene(n)
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { askJump = false }) { Text("Cancel") } }
        )
    }
}

/** When the change into scene [k] starts (half its length before the scene begins). */
private fun transitionWindowStart(p: com.loloapps.flowedit.Project, k: Int): Long {
    val d = changeLength(p, k)
    return p.scenes[k].startMs - d / 2
}

private fun changeLength(p: com.loloapps.flowedit.Project, k: Int): Long {
    if (k <= 0 || k > p.scenes.lastIndex || !p.settings.transitionsOn) return 0L
    if (p.transitionInto(k) == com.loloapps.flowedit.TransitionType.CUT || p.settings.transitionMs <= 0) return 0L
    return minOf(p.settings.transitionMs.toLong(), p.scenes[k - 1].durationMs, p.scenes[k].durationMs)
}

/** The scene whose change (transition) is on screen at [pos], or null. */
private fun transitionWindow(p: com.loloapps.flowedit.Project, pos: Long): Int? {
    if (p.scenes.size < 2) return null
    val idx = sceneIndexAt(p.scenes, pos)
    val d = changeLength(p, idx)
    if (d > 0 && pos < p.scenes[idx].startMs + d / 2) return idx
    val d2 = changeLength(p, idx + 1)
    if (d2 > 0 && pos >= p.scenes[idx + 1].startMs - d2 / 2) return idx + 1
    return null
}

private fun toolName(id: Int): String = when (id) {
    0 -> "Transition"
    1 -> "Effects"
    2 -> "Pops"
    3 -> "Scene sound"
    4 -> "Mask"
    5 -> "Adjust"
    6 -> "Music & sound"
    7 -> "Captions"
    8 -> "Watermark"
    10 -> "Zoom"
    11 -> "Sharpen"
    13 -> "Clip"
    else -> "Length"
}
