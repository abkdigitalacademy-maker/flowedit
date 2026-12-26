package com.loloapps.flowedit.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedTextField
import com.loloapps.flowedit.MaskShape
import com.loloapps.flowedit.PhotoLayer
import com.loloapps.flowedit.PopFont
import com.loloapps.flowedit.StickerArt
import android.net.Uri
import com.loloapps.flowedit.PhotoEditorViewModel
import com.loloapps.flowedit.PhotoFilters
import com.loloapps.flowedit.PhotoRender
import com.loloapps.flowedit.PhotoState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CanvasShapes = listOf(
    "Original" to 0f, "1:1" to 1f, "4:5" to 0.8f, "9:16" to 9f / 16f, "16:9" to 16f / 9f,
    "3:4" to 0.75f, "4:3" to 4f / 3f, "2:3" to 2f / 3f, "3:2" to 1.5f, "21:9" to 21f / 9f
)
private val CropShapes = listOf(
    "Free" to 0f, "1:1" to 1f, "4:5" to 0.8f, "9:16" to 9f / 16f, "16:9" to 16f / 9f,
    "3:4" to 0.75f, "4:3" to 4f / 3f, "2:3" to 2f / 3f, "3:2" to 1.5f
)

private const val T_CANVAS = 0
private const val T_CROP = 1
private const val T_ROTATE = 2
private const val T_FILTER = 3
private const val T_ADJUST = 4
private const val T_BACK = 5
private const val T_EFFECT = 6
private const val T_TEXT = 7
private const val T_STICKER = 8
private const val T_OVERLAY = 9
private const val T_FRAME = 10
private const val T_MASK = 11
private const val T_PHOTO = 12
private const val T_CUT = 13

