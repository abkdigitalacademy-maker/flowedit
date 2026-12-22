package com.loloapps.flowedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.loloapps.flowedit.Effect
import com.loloapps.flowedit.EffectCatalog
import com.loloapps.flowedit.EffectType
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.Scene
import java.util.Locale

/** Colour choices. 0 stands for "the effect's own colour". */
val ColourChoices = listOf(
    0 to "Own",
    0xFFFFFFFF.toInt() to "White", 0xFFFFF8E7.toInt() to "Warm white", 0xFFFFF1D6.toInt() to "Cream", 0xFFF3E3C3.toInt() to "Ivory",
    0xFFFFEBB0.toInt() to "Golden white", 0xFFFFE08A.toInt() to "Soft gold",
    0xFFFFD400.toInt() to "Yellow", 0xFFFFB300.toInt() to "Gold",
    0xFFFF8A1E.toInt() to "Orange", 0xFFFF6A00.toInt() to "Vivid orange", 0xFFD42020.toInt() to "Red", 0xFFFF4F9A.toInt() to "Pink",
    0xFFE040FB.toInt() to "Magenta", 0xFFA040E0.toInt() to "Purple", 0xFF3D7BFF.toInt() to "Blue", 0xFF7CC4FF.toInt() to "Sky",
    0xFF30D5F0.toInt() to "Cyan", 0xFF00E5FF.toInt() to "Vivid cyan", 0xFF8FFFC8.toInt() to "Mint", 0xFF3DF5A0.toInt() to "Vivid mint",
    0xFF3CC85A.toInt() to "Green", 0xFF22E04A.toInt() to "Vivid green", 0xFFB6F23A.toInt() to "Lime", 0xFF000000.toInt() to "Black"
)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ColourRow(selected: Int, allowOwn: Boolean, onPick: (Int) -> Unit) {
    // every colour is shown at once; they wrap onto more rows instead of running off the side
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ColourChoices.filter { allowOwn || it.first != 0 }.forEach { (c, name) ->
            val on = c == selected
            if (c == 0) {
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).border(if (on) 3.dp else 1.dp, if (on) Palette.Cyan else Color(0x66888888), RoundedCornerShape(10.dp))
                        .clickable { onPick(c) }.padding(horizontal = 10.dp, vertical = 6.dp)
                ) { Text(name, style = MaterialTheme.typography.labelMedium) }
            } else {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                        .border(if (on) 3.dp else 1.dp, if (on) Palette.Cyan else Color(0x88888888), CircleShape)
                        .clickable { onPick(c) }
                )
            }
        }
    }
}

/** The list of effects on one scene. */
@Composable
fun EffectsPanel(
    p: Project, index: Int,
    onAdd: (EffectType, Int) -> Unit, onEdit: (Effect) -> Unit, onRemove: (Effect) -> Unit, onCopy: () -> Unit
) {
    val list = p.sceneEffects[index] ?: emptyList()
    GlassCard {
        Text("Effects on scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
        if (list.isEmpty()) Text("No effect yet. Pick one below to add it.", color = Palette.Muted)
        list.forEach { e ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✨ ${EffectCatalog.title(e)}", Modifier.weight(1f))
                TextButton(onClick = { onEdit(e) }) { Text("Edit") }
                TextButton(onClick = { onRemove(e) }) { Text("Remove") }
            }
        }
        Text("Add an effect", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        var query by remember { mutableStateOf("") }
        var pick by remember { mutableStateOf<Pair<EffectType, Int>?>(null) }
        OutlinedTextField(
            value = query, onValueChange = { query = it.take(40) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text("Search: snow, rain, leaves, glitch, flash, fire…") }
        )
        Text("Tap a name to see it play on a small scene, then press Add.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        if (query.isNotBlank()) {
            val hits = remember(query) { EffectCatalog.search(query) }
            if (hits.isEmpty()) Text("Nothing found. Try another word.", color = Palette.Muted)
            hits.forEach { h ->
                Row(
                    Modifier.fillMaxWidth().clickable { pick = h.type to h.style }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EffectThumb(h.type, h.style, Modifier.width(104.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)))
                    Text(h.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { onAdd(h.type, h.style) }) { Text("Add") }
                }
            }
        } else {
            EffectTileGroups { t -> pick = t to 0 }
        }
        val chosen = pick
        if (chosen != null) {
            EffectPreviewDialog(chosen.first, chosen.second, onClose = { pick = null }, onAdd = { t, s -> pick = null; onAdd(t, s) })
        }
        OutlinedButton(onClick = onCopy, enabled = list.isNotEmpty() || (p.scenePops[index]?.isNotEmpty() == true)) {
            Text("Copy to other scenes…")
        }
    }
}

