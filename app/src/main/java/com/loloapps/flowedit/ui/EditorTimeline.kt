package com.loloapps.flowedit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.padding
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.TransitionType
import com.loloapps.flowedit.clock
import com.loloapps.flowedit.sceneIndexAt
import com.loloapps.flowedit.transitionInto
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** The tracks of the timeline. */
object Lane {
    const val PICTURES = 0
    const val EFFECTS = 1
    const val POPS = 2
    const val OVERLAY = 3
    const val TEXT = 4
    const val VOICE = 5
    const val SOUNDS = 6
    const val CAPTION = 7
}

/** Which track a pop sits on: text, overlay pictures, or stickers and drawings. */
private fun popLane(k: PopKind): Int = when (k) { PopKind.TEXT -> Lane.TEXT; PopKind.PICTURE -> Lane.OVERLAY; else -> Lane.POPS }

private val laneHeights = listOf(58f, 32f, 32f, 32f, 32f, 42f, 32f, 32f)
private val laneIcons = listOf("🖼", "✨", "⭐", "🌄", "🅰", "🎙", "🔊", "CC")
private const val RULER = 16f
private const val GAP = 3f

private class Blk(val lane: Int, val scene: Int, val id: Long, val startMs: Long, val endMs: Long)

/** Every block you can drag: sounds, pops, text and effects (their start is counted inside their scene). */
private fun blocksOf(p: Project): List<Blk> {
    val out = ArrayList<Blk>()
    val sc = p.scenes
    for ((si, list) in p.sceneSounds) { val s = sc.getOrNull(si) ?: continue; for (c in list) { val a = s.startMs + (c.atSec * 1000f).toLong(); out.add(Blk(Lane.SOUNDS, si, c.id, a, a + (if (c.durSec > 0f) (c.durSec * 1000f).toLong() else 900L))) } }
    for ((si, list) in p.scenePops) {
        val s = sc.getOrNull(si) ?: continue
        for (c in list) { val a = s.startMs + (c.startSec * 1000f).toLong(); out.add(Blk(popLane(c.kind), si, c.id, a, a + (c.durSec * 1000f).toLong().coerceAtLeast(300L))) }
    }
    for ((si, list) in p.sceneEffects) {
        val s = sc.getOrNull(si) ?: continue
        for (c in list) { val a = s.startMs + (c.startSec * 1000f).toLong(); out.add(Blk(Lane.EFFECTS, si, c.id, a, if (c.durSec <= 0f) s.endMs else a + (c.durSec * 1000f).toLong())) }
    }
    return out
}

private fun DrawScope.timelineBar(x0: Float, x1: Float, top: Float, h: Float, color: Color, label: String?, paint: android.graphics.Paint, handles: Boolean = false, outline: Boolean = false) {
    if (x1 < 0f || x0 > size.width) return
    val w = max(3f, x1 - x0)
    drawRoundRect(color, topLeft = Offset(x0, top), size = Size(w, h), cornerRadius = CornerRadius(5.dp.toPx()))
    if (outline) drawRoundRect(Color.White, topLeft = Offset(x0, top), size = Size(w, h), cornerRadius = CornerRadius(5.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
    if (handles && w > 24.dp.toPx()) {
        val hw = 5.dp.toPx(); val hh = h * 0.5f
        drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(x0 + 3.dp.toPx(), top + (h - hh) / 2f), Size(hw, hh), CornerRadius(2.dp.toPx()))
        drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(x0 + w - 3.dp.toPx() - hw, top + (h - hh) / 2f), Size(hw, hh), CornerRadius(2.dp.toPx()))
    }
    if (label != null && w > 48.dp.toPx()) {
        clipRect(x0 + 12.dp.toPx(), top, x0 + w - 12.dp.toPx(), top + h) {
            drawContext.canvas.nativeCanvas.drawText(label.take(40), max(x0, 0f) + 14.dp.toPx(), top + h / 2f + 4.dp.toPx(), paint)
        }
    }
}

