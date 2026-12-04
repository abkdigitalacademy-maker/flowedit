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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
    const val TEXT = 3
    const val VOICE = 4
    const val SOUNDS = 5
}

private val laneHeights = listOf(50f, 18f, 18f, 18f, 22f, 18f)
private val laneIcons = listOf("🖼", "✨", "💬", "🅰", "🎙", "🔊")
private const val RULER = 16f
private const val GAP = 3f

private fun DrawScope.timelineBar(x0: Float, x1: Float, top: Float, h: Float, color: Color, label: String?, paint: android.graphics.Paint) {
    if (x1 < 0f || x0 > size.width) return
    val w = max(3f, x1 - x0)
    drawRoundRect(color, topLeft = Offset(x0, top), size = Size(w, h), cornerRadius = CornerRadius(4.dp.toPx()))
    if (label != null && w > 36.dp.toPx()) {
        clipRect(x0, top, x0 + w, top + h) {
            drawContext.canvas.nativeCanvas.drawText(label.take(40), max(x0, 0f) + 4.dp.toPx(), top + h - 5.dp.toPx(), paint)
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
    modifier: Modifier = Modifier
) {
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
    val total = laneHeights.sum() + RULER + GAP * (laneHeights.size + 1)

    val latest = rememberUpdatedState(Triple(p, posMs, pxPerSec))

    Row(modifier.fillMaxWidth().height(total.dp)) {
        // small icons on the left tell which track is which
        Column(Modifier.width(24.dp)) {
            Box(Modifier.height((RULER + GAP).dp))
            laneHeights.forEachIndexed { i, h ->
                Box(Modifier.height(h.dp).width(24.dp), contentAlignment = Alignment.Center) { Text(laneIcons[i], fontSize = 11.sp) }
                Box(Modifier.height(GAP.dp))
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
                acc += with(density) { (laneHeights[i] + GAP).dp.toPx() }
            }
            val laneH = laneHeights.map { with(density) { it.dp.toPx() } }

            // ---- gestures: drag = move, pinch = zoom, tap = pick
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        var moved = false
                        var travelled = 0f
                        val startPos = latest.value.second.toFloat()
                        do {
                            val ev = awaitPointerEvent()
                            val zoom = ev.calculateZoom()
                            val pan = ev.calculatePan()
                            if (ev.changes.size > 1) {
                                moved = true
                                if (zoom != 1f) dpPerSec = (dpPerSec * zoom).coerceIn(6f, 240f)
                                ev.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pan.x != 0f) {
                                travelled += pan.x
                                if (!moved && abs(travelled) > slop) { moved = true; onPause() }
                                if (moved) {
                                    onSeek((startPos - travelled / latest.value.third * 1000f).toLong())
                                    ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            }
                        } while (ev.changes.any { it.pressed })
                        if (!moved) {
                            val (proj, pos, pps) = latest.value
                            val sc = proj.scenes
                            val ms = pos + ((down.position.x - cx) / pps * 1000f).toLong()
                            val y = down.position.y
                            var lane = -1
                            for (i in laneTop.indices) if (y >= laneTop[i] - 2f && y <= laneTop[i] + laneH[i] + 2f) lane = i
                            if (lane >= 0 && sc.isNotEmpty() && ms >= 0L) {
                                val idx = sceneIndexAt(sc, ms)
                                if (lane == Lane.PICTURES) {
                                    // near the line between two pictures: the transition button
                                    var junction = -1
                                    for (k in max(1, idx - 1)..minOf(sc.lastIndex, idx + 1)) {
                                        val jx = cx + (sc[k].startMs - pos) / 1000f * pps
                                        if (abs(down.position.x - jx) < 16.dp.toPx()) junction = k
                                    }
                                    if (junction >= 1) onPick(lane, junction, true) else onPick(lane, idx, false)
                                } else onPick(lane, idx, false)
                            }
                        }
                    }
                }
            )

            // ---- tracks
            Canvas(Modifier.fillMaxSize()) {
                val leftMs = posMs - (cx / pxPerSec * 1000f).toLong() - 1000L
                val rightMs = posMs + ((widthPx - cx) / pxPerSec * 1000f).toLong() + 1000L
                paint.textSize = 10.dp.toPx()
                rulerPaint.textSize = 9.dp.toPx()

                // lane backgrounds
                for (i in laneHeights.indices) {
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
                        val s = sc.startMs + (e.startSec * 1000f).toLong()
                        val d = if (e.durSec <= 0f) sc.durationMs else (e.durSec * 1000f).toLong()
                        if (s > rightMs || s + d < leftMs) continue
                        timelineBar(xOf(s), xOf(s + d), laneTop[Lane.EFFECTS], laneH[Lane.EFFECTS], Color(0xFF8E5CFF), e.type.label, paint)
                    }
                }
                // pops (not text) and text pops
                for ((si, list) in p.scenePops) {
                    val sc = scenes.getOrNull(si) ?: continue
                    for (pop in list) {
                        val s = sc.startMs + (pop.startSec * 1000f).toLong()
                        val d = (pop.durSec * 1000f).toLong().coerceAtLeast(300L)
                        if (s > rightMs || s + d < leftMs) continue
                        if (pop.kind == PopKind.TEXT) {
                            timelineBar(xOf(s), xOf(s + d), laneTop[Lane.TEXT], laneH[Lane.TEXT], Color(0xFFE08A1E), pop.text, paint)
                        } else {
                            val label = if (pop.kind == PopKind.PICTURE) pop.imageName else "Arrow"
                            timelineBar(xOf(s), xOf(s + d), laneTop[Lane.POPS], laneH[Lane.POPS], Color(0xFF2E9E8F), label, paint)
                        }
                    }
                }
                // captions
                if (p.captions.on) {
                    for (c in p.cues) {
                        if (c.startMs > rightMs || c.endMs < leftMs) continue
                        timelineBar(xOf(c.startMs), xOf(c.endMs) - 1.dp.toPx(), laneTop[Lane.TEXT], laneH[Lane.TEXT], Color(0xFF5A6BD8), c.text, paint)
                    }
                }
                // voice-over and music
                if (p.voiceMs > 0L) {
                    timelineBar(xOf(0L), xOf(p.voiceMs), laneTop[Lane.VOICE], laneH[Lane.VOICE] * 0.55f, Color(0xFF00A9C9), "🎙 " + (p.voiceName ?: "Voice-over"), paint)
                }
                p.audio.music?.let { m ->
                    timelineBar(xOf(0L), xOf(p.totalMs), laneTop[Lane.VOICE] + laneH[Lane.VOICE] * 0.6f, laneH[Lane.VOICE] * 0.4f, Color(0xFF3AA55D), "♪ " + m.name, paint)
                }
                // sounds on single scenes
                for ((si, list) in p.sceneSounds) {
                    val sc = scenes.getOrNull(si) ?: continue
                    for (c in list) {
                        val s = sc.startMs + (c.atSec * 1000f).toLong()
                        if (s > rightMs || s + 1200L < leftMs) continue
                        timelineBar(xOf(s), xOf(s + 900L), laneTop[Lane.SOUNDS], laneH[Lane.SOUNDS], Color(0xFFD9822B), c.sound.name, paint)
                    }
                }
                // the line between two pictures: a dot in the sound lane when a transition sound plays there
                val hasTransitionSound = p.audio.transitionSound != null || p.audio.randomTransitionSound
                if (hasTransitionSound) {
                    val a = sceneIndexAt(scenes, leftMs.coerceAtLeast(0L))
                    val b = sceneIndexAt(scenes, rightMs.coerceAtLeast(0L))
                    for (k in max(1, a)..b) {
                        if (k > scenes.lastIndex || p.transitionInto(k) == TransitionType.CUT) continue
                        drawCircle(Color(0xFFFFB347), 3.dp.toPx(), Offset(xOf(scenes[k].startMs), laneTop[Lane.SOUNDS] + laneH[Lane.SOUNDS] / 2f))
                    }
                }

                // the playhead
                drawLine(Color.White, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2.dp.toPx())
                drawCircle(Color.White, 4.dp.toPx(), Offset(cx, 4.dp.toPx()))
            }

            // ---- pictures (only the ones on screen are made)
            if (scenes.isNotEmpty()) {
                val leftMs = posMs - (cx / pxPerSec * 1000f).toLong() - 500L
                val rightMs = posMs + ((widthPx - cx) / pxPerSec * 1000f).toLong() + 500L
                val first = sceneIndexAt(scenes, leftMs.coerceAtLeast(0L))
                val last = sceneIndexAt(scenes, rightMs.coerceAtLeast(0L))
                val picH = laneHeights[Lane.PICTURES]
                for (i in first..last) {
                    val sc = scenes[i]
                    val x0 = xOf(sc.startMs)
                    val x1 = xOf(sc.endMs)
                    val wDp = with(density) { ((x1 - x0) / this.density - 2f).coerceAtLeast(2f) }
                    androidx.compose.runtime.key(i) {
                        Box(
                            Modifier.offset { IntOffset(x0.roundToInt(), laneTop[Lane.PICTURES].roundToInt()) }
                                .size(width = wDp.dp, height = picH.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .then(if (i == current) Modifier.border(2.dp, Color.White, RoundedCornerShape(5.dp)) else Modifier)
                        ) {
                            PictureView(sc.picture?.uri, Modifier.fillMaxSize(), maxPx = 160)
                            if (wDp > 30f) {
                                Text(
                                    "${i + 1}", Modifier.align(Alignment.BottomStart).background(Color(0x99000000)).padding(horizontal = 3.dp),
                                    style = MaterialTheme.typography.labelSmall, color = Color.White
                                )
                            }
                        }
                    }
                }
                // transition buttons between pictures
                for (i in max(1, first)..last) {
                    if (i > scenes.lastIndex) break
                    val jx = xOf(scenes[i].startMs)
                    val none = p.transitionInto(i) == TransitionType.CUT
                    Box(
                        Modifier.offset { IntOffset((jx - 8.dp.toPx()).roundToInt(), (laneTop[Lane.PICTURES] + laneH[Lane.PICTURES] / 2f - 8.dp.toPx()).roundToInt()) }
                            .size(16.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xDD000000))
                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text(if (none) "·" else "⇄", fontSize = 9.sp, color = Color.White) }
                }
            }
        }
    }
}