/** Full-screen editor for one effect, with a live preview pinned on top. Drag the preview to move, pinch to resize. */
@Composable
fun EffectDialog(
    scene: Scene, initial: Effect, otherEffects: List<Effect>,
    onSave: (Effect) -> Unit, onClose: () -> Unit,
    vm: com.loloapps.flowedit.FlowViewModel? = null, project: com.loloapps.flowedit.Project? = null,
    startDrawing: Boolean = false
) {
    var e by remember { mutableStateOf(initial) }
    var drawing by remember { mutableStateOf(startDrawing) }
    val clock by produceState(0f) { while (true) androidx.compose.runtime.withFrameNanos { value = it / 1_000_000_000f } }
    val sceneSec = (scene.durationMs / 1000f).coerceIn(2f, 8f)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text("Cancel") }
                    Text("Effect: ${EffectCatalog.title(e)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    GlossButton(onClick = { onSave(e) }) { Text("Save") }
                }
                Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp))) {
                    LivePreview(
                        pictureUri = scene.picture?.uri, effects = otherEffects + e, pops = emptyList(), tSec = clock % sceneSec,
                        modifier = Modifier.fillMaxSize(),
                        onDrag = { dx, dy -> e = e.copy(x = (e.x + dx).coerceIn(0f, 1f), y = (e.y + dy).coerceIn(0f, 1f)) },
                        onPinch = { z -> e = e.copy(w = (e.w * z).coerceIn(0.1f, 1.5f), h = (e.h * z).coerceIn(0.1f, 1.5f)) }
                    )
                    if (drawing) {
                        // draw (scribble) with a finger where the effect should be: the effect fills the box around your line
                        val stroke = remember { androidx.compose.runtime.mutableStateListOf<androidx.compose.ui.geometry.Offset>() }
                        Box(
                            Modifier.fillMaxSize().background(Color(0x44000000)).pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    stroke.clear()
                                    stroke.add(down.position)
                                    down.consume()
                                    var x0 = down.position.x; var x1 = x0; var y0 = down.position.y; var y1 = y0
                                    do {
                                        val ev = awaitPointerEvent()
                                        for (c in ev.changes) {
                                            if (c.pressed) {
                                                stroke.add(c.position)
                                                x0 = minOf(x0, c.position.x); x1 = maxOf(x1, c.position.x)
                                                y0 = minOf(y0, c.position.y); y1 = maxOf(y1, c.position.y)
                                                c.consume()
                                            }
                                        }
                                        val w = size.width.toFloat(); val h = size.height.toFloat()
                                        val fx0 = (x0 / w).coerceIn(0f, 1f); val fx1 = (x1 / w).coerceIn(0f, 1f)
                                        val fy0 = (y0 / h).coerceIn(0f, 1f); val fy1 = (y1 / h).coerceIn(0f, 1f)
                                        e = e.copy(x = (fx0 + fx1) / 2f, y = (fy0 + fy1) / 2f, w = maxOf(0.08f, fx1 - fx0), h = maxOf(0.08f, fy1 - fy0))
                                    } while (ev.changes.any { it.pressed })
                                    // keep the line itself (at most about 40 points) so the effect only shows along it
                                    val w = size.width.toFloat(); val h = size.height.toFloat()
                                    val step = maxOf(1, stroke.size / 40)
                                    val pts = ArrayList<Float>()
                                    var k = 0
                                    while (k < stroke.size) { pts.add((stroke[k].x / w).coerceIn(0f, 1f)); pts.add((stroke[k].y / h).coerceIn(0f, 1f)); k += step }
                                    val lastP = stroke.last()
                                    pts.add((lastP.x / w).coerceIn(0f, 1f)); pts.add((lastP.y / h).coerceIn(0f, 1f))
                                    e = e.copy(brush = pts)
                                    drawing = false
                                }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                if (stroke.size > 1) {
                                    val path = androidx.compose.ui.graphics.Path()
                                    path.moveTo(stroke[0].x, stroke[0].y)
                                    for (k in 1 until stroke.size) path.lineTo(stroke[k].x, stroke[k].y)
                                    drawPath(path, Color(0xFF00D4FF), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx()))
                                }
                            }
                            if (stroke.isEmpty()) Text("Draw with your finger where the effect should be", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    // the area the effect fills
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        if (e.brush.size >= 4) {
                            val path = androidx.compose.ui.graphics.Path()
                            path.moveTo(e.brush[0] * size.width, e.brush[1] * size.height)
                            var q = 2
                            while (q + 1 < e.brush.size) { path.lineTo(e.brush[q] * size.width, e.brush[q + 1] * size.height); q += 2 }
                            drawPath(path, Color(0x8800D4FF), style = androidx.compose.ui.graphics.drawscope.Stroke(width = e.brushW * size.height, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                            drawPath(path, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
                            return@Canvas
                        }
                        val cs = e.corners()
                        val box = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cs[0] * size.width, cs[1] * size.height)
                            lineTo(cs[2] * size.width, cs[3] * size.height)
                            lineTo(cs[4] * size.width, cs[5] * size.height)
                            lineTo(cs[6] * size.width, cs[7] * size.height)
                            close()
                        }
                        drawPath(box, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                    }
                }
                Text(
                    "Drag the picture to move the effect. Pinch with two fingers to make it bigger or smaller. Or tap “Draw the area” and draw the box with your finger.",
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (vm != null && project != null) NotesToggle(vm, project, 180)
                    GlassCard { EffectSoundRow(e) { e = it } }
                    GlassCard {
                        Text("Area", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { drawing = true }) { Text("✏ Draw the area") }
                            TextButton(onClick = { e = e.copy(x = 0.5f, y = 0.5f, w = 1f, h = 1f, brush = emptyList()) }) { Text("Fill the whole screen") }
                        }
                        if (e.brush.isNotEmpty()) {
                            LabeledSlider("Line width", "${(e.brushW * 100).toInt()}%", e.brushW.coerceIn(0.03f, 0.5f), 0.03f..0.5f) { e = e.copy(brushW = it) }
                            TextButton(onClick = { e = e.copy(brush = emptyList()) }) { Text("Remove the drawn line (use the box)") }
                            Text("The effect shows only along your drawn line. Effects that change the whole picture (tints, vignette) ignore it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        }
                        LabeledSlider("Width", "${(e.w * 100).toInt()}%", e.w.coerceIn(0.1f, 1.5f), 0.1f..1.5f) { e = e.copy(w = it) }
                        LabeledSlider("Height", "${(e.h * 100).toInt()}%", e.h.coerceIn(0.1f, 1.5f), 0.1f..1.5f) { e = e.copy(h = it) }
                        LabeledSlider("Left to right", "${(e.x * 100).toInt()}%", e.x, 0f..1f) { e = e.copy(x = it) }
                        LabeledSlider("Up to down", "${(e.y * 100).toInt()}%", e.y, 0f..1f) { e = e.copy(y = it) }
                        LabeledSlider("Angle: turn left / right", "${e.rot.toInt()}°", e.rot.coerceIn(-45f, 45f), -45f..45f) { e = e.copy(rot = it) }
                        LabeledSlider("Angle: lean left / right", "${(e.skx * 100).toInt()}%", e.skx.coerceIn(-1f, 1f), -1f..1f) { e = e.copy(skx = it) }
                        LabeledSlider("Angle: lean up / down", "${(e.sky * 100).toInt()}%", e.sky.coerceIn(-1f, 1f), -1f..1f) { e = e.copy(sky = it) }
                        if (e.type == EffectType.WOBBLE) Text("The wobble box moves the picture inside the box a little. Put it over a hand, a mouth or an arm. You see it in the exported video and in the transition preview, not in this small preview.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    GlassCard {
                        EffectTypeGroups(e.type) { t -> e = e.copy(type = t, colour = 0, style = 0, lean = 0f) }
                        StyleRows(e, { st -> e = e.copy(style = st) }, { v -> e = e.copy(lean = v) })
                        LabeledSlider("Strength", "${(e.intensity * 100).toInt()}%", e.intensity, 0.05f..1f) { e = e.copy(intensity = it) }
                        LabeledSlider("Speed", "${(e.speed * 100).toInt()}%", e.speed, 0f..1f) { e = e.copy(speed = it) }
                        Text("Colour", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        ColourRow(e.colour, allowOwn = true) { c -> e = e.copy(colour = c) }
                    }
                    GlassCard {
                        Text("When", style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Whole scene", Modifier.weight(1f))
                            Switch(checked = e.durSec <= 0f, onCheckedChange = { whole ->
                                e = if (whole) e.copy(startSec = 0f, durSec = 0f) else e.copy(startSec = 0f, durSec = (scene.durationMs / 2000f).coerceAtLeast(0.5f))
                            })
                        }
                        if (e.durSec > 0f) {
                            val total = (scene.durationMs / 1000f).coerceAtLeast(1f)
                            LabeledSlider("Starts at", String.format(Locale.US, "%.1f s", e.startSec), e.startSec, 0f..total) {
                                e = e.copy(startSec = (it * 10).toInt() / 10f)
                            }
                            LabeledSlider("Stays for", String.format(Locale.US, "%.1f s", e.durSec), e.durSec, 0.2f..total) {
                                e = e.copy(durSec = (it * 10).toInt() / 10f)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Every effect, in groups (so the list is not one very long row). */
@Composable
fun EffectTypeGroups(selected: EffectType?, onPick: (EffectType) -> Unit) {
    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
        EffectType.values().toList().groupBy { it.group }.forEach { (group, list) ->
            Text(group, style = MaterialTheme.typography.labelMedium, color = Palette.Cyan)
            ChoiceRow<EffectType?>(list, selected, { it?.label ?: "" }) { if (it != null) onPick(it) }
        }
    }
}

/** The look (style) of the effect and, for wind effects, which way the wind blows. */
@Composable
fun StyleRows(e: Effect, onStyle: (Int) -> Unit, onLean: (Float) -> Unit) {
    val sty = EffectCatalog.styles(e.type)
    if (sty.size > 1) {
        Text("Style", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        ChoiceRow(sty.indices.toList(), e.style.coerceIn(0, sty.size - 1), { sty[it].name }) { onStyle(it) }
    }
    if (EffectCatalog.hasLean(e.type)) {
        LabeledSlider("Wind: left or right", "${(e.lean * 100).toInt()}%", e.lean.coerceIn(-1f, 1f), -1f..1f) { onLean(it) }
    }
    if (e.type == EffectType.BEAT) {
        Text("About ${(60 + 120 * e.speed).toInt()} beats a minute. Move Speed to match your music's beat.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
    if (e.type == EffectType.FILTER) {
        Text("This changes the colours of the whole picture. Intensity 50% or more is the full look; lower fades it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
    if (e.type == EffectType.BLUR) {
        Text("This blurs the whole picture. Intensity sets how strong. Focus in and Focus out change over the length of the effect.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}


private fun sampleEffect(type: EffectType, style: Int) = Effect(id = 1L, type = type, style = style)

/** A small still picture of an effect on the sample stickman scene (the list rows use it). */
@Composable
fun EffectThumb(type: EffectType, style: Int, modifier: Modifier = Modifier) {
    val scene = remember { StickmanScene.image() }
    val e = remember(type, style) { sampleEffect(type, style) }
    com.loloapps.flowedit.ui.LivePreview(
        pictureUri = null, effects = listOf(e), pops = emptyList(), tSec = 1.7f,
        modifier = modifier, videoFrame = scene
    )
}

/** A pop-up that plays one effect on the sample scene, with its name, its styles, and an Add button. */
@Composable
fun EffectPreviewDialog(type: EffectType, style: Int, onClose: () -> Unit, onAdd: (EffectType, Int) -> Unit) {
    var sty by remember(type) { mutableStateOf(style) }
    val scene = remember { StickmanScene.image() }
    val clock by produceState(0f) { while (true) androidx.compose.runtime.withFrameNanos { value = it / 1_000_000_000f } }
    val e = remember(type, sty) { sampleEffect(type, sty) }
    val styles = EffectCatalog.styles(type)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(12.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(EffectCatalog.title(e), style = MaterialTheme.typography.titleMedium)
                Text(type.group, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                com.loloapps.flowedit.ui.LivePreview(
                    pictureUri = null, effects = listOf(e), pops = emptyList(), tSec = clock % 5f,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)), videoFrame = scene
                )
                if (styles.size > 1) {
                    Text("Looks", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    ChoiceRow(styles.indices.toList(), sty.coerceIn(0, styles.size - 1), { styles[it].name }) { sty = it }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onClose) { Text("Close") }
                    GlossButton(onClick = { onAdd(type, sty) }, modifier = Modifier.weight(1f)) { Text("Add this effect") }
                }
            }
        }
    }
}


/** Every effect as a small picture on the sample scene. Only a few tiles on screen move, and nothing moves while you scroll. */
@Composable
fun EffectTileGroups(onPick: (EffectType) -> Unit) {
    val scene = remember { StickmanScene.image() }
    val clock = produceState(0f) {
        while (true) androidx.compose.runtime.withFrameNanos { value = ((it / 125_000_000L) / 8f) }
    }
    val screenH = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val visible = remember { androidx.compose.runtime.mutableStateMapOf<EffectType, Float>() }
    var scrollTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var still by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(scrollTick) {
        still = false
        kotlinx.coroutines.delay(300)
        still = true
    }
    val movers = if (still) visible.entries.sortedBy { it.value }.take(6).map { it.key }.toSet() else emptySet()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EffectType.values().toList().groupBy { it.group }.forEach { (group, list) ->
            Text(group, style = MaterialTheme.typography.labelMedium, color = Palette.Cyan)
            list.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { t ->
                        var seen by remember { mutableStateOf(false) }
                        var lastTop by remember { mutableStateOf(-1f) }
                        val e = remember(t) { sampleEffect(t, 0) }
                        val more = EffectCatalog.styles(t).size - 1
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onPick(t) }
                                .onGloballyPositioned { c ->
                                    val b = c.boundsInWindow()
                                    val v = b.bottom > 0f && b.top < screenH
                                    if (kotlin.math.abs(b.top - lastTop) > 0.5f) { lastTop = b.top; scrollTick++ }
                                    if (v != seen) seen = v
                                    if (v) visible[t] = b.top * 10000f + b.left else visible.remove(t)
                                },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0E0A20))) {
                                if (seen) {
                                    com.loloapps.flowedit.ui.LivePreview(
                                        pictureUri = null, effects = listOf(e), pops = emptyList(),
                                        tSec = if (t in movers) (clock.value % 4f) else 1.7f,
                                        modifier = Modifier.fillMaxSize(), videoFrame = scene
                                    )
                                }
                                if (more > 0) {
                                    Text(
                                        "+$more", Modifier.align(Alignment.TopEnd).padding(4.dp)
                                            .background(Color(0xCC000000), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 1.dp),
                                        style = MaterialTheme.typography.labelSmall, color = Color(0xFF63E3FF)
                                    )
                                }
                            }
                            Text(t.label, style = MaterialTheme.typography.labelSmall, maxLines = 2, modifier = Modifier.padding(horizontal = 2.dp))
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