/** The Photo editor page: choose a photo, then change the canvas, crop, turn, filter, adjust and background. */
@Composable
fun PhotoEditorScreen(vm: PhotoEditorViewModel, onBack: () -> Unit, modifier: Modifier = Modifier, onUse: ((Uri) -> Unit)? = null) {
    val source by vm.source.collectAsState()
    val small by vm.small.collectAsState()
    val st by vm.state.collectAsState()
    val preview by vm.preview.collectAsState()
    val undoCount by vm.undoCount.collectAsState()
    val redoCount by vm.redoCount.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    val selected by vm.selected.collectAsState()
    var tool by remember { mutableIntStateOf(T_CANVAS) }
    var cropLock by remember { mutableStateOf(0f) }
    var askSave by remember { mutableStateOf(false) }
    // cut-out tool settings: 0 tap a colour, 1 erase brush, 2 restore brush
    var cutMode by remember { mutableIntStateOf(0) }
    var cutTol by remember { mutableFloatStateOf(40f) }
    var cutBrushSize by remember { mutableFloatStateOf(0.04f) }
    var cutConnected by remember { mutableStateOf(true) }
    var cutSoft by remember { mutableFloatStateOf(1f) }
    val cutSteps by vm.cutSteps.collectAsState()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.openPhoto(it) }
    val pickReplace = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.replacePhoto(it) }
    val pickOverlay = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.addPicture(it) }
    val pickOverlayReplace = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (selected != 0L) vm.replaceLayerPicture(selected, u) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (source != null) vm.close() else onBack() }) { Text(if (source != null) "‹ Photos" else "‹ Home") }
            Box(Modifier.weight(1f))
            if (source != null) {
                TextButton(onClick = { vm.undo() }, enabled = undoCount > 0) { Text("↶") }
                TextButton(onClick = { vm.redo() }, enabled = redoCount > 0) { Text("↷") }
                if (onUse != null) GlossButton(onClick = { vm.save(false, onUse) }, enabled = !busy) { Text("Use in scene") }
                else GlossButton(onClick = { askSave = true }, enabled = !busy) { Text("Save") }
            }
        }

        val src = source
        if (src == null) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Photo editor", style = MaterialTheme.typography.headlineSmall)
                Text("Make a picture look right before you use it in a video: canvas shape, crop, turn, filters, colours and background.", color = Palette.Muted)
                GlassCard {
                    Text("Start with a photo", style = MaterialTheme.typography.titleMedium)
                    GlossButton(onClick = { pick.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Choose a photo") }
                }
                GlassCard {
                    Text("Or start with an empty canvas", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossButton(onClick = { vm.newBlank(16f / 9f, 0xFFFFFFFF.toInt()) }) { Text("16:9") }
                        GlossButton(onClick = { vm.newBlank(9f / 16f, 0xFFFFFFFF.toInt()) }) { Text("9:16") }
                        GlossButton(onClick = { vm.newBlank(1f, 0xFFFFFFFF.toInt()) }) { Text("1:1") }
                    }
                }
                if (busy) CircularProgressIndicator()
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                val sm = small
                val pv = preview
                if (tool == T_CROP && sm != null) {
                    CropView(sm, st, cropLock) { l, t, r, b -> vm.edit("crop") { it.copy(cropL = l, cropT = t, cropR = r, cropB = b) } }
                } else if (tool == T_CUT && sm != null) {
                    CutView(sm, cutMode, cutBrushSize,
                        onTap = { fx, fy -> vm.cutColour(fx, fy, cutTol.toInt(), cutConnected, cutSoft.toInt()) },
                        onStroke = { pts -> vm.cutBrush(pts, cutBrushSize, cutMode == 1) })
                } else if (pv != null) {
                    val clear = !st.bgBlur && (st.bgColour ushr 24) == 0
                    Box(Modifier.fillMaxSize().then(if (clear) Modifier.checker() else Modifier)) {
                        Image(pv.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    }
                    if (tool == T_TEXT || tool == T_STICKER || tool == T_OVERLAY) {
                        LayerTouch(pv.width.toFloat() / pv.height, st, selected, vm)
                    }
                }
                if (busy) CircularProgressIndicator()
            }
            Column(Modifier.fillMaxWidth().heightIn(max = 250.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (tool) {
                    T_CANVAS -> CanvasPanel(vm, st)
                    T_CROP -> CropPanel(vm, st, src, cropLock) { cropLock = it }
                    T_ROTATE -> RotatePanel(vm, st)
                    T_FILTER -> FilterPanel(vm, st, small)
                    T_ADJUST -> AdjustPanel(vm, st)
                    T_EFFECT -> EffectPanel(vm, st)
                    T_TEXT -> TextPanel(vm, st, selected)
                    T_STICKER -> StickerPanel(vm, st, selected)
                    T_OVERLAY -> OverlayPanel(vm, st, selected, { pickOverlay.launch(arrayOf("image/*")) }, { pickOverlayReplace.launch(arrayOf("image/*")) })
                    T_FRAME -> FramePanel(vm, st)
                    T_MASK -> MaskPanel(vm, st)
                    T_PHOTO -> PhotoPanel(vm, st) { pickReplace.launch(arrayOf("image/*")) }
                    T_CUT -> CutPanel(vm, cutMode, { cutMode = it }, cutTol, { cutTol = it }, cutBrushSize, { cutBrushSize = it }, cutConnected, { cutConnected = it }, cutSoft, { cutSoft = it }, cutSteps)
                    else -> BackgroundPanel(vm, st)
                }
            }
            BarRow(null, { }) {
                ToolChip("▭", "Canvas", tool == T_CANVAS) { tool = T_CANVAS }
                ToolChip("✂", "Crop", tool == T_CROP) { tool = T_CROP }
                ToolChip("⟳", "Rotate", tool == T_ROTATE) { tool = T_ROTATE }
                ToolChip("🎞", "Filter", tool == T_FILTER) { tool = T_FILTER }
                ToolChip("🎨", "Adjust", tool == T_ADJUST) { tool = T_ADJUST }
                ToolChip("🌫", "Background", tool == T_BACK) { tool = T_BACK }
                ToolChip("✂️", "Cut-out", tool == T_CUT) { tool = T_CUT }
                ToolChip("✨", "Effects", tool == T_EFFECT) { tool = T_EFFECT }
                ToolChip("🔤", "Text", tool == T_TEXT) { tool = T_TEXT }
                ToolChip("⭐", "Stickers", tool == T_STICKER) { tool = T_STICKER }
                ToolChip("🖼", "Overlay", tool == T_OVERLAY) { tool = T_OVERLAY }
                ToolChip("🖼️", "Frame", tool == T_FRAME) { tool = T_FRAME }
                ToolChip("⬭", "Mask", tool == T_MASK) { tool = T_MASK }
                ToolChip("◐", "Photo", tool == T_PHOTO) { tool = T_PHOTO }
            }
        }
    }

    if (askSave) {
        AlertDialog(
            onDismissRequest = { askSave = false },
            title = { Text("Save the picture") },
            text = { Text("JPG is smaller. PNG keeps every detail and see-through parts (rounded corners, masks), but the file is bigger. The picture is saved in Pictures / FlowEdit Photos." + if (st.maskShape >= 0 || st.frameRound > 0.005f) " Your picture has see-through parts, so PNG is recommended." else if (!st.bgBlur && (st.bgColour ushr 24) == 0) " The background is see-through, so save as PNG to keep it." else "") },
            confirmButton = { TextButton(onClick = { askSave = false; vm.save(false) }) { Text("Save as JPG") } },
            dismissButton = { TextButton(onClick = { askSave = false; vm.save(true) }) { Text("Save as PNG") } }
        )
    }
    message?.let { m ->
        AlertDialog(
            onDismissRequest = { vm.dismissMessage() },
            title = { Text("Photo editor") },
            text = { Text(m) },
            confirmButton = { TextButton(onClick = { vm.dismissMessage() }) { Text("OK") } }
        )
    }
}

