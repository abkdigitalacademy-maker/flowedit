package com.loloapps.flowedit.ui

import com.loloapps.flowedit.VideoShape
import com.loloapps.flowedit.effectiveShape
import com.loloapps.flowedit.canvasAspect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.loloapps.flowedit.captionPopId
import com.loloapps.flowedit.captionCueOf
import com.loloapps.flowedit.longestCue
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableFloatStateOf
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
    var askJump by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }
    // the bottom bar: main row -> (menu row) -> tools of the chosen item. A short panel (sheet) opens over the bottom.
    var sheet by remember { mutableIntStateOf(-1) }
    var menu by remember { mutableIntStateOf(-1) }
    var otherSel by remember { mutableIntStateOf(0) }
    var selSound by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    // finger drawing: the strokes so far (null = not drawing), and the pen
    var drawStrokes by remember { mutableStateOf<List<List<Offset>>?>(null) }
    var drawBox by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var drawColour by remember { mutableIntStateOf(0xFFD42020.toInt()) }
    var drawSize by remember { mutableFloatStateOf(0.012f) }
    var drawOpacity by remember { mutableFloatStateOf(1f) }
    var drawBrush by remember { mutableIntStateOf(0) }
    var drawErase by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var effectDraft by remember { mutableStateOf<Effect?>(null) }
    var popDraft by remember { mutableStateOf<Pop?>(null) }
    var copyOpen by remember { mutableStateOf(false) }
    var notesOpen by remember { mutableStateOf(false) }
    var popListOpen by remember { mutableStateOf(false) }
    var selPop by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var selCue by remember { mutableIntStateOf(-1) }
    var longSkip by remember { mutableIntStateOf(0) }
    var selEffect by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var editTick by remember { mutableIntStateOf(0) }
    var drawFirst by remember { mutableStateOf(false) }
    var popBoxes by remember { mutableStateOf<List<PopBox>>(emptyList()) }
    var cueDraft by remember { mutableStateOf<SoundCue?>(null) }
    val ctx = LocalContext.current
    val uiPrefs = remember { ctx.getSharedPreferences("flowedit_ui", android.content.Context.MODE_PRIVATE) }
    var fileLabels by remember { mutableStateOf(uiPrefs.getBoolean("fileLabels", false)) }
    var showOrderEd by remember { mutableStateOf(false) }
    fun playheadOffset(): Float {
        val off = (pos - scene.startMs) / 1000f
        return if (off < 0.1f) 0.5f else Math.round(off.coerceAtMost(maxOf(0f, scene.durationMs / 1000f - 0.5f)) * 10f) / 10f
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
    val selSoundObj = selSound?.takeIf { it.first == shown }?.let { ss -> sceneSounds.firstOrNull { it.id == ss.second } }
    // 0 nothing, 1 text/overlay/sticker, 2 effect, 3 scene sound, 4 picture, 5 voice and music
    // a caption chosen on the preview (SRT mode: caption i is on scene i; normal mode: any caption that shows during this scene)
    val capSel = selCue.takeIf { c ->
        c in p.cues.indices && p.captions.on && selPopObj == null &&
            (if (p.mode == ProjectMode.NORMAL) p.cues[c].endMs > scene.startMs && p.cues[c].startMs < scene.endMs else c == shown)
    } ?: -1
    val itemKind = when {
        capSel >= 0 -> 6
        selPopObj != null -> 1
        selEffectObj != null -> 2
        otherSel == 2 && selSoundObj != null -> 3
        otherSel == 1 -> 4
        otherSel == 3 -> 5
        else -> 0
    }
    fun clearSel() { selPop = null; selEffect = null; selSound = null; otherSel = 0; selCue = -1 }
    fun itemBack() { val m = if (itemKind == 3 || itemKind == 5) 1 else -1; clearSel(); menu = m }
    androidx.activity.compose.BackHandler(enabled = drawStrokes != null || sheet >= 0 || itemKind != 0 || menu >= 0) {
        if (drawStrokes != null) drawStrokes = null else if (sheet >= 0) sheet = -1 else if (itemKind != 0) itemBack() else menu = -1
    }
    fun deleteSelected() {
        val sp = selPopObj; val se = selEffectObj; val ss = selSoundObj
        if (sp != null) vm.setScenePops(shown, scenePops.filter { it.id != sp.id })
        else if (se != null) vm.setSceneEffects(shown, sceneEffects.filter { it.id != se.id })
        else if (ss != null) vm.setSceneSounds(shown, sceneSounds.filter { it.id != ss.id })
        clearSel(); sheet = -1
    }
    fun duplicateSelected() {
        val sp = selPopObj; val se = selEffectObj; val ss = selSoundObj
        if (sp != null) {
            val twin = sp.copy(id = System.nanoTime(), x = (sp.x + 0.04f).coerceIn(0f, 1f), y = (sp.y + 0.05f).coerceIn(0f, 1f))
            vm.setScenePops(shown, scenePops + twin)
            selPop = shown to twin.id
        } else if (se != null) {
            val twin = se.copy(id = System.nanoTime(), x = (se.x + 0.04f).coerceIn(0f, 1f), y = (se.y + 0.05f).coerceIn(0f, 1f))
            vm.setSceneEffects(shown, sceneEffects + twin)
            selEffect = shown to twin.id
        } else if (ss != null) {
            val twin = ss.copy(id = System.nanoTime(), atSec = (ss.atSec + 0.3f).coerceAtMost(maxOf(0f, scene.durationMs / 1000f - 0.2f)))
            vm.setSceneSounds(shown, sceneSounds + twin)
            selSound = shown to twin.id
        }
    }
    fun moreSelected() {
        val sp = selPopObj; val se = selEffectObj; val ss = selSoundObj
        if (sp != null) popDraft = sp
        else if (se != null) { drawFirst = false; effectDraft = se }
        else if (ss != null) cueDraft = ss
    }
    fun splitSelected() {
        val now = (((pos - scene.startMs) / 1000f) * 10f).toInt() / 10f
        val sp = selPopObj; val se = selEffectObj; val ss = selSoundObj
        var done = false
        if (ss != null) {
            val end = if (ss.durSec > 0f) ss.atSec + ss.durSec else Float.MAX_VALUE
            if (now > ss.atSec + 0.2f && now < end - 0.2f) {
                val second = ss.copy(
                    id = System.nanoTime(), atSec = now, offsetSec = ss.offsetSec + (now - ss.atSec),
                    durSec = if (ss.durSec > 0f) end - now else 0f, fadeIn = 0f
                )
                vm.setSceneSounds(shown, sceneSounds.map { if (it.id == ss.id) it.copy(durSec = now - ss.atSec, fadeOut = 0f) else it } + second)
                selSound = shown to second.id
                done = true
            }
        } else if (sp != null) {
            val end = sp.startSec + sp.durSec
            if (now > sp.startSec + 0.3f && now < end - 0.3f) {
                val second = sp.copy(id = System.nanoTime(), startSec = now, durSec = end - now)
                vm.setScenePops(shown, scenePops.map { if (it.id == sp.id) it.copy(durSec = now - sp.startSec) else it } + second)
                selPop = shown to second.id
                done = true
            }
        } else if (se != null) {
            val end = if (se.durSec <= 0f) scene.durationMs / 1000f else se.startSec + se.durSec
            if (now > se.startSec + 0.3f && now < end - 0.3f) {
                val second = se.copy(id = System.nanoTime(), startSec = now, durSec = end - now)
                vm.setSceneEffects(shown, sceneEffects.map { if (it.id == se.id) it.copy(durSec = now - se.startSec) else it } + second)
                selEffect = shown to second.id
                done = true
            }
        }
        if (!done) android.widget.Toast.makeText(ctx, "Move the white line inside the block first, then press Split.", android.widget.Toast.LENGTH_SHORT).show()
    }
    fun eraseAt(o: Offset) {
        val cur = drawStrokes ?: return
        val r = drawBox.width * 0.05f
        drawStrokes = cur.filter { st -> st.none { (it - o).getDistance() <= r } }
    }
    fun finishDraw() {
        val strokes = (drawStrokes ?: emptyList()).filter { it.size >= 2 }
        drawStrokes = null
        if (strokes.isEmpty() || drawBox.width <= 0 || drawBox.height <= 0) return
        val flat = ArrayList<Float>()
        for (st in strokes) {
            for (o in st) { flat.add((o.x / drawBox.width).coerceIn(0f, 1f)); flat.add((o.y / drawBox.height).coerceIn(0f, 1f)) }
            flat.add(-1f); flat.add(-1f)
        }
        val q = Pop(
            id = System.nanoTime(), kind = PopKind.ARROW, path = flat, pathAspect = drawBox.width.toFloat() / drawBox.height,
            stroke = drawSize, brush = drawBrush, colour = drawColour, opacity = drawOpacity, size = 1f, x = 0.5f, y = 0.5f,
            anim = com.loloapps.flowedit.PopAnim.FADE, startSec = playheadOffset()
        )
        vm.setScenePops(shown, scenePops + q)
        clearSel(); selPop = shown to q.id; sheet = -1
    }
    // while one is chosen it stays on the screen, so you can see what you are editing
    val previewPops = scenePops.map { q ->
        if (!playing && q.id == selPopObj?.id) q.copy(startSec = 0f, durSec = 1000f, anim = com.loloapps.flowedit.PopAnim.NONE, toX = null, toY = null) else q
    } + p.autoPops(scene, if (!playing && capSel >= 0) capSel else -1)

    val pickMorePictures = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.addPictures(it) }
    val pickPopPicture = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            keepAccess(ctx, uri)
            val q = Pop(id = System.nanoTime(), kind = PopKind.PICTURE, imageUri = uri.toString(), imageName = displayName(ctx, uri), size = 0.35f, startSec = playheadOffset())
            vm.setScenePops(shown, scenePops + q)
            clearSel(); selPop = shown to q.id; sheet = 30
        }
    }
    val photoVm: com.loloapps.flowedit.PhotoEditorViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    var photoScene by remember { mutableIntStateOf(-1) }
    if (photoScene >= 0) {
        val sceneNo = photoScene
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { photoScene = -1; photoVm.close() },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
        ) {
            Box(Modifier.fillMaxSize().background(Palette.Screen).statusBarsPadding()) {
                PhotoEditorScreen(
                    photoVm, onBack = { photoScene = -1; photoVm.close() },
                    onUse = { uri -> vm.replacePicture(sceneNo, uri); photoScene = -1; photoVm.close() }
                )
            }
        }
    }
    val pickReplace = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.replacePicture(shown, uri)
    }
    val pickPopReplace = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val sp = selPopObj
        if (uri != null && sp != null) {
            keepAccess(ctx, uri)
            vm.updatePop(shown, sp.id) { q -> q.copy(imageUri = uri.toString(), imageName = displayName(ctx, uri)) }
        }
    }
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
                            onClick = { shapeMenu = false; vm.setShape(sh) }
                        )
                    }
                }
            }
            if (!playing && drawStrokes == null) {
                val sp = selPopObj
                val se = selEffectObj
                SelectionLayer(
                    boxes = popBoxes.filter { b -> scenePops.any { it.id == b.id } || (p.captions.on && captionCueOf(b.id) >= 0) },
                    effects = sceneEffects,
                    selPop = sp?.id ?: (if (capSel >= 0) captionPopId(capSel, 0) else null), selEffect = se?.id,
                    isText = sp?.kind == PopKind.TEXT || capSel >= 0,
                    canScale = sp != null || capSel >= 0 || (se != null && se.brush.isEmpty()),
                    showCopyDelete = capSel < 0,
                    onSelectPop = { id ->
                        val cc = captionCueOf(id)
                        clearSel()
                        if (cc >= 0) selCue = cc else selPop = shown to id
                        menu = -1
                    },
                    onSelectEffect = { id -> clearSel(); selEffect = shown to id; menu = -1 },
                    onClear = { clearSel(); if (sheet == 30) sheet = -1 },
                    onTapSelectedText = { editTick++; sheet = if (capSel >= 0) 41 else 30 },
                    onMove = { dx, dy ->
                        if (capSel >= 0) vm.editCaption(capSel, "capmove") { q -> q.copy(x = (q.x + dx).coerceIn(0.05f, 0.95f), y = (q.y + dy).coerceIn(0.03f, 0.97f)) }
                        else if (sp != null) vm.updatePop(shown, sp.id, "popmove") { q -> q.copy(x = (q.x + dx).coerceIn(0f, 1f), y = (q.y + dy).coerceIn(0f, 1f)) }
                        else if (se != null) vm.updateEffect(shown, se.id, "efmove") { q ->
                            if (q.brush.isEmpty()) q.copy(x = (q.x + dx).coerceIn(0f, 1f), y = (q.y + dy).coerceIn(0f, 1f))
                            else q.copy(brush = q.brush.mapIndexed { k, v -> if (k % 2 == 0) (v + dx).coerceIn(0f, 1f) else (v + dy).coerceIn(0f, 1f) })
                        }
                    },
                    onScaleTurn = { f, deg ->
                        if (capSel >= 0) vm.editCaption(capSel, "capscale") { q -> q.copy(size = (q.size * f).coerceIn(0.3f, 2f)) }
                        else if (sp != null) vm.updatePop(shown, sp.id, "popscale") { q ->
                            val range = if (q.kind == PopKind.TEXT) 0.2f..4f else 0.05f..1f
                            var a = q.angle + deg
                            while (a > 180f) a -= 360f
                            while (a < -180f) a += 360f
                            q.copy(size = (q.size * f).coerceIn(range.start, range.endInclusive), angle = a)
                        } else if (se != null) vm.updateEffect(shown, se.id, "efscale") { q ->
                            q.copy(w = (q.w * f).coerceIn(0.1f, 1.5f), h = (q.h * f).coerceIn(0.1f, 1.5f), rot = (q.rot + deg).coerceIn(-45f, 45f))
                        }
                    },
                    onDelete = { if (capSel >= 0) clearSel() else deleteSelected() },
                    onDuplicate = { duplicateSelected() },
                    onEdit = {
                        if (capSel >= 0) { editTick++; sheet = 41 }
                        else if (sp != null && sp.kind == PopKind.TEXT) { editTick++; sheet = 30 }
                        else moreSelected()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (scene.picture == null) {
                // drawn last, so it sits on top of the touch layer above the picture and its button can be tapped
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("⏳ Waiting for picture ${shown + 1}", color = Palette.Muted)
                    if (p.mode == ProjectMode.SRT) OutlinedButton(onClick = { pickMorePictures.launch(arrayOf("image/*", "video/*")) }) { Text("＋ Add remaining pictures") }
                }
            }
            val ds = drawStrokes
            if (ds != null) {
                Box(
                    Modifier.fillMaxSize().onSizeChanged { drawBox = it }.pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { o -> if (drawErase) eraseAt(o) else drawStrokes = (drawStrokes ?: emptyList()) + listOf(listOf(o)) },
                            onDrag = { change, _ ->
                                change.consume()
                                val cur = drawStrokes
                                if (drawErase) eraseAt(change.position)
                                else if (cur != null && cur.isNotEmpty()) drawStrokes = cur.dropLast(1) + listOf(cur.last() + change.position)
                            }
                        )
                    }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        for (st in ds) {
                            if (st.size < 2) continue
                            val path = androidx.compose.ui.graphics.Path()
                            path.moveTo(st[0].x, st[0].y)
                            for (k in 1 until st.size) path.lineTo(st[k].x, st[k].y)
                            val sw = drawSize * size.width
                            if (drawBrush == 1) drawPath(
                                path, Color(drawColour), alpha = drawOpacity * 0.35f,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = sw * 2.4f,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path, Color(drawColour), alpha = drawOpacity,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = sw,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round,
                                    pathEffect = if (drawBrush == 2) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1f, sw * 2f), 0f) else null
                                )
                            )
                        }
                    }
                }
            }
            // drawn last, so it sits on top of the touch layers and can be tapped
            var moreMenu by remember { mutableStateOf(false) }
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                Text(
                    "⋯",
                    Modifier.background(Color(0x99000000), RoundedCornerShape(8.dp)).clickable { moreMenu = true }.padding(horizontal = 10.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelLarge, color = Color.White
                )
                androidx.compose.material3.DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(if (fileLabels) "Timeline labels: file names (tap for numbers)" else "Timeline labels: numbers (tap for file names)") },
                        onClick = { moreMenu = false; fileLabels = !fileLabels; uiPrefs.edit().putBoolean("fileLabels", fileLabels).apply() }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Check the order of my pictures") },
                        onClick = { moreMenu = false; showOrderEd = true }
                    )
                }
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

        // ---- the timeline stays on the screen all the time; extra tracks scroll under the picture, the bar below never moves
        Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        EditorTimeline(
            p = p, posMs = pos, current = shown,
            onSeek = { vm.seek(it) },
            onPause = { if (playing) vm.togglePlay() },
            voiceWave = voiceWave,
            fileLabels = fileLabels,
            selectedId = selPopObj?.id ?: selEffectObj?.id ?: selSoundObj?.id ?: Long.MIN_VALUE,
            selectedScene = if (itemKind == 4) shown else -1,
            onMoveBlock = { lane, sc, id, off ->
                when (lane) {
                    Lane.SOUNDS -> vm.setSceneSounds(sc, (p.sceneSounds[sc] ?: emptyList()).map { if (it.id == id) it.copy(atSec = off) else it })
                    Lane.POPS, Lane.OVERLAY, Lane.TEXT -> vm.setScenePops(sc, (p.scenePops[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off) else it })
                    Lane.EFFECTS -> vm.setSceneEffects(sc, (p.sceneEffects[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off) else it })
                    else -> Unit
                }
            },
            onResizeBlock = { lane, sc, id, off, len ->
                when (lane) {
                    Lane.SOUNDS -> vm.setSceneSounds(sc, (p.sceneSounds[sc] ?: emptyList()).map { if (it.id == id) it.copy(atSec = off, durSec = len) else it })
                    Lane.POPS, Lane.OVERLAY, Lane.TEXT -> vm.setScenePops(sc, (p.scenePops[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off, durSec = len) else it })
                    Lane.EFFECTS -> vm.setSceneEffects(sc, (p.sceneEffects[sc] ?: emptyList()).map { if (it.id == id) it.copy(startSec = off, durSec = len) else it })
                    else -> Unit
                }
            },
            onTapBlock = { lane, sc, id ->
                if (sc != shown) vm.selectScene(sc)
                sheet = -1; menu = -1
                when (lane) {
                    Lane.SOUNDS -> { clearSel(); otherSel = 2; selSound = sc to id }
                    Lane.POPS, Lane.OVERLAY, Lane.TEXT -> { clearSel(); selPop = sc to id }
                    Lane.EFFECTS -> { clearSel(); selEffect = sc to id }
                    Lane.CAPTION -> { clearSel(); selCue = id.toInt() }
                    else -> Unit
                }
            },
            onPick = { lane, sc, junction ->
                if (sc != shown) vm.selectScene(sc)
                menu = -1
                clearSel()
                if (junction) { otherSel = 1; sheet = 0 }
                else when (lane) {
                    Lane.PICTURES -> { otherSel = 1; sheet = -1 }
                    Lane.EFFECTS -> sheet = 1
                    Lane.POPS -> sheet = 22
                    Lane.OVERLAY -> sheet = 21
                    Lane.TEXT -> sheet = 20
                    Lane.VOICE -> { otherSel = 3; sheet = -1 }
                    Lane.SOUNDS -> sheet = 3
                    else -> Unit
                }
            }
        )

        if (itemKind == 0 && menu < 0 && sheet < 0 && drawStrokes == null) {
            GlassCard(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Text(
                    "Scene ${shown + 1}  ·  ${clock(scene.startMs)} – ${clock(scene.endMs)}  ·  " +
                        String.format(Locale.US, "%.1f s", scene.durationMs / 1000f),
                    style = MaterialTheme.typography.titleSmall, color = Palette.Cyan
                )
                if (p.mode == ProjectMode.SRT) Text(scene.text.ifEmpty { "(empty subtitle)" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                Text(scene.picture?.name ?: "No picture for this scene", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
        }
        }
        }

        // ---- the bottom bar. Main row: add or choose. Tap something on the timeline: its own tools (« goes back).
        if (sheet < 0 && drawStrokes == null) {
            when {
                itemKind != 0 -> BarRow("«", { itemBack() }) {
                    when (itemKind) {
                        1, 2 -> {
                            ToolChip("🎚", "Style", false) { sheet = 30 }
                            ToolChip("✂", "Split", false) { splitSelected() }
                            if (selPopObj?.kind == PopKind.PICTURE) ToolChip("🔁", "Replace", false) { pickPopReplace.launch(arrayOf("image/*")) }
                            ToolChip("⚙", "More", false) { moreSelected() }
                            ToolChip("⧉", "Duplicate", false) { duplicateSelected() }
                            ToolChip("🗑", "Delete", false) { deleteSelected() }
                            ToolChip("📋", "Copy", false) { copyOpen = true }
                        }
                        3 -> {
                            ToolChip("🔊", "Edit", false) { moreSelected() }
                            ToolChip("✂", "Split", false) { splitSelected() }
                            ToolChip("⧉", "Duplicate", false) { duplicateSelected() }
                            ToolChip("🗑", "Delete", false) { deleteSelected() }
                            ToolChip("📋", "Copy", false) { copyOpen = true }
                        }
                        5 -> ToolChip("🔊", "Music & sounds", false) { sheet = 6 }
                        6 -> {
                            ToolChip("✏", "Edit", false) { editTick++; sheet = 41 }
                            ToolChip("🎨", "Style", false) { sheet = 40 }
                            ToolChip("📏", "Longest", false) {
                                val idx = p.longestCue(longSkip)
                                if (idx >= 0) { longSkip++; vm.seek(p.cues[idx].startMs); selCue = idx } else longSkip = 0
                            }
                            ToolChip("🔗", if (p.captions.applyAll) "All: ON" else "All: OFF", p.captions.applyAll) { vm.setCaptionApplyAll(capSel, !p.captions.applyAll) }
                            ToolChip("⚙", "Captions", false) { sheet = 7 }
                        }
                        else -> {
                            ToolChip("🔁", "Replace", false) { pickReplace.launch(arrayOf("image/*", "video/*")) }
                            if (clipPic == null && scene.picture != null) ToolChip("🖼", "Edit photo", false) {
                                photoVm.openPhoto(android.net.Uri.parse(scene.picture.uri))
                                photoScene = shown
                            }
                            if (p.mode == ProjectMode.NORMAL) ToolChip("⏱", "Length", false) { sheet = 12 }
                            if (clipPic != null) ToolChip("🎞", "Clip", false) { sheet = 13 }
                            ToolChip("🔀", "Transition", false) { sheet = 0 }
                            ToolChip("⬭", "Mask", false) { sheet = 4 }
                            ToolChip("🎨", "Adjust", false) { sheet = 5 }
                            ToolChip("🔍", "Zoom", false) { sheet = 10 }
                            ToolChip("📋", "Copy", false) { copyOpen = true }
                            if (scene.picture != null) ToolChip("🗑", "Delete", false) { vm.deletePicture(shown) }
                        }
                    }
                }
                menu == 1 -> BarRow("‹", { menu = -1 }) {
                    ToolChip("🔔", "Sound FX", false) { sheet = 3 }
                    ToolChip("🎵", "Music & sounds", false) { sheet = 6 }
                }
                menu == 6 -> BarRow("‹", { menu = -1 }) {
                    ToolChip("🎨", "Colour", false) { sheet = 5 }
                    ToolChip("🔍", "Sharpen", false) { sheet = 11 }
                }
                else -> BarRow(null, { }) {
                    ToolChip("✂", "Edit", false) { clearSel(); otherSel = 1 }
                    ToolChip("🔊", "Audio", false) { menu = 1 }
                    ToolChip("🅰", "Text", false) { sheet = 20 }
                    ToolChip("✨", "Effects", false) { sheet = 1 }
                    ToolChip("🖼", "Overlay", false) { sheet = 21 }
                    ToolChip("CC", "Captions", false) {
                        val cc = if (!p.captions.on) -1 else if (p.mode == ProjectMode.NORMAL) p.cues.indexOfFirst { it.endMs > scene.startMs && it.startMs < scene.endMs } else shown.takeIf { it in p.cues.indices } ?: -1
                        if (cc >= 0) { clearSel(); selCue = cc } else sheet = 7
                    }
                    ToolChip("🎨", "Adjust", false) { menu = 6 }
                    ToolChip("⭐", "Stickers", false) { sheet = 22 }
                    ToolChip("📐", "Aspect", false) { sheet = 23 }
                    ToolChip("🌫", "Background", false) { sheet = 24 }
                    ToolChip("🪄", "Auto-edit", false) { sheet = 25 }
                }
            }
        }
    }

    // ---- the drawing panel: pen colour, size, opacity
    if (drawStrokes != null) {
        val maxH = (LocalConfiguration.current.screenHeightDp * 0.42f).dp
        ToolSheet("Draw on the picture", maxH, { finishDraw() }, Modifier.align(Alignment.BottomCenter)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Draw on the preview above with your finger.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(selected = !drawErase, onClick = { drawErase = false }, label = { Text("✏ Pen") })
                    androidx.compose.material3.FilterChip(selected = drawErase, onClick = { drawErase = true }, label = { Text("🧽 Eraser (touch a line)") })
                }
                ChoiceRow(listOf(0, 1, 2), drawBrush, { listOf("Basic", "Glow", "Dotted")[it] }) { drawBrush = it }
                ColourRow(drawColour, false) { drawColour = it }
                LabeledSlider("Pen size", "${(drawSize * 1000).toInt()}", drawSize, 0.004f..0.04f) { drawSize = it }
                LabeledSlider("Opacity", "${(drawOpacity * 100).toInt()}%", drawOpacity, 0.2f..1f) { drawOpacity = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(onClick = { drawStrokes = (drawStrokes ?: emptyList()).dropLast(1) }) { Text("↶ Undo stroke") }
                    androidx.compose.material3.OutlinedButton(onClick = { drawStrokes = emptyList() }) { Text("Clear all") }
                }
                Text("Press ✓ to put the drawing on the scene. It then works like any sticker: move, resize, change when it shows.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
        }
    }

    // ---- a short panel over the bottom: the preview and the timeline stay on the screen above it
    if (sheet >= 0 && !(sheet == 30 && selPopObj == null && selEffectObj == null)) {
        val maxH = (LocalConfiguration.current.screenHeightDp * 0.42f).dp
        ToolSheet(toolName(sheet), maxH, { sheet = -1 }, Modifier.align(Alignment.BottomCenter)) {
            if (sheet == 30) {
                SelectionBar(
                    vm = vm, sceneIndex = shown, scene = scene, pop = selPopObj, effect = selEffectObj, editTick = editTick, defaultSound = p.audio.popSound,
                    nowSec = (pos - scene.startMs) / 1000f,
                    onDone = { sheet = -1 }, onMore = { moreSelected() }, onCopyScenes = { copyOpen = true },
                    modifier = Modifier.weight(1f, fill = false), showHeader = false
                )
            } else Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (sheet) {
                    0 -> {
                        SceneTransitionPanel(vm, p, shown)
                        AllTransitionsPanel(vm, p) { msg, action -> confirm = msg to action }
                    }
                    1 -> EffectsPanel(
                        p, shown,
                        onAdd = { type, sty ->
                            if (type == com.loloapps.flowedit.EffectType.WOBBLE) { drawFirst = false; effectDraft = Effect(id = System.nanoTime(), type = type) }
                            else {
                                val e = Effect(id = System.nanoTime(), type = type, style = sty, startSec = playheadOffset())
                                vm.setSceneEffects(shown, sceneEffects + e)
                                clearSel(); selEffect = shown to e.id; sheet = 30
                            }
                        },
                        onEdit = { clearSel(); selEffect = shown to it.id; sheet = 30 },
                        onRemove = { e -> vm.setSceneEffects(shown, sceneEffects.filter { it.id != e.id }) },
                        onCopy = { copyOpen = true }
                    )
                    20, 21, 22 -> PopsPanel(
                        p, shown,
                        kinds = when (sheet) { 20 -> setOf(PopKind.TEXT); 21 -> setOf(PopKind.PICTURE); else -> setOf(PopKind.ARROW) },
                        onAdd = { kind ->
                            when (kind) {
                                PopKind.TEXT -> {
                                    val q = Pop(id = System.nanoTime(), kind = PopKind.TEXT, text = "Your text", size = 1f, startSec = playheadOffset())
                                    vm.setScenePops(shown, scenePops + q)
                                    clearSel(); selPop = shown to q.id; editTick++; sheet = 30
                                }
                                PopKind.ARROW -> {
                                    val q = Pop(id = System.nanoTime(), kind = PopKind.ARROW, size = 0.25f, colour = 0xFFD42020.toInt(), startSec = playheadOffset())
                                    vm.setScenePops(shown, scenePops + q)
                                    clearSel(); selPop = shown to q.id; sheet = 30
                                }
                                PopKind.PICTURE -> pickPopPicture.launch(arrayOf("image/*"))
                            }
                        },
                        onEdit = { clearSel(); selPop = shown to it.id; sheet = 30 },
                        onRemove = { pop -> vm.setScenePops(shown, scenePops.filter { it.id != pop.id }) },
                        onCopy = { copyOpen = true },
                        onList = if (sheet == 20) ({ popListOpen = true }) else null,
                        onSticker = if (sheet == 22) ({ sh ->
                            val still = sh in 100..199
                            val dflt = com.loloapps.flowedit.StickerArt.animatedDef(sh)
                            val q = Pop(
                                id = System.nanoTime(), kind = PopKind.ARROW,
                                shape = if (still) com.loloapps.flowedit.StickerArt.EMOJI else sh,
                                text = if (still) com.loloapps.flowedit.StickerArt.emojis.getOrElse(sh - 100) { "⭐" } else "",
                                live = dflt?.live ?: 0,
                                size = if (sh == 0) 0.25f else if (still || dflt != null) 0.22f else 0.2f, colour = 0xFFD42020.toInt(), startSec = playheadOffset()
                            )
                            vm.setScenePops(shown, scenePops + q)
                            clearSel(); selPop = shown to q.id; sheet = 30
                        }) else null,
                        onDraw = if (sheet == 22) ({ drawStrokes = emptyList(); sheet = -1; menu = -1; clearSel() }) else null
                    )
                    3 -> SceneSoundsPanel(
                        p, shown,
                        onAdd = { snd ->
                            val off = ((pos - scene.startMs) / 1000f).coerceIn(0f, maxOf(0f, scene.durationMs / 1000f - 0.2f))
                            val c = SoundCue(id = System.nanoTime(), sound = snd, atSec = Math.round(off * 10f) / 10f)
                            vm.setSceneSounds(shown, sceneSounds + c)
                            clearSel(); otherSel = 2; selSound = shown to c.id; sheet = -1
                        },
                        onEdit = { cueDraft = it },
                        onRemove = { c -> vm.setSceneSounds(shown, sceneSounds.filter { it.id != c.id }) },
                        onCopy = { copyOpen = true }
                    )
                    4 -> MaskPanel(vm, p, shown)
                    5 -> LookPanel(vm, p, shown) { msg, action -> confirm = msg to action }
                    6 -> AudioPanel(vm, p)
                    7 -> CaptionsPanel(vm, p)
                    40 -> if (capSel >= 0) CaptionStylePanel(vm, p, capSel)
                    41 -> if (capSel >= 0) CaptionTextPanel(vm, p, capSel)
                    10 -> ZoomPanel(vm, p)
                    11 -> SharpenPanel(vm, p)
                    13 -> ClipPanel(vm, p, shown)
                    23 -> ShapePanel(vm, p)
                    24 -> BackgroundPanel(vm, p)
                    25 -> { AutoEditPanel(vm, p); AllSceneSoundsCard(vm) }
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
                onVolumeForOthers = { vol, sameName -> vm.setAllSoundVolumes(vol, if (sameName) draft.sound.name else null) },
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
                val names = mapOf("effects" to "effects", "pops" to "text and overlays", "sounds" to "sounds", "transition" to "transition", "look" to "Adjust settings", "mask" to "shape")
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

    if (showOrderEd) OrderCheckDialog(vm, onClose = { showOrderEd = false })
    if (askJump) {
        AlertDialog(
            onDismissRequest = { askJump = false },
            title = { Text("Go to scene") },
            text = {
                OutlinedTextField(
                    value = jumpText, onValueChange = { jumpText = it.take(40) },
                    label = { Text("Scene number (1 to ${scenes.size}) or file name (a0-09)") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val typed = jumpText.trim()
                    val byName = if (typed.any { it.isLetter() }) {
                        val key = typed.lowercase().substringBeforeLast('.')
                        scenes.indexOfFirst { sc -> sc.picture?.name?.lowercase()?.substringBeforeLast('.') == key }
                    } else -1
                    if (typed.any { it.isLetter() } && byName < 0) {
                        android.widget.Toast.makeText(ctx, "No scene has a picture named \"$typed\".", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val n = if (byName >= 0) byName else (typed.toIntOrNull() ?: 1).coerceIn(1, scenes.size) - 1
                        askJump = false
                        vm.selectScene(n)
                    }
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
    3 -> "Sound FX"
    4 -> "Mask"
    5 -> "Adjust"
    6 -> "Music & sounds"
    7 -> "Captions"
    10 -> "Zoom"
    11 -> "Sharpen"
    13 -> "Clip"
    20 -> "Text"
    21 -> "Overlay"
    22 -> "Stickers"
    23 -> "Aspect ratio"
    25 -> "Auto-edit"
    24 -> "Background"
    30 -> "Style"
    40 -> "Caption style"
    41 -> "Caption text"
    else -> "Length"
}
