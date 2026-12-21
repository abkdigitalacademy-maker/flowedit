package com.loloapps.flowedit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.Effect
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where a pop is on the preview, in pixels of the preview. [angle] is in degrees. */
data class PopBox(val id: Long, val cx: Float, val cy: Float, val w: Float, val h: Float, val angle: Float)

private fun popQuad(b: PopBox, pad: Float): List<Offset> {
    val a = b.angle * 0.0174533f
    val c = cos(a)
    val s = sin(a)
    val hw = b.w / 2f + pad
    val hh = b.h / 2f + pad
    fun at(dx: Float, dy: Float) = Offset(b.cx + dx * c - dy * s, b.cy + dx * s + dy * c)
    return listOf(at(-hw, -hh), at(hw, -hh), at(hw, hh), at(-hw, hh))
}

private fun areaLimited(e: Effect) = e.brush.isNotEmpty() || e.w < 0.97f || e.h < 0.97f

private fun effectQuad(e: Effect, w: Float, h: Float): List<Offset> {
    if (e.brush.size >= 2) {
        var x0 = 1f; var x1 = 0f; var y0 = 1f; var y1 = 0f
        for (k in 0 until e.brush.size / 2) {
            x0 = minOf(x0, e.brush[k * 2]); x1 = maxOf(x1, e.brush[k * 2])
            y0 = minOf(y0, e.brush[k * 2 + 1]); y1 = maxOf(y1, e.brush[k * 2 + 1])
        }
        val r = e.brushW / 2f * h
        val l = x0 * w - r; val rr = x1 * w + r; val t = y0 * h - r; val b = y1 * h + r
        return listOf(Offset(l, t), Offset(rr, t), Offset(rr, b), Offset(l, b))
    }
    val cs = e.corners()
    return listOf(Offset(cs[0] * w, cs[1] * h), Offset(cs[2] * w, cs[3] * h), Offset(cs[4] * w, cs[5] * h), Offset(cs[6] * w, cs[7] * h))
}

/** True if [o] is inside the four-cornered shape (corners in order around it). */
private fun inQuad(o: Offset, q: List<Offset>): Boolean {
    var pos = 0
    var neg = 0
    for (k in 0 until 4) {
        val a = q[k]
        val b = q[(k + 1) % 4]
        val cross = (b.x - a.x) * (o.y - a.y) - (b.y - a.y) * (o.x - a.x)
        if (cross > 0f) pos++ else if (cross < 0f) neg++
    }
    return pos == 0 || neg == 0
}

private fun hitPop(b: PopBox, o: Offset): Boolean = inQuad(o, popQuad(b, 10f))

/**
 * The CapCut-style frame on the preview. Tap a pop or an effect to choose it. Then:
 * X (top left) removes it, the double square (top right) copies it, the pencil (bottom left) edits it,
 * and the round arrow (bottom right) is dragged to make it bigger and turn it. Drag the inside to move it.
 */