/**
 * The timeline: one white line (the playhead) stays in the middle, and the tracks slide under it.
 * Drag to move through the video, pinch to zoom, tap a track to open its tools, tap the small
 * button between two pictures to choose the transition.
 */
@Composable
fun EditorTimeline(
    p: Project, posMs: Long, current: Int,
    onSeek: (Long) -> Unit, onPause: () -> Unit,
    onPick: (lane: Int, scene: Int, junction: Boolean) -> Unit,
    onMoveBlock: (lane: Int, scene: Int, id: Long, offsetSec: Float) -> Unit = { _, _, _, _ -> },
    onTapBlock: (lane: Int, scene: Int, id: Long) -> Unit = { _, _, _ -> },
    onResizeBlock: (lane: Int, scene: Int, id: Long, offsetSec: Float, lengthSec: Float) -> Unit = { _, _, _, _, _ -> },
    voiceWave: com.loloapps.flowedit.Wave? = null,
    selectedId: Long = Long.MIN_VALUE,
    selectedScene: Int = -1,
    fileLabels: Boolean = false,
    modifier: Modifier = Modifier
) {
    val onPickNow by rememberUpdatedState(onPick)
    val onSeekNow by rememberUpdatedState(onSeek)
    val onPauseNow by rememberUpdatedState(onPause)
    val onMoveNow by rememberUpdatedState(onMoveBlock)
    val onTapNow by rememberUpdatedState(onTapBlock)
    val onResizeNow by rememberUpdatedState(onResizeBlock)
    var dragMode by remember { mutableIntStateOf(0) }
    var tapped by remember { mutableIntStateOf(-1) }
    var dragId by remember { mutableLongStateOf(Long.MIN_VALUE) }
    var dragLane by remember { mutableIntStateOf(-1) }
    var dragDeltaMs by remember { mutableLongStateOf(0L) }
    // after a quick swipe the timeline keeps gliding and slows down, like CapCut
    var flingV by remember { mutableFloatStateOf(0f) }
    var flingKey by remember { mutableIntStateOf(0) }
    val scenes = p.scenes
    var dpPerSec by remember { mutableFloatStateOf(34f) }
    val density = LocalDensity.current
    val pxPerSec = with(density) { dpPerSec.dp.toPx() }
    val paint = remember {
        android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.WHITE }
    }
    val rulerPaint = remember {
        android.graphics.Paint().apply { isAntiAlias = true; color = 0xFFB9B3DA.toInt() }
    }
    // a track only shows when the project really uses that kind of element
    val on = booleanArrayOf(
        true,
        p.sceneEffects.values.any { it.isNotEmpty() },
        p.scenePops.values.any { l -> l.any { it.kind == PopKind.ARROW } },
        p.scenePops.values.any { l -> l.any { it.kind == PopKind.PICTURE } },
        p.scenePops.values.any { l -> l.any { it.kind == PopKind.TEXT } },
        p.voiceMs > 0L || p.audio.music != null,
        p.sceneSounds.values.any { it.isNotEmpty() } || p.audio.transitionSound != null,
        p.captions.on && p.cues.isNotEmpty()
    )
    val hs = laneHeights.mapIndexed { i, h -> if (on[i]) h else 0f }
    val gaps = on.map { if (it) GAP else 0f }
    val total = hs.sum() + RULER + GAP + gaps.sum()

    val latest = rememberUpdatedState(Triple(p, posMs, pxPerSec))
    LaunchedEffect(flingKey) {
        val v = flingV
        if (v == 0f) return@LaunchedEffect
        var last = 0f
        var pos = latest.value.second.toFloat()
        androidx.compose.animation.core.AnimationState(0f, v).animateDecay(exponentialDecay<Float>(frictionMultiplier = 1.4f, absVelocityThreshold = 20f)) {
            val d = value - last
            last = value
            pos -= d / latest.value.third * 1000f
            onSeekNow(pos.toLong().coerceAtLeast(0L))
        }
    }

    Row(modifier.fillMaxWidth().height(total.dp)) {
        // small icons on the left tell which track is which
        Column(Modifier.width(24.dp)) {
            Box(Modifier.height((RULER + GAP).dp))
            laneHeights.forEachIndexed { i, _ ->
                if (on[i]) {
                    Box(Modifier.height(hs[i].dp).width(24.dp), contentAlignment = Alignment.Center) { Text(laneIcons[i], fontSize = 11.sp) }
                    Box(Modifier.height(GAP.dp))
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxSize().clipToBounds().background(Palette.Bar.copy(alpha = 0.6f))) {
            val widthPx = with(density) { maxWidth.toPx() }
            val cx = widthPx / 2f
            fun xOf(ms: Long): Float = cx + (ms - posMs) / 1000f * pxPerSec
            val rulerPx = with(density) { (RULER + GAP).dp.toPx() }
            val laneTop = FloatArray(laneHeights.size)
            var acc = rulerPx
            for (i in laneHeights.indices) {
                laneTop[i] = acc
                acc += with(density) { (hs[i] + gaps[i]).dp.toPx() }
            }
            val laneH = hs.map { with(density) { it.dp.toPx() } }

            // ---- gestures: drag = move, pinch = zoom, tap = pick
            Box(
                Modifier.fillMaxSize().pointerInput(on.toList(), current) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        var moved = false
                        var travelled = 0f
                        var vtravel = 0f
                        var vertical = false
                        val startPos = latest.value.second.toFloat()
                        flingV = 0f; flingKey++   // a touch stops any glide
                        val vt = VelocityTracker()
                        vt.addPointerInputChange(down)
                        var multi = false
                        // did the finger land on a block that can be dragged?
                        var hit: Blk? = null
                        var modeHit = 0
                        run {
                            val (proj, pos0, pps0) = latest.value
                            val y0 = down.position.y
                            var lane0 = -1
                            for (i in laneTop.indices) if (on[i] && y0 >= laneTop[i] - 2f && y0 <= laneTop[i] + laneH[i] + 2f) lane0 = i
                            if (lane0 == Lane.SOUNDS || lane0 == Lane.POPS || lane0 == Lane.OVERLAY || lane0 == Lane.TEXT || lane0 == Lane.EFFECTS) {
                                for (b in blocksOf(proj)) {
                                    if (b.lane != lane0) continue
                                    val x0 = cx + (b.startMs - pos0) / 1000f * pps0
                                    val xe = cx + (b.endMs - pos0) / 1000f * pps0
                                    val x1 = max(x0 + 40.dp.toPx(), xe)
                                    if (down.position.x >= x0 - 4.dp.toPx() && down.position.x <= x1 + 4.dp.toPx()) {
                                        hit = b
                                        val edge = 16.dp.toPx()
                                        modeHit = if (down.position.x <= x0 + edge) 1 else if (down.position.x >= x1 - edge) 2 else 0
                                    }
                                }
                            }
                        }
                        val grabbed = hit
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { vt.addPointerInputChange(it) }
                            if (ev.changes.size > 1) multi = true
                            val zoom = ev.calculateZoom()
                            val pan = ev.calculatePan()
                            if (ev.changes.size == 1) vtravel += pan.y
                            if (ev.changes.size > 1) {
                                moved = true
                                if (grabbed != null) { dragId = Long.MIN_VALUE; dragLane = -1 }
                                else if (zoom != 1f) dpPerSec = (dpPerSec * zoom).coerceIn(6f, 240f)
                                ev.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (!moved && !vertical && abs(vtravel) > slop && abs(vtravel) > abs(travelled + pan.x)) {
                                vertical = true
                            } else if (pan.x != 0f && !vertical) {
                                travelled += pan.x
                                if (!moved && abs(travelled) > slop) {
                                    moved = true
                                    if (grabbed == null) onPauseNow() else { dragId = grabbed.id; dragLane = grabbed.lane; dragMode = modeHit; onPauseNow() }
                                }
                                if (moved) {
                                    if (grabbed == null) onSeekNow((startPos - travelled / latest.value.third * 1000f).toLong())
                                    else if (dragId == grabbed.id) {
                                        val (proj, pos1, pps1) = latest.value
                                        val sc1 = proj.scenes[grabbed.scene]
                                        var delta = (travelled / pps1 * 1000f).toLong()
                                        if (dragMode == 2) {
                                            var ne = grabbed.endMs + delta
                                            if (abs(ne - pos1) < 200L) ne = pos1
                                            ne = ne.coerceIn(grabbed.startMs + 150L, max(grabbed.startMs + 150L, sc1.endMs))
                                            delta = ne - grabbed.endMs
                                        } else if (dragMode == 1) {
                                            var ns = grabbed.startMs + delta
                                            if (abs(ns - pos1) < 200L) ns = pos1
                                            ns = ns.coerceIn(sc1.startMs, max(sc1.startMs, grabbed.endMs - 150L))
                                            delta = ns - grabbed.startMs
                                        } else {
                                            var ns = grabbed.startMs + delta
                                            if (abs(ns - pos1) < 200L) ns = pos1
                                            ns = ns.coerceIn(sc1.startMs, max(sc1.startMs, sc1.endMs - 150L))
                                            delta = ns - grabbed.startMs
                                        }
                                        dragDeltaMs = delta
                                    }
                                    ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            }
                        } while (ev.changes.any { it.pressed })
                        if (grabbed == null && moved && !vertical && !multi) {
                            val vx = vt.calculateVelocity().x
                            if (abs(vx) > 250f) { flingV = vx; flingKey++ }
                        }
                        if (grabbed != null && moved && dragId == grabbed.id) {
                            val sc1 = latest.value.first.scenes[grabbed.scene]
                            if (dragMode == 0) onMoveNow(grabbed.lane, grabbed.scene, grabbed.id, (grabbed.startMs + dragDeltaMs - sc1.startMs) / 1000f)
                            else {
                                val ns = if (dragMode == 1) grabbed.startMs + dragDeltaMs else grabbed.startMs
                                val ne = if (dragMode == 2) grabbed.endMs + dragDeltaMs else grabbed.endMs
                                onResizeNow(grabbed.lane, grabbed.scene, grabbed.id, (ns - sc1.startMs) / 1000f, (ne - ns) / 1000f)
                            }
                            dragId = Long.MIN_VALUE; dragLane = -1; dragDeltaMs = 0L; dragMode = 0
                        } else if (!moved && !vertical && grabbed != null) {
                            onTapNow(grabbed.lane, grabbed.scene, grabbed.id)
                        } else if (!moved && !vertical) {
                            val (proj, pos, pps) = latest.value
                            val sc = proj.scenes
                            val ms = pos + ((down.position.x - cx) / pps * 1000f).toLong()
                            val y = down.position.y
                            var lane = -1
                            for (i in laneTop.indices) if (on[i] && y >= laneTop[i] - 2f && y <= laneTop[i] + laneH[i] + 2f) lane = i
                            if (lane >= 0 && sc.isNotEmpty() && ms >= 0L) {
                                val idx = sceneIndexAt(sc, ms)
                                if (lane == Lane.PICTURES || lane == Lane.SOUNDS) {
                                    // near the line between two pictures: the transition button (or its sound dot)
                                    var junction = -1
                                    for (k in max(1, idx - 1)..minOf(sc.lastIndex, idx + 1)) {
                                        val jx = cx + (sc[k].startMs - pos) / 1000f * pps
                                        if (abs(down.position.x - jx) < 24.dp.toPx()) junction = k
                                    }
                                    if (junction >= 1) { tapped = -1; onPickNow(Lane.PICTURES, junction, true) } else { tapped = if (lane == Lane.PICTURES) idx else -1; onPickNow(lane, idx, false) }
                                } else if (lane == Lane.CAPTION) {
                                    val ci = proj.cues.indexOfFirst { ms >= it.startMs && ms < it.endMs }
                                    if (ci >= 0) onTapNow(Lane.CAPTION, idx, ci.toLong())
                                } else onPickNow(lane, idx, false)
                            }
                        }
                    }
                }
            )

            // ---- tracks
            Canvas(Modifier.fillMaxSize()) {
                val leftMs = posMs - (cx / pxPerSec * 1000f).toLong() - 1000L
                val rightMs = posMs + ((widthPx - cx) / pxPerSec * 1000f).toLong() + 1000L
                paint.textSize = 11.dp.toPx()
                rulerPaint.textSize = 9.dp.toPx()
                fun dragged(id: Long, lane: Int, s: Long, e: Long): Pair<Long, Long> {
                    if (dragId != id || dragLane != lane) return Pair(s, e)
                    return when (dragMode) {
                        1 -> Pair(s + dragDeltaMs, e)
                        2 -> Pair(s, e + dragDeltaMs)
                        else -> Pair(s + dragDeltaMs, e + dragDeltaMs)
                    }
                }

                // lane backgrounds
                for (i in laneHeights.indices) {
                    if (!on[i]) continue
                    drawRoundRect(Color.White.copy(alpha = 0.05f), Offset(0f, laneTop[i]), Size(size.width, laneH[i]), CornerRadius(4.dp.toPx()))
                }

                // ruler
                val steps = intArrayOf(1, 2, 5, 10, 15, 30, 60, 120, 300)
                val stepSec = steps.firstOrNull { it * pxPerSec >= 56.dp.toPx() } ?: 600
                var t = (max(0L, leftMs) / 1000L / stepSec) * stepSec
                while (t * 1000L <= rightMs) {
                    val x = xOf(t * 1000L)
                    drawLine(Color(0x66B9B3DA), Offset(x, 10.dp.toPx()), Offset(x, 14.dp.toPx()), strokeWidth = 1f)
                    drawContext.canvas.nativeCanvas.drawText(clock(t * 1000L), x + 2.dp.toPx(), 9.dp.toPx(), rulerPaint)
                    t += stepSec
                }

                // scene effects
                for ((si, list) in p.sceneEffects) {
                    val sc = scenes.getOrNull(si) ?: continue
                    for (e in list) {
                        val s0 = sc.startMs + (e.startSec * 1000f).toLong()
                        val e0 = if (e.durSec <= 0f) sc.endMs else s0 + (e.durSec * 1000f).toLong()
                        val (s, en) = dragged(e.id, Lane.EFFECTS, s0, e0)
                        val d = (en - s).coerceAtLeast(300L)
                        if (s > rightMs || s + d < leftMs) continue
                        timelineBar(xOf(s), xOf(s + d), laneTop[Lane.EFFECTS], laneH[Lane.EFFECTS], Color(0xFF8E5CFF), com.loloapps.flowedit.EffectCatalog.title(e), paint, true, e.id == selectedId)
                    }
                }
                // pops (not text) and text pops
                for ((si, list) in p.scenePops) {
                    val sc = scenes.getOrNull(si) ?: continue
                    for (pop in list) {
                        val s0 = sc.startMs + (pop.startSec * 1000f).toLong()
                        val (s, en) = dragged(pop.id, popLane(pop.kind), s0, s0 + (pop.durSec * 1000f).toLong().coerceAtLeast(300L))
                        val d = (en - s).coerceAtLeast(300L)
                        if (s > rightMs || s + d < leftMs) continue
                        if (pop.kind == PopKind.TEXT) {
                            timelineBar(xOf(s), xOf(s + d), laneTop[Lane.TEXT], laneH[Lane.TEXT], Color(0xFFE08A1E), pop.text, paint, true, pop.id == selectedId)
                        } else if (pop.kind == PopKind.PICTURE) {
                            val label = "Overlay" + (pop.imageName?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: "")
                            timelineBar(xOf(s), xOf(s + d), laneTop[Lane.OVERLAY], laneH[Lane.OVERLAY], Color(0xFF3B7BD9), label, paint, true, pop.id == selectedId)
                        } else {
                            val label = if (pop.path.isNotEmpty()) "Drawing" else "Sticker"
                            timelineBar(xOf(s), xOf(s + d), laneTop[Lane.POPS], laneH[Lane.POPS], Color(0xFF2E9E8F), label, paint, true, pop.id == selectedId)
                        }
                    }
                }
                // captions
                if (p.captions.on) {
                    for (c in p.cues) {
                        if (c.startMs > rightMs || c.endMs < leftMs) continue
                        timelineBar(xOf(c.startMs), xOf(c.endMs) - 1.dp.toPx(), laneTop[Lane.CAPTION], laneH[Lane.CAPTION], Color(0xFF5A6BD8), c.text, paint)
                    }
                }
                // voice-over and music
                if (p.voiceMs > 0L) {
                    val vh = laneH[Lane.VOICE] * 0.62f
                    drawRoundRect(Color(0xFF0B5E70), Offset(xOf(0L), laneTop[Lane.VOICE]), Size(max(3f, xOf(p.voiceMs) - xOf(0L)), vh), CornerRadius(4.dp.toPx()))
                    if (voiceWave != null) {
                        val mid = laneTop[Lane.VOICE] + vh / 2f
                        var px = max(0f, xOf(0L))
                        val end = minOf(size.width, xOf(p.voiceMs))
                        val stepPx = 2f
                        while (px < end) {
                            val m0 = posMs + ((px - cx) / pxPerSec * 1000f).toLong()
                            val m1 = posMs + ((px + stepPx - cx) / pxPerSec * 1000f).toLong()
                            val lv = kotlin.math.sqrt(voiceWave.peak(m0.coerceAtLeast(0L), m1.coerceAtLeast(1L)).toDouble()).toFloat().coerceIn(0f, 1f)
                            val hh = max(1f, lv * vh / 2f)
                            drawLine(Color(0xFF63E3FF), Offset(px, mid - hh), Offset(px, mid + hh), strokeWidth = 1.5f)
                            px += stepPx
                        }
                    }
                    drawContext.canvas.nativeCanvas.drawText("🎙 " + (p.voiceName ?: "Voice-over"), max(xOf(0L), 0f) + 4.dp.toPx(), laneTop[Lane.VOICE] + 9.dp.toPx(), paint)
                }
                p.audio.music?.let { m ->
                    timelineBar(xOf(0L), xOf(p.totalMs), laneTop[Lane.VOICE] + laneH[Lane.VOICE] * 0.66f, laneH[Lane.VOICE] * 0.34f, Color(0xFF3AA55D), "♪ " + m.name, paint)
                }
                // sounds on single scenes
                for ((si, list) in p.sceneSounds) {
                    val sc = scenes.getOrNull(si) ?: continue
                    for (c in list) {
                        val s0 = sc.startMs + (c.atSec * 1000f).toLong()
                        val (s, en) = dragged(c.id, Lane.SOUNDS, s0, s0 + (if (c.durSec > 0f) (c.durSec * 1000f).toLong() else 900L))
                        if (s > rightMs || en + 300L < leftMs) continue
                        timelineBar(xOf(s), maxOf(xOf(en), xOf(s) + 44.dp.toPx()), laneTop[Lane.SOUNDS], laneH[Lane.SOUNDS], if (dragId == c.id) Color(0xFFFFA64D) else Color(0xFFD9822B), c.sound.name, paint, true, c.id == selectedId)
                    }
                }
                // the line between two pictures: a dot in the sound lane when a transition sound plays there
                val hasTransitionSound = p.audio.transitionSound != null || p.audio.randomTransitionSound
                if (hasTransitionSound && on[Lane.SOUNDS]) {
                    val a = sceneIndexAt(scenes, leftMs.coerceAtLeast(0L))
                    val b = sceneIndexAt(scenes, rightMs.coerceAtLeast(0L))
                    for (k in max(1, a)..b) {
                        if (k > scenes.lastIndex || p.transitionInto(k) == TransitionType.CUT) continue
                        drawCircle(Color(0xFFFFB347), 4.dp.toPx(), Offset(xOf(scenes[k].startMs), laneTop[Lane.SOUNDS] + laneH[Lane.SOUNDS] / 2f))
                    }
                }

            }

            // ---- pictures (only the ones on screen are made)
            if (scenes.isNotEmpty()) {
                val leftMs = posMs - (cx / pxPerSec * 1000f).toLong() - 500L
                val rightMs = posMs + ((widthPx - cx) / pxPerSec * 1000f).toLong() + 500L
                val first = sceneIndexAt(scenes, leftMs.coerceAtLeast(0L))
                val last = sceneIndexAt(scenes, rightMs.coerceAtLeast(0L))
                val picH = hs[Lane.PICTURES]
                for (i in first..last) {
                    val sc = scenes[i]
                    val x0 = xOf(sc.startMs)
                    val x1 = xOf(sc.endMs)
                    val wDp = with(density) { ((x1 - x0) / this.density - 2f).coerceAtLeast(2f) }
                    androidx.compose.runtime.key(i) {
                        Box(
                            Modifier.offset { IntOffset(x0.roundToInt(), laneTop[Lane.PICTURES].roundToInt()) }
                                .size(width = wDp.dp, height = picH.dp)
                                .clipToBounds()
                                .then(if (i == selectedScene) Modifier.border(2.dp, Color.White, RoundedCornerShape(5.dp)) else Modifier)
                        ) {
                            PictureView(sc.picture?.uri, Modifier.fillMaxSize(), maxPx = 160)
                            if (sc.picture == null && wDp > 24f) {
                                Text("⏳", Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium)
                            }
                            val fileLabel = if (fileLabels) sc.picture?.name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } else null
                            if (wDp > (if (fileLabel != null) 44f else 30f)) {
                                Text(
                                    fileLabel ?: "${i + 1}", Modifier.align(Alignment.BottomStart).background(Color(0x99000000)).padding(horizontal = 4.dp),
                                    style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // the playhead: one white line over everything, including the pictures
            Canvas(Modifier.fillMaxSize()) {
                // a small diamond between two pictures that have a transition between them
                if (scenes.size > 1) {
                    val lMs = posMs - (cx / pxPerSec * 1000f).toLong() - 500L
                    val rMs = posMs + ((widthPx - cx) / pxPerSec * 1000f).toLong() + 500L
                    val f = max(1, sceneIndexAt(scenes, lMs.coerceAtLeast(0L)))
                    val l = minOf(scenes.lastIndex, sceneIndexAt(scenes, rMs.coerceAtLeast(0L)))
                    for (k in f..l) {
                        if (p.transitionInto(k) == TransitionType.CUT) continue
                        val jx = xOf(scenes[k].startMs)
                        val jy = laneTop[Lane.PICTURES] + laneH[Lane.PICTURES] / 2f
                        val r = 7.dp.toPx()
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(jx, jy - r); lineTo(jx + r, jy); lineTo(jx, jy + r); lineTo(jx - r, jy); close()
                        }
                        drawPath(path, Color(0xFF00D4FF))
                        drawPath(path, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
                    }
                }
                drawLine(Color.White, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2.dp.toPx())
                drawCircle(Color.White, 4.dp.toPx(), Offset(cx, 4.dp.toPx()))
            }
        }
    }
}
