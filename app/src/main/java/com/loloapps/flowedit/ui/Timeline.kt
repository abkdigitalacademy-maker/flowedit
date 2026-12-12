package com.loloapps.flowedit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.Cue
import com.loloapps.flowedit.SubtitleOps
import com.loloapps.flowedit.Wave
import kotlin.math.abs

private val Orange = Color(0xFFFF8A1E)

/**
 * The sound wave with the subtitles on it. The orange line is the playhead.
 * Drag the orange line, or drag either edge of the CHOSEN subtitle (only that one can be moved), or drag empty space to slide the view. Pinch to zoom.
 */
@Composable
fun StudioTimeline(
    cues: List<Cue>, wave: Wave?, durationMs: Long, posMs: Long, selected: Int, playing: Boolean,
    onSeek: (Long) -> Unit, onSelect: (Int) -> Unit,
    onDragBegin: () -> Unit, onDragEdge: (Int, Boolean, Long) -> Unit, onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var windowMs by remember { mutableLongStateOf(20_000L) }
    var viewStart by remember { mutableLongStateOf(0L) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    val cuesNow by rememberUpdatedState(cues)
    val posNow by rememberUpdatedState(posMs)
    val durNow by rememberUpdatedState(durationMs)
    val seek by rememberUpdatedState(onSeek)
    val select by rememberUpdatedState(onSelect)
    val begin by rememberUpdatedState(onDragBegin)
    val moveEdge by rememberUpdatedState(onDragEdge)
    val selNow by rememberUpdatedState(selected)
    val end by rememberUpdatedState(onDragEnd)

    // When the line leaves the view, show the next (or the earlier) stretch.
    // The view only moves by itself while the voice is playing (the page turns as the line reaches the right side),
    // or when the line is sent somewhere far away by a button. Scrolling and adjusting never get snapped back.
    var lastPos by remember { mutableLongStateOf(posMs) }
    LaunchedEffect(posMs) {
        val jumped = abs(posMs - lastPos) > 600L
        lastPos = posMs
        if (dragging) return@LaunchedEffect
        val outside = posMs > viewStart + windowMs || posMs < viewStart
        if (playing && posMs > viewStart + windowMs * 19 / 20 && posMs <= viewStart + windowMs * 2) {
            viewStart = (posMs - windowMs / 20).coerceAtLeast(0L)
        } else if (jumped && outside) {
            viewStart = (posMs - windowMs / 20).coerceAtLeast(0L)
        }
    }

    val layoutPaint = remember { android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE } }
    val layoutCache = remember { HashMap<String, android.text.StaticLayout>() }
    val textPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    }
    val rulerPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB9B3DA.toInt() }
    }

    Canvas(
        modifier
            .background(Color(0xFF120D28))
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slop = viewConfiguration.touchSlop
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val handle = 18.dp.toPx()
                    fun msAt(x: Float): Long = viewStart + (x / w * windowMs).toLong()
                    fun xAt(ms: Long): Float = (ms - viewStart).toFloat() / windowMs * w

                    var target = 0 // 0 = slide the view, 1 = orange line, 2 = start edge, 3 = end edge (of the chosen subtitle only)
                    var edge = -1
                    val sel = cuesNow.getOrNull(selNow)
                    var edgeDist = Float.MAX_VALUE
                    if (sel != null) {
                        val ds = abs(down.position.x - xAt(sel.startMs))
                        val de = abs(down.position.x - (xAt(sel.endMs) - 2.dp.toPx()))
                        if (ds <= de) { edgeDist = ds; target = 2 } else { edgeDist = de; target = 3 }
                        edge = selNow
                        if (edgeDist > 14.dp.toPx()) { target = 0; edge = -1 }
                    }
                    val lineDist = abs(down.position.x - xAt(posNow))
                    if (lineDist < handle && (target == 0 || lineDist < edgeDist)) { target = 1; edge = -1 }
                    var moved = false
                    var started = false
                    var travelled = 0f
                    try {
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            val z = event.calculateZoom()
                            val centre = event.calculateCentroid()
                            if (z != 1f && centre != Offset.Unspecified) {
                                val tCentre = msAt(centre.x)
                                windowMs = (windowMs / z).toLong().coerceIn(2_000L, 180_000L)
                                viewStart = (tCentre - (centre.x / w * windowMs).toLong()).coerceAtLeast(0L)
                            }
                            moved = true
                            event.changes.forEach { it.consume() }
                            continue
                        }
                        val ch = event.changes.firstOrNull() ?: break
                        val dx = ch.positionChange().x
                        travelled += abs(dx)
                        if (!moved && travelled > slop) moved = true
                        if (moved && pressed == 1) {
                            when (target) {
                                0 -> {
                                    val maxStart = (durNow - windowMs / 5).coerceAtLeast(0L)
                                    viewStart = (viewStart - (dx / w * windowMs).toLong()).coerceIn(0L, maxStart)
                                }
                                1 -> {
                                    if (!started) { dragging = true; started = true }
                                    if (ch.position.x > w * 0.94f) viewStart += windowMs / 50
                                    else if (ch.position.x < w * 0.06f) viewStart = (viewStart - windowMs / 50).coerceAtLeast(0L)
                                    seek(msAt(ch.position.x).coerceIn(0L, durNow))
                                }
                                else -> {
                                    if (!started) { begin(); started = true; dragging = true }
                                    moveEdge(edge, target == 3, msAt(ch.position.x))
                                }
                            }
                            ch.consume()
                        }
                    } while (event.changes.any { it.pressed })
                    } finally {
                        // even if the touch is cancelled half way, the page-following must come back
                        dragging = false
                    }

                    if (started && target >= 2) end()
                    dragging = false
                    if (!moved) {
                        val ms = msAt(down.position.x).coerceIn(0L, maxOf(durNow, 0L))
                        seek(ms)
                        select(SubtitleOps.indexAt(cuesNow, ms))
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val rulerH = 18.dp.toPx()
        val capH = 66.dp.toPx().coerceAtMost((h - rulerH) * 0.65f)
        val bodyH = h - rulerH
        val waveTop = capH
        val waveH = bodyH - capH
        val mid = waveTop + waveH / 2f
        fun x(ms: Long) = (ms - viewStart).toFloat() / windowMs * w

        // subtitle boxes on top: the text sits in its box, clipped to it
        textPaint.textSize = 11.dp.toPx()
        layoutPaint.textSize = 11.dp.toPx()
        if (layoutCache.size > 400) layoutCache.clear()
        cues.forEachIndexed { i, c ->
            val x0 = x(c.startMs)
            val x1 = x(c.endMs)
            if (x1 < 0f || x0 > w) return@forEachIndexed
            val on = i == selected
            val bw = maxOf(1f, x1 - x0 - 2.dp.toPx())
            drawRect(
                if (on) Color(0xFF2F46C8) else Color(0xFF1B2146),
                topLeft = Offset(x0, 0f), size = Size(bw, capH)
            )
            if (on) drawRect(Color.White, topLeft = Offset(x0, 0f), size = Size(bw, capH), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
            // thin edge on every box; the chosen box gets thick handles on both sides (the only ones that can be dragged)
            drawRect(
                if (on) Color.White else Color(0xFF7C93FF),
                topLeft = Offset(x0, 0f), size = Size(if (on) 8.dp.toPx() else 3.dp.toPx(), capH)
            )
            if (on) drawRect(Color.White, topLeft = Offset(x0 + bw - 8.dp.toPx(), 0f), size = Size(8.dp.toPx(), capH))
            val textW = (bw - 16.dp.toPx()).toInt()
            if (textW > 6.dp.toPx()) {
                val key = "$i|${c.text}|$textW"
                val layout = layoutCache.getOrPut(key) {
                    android.text.StaticLayout.Builder.obtain("${i + 1}  ${c.text}", 0, "${i + 1}  ${c.text}".length, layoutPaint, textW).build()
                }
                clipRect(x0 + 8.dp.toPx(), 0f, x0 + bw, capH) {
                    val cv = drawContext.canvas.nativeCanvas
                    cv.save()
                    cv.translate(x0 + 10.dp.toPx(), 6.dp.toPx())
                    layout.draw(cv)
                    cv.restore()
                }
            }
        }

        // sound wave below
        if (wave != null) {
            var px = 0f
            val stepPx = 2f
            while (px < w) {
                val t0 = viewStart + (px / w * windowMs).toLong()
                val t1 = viewStart + ((px + stepPx) / w * windowMs).toLong()
                val peak = wave.peak(t0, t1)
                val amp = Math.pow((peak * 4f).coerceAtMost(1f).toDouble(), 0.6).toFloat()
                val half = amp * waveH * 0.45f
                if (half > 0.5f) drawLine(Color(0xAA00D4FF), Offset(px, mid - half), Offset(px, mid + half), strokeWidth = stepPx)
                px += stepPx
            }
        }

        // ruler
        rulerPaint.textSize = 10.dp.toPx()
        val steps = longArrayOf(1000, 2000, 5000, 10_000, 30_000, 60_000, 120_000)
        val minGap = 70.dp.toPx()
        val tick = steps.firstOrNull { it.toFloat() / windowMs * w >= minGap } ?: 120_000L
        var t = (viewStart / tick) * tick
        while (t < viewStart + windowMs + tick) {
            val tx = x(t)
            drawLine(Color(0x66B9B3DA), Offset(tx, bodyH), Offset(tx, bodyH + 5.dp.toPx()), strokeWidth = 1f)
            val sec = t / 1000
            drawContext.canvas.nativeCanvas.drawText(String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60), tx + 3.dp.toPx(), h - 3.dp.toPx(), rulerPaint)
            t += tick
        }

        // the orange line with its round knob on top
        val px = x(posMs)
        if (px >= -20f && px <= w + 20f) {
            drawLine(Orange, Offset(px, 0f), Offset(px, bodyH), strokeWidth = 2.5.dp.toPx())
        }
    }
}