@Composable
private fun CanvasPanel(vm: PhotoEditorViewModel, st: PhotoState) {
    Text("Shape of the picture", style = MaterialTheme.typography.titleSmall)
    ChoiceRow(CanvasShapes.map { it.second }, st.ratio, { r -> CanvasShapes.first { it.second == r }.first }) { r -> vm.edit { it.copy(ratio = r) } }
    SwitchLine("Fill the whole canvas with the photo (edges are cut)", st.fill) { on -> vm.edit { it.copy(fill = on) } }
    Text("The space around the photo is filled by the Background tool.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}

@Composable
private fun CropPanel(vm: PhotoEditorViewModel, st: PhotoState, src: Bitmap, lock: Float, onLock: (Float) -> Unit) {
    Text("Drag the corners of the box on the photo. Drag inside it to move it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    ChoiceRow(CropShapes.map { it.second }, lock, { r -> CropShapes.first { it.second == r }.first }) { r ->
        onLock(r)
        if (r > 0f) vm.edit("croplock") { it.withCropShape(r, src.width.toFloat() / src.height) }
    }
    if (st.cropped) TextButton(onClick = { vm.edit { it.copy(cropL = 0f, cropT = 0f, cropR = 1f, cropB = 1f) } }) { Text("Reset the crop") }
}

@Composable
private fun RotatePanel(vm: PhotoEditorViewModel, st: PhotoState) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlossButton(onClick = { vm.edit { it.copy(quarter = (it.quarter + 3) % 4) } }) { Text("⟲ Left") }
        GlossButton(onClick = { vm.edit { it.copy(quarter = (it.quarter + 1) % 4) } }) { Text("⟳ Right") }
        GlossButton(onClick = { vm.edit { it.copy(flipH = !it.flipH) } }) { Text("⇆ Flip") }
    }
    LabeledSlider("Angle", "${st.angle.toInt()}°", st.angle, -45f..45f) { v -> vm.edit("angle") { it.copy(angle = v) } }
    LabeledSlider("Zoom", "${(st.zoom * 100).toInt()}%", st.zoom, 0.3f..3f) { v -> vm.edit("zoom") { it.copy(zoom = v) } }
    LabeledSlider("Move left / right", "${(st.panX * 100).toInt()}", st.panX, -1f..1f) { v -> vm.edit("panx") { it.copy(panX = v) } }
    LabeledSlider("Move up / down", "${(st.panY * 100).toInt()}", st.panY, -1f..1f) { v -> vm.edit("pany") { it.copy(panY = v) } }
    TextButton(onClick = { vm.edit { it.copy(quarter = 0, flipH = false, angle = 0f, zoom = 1f, panX = 0f, panY = 0f) } }) { Text("Reset") }
}

