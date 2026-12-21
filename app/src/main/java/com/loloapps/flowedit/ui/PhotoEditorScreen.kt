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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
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

/** The Photo editor page: choose a photo, then change the canvas, crop, turn, filter, adjust and background. */
@Composable
fun PhotoEditorScreen(vm: PhotoEditorViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val source by vm.source.collectAsState()
    val small by vm.small.collectAsState()
    val st by vm.state.collectAsState()
    val preview by vm.preview.collectAsState()
    val undoCount by vm.undoCount.collectAsState()
    val redoCount by vm.redoCount.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    var tool by remember { mutableIntStateOf(T_CANVAS) }
    var cropLock by remember { mutableStateOf(0f) }
    var askSave by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.openPhoto(it) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (source != null) vm.close() else onBack() }) { Text(if (source != null) "‹ Photos" else "‹ Home") }
            Box(Modifier.weight(1f))
            if (source != null) {
                TextButton(onClick = { vm.undo() }, enabled = undoCount > 0) { Text("↶") }
                TextButton(onClick = { vm.redo() }, enabled = redoCount > 0) { Text("↷") }
                GlossButton(onClick = { askSave = true }, enabled = !busy) { Text("Save") }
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
                } else if (pv != null) {
                    Image(pv.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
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
            }
        }
    }

    if (askSave) {
        AlertDialog(
            onDismissRequest = { askSave = false },
            title = { Text("Save the picture") },
            text = { Text("JPG is smaller. PNG keeps every detail but the file is bigger. The picture is saved in Pictures / FlowEdit Photos.") },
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