@Composable
fun SelectionLayer(
    boxes: List<PopBox>, effects: List<Effect>,
    selPop: Long?, selEffect: Long?,
    isText: Boolean, canScale: Boolean,
    onSelectPop: (Long) -> Unit, onSelectEffect: (Long) -> Unit, onClear: () -> Unit, onTapSelectedText: () -> Unit,
    onMove: (Float, Float) -> Unit, onScaleTurn: (Float, Float) -> Unit,
    onDelete: () -> Unit, onDuplicate: () -> Unit, onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    showCopyDelete: Boolean = true
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val fw = size.width.toFloat()
    val fh = size.height.toFloat()
    val quad: List<Offset>? = when {
        fw <= 0f -> null
        selPop != null -> boxes.firstOrNull { it.id == selPop }?.let { popQuad(it, 6f) }
        selEffect != null -> effects.firstOrNull { it.id == selEffect }?.let { effectQuad(it, fw, fh) }
        else -> null
    }
    val quadNow by rememberUpdatedState(quad)
    val boxesNow by rememberUpdatedState(boxes)
    val effectsNow by rememberUpdatedState(effects)
    val moveNow by rememberUpdatedState(onMove)
    val scaleNow by rememberUpdatedState(onScaleTurn)
    val selectPopNow by rememberUpdatedState(onSelectPop)
    val selectEffectNow by rememberUpdatedState(onSelectEffect)
    val clearNow by rememberUpdatedState(onClear)
    val textTapNow by rememberUpdatedState(onTapSelectedText)
    val isTextNow by rememberUpdatedState(isText)
    val canScaleNow by rememberUpdatedState(canScale)
    val sizeNow by rememberUpdatedState(size)
    val density = LocalDensity.current
    val r = with(density) { 16.dp.toPx() }

    Box(
        modifier.fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    val q = quadNow
                    if (q != null && inQuad(o, q)) {
                        if (isTextNow) textTapNow()
                        return@detectTapGestures
                    }
                    val hit = boxesNow.lastOrNull { hitPop(it, o) }
                    if (hit != null) { selectPopNow(hit.id); return@detectTapGestures }
                    val ef = effectsNow.lastOrNull { areaLimited(it) && inQuad(o, effectQuad(it, sizeNow.width.toFloat(), sizeNow.height.toFloat())) }
                    if (ef != null) { selectEffectNow(ef.id); return@detectTapGestures }
                    clearNow()
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val q = quadNow
                    if (q == null || !inQuad(down.position, q)) return@awaitEachGesture
                    val centre = Offset((q[0].x + q[1].x + q[2].x + q[3].x) / 4f, (q[0].y + q[1].y + q[2].y + q[3].y) / 4f)
                    val onHandle = canScaleNow && (down.position - q[2]).getDistance() <= r * 1.7f
                    if (onHandle) {
                        var last = down.position - centre
                        do {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull()
                            if (c != null) {
                                val v = c.position - centre
                                val l0 = last.getDistance()
                                val l1 = v.getDistance()
                                if (l0 > 8f && l1 > 8f) {
                                    scaleNow(l1 / l0, (atan2(v.y, v.x) - atan2(last.y, last.x)) * 57.29578f)
                                    last = v
                                }
                                c.consume()
                            }
                        } while (ev.changes.any { it.pressed })
                        return@awaitEachGesture
                    }
                    var moved = 0f
                    var active = false
                    do {
                        val ev = awaitPointerEvent()
                        val pan = ev.calculatePan()
                        val zoom = ev.calculateZoom()
                        val rot = ev.calculateRotation()
                        if (!active) {
                            moved += pan.getDistance()
                            if (moved > viewConfiguration.touchSlop || (ev.changes.size > 1 && (zoom != 1f || rot != 0f))) active = true
                        } else {
                            val w = sizeNow.width.toFloat()
                            val h = sizeNow.height.toFloat()
                            if (pan != Offset.Zero && w > 0f && h > 0f) moveNow(pan.x / w, pan.y / h)
                            if ((zoom != 1f || rot != 0f) && canScaleNow) scaleNow(zoom, rot)
                            ev.changes.forEach { it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                }
            }
    ) {
        val q = quad
        if (q != null) {
            Canvas(Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(q[0].x, q[0].y); lineTo(q[1].x, q[1].y); lineTo(q[2].x, q[2].y); lineTo(q[3].x, q[3].y); close()
                }
                drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(width = 4.dp.toPx()))
                drawPath(path, Color.White, style = Stroke(width = 2.dp.toPx()))
            }
            val keep = fun(o: Offset) = Offset(o.x.coerceIn(r, (fw - r).coerceAtLeast(r)), o.y.coerceIn(r, (fh - r).coerceAtLeast(r)))
            if (showCopyDelete) FrameButtonContent(keep(q[0]), r, Color(0xFFE5484D), onDelete) { Text("✕", color = Color.White) }
            if (showCopyDelete) FrameButtonContent(keep(q[1]), r, Color(0xFF3A5BFF), onDuplicate) {
                Canvas(Modifier.size(16.dp)) {
                    val sw = 1.6.dp.toPx()
                    drawRect(Color.White, topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(this.size.width * 0.65f, this.size.height * 0.65f), style = Stroke(sw))
                    drawRect(Color.White, topLeft = Offset(this.size.width * 0.35f, this.size.height * 0.35f), size = androidx.compose.ui.geometry.Size(this.size.width * 0.65f, this.size.height * 0.65f), style = Stroke(sw))
                }
            }
            FrameButtonContent(keep(q[3]), r, Color(0xFF3A5BFF), onEdit) { Text("✏", color = Color.White) }
            if (canScale) FrameButtonContent(keep(q[2]), r, Color(0xFF00A8C8), null) { Text("⤢", color = Color.White) }
        }
    }
}

@Composable
private fun FrameButtonContent(at: Offset, r: Float, bg: Color, onClick: (() -> Unit)?, content: @Composable () -> Unit) {
    Box(
        Modifier.offset { IntOffset((at.x - r).roundToInt(), (at.y - r).roundToInt()) }
            .size(32.dp).clip(CircleShape).background(bg)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) { content() }
}