@Composable
private fun FilterPanel(vm: PhotoEditorViewModel, st: PhotoState, small: Bitmap?) {
    val thumbs by produceState<List<Bitmap>>(emptyList(), small) {
        value = if (small == null) emptyList() else withContext(Dispatchers.Default) { PhotoFilters.names.indices.map { PhotoRender.filterThumb(small, it) } }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PhotoFilters.names.forEachIndexed { i, name ->
            val on = st.filter == i
            Column(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable { vm.edit { it.copy(filter = i) } }
                    .border(if (on) 3.dp else 1.dp, if (on) Palette.Cyan else Color(0x66888888), RoundedCornerShape(10.dp)).padding(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val t = thumbs.getOrNull(i)
                if (t != null) Image(t.asImageBitmap(), null, Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                else Box(Modifier.size(72.dp).background(Color(0xFF222222)))
                Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
    if (st.filter != 0) LabeledSlider("Strength", "${(st.filterStrength * 100).toInt()}%", st.filterStrength, 0f..1f) { v -> vm.edit("fstrength") { it.copy(filterStrength = v) } }
}

@Composable
private fun AdjustPanel(vm: PhotoEditorViewModel, st: PhotoState) {
    LabeledSlider("Brightness", "${(st.brightness * 100).toInt()}", st.brightness, -0.5f..0.5f) { v -> vm.edit("bri") { it.copy(brightness = v) } }
    LabeledSlider("Contrast", "${(st.contrast * 100).toInt()}%", st.contrast, 0.5f..1.6f) { v -> vm.edit("con") { it.copy(contrast = v) } }
    LabeledSlider("Colour strength", "${(st.saturation * 100).toInt()}%", st.saturation, 0f..2f) { v -> vm.edit("sat") { it.copy(saturation = v) } }
    LabeledSlider("Warmth (cool to warm)", "${(st.warmth * 100).toInt()}", st.warmth, -1f..1f) { v -> vm.edit("warm") { it.copy(warmth = v) } }
    LabeledSlider("Sharpness", "${(st.sharpness * 100).toInt()}%", st.sharpness, 0f..1f) { v -> vm.edit("sharp") { it.copy(sharpness = v) } }
    LabeledSlider("Dark edges (vignette)", "${(st.vignette * 100).toInt()}%", st.vignette, 0f..1f) { v -> vm.edit("vig") { it.copy(vignette = v) } }
    TextButton(onClick = {
        vm.edit { it.copy(brightness = 0f, contrast = 1f, saturation = 1f, warmth = 0f, sharpness = 0f, vignette = 0f) }
    }) { Text("Reset adjustments") }
}

@Composable
private fun BackgroundPanel(vm: PhotoEditorViewModel, st: PhotoState) {
    SwitchLine("Blurred copy of the photo behind it", st.bgBlur) { on -> vm.edit { it.copy(bgBlur = on) } }
    if (st.bgBlur) {
        LabeledSlider("Blur", "${(st.bgBlurAmount * 100).toInt()}%", st.bgBlurAmount, 0f..1f) { v -> vm.edit("blur") { it.copy(bgBlurAmount = v) } }
    } else {
        Text("Colour behind the photo", style = MaterialTheme.typography.titleSmall)
        ColourRow(st.bgColour, false) { c -> vm.edit { it.copy(bgColour = c) } }
        TextButton(onClick = { vm.edit { it.copy(bgColour = 0x00000001) } }) { Text("▦ See-through (save as PNG)") }
    }
    Text("You see the background when the photo does not fill the canvas, for example in another shape.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}

@Composable
private fun SwitchLine(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = on, onCheckedChange = onChange)
    }
}

/** The biggest box of this shape (width / height in pixels), in the middle of the photo. */
private fun PhotoState.withCropShape(shape: Float, imgAspect: Float): PhotoState {
    val w: Float
    val h: Float
    if (shape >= imgAspect) { w = 1f; h = imgAspect / shape } else { h = 1f; w = shape / imgAspect }
    return copy(cropL = (1f - w) / 2f, cropT = (1f - h) / 2f, cropR = (1f + w) / 2f, cropB = (1f + h) / 2f)
}

private class FitBox(val x: Float, val y: Float, val w: Float, val h: Float)

private fun fitBox(sw: Float, sh: Float, aspect: Float): FitBox {
    val w: Float
    val h: Float
    if (aspect > sw / sh) { w = sw; h = sw / aspect } else { h = sh; w = sh * aspect }
    return FitBox((sw - w) / 2f, (sh - h) / 2f, w, h)
}

/** Dragging one corner of the crop box. The opposite corner stays where it is. */
private fun dragCorner(r: FloatArray, corner: Int, px: Float, py: Float, lock: Float, imgAspect: Float): FloatArray {
    val right = corner == 1 || corner == 3
    val down = corner >= 2
    val ax = if (right) r[0] else r[2]
    val ay = if (down) r[1] else r[3]
    val minS = 0.06f
    val maxW = if (right) 1f - ax else ax
    val maxH = if (down) 1f - ay else ay
    var dw = max(minS, (if (right) px - ax else ax - px))
    var dh = max(minS, (if (down) py - ay else ay - py))
    if (lock > 0f) {
        dh = dw * imgAspect / lock
        if (dh > maxH) { dh = maxH; dw = dh * lock / imgAspect }
        if (dw > maxW) { dw = maxW; dh = dw * imgAspect / lock }
    } else {
        dw = min(dw, maxW)
        dh = min(dh, maxH)
    }
    val mx = if (right) ax + dw else ax - dw
    val my = if (down) ay + dh else ay - dh
    return floatArrayOf(min(ax, mx), min(ay, my), max(ax, mx), max(ay, my))
}

@Composable
private fun CropView(bmp: Bitmap, st: PhotoState, lock: Float, onRect: (Float, Float, Float, Float) -> Unit) {
    val imgAspect = bmp.width.toFloat() / bmp.height
    val rect by rememberUpdatedState(floatArrayOf(st.cropL, st.cropT, st.cropR, st.cropB))
    val cb by rememberUpdatedState(onRect)
    val lockNow by rememberUpdatedState(lock)
    Box(Modifier.fillMaxSize()) {
        Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        Canvas(
            Modifier.fillMaxSize().pointerInput(imgAspect) {
                var mode = -1
                detectDragGestures(
                    onDragStart = { pos ->
                        val f = fitBox(size.width.toFloat(), size.height.toFloat(), imgAspect)
                        val r = rect
                        val pts = arrayOf(
                            Offset(f.x + r[0] * f.w, f.y + r[1] * f.h), Offset(f.x + r[2] * f.w, f.y + r[1] * f.h),
                            Offset(f.x + r[0] * f.w, f.y + r[3] * f.h), Offset(f.x + r[2] * f.w, f.y + r[3] * f.h)
                        )
                        val reach = 56.dp.toPx()
                        var best = -1
                        var bestD = reach
                        for (i in 0..3) {
                            val d = (pts[i] - pos).getDistance()
                            if (d < bestD) { bestD = d; best = i }
                        }
                        mode = if (best >= 0) best else if (pos.x >= pts[0].x && pos.x <= pts[3].x && pos.y >= pts[0].y && pos.y <= pts[3].y) 4 else -1
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val f = fitBox(size.width.toFloat(), size.height.toFloat(), imgAspect)
                        val r = rect
                        if (mode in 0..3) {
                            val nx = ((change.position.x - f.x) / f.w).coerceIn(0f, 1f)
                            val ny = ((change.position.y - f.y) / f.h).coerceIn(0f, 1f)
                            val n = dragCorner(r, mode, nx, ny, lockNow, imgAspect)
                            cb(n[0], n[1], n[2], n[3])
                        } else if (mode == 4) {
                            val w = r[2] - r[0]
                            val h = r[3] - r[1]
                            val l = (r[0] + drag.x / f.w).coerceIn(0f, 1f - w)
                            val t = (r[1] + drag.y / f.h).coerceIn(0f, 1f - h)
                            cb(l, t, l + w, t + h)
                        }
                    }
                )
            }
        ) {
            val f = fitBox(size.width, size.height, imgAspect)
            val l = f.x + st.cropL * f.w
            val t = f.y + st.cropT * f.h
            val r = f.x + st.cropR * f.w
            val b = f.y + st.cropB * f.h
            val dim = Color(0x99000000)
            drawRect(dim, Offset(f.x, f.y), Size(f.w, t - f.y))
            drawRect(dim, Offset(f.x, b), Size(f.w, f.y + f.h - b))
            drawRect(dim, Offset(f.x, t), Size(l - f.x, b - t))
            drawRect(dim, Offset(r, t), Size(f.x + f.w - r, b - t))
            drawRect(Color.White, Offset(l, t), Size(r - l, b - t), style = Stroke(2.dp.toPx()))
            val third = Color(0x88FFFFFF)
            for (k in 1..2) {
                drawLine(third, Offset(l + (r - l) * k / 3f, t), Offset(l + (r - l) * k / 3f, b), 1.dp.toPx())
                drawLine(third, Offset(l, t + (b - t) * k / 3f), Offset(r, t + (b - t) * k / 3f), 1.dp.toPx())
            }
            for (p in listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))) drawCircle(Color.White, 9.dp.toPx(), p)
        }
    }
}

// ---------------------------------------------------------------- Part 2: effects, text, stickers, overlay, frame, mask, photo

@Composable
private fun EffectPanel(vm: PhotoEditorViewModel, st: PhotoState) {
    val names = PhotoRender.effectNames
    ChoiceRow(names.indices.toList(), st.effect, { names[it] }) { i -> vm.edit { it.copy(effect = i) } }
    if (st.effect != 0) LabeledSlider("Amount", "${(st.effectAmount * 100).toInt()}%", st.effectAmount, 0f..1f) { v -> vm.edit("effamt") { it.copy(effectAmount = v) } }
    Text("Effects change the photo only, not the text and stickers on top of it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}

@Composable
private fun FramePanel(vm: PhotoEditorViewModel, st: PhotoState) {
    val names = listOf("None", "Border", "Double", "Polaroid")
    ChoiceRow(names.indices.toList(), st.frameStyle, { names[it] }) { i -> vm.edit { it.copy(frameStyle = i) } }
    if (st.frameStyle != 0) {
        LabeledSlider("Thickness", "${(st.frameWidth * 100).toInt()}", st.frameWidth, 0.01f..0.15f) { v -> vm.edit("framew") { it.copy(frameWidth = v) } }
        ColourRow(st.frameColour, false) { c -> vm.edit { it.copy(frameColour = c) } }
    }
    LabeledSlider("Round corners", "${(st.frameRound * 100).toInt()}", st.frameRound, 0f..0.5f) { v -> vm.edit("round") { it.copy(frameRound = v) } }
    Text("Rounded corners are see-through: save as PNG to keep them.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}

@Composable
private fun MaskPanel(vm: PhotoEditorViewModel, st: PhotoState) {
    val shapes = MaskShape.values()
    ChoiceRow((-1 until shapes.size).toList(), st.maskShape, { if (it < 0) "None" else shapes[it].label }) { i -> vm.edit { it.copy(maskShape = i) } }
    if (st.maskShape >= 0) {
        LabeledSlider("Size", "${(st.maskSize * 100).toInt()}%", st.maskSize, 0.1f..1.5f) { v -> vm.edit("masksize") { it.copy(maskSize = v) } }
        LabeledSlider("Soft edge", "${(st.maskFeather * 100).toInt()}", st.maskFeather, 0f..0.5f) { v -> vm.edit("maskfe") { it.copy(maskFeather = v) } }
        LabeledSlider("Move left / right", "${(st.maskX * 100).toInt()}", st.maskX, 0f..1f) { v -> vm.edit("maskx") { it.copy(maskX = v) } }
        LabeledSlider("Move up / down", "${(st.maskY * 100).toInt()}", st.maskY, 0f..1f) { v -> vm.edit("masky") { it.copy(maskY = v) } }
        SwitchLine("Hide the inside instead", st.maskInvert) { on -> vm.edit { it.copy(maskInvert = on) } }
        Text("Outside the shape is see-through: save as PNG to keep it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

@Composable
private fun PhotoPanel(vm: PhotoEditorViewModel, st: PhotoState, onReplace: () -> Unit) {
    LabeledSlider("Photo opacity", "${(st.photoOpacity * 100).toInt()}%", st.photoOpacity, 0f..1f) { v -> vm.edit("popacity") { it.copy(photoOpacity = v) } }
    GlossButton(onClick = onReplace) { Text("🔁 Replace the photo") }
    Text("Replace keeps everything you did: filters, text, stickers, frame. The crop starts again.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}

@Composable
private fun LayerChips(st: PhotoState, selected: Long, vm: PhotoEditorViewModel) {
    if (st.layers.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        st.layers.forEachIndexed { i, l ->
            val label = when (l.kind) {
                0 -> "T " + l.text.take(8)
                1 -> "★ " + (StickerArt.all.firstOrNull { it.id == l.sticker }?.icon ?: "")
                else -> "🖼 ${i + 1}"
            }
            androidx.compose.material3.FilterChip(selected = l.id == selected, onClick = { vm.select(l.id) }, label = { Text(label) })
        }
    }
}

/** Opacity, turn, flip, copy and delete for the selected layer. */
@Composable
private fun LayerControls(vm: PhotoEditorViewModel, l: PhotoLayer, showSize: Boolean) {
    if (showSize) LabeledSlider("Size", "${(l.size * 100).toInt()}%", l.size, (if (l.kind == 0) 0.3f else 0.05f)..(if (l.kind == 0) 5f else 1.6f)) { v -> vm.editLayer(l.id, "size") { it.copy(size = v) } }
    LabeledSlider("Turn", "${l.rot.toInt()}°", l.rot, -180f..180f) { v -> vm.editLayer(l.id, "rot") { it.copy(rot = v) } }
    LabeledSlider("Opacity", "${(l.opacity * 100).toInt()}%", l.opacity, 0.05f..1f) { v -> vm.editLayer(l.id, "op") { it.copy(opacity = v) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (l.kind != 0) GlossButton(onClick = { vm.editLayer(l.id) { it.copy(flip = !it.flip) } }) { Text("⇆ Flip") }
        GlossButton(onClick = { vm.duplicateLayer(l.id) }) { Text("⧉ Copy") }
        GlossButton(onClick = { vm.deleteLayer(l.id) }) { Text("✕ Delete") }
    }
}

@Composable
private fun TextPanel(vm: PhotoEditorViewModel, st: PhotoState, selected: Long) {
    GlossButton(onClick = { vm.addText() }) { Text("＋ Add text") }
    LayerChips(st, selected, vm)
    val l = st.layers.firstOrNull { it.id == selected && it.kind == 0 }
    if (l == null) {
        Text("Add text, or pick one above. Drag it on the picture to move it, pinch to make it bigger and turn it.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        return
    }
    OutlinedTextField(l.text, { v -> vm.editLayer(l.id, "text") { it.copy(text = v) } }, Modifier.fillMaxWidth())
    val fonts = PopFont.values().toList()
    ChoiceRow(fonts, fonts[l.font.coerceIn(0, fonts.size - 1)], { it.label }) { f -> vm.editLayer(l.id) { it.copy(font = f.ordinal) } }
    Text("Letter colour", style = MaterialTheme.typography.titleSmall)
    ColourRow(l.colour, false) { c -> vm.editLayer(l.id) { it.copy(colour = c) } }
    SwitchLine("Outline", l.edge) { on -> vm.editLayer(l.id) { it.copy(edge = on) } }
    if (l.edge) ColourRow(l.edgeColour, false) { c -> vm.editLayer(l.id) { it.copy(edgeColour = c) } }
    SwitchLine("Shadow", l.shadow) { on -> vm.editLayer(l.id) { it.copy(shadow = on) } }
    SwitchLine("Box behind the text", l.box) { on -> vm.editLayer(l.id) { it.copy(box = on) } }
    if (l.box) ColourRow(l.boxColour, false) { c -> vm.editLayer(l.id) { it.copy(boxColour = c) } }
    LayerControls(vm, l, true)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun StickerPanel(vm: PhotoEditorViewModel, st: PhotoState, selected: Long) {
    var query by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(StickerArt.categories.first()) }
    LayerChips(st, selected, vm)
    val l = st.layers.firstOrNull { it.id == selected && it.kind == 1 }
    if (l != null) LayerControls(vm, l, true)
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search stickers") })
    if (query.isBlank()) ChoiceRow(StickerArt.categories, cat, { it }) { cat = it }
    val list = if (query.isBlank()) StickerArt.all.filter { it.cat == cat } else StickerArt.search(query)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        list.take(80).forEach { d -> StickerTile(d) { vm.addSticker(d.id) } }
    }
    Text("Tap a sticker to add it. Drag it on the picture, pinch to resize and turn.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}

@Composable
private fun OverlayPanel(vm: PhotoEditorViewModel, st: PhotoState, selected: Long, onAdd: () -> Unit, onReplace: () -> Unit) {
    GlossButton(onClick = onAdd) { Text("＋ Add a picture on top") }
    LayerChips(st, selected, vm)
    val l = st.layers.firstOrNull { it.id == selected && it.kind == 2 }
    if (l == null) {
        Text("Add another picture (for example a logo or a cut-out PNG) on top of the photo. Drag it, pinch to resize and turn.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        return
    }
    GlossButton(onClick = onReplace) { Text("🔁 Replace this picture") }
    LayerControls(vm, l, true)
}

/** Touch on the picture: tap picks the closest text, sticker or picture; drag moves it; pinch resizes and turns it. */
@Composable
private fun LayerTouch(aspect: Float, st: PhotoState, selected: Long, vm: PhotoEditorViewModel) {
    val layers by rememberUpdatedState(st.layers)
    val sel by rememberUpdatedState(selected)
    Canvas(
        Modifier.fillMaxSize()
            .pointerInput(aspect) {
                detectTapGestures { pos ->
                    val f = fitBox(size.width.toFloat(), size.height.toFloat(), aspect)
                    val nx = (pos.x - f.x) / f.w
                    val ny = (pos.y - f.y) / f.h
                    var best = 0L
                    var bestD = 0.22f
                    for (l in layers) {
                        val d = kotlin.math.hypot(l.x - nx, l.y - ny)
                        if (d < bestD) { bestD = d; best = l.id }
                    }
                    vm.select(best)
                }
            }
            .pointerInput(aspect) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    val id = sel
                    if (id != 0L) {
                        val f = fitBox(size.width.toFloat(), size.height.toFloat(), aspect)
                        vm.editLayer(id, "move") { l ->
                            l.copy(
                                x = (l.x + pan.x / f.w).coerceIn(0f, 1f), y = (l.y + pan.y / f.h).coerceIn(0f, 1f),
                                size = (l.size * zoom).coerceIn(if (l.kind == 0) 0.3f else 0.05f, if (l.kind == 0) 5f else 1.6f),
                                rot = l.rot + rotation
                            )
                        }
                    }
                }
            }
    ) {
        val l = layers.firstOrNull { it.id == sel } ?: return@Canvas
        val f = fitBox(size.width, size.height, aspect)
        val c = Offset(f.x + l.x * f.w, f.y + l.y * f.h)
        drawCircle(Color.White, 16.dp.toPx(), c, style = Stroke(2.dp.toPx()))
        drawCircle(Color(0xFF00BCD4), 4.dp.toPx(), c)
    }
}

/** Small pictures of the stickers, made once and kept. */
private object StickerThumbs {
    private val cache = java.util.concurrent.ConcurrentHashMap<Int, Bitmap>()
    fun get(id: Int): Bitmap? {
        cache[id]?.let { return it }
        val big = com.loloapps.flowedit.StickerArt.frames(com.loloapps.flowedit.Pop(id = 0L, kind = com.loloapps.flowedit.PopKind.ARROW, shape = id)).firstOrNull() ?: return null
        val small = Bitmap.createScaledBitmap(big, 96, 96, true)
        cache[id] = small
        return small
    }
}

@Composable
private fun StickerTile(d: StickerArt.Def, onClick: () -> Unit) {
    val bmp by produceState<Bitmap?>(null, d.id) { value = withContext(Dispatchers.Default) { try { StickerThumbs.get(d.id) } catch (e: Throwable) { null } } }
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Card).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), d.name, Modifier.fillMaxSize().padding(4.dp))
        else Text(d.icon, style = MaterialTheme.typography.titleLarge)
    }
}


/** A grey-and-white chessboard behind a see-through picture. */
private fun Modifier.checker(): Modifier = this.drawBehind {
    val step = 14.dp.toPx()
    val a = Color(0xFF3A3A3A)
    val b = Color(0xFF555555)
    drawRect(a)
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else step
        while (x < size.width) { drawRect(b, Offset(x, y), Size(step, step)); x += step * 2 }
        y += step; row++
    }
}

/** The cut-out tool's picture: the photo as it is (no crop or turn), on a chessboard, tap to remove a colour or paint with the brush. */
@Composable
private fun CutView(bmp: Bitmap, mode: Int, brushFrac: Float, onTap: (Float, Float) -> Unit, onStroke: (List<Pair<Float, Float>>) -> Unit) {
    val aspect = bmp.width.toFloat() / bmp.height
    val tapNow by rememberUpdatedState(onTap)
    val strokeNow by rememberUpdatedState(onStroke)
    val brushNow by rememberUpdatedState(brushFrac)
    var live by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val img = remember(bmp) { bmp.asImageBitmap() }
    Box(Modifier.fillMaxSize().checker()) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(mode, aspect) {
                if (mode == 0) {
                    detectTapGestures { pos ->
                        val f = fitBox(size.width.toFloat(), size.height.toFloat(), aspect)
                        val fx = (pos.x - f.x) / f.w
                        val fy = (pos.y - f.y) / f.h
                        if (fx in 0f..1f && fy in 0f..1f) tapNow(fx, fy)
                    }
                } else {
                    detectDragGestures(
                        onDragStart = { pos -> live = listOf(pos) },
                        onDrag = { change, _ -> change.consume(); live = live + change.position },
                        onDragEnd = {
                            val f = fitBox(size.width.toFloat(), size.height.toFloat(), aspect)
                            val pts = live.map { ((it.x - f.x) / f.w).coerceIn(0f, 1f) to ((it.y - f.y) / f.h).coerceIn(0f, 1f) }
                            live = emptyList()
                            if (pts.isNotEmpty()) strokeNow(pts)
                        },
                        onDragCancel = { live = emptyList() }
                    )
                }
            }
        ) {
            val f = fitBox(size.width, size.height, aspect)
            drawImage(img, dstOffset = androidx.compose.ui.unit.IntOffset(f.x.toInt(), f.y.toInt()), dstSize = androidx.compose.ui.unit.IntSize(f.w.toInt().coerceAtLeast(1), f.h.toInt().coerceAtLeast(1)))
            if (live.isNotEmpty()) {
                val r = brushNow * max(f.w, f.h)
                val col = if (mode == 1) Color(0x88FF4444) else Color(0x8844FF88)
                for (k in 1 until live.size) drawLine(col, live[k - 1], live[k], strokeWidth = r * 2f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(col, r, live.last())
            }
        }
    }
}

@Composable
private fun CutPanel(
    vm: PhotoEditorViewModel, mode: Int, onMode: (Int) -> Unit, tol: Float, onTol: (Float) -> Unit,
    brush: Float, onBrush: (Float) -> Unit, connected: Boolean, onConnected: (Boolean) -> Unit,
    soft: Float, onSoft: (Float) -> Unit, steps: Int
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("🎯 Tap a colour", "🧽 Erase", "↺ Bring back").forEachIndexed { i, label ->
            if (mode == i) GlossButton(onClick = { onMode(i) }) { Text(label, maxLines = 1) }
            else androidx.compose.material3.OutlinedButton(onClick = { onMode(i) }) { Text(label, maxLines = 1) }
        }
    }
    when (mode) {
        0 -> {
            Text("Tap the background on the picture. It is removed.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            LabeledSlider("How similar", "${tol.toInt()}", tol, 5f..150f) { onTol(it) }
            SwitchLine("Only the part that touches where I tapped", connected) { onConnected(it) }
        }
        else -> {
            Text(if (mode == 1) "Drag over what you want to remove." else "Drag over what you removed by mistake.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            LabeledSlider("Brush size", "${(brush * 100).toInt()}", brush, 0.01f..0.15f) { onBrush(it) }
        }
    }
    if (mode == 0) LabeledSlider("Soft edge", "${soft.toInt()}", soft, 0f..4f) { onSoft(it.toInt().toFloat()) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        GlossButton(onClick = { vm.cutCorners(tol.toInt(), soft.toInt()) }) { Text("⚡ Remove plain background", maxLines = 1) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = { vm.cutUndo() }, enabled = steps > 0) { Text("↶ Undo cut-out step") }
        TextButton(onClick = { vm.cutRestoreAll() }, enabled = steps > 0) { Text("Bring back the whole photo") }
    }
    Text("The removed part becomes see-through. Under Background, choose See-through, and save as PNG. The cut-out steps are separate from the ↶ ↷ buttons at the top (3 steps are kept).", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
}
