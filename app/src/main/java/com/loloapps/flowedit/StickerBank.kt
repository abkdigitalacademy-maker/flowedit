package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The sticker bank: many small colourful stickers drawn in code (no licences, no downloads).
 * Each one has a group, keywords for the search, and one or more drawings that are shown one after the other.
 */
object StickerBank {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    // ------------------------------------------------------------ small helpers

    internal val RED = 0xFFE53935.toInt()
    internal val DARKRED = 0xFF7F0000.toInt()
    internal val WHITE = Color.WHITE
    internal val INK = 0xFF263238.toInt()

    internal fun rad(d: Float) = Math.toRadians(d.toDouble())

    internal fun hz(a: Int, b: Int): Float {
        var h = a * 374761393 + b * 668265263
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFF) / 65535f
    }

    internal fun fit(c: Canvas, s: String, cx: Float, cy: Float, maxW: Float, color: Int, size: Float = 60f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = size
        }
        val w = p.measureText(s)
        if (w > maxW) p.textSize = size * maxW / w
        val fm = p.fontMetrics
        c.drawText(s, cx, cy - (fm.ascent + fm.descent) / 2f, p)
    }

    internal fun roundRect(l: Float, t: Float, r: Float, b: Float, rx: Float) = Path().apply { addRoundRect(RectF(l, t, r, b), rx, rx, Path.Direction.CW) }

    internal fun glow(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val solid = (color and 0x00FFFFFF)
        c.drawCircle(cx, cy, r, fillP().apply { shader = RadialGradient(cx, cy, r, solid or 0x88000000.toInt(), solid, Shader.TileMode.CLAMP) })
    }

    private fun arcArrow(c: Canvas, cx: Float, cy: Float, r: Float, startDeg: Float, sweep: Float, color: Int, w: Float) {
        c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), startDeg, sweep, false, lineP(color, w).apply { strokeCap = Paint.Cap.BUTT })
        val end = rad(startDeg + sweep)
        val ex = (cx + r * cos(end)).toFloat()
        val ey = (cy + r * sin(end)).toFloat()
        val dir = end + PI / 2
        val tx = cos(dir).toFloat()
        val ty = sin(dir).toFloat()
        val hw = w * 1.5f
        val head = Path().apply {
            moveTo(ex + tx * hw * 1.4f, ey + ty * hw * 1.4f)
            lineTo(ex - ty * hw, ey + tx * hw)
            lineTo(ex + ty * hw, ey - tx * hw)
            close()
        }
        c.drawPath(head, fillP().apply { this.color = color })
    }

    private fun arrowPath() = Path().apply {
        moveTo(20f, 102f); lineTo(142f, 102f); lineTo(142f, 50f); lineTo(236f, 128f); lineTo(142f, 206f); lineTo(142f, 154f); lineTo(20f, 154f); close()
    }

    private fun arrow(rot: Float, top: Int, bot: Int, edge: Int): (Canvas, Int) -> Unit = { c, _ ->
        c.save(); c.rotate(rot, 128f, 128f); gloss(c, arrowPath(), top, bot, edge, 8f); c.restore()
    }

    private class Scheme(val name: String, val top: Int, val bot: Int, val edge: Int)
    private val red = Scheme("Red", 0xFFFF5252.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt())
    private val yellow = Scheme("Yellow", 0xFFFFEE58.toInt(), 0xFFFBC02D.toInt(), 0xFF8D6E00.toInt())
    private val green = Scheme("Green", 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt())
    private val blue = Scheme("Blue", 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt())

    // ------------------------------------------------------------ the bank

    init {
        arrows()
        highlights()
        alerts()
        warnings()
        times()
        sounds()
    }

    private fun arrows() {
        var id = 200
        val dirs = listOf("right" to 0f, "left" to 180f, "up" to 270f, "down" to 90f)
        for (s in listOf(red, yellow)) for ((n, r) in dirs) {
            add(id++, "Arrows", "${s.name} arrow $n", "arrow pointer direction $n ${s.name.lowercase()} point", art = arrow(r, s.top, s.bot, s.edge))
        }
        add(id++, "Arrows", "Green arrow right", "arrow pointer green next go yes", art = arrow(0f, green.top, green.bot, green.edge))
        add(id++, "Arrows", "Blue arrow right", "arrow pointer blue next", art = arrow(0f, blue.top, blue.bot, blue.edge))
        add(id++, "Arrows", "Pulsing arrow", "arrow pulse beat attention look here", live = 4, art = arrow(0f, red.top, red.bot, red.edge))
        add(id++, "Arrows", "Bouncing arrow down", "arrow bounce down look here point", live = 2, art = arrow(90f, yellow.top, yellow.bot, yellow.edge))
        add(id++, "Arrows", "Curved arrow red", "arrow curved bend turn", art = { c, _ -> arcArrow(c, 120f, 150f, 84f, 200f, 220f, 0xFFE53935.toInt(), 26f) })
        add(id++, "Arrows", "Curved arrow yellow", "arrow curved bend turn", art = { c, _ -> arcArrow(c, 120f, 150f, 84f, 200f, 220f, 0xFFFBC02D.toInt(), 26f) })
        add(id++, "Arrows", "Rotating arrows", "arrow rotate refresh reload loop cycle sync spin", live = 6, art = { c, _ ->
            arcArrow(c, 128f, 128f, 80f, 200f, 140f, 0xFF29B6F6.toInt(), 24f)
            arcArrow(c, 128f, 128f, 80f, 20f, 140f, 0xFF66BB6A.toInt(), 24f)
        })
        add(id++, "Arrows", "Double arrow", "arrow double both left right swap versus", art = { c, _ ->
            val p = Path().apply {
                moveTo(10f, 128f); lineTo(74f, 62f); lineTo(74f, 104f); lineTo(182f, 104f); lineTo(182f, 62f); lineTo(246f, 128f)
                lineTo(182f, 194f); lineTo(182f, 152f); lineTo(74f, 152f); lineTo(74f, 194f); close()
            }
            gloss(c, p, red.top, red.bot, red.edge, 8f)
        })
        add(id++, "Arrows", "Dotted arrow", "arrow dotted dots path trail", art = { c, _ ->
            for (i in 0 until 6) c.drawCircle(24f + i * 28f, 128f, 11f, fillP().apply { color = 0xFFE53935.toInt() })
            val head = Path().apply { moveTo(236f, 128f); lineTo(176f, 82f); lineTo(176f, 174f); close() }
            c.drawPath(head, fillP().apply { color = 0xFFE53935.toInt() })
        })
        add(id++, "Arrows", "Dashed line", "line dashed dash divider", art = { c, _ ->
            for (i in 0 until 5) c.drawLine(14f + i * 50f, 128f, 40f + i * 50f, 128f, lineP(0xFFE53935.toInt(), 14f))
        })
    }

    private fun highlights() {
        var id = 230
        for ((n, col) in listOf("Red" to 0xFFE53935, "Yellow" to 0xFFFFC107, "Green" to 0xFF43A047)) {
            val cc = col.toInt()
            add(id++, "Highlights", "$n hand-drawn circle", "circle highlight draw ring mark around ${n.lowercase()}", art = { c, _ ->
                c.drawArc(RectF(22f, 56f, 234f, 200f), -40f, 330f, false, lineP(cc, 14f))
                c.drawArc(RectF(30f, 50f, 228f, 206f), 280f, 120f, false, lineP(cc, 9f))
            })
        }
        for ((n, a, r, g, b) in listOf(
            Quint("Yellow", 170, 255, 235, 59), Quint("Pink", 170, 255, 64, 129), Quint("Green", 170, 105, 240, 174), Quint("Blue", 170, 64, 196, 255)
        )) {
            add(id++, "Highlights", "$n marker stroke", "highlight marker highlighter stroke band text $n", art = { c, _ ->
                val p = Path().apply { moveTo(16f, 104f); lineTo(240f, 92f); lineTo(234f, 152f); lineTo(22f, 164f); close() }
                c.drawPath(p, fillP().apply { color = Color.argb(a, r, g, b) })
            })
        }
        for ((n, col) in listOf("Red" to 0xFFE53935, "Yellow" to 0xFFFFC107)) {
            val cc = col.toInt()
            add(id++, "Highlights", "$n wavy underline", "underline wavy line emphasis $n", art = { c, _ ->
                val p = Path()
                var x = 18f
                p.moveTo(x, 128f)
                for (i in 0 until 6) { p.quadTo(x + 18f, if (i % 2 == 0) 104f else 152f, x + 36f, 128f); x += 36f }
                c.drawPath(p, lineP(cc, 14f))
            })
        }
        add(id++, "Highlights", "Target", "target bullseye aim goal dart", live = 4, art = { c, _ ->
            val cols = intArrayOf(0xFFE53935.toInt(), WHITE, 0xFFE53935.toInt(), WHITE, 0xFFE53935.toInt())
            val rs = floatArrayOf(112f, 90f, 68f, 46f, 24f)
            for (i in 0 until 5) c.drawCircle(128f, 128f, rs[i], fillP().apply { color = cols[i] })
            c.drawCircle(128f, 128f, 112f, lineP(DARKRED, 6f))
        })
        add(id++, "Highlights", "Crosshair", "crosshair aim sniper focus scope", live = 4, art = { c, _ ->
            val p = lineP(0xFFE53935.toInt(), 10f)
            c.drawCircle(128f, 128f, 74f, p)
            c.drawLine(128f, 20f, 128f, 84f, p); c.drawLine(128f, 172f, 128f, 236f, p)
            c.drawLine(20f, 128f, 84f, 128f, p); c.drawLine(172f, 128f, 236f, 128f, p)
            c.drawCircle(128f, 128f, 9f, fillP().apply { color = 0xFFE53935.toInt() })
        })
        for ((n, sign) in listOf("Zoom in" to 1, "Zoom out" to -1, "Magnifier" to 0)) {
            add(id++, "Highlights", n, "magnifier zoom search find look glass $n", live = if (sign == 0) 9 else 0, art = { c, _ ->
                c.drawLine(168f, 168f, 232f, 232f, lineP(0xFF5D4037.toInt(), 28f))
                c.drawCircle(112f, 112f, 84f, fillP().apply { color = 0x88B3E5FC.toInt() })
                c.drawCircle(112f, 112f, 84f, lineP(0xFF455A64.toInt(), 16f))
                shine(c, 80f, 76f, 22f, 10f)
                val p = lineP(0xFF263238.toInt(), 14f)
                if (sign != 0) c.drawLine(78f, 112f, 146f, 112f, p)
                if (sign > 0) c.drawLine(112f, 78f, 112f, 146f, p)
            })
        }
        add(id++, "Highlights", "Location pin", "location pin map place marker gps here", live = 2, art = { c, _ ->
            val pin = Path().apply {
                moveTo(128f, 244f); cubicTo(40f, 150f, 36f, 120f, 36f, 100f); cubicTo(36f, 46f, 80f, 12f, 128f, 12f)
                cubicTo(176f, 12f, 220f, 46f, 220f, 100f); cubicTo(220f, 120f, 216f, 150f, 128f, 244f); close()
            }
            gloss(c, pin, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), DARKRED)
            c.drawCircle(128f, 100f, 36f, fillP().apply { color = WHITE })
            shine(c, 92f, 62f, 18f, 9f)
        })
        add(id++, "Highlights", "Spotlight", "spotlight light beam focus stage lamp", live = 7, art = { c, _ ->
            val cone = Path().apply { moveTo(104f, 44f); lineTo(152f, 44f); lineTo(240f, 240f); lineTo(16f, 240f); close() }
            c.drawPath(cone, fillP().apply { shader = LinearGradient(0f, 44f, 0f, 240f, 0xDDFFF9C4.toInt(), 0x00FFF9C4, Shader.TileMode.CLAMP) })
            gloss(c, roundRect(84f, 14f, 172f, 58f, 14f), 0xFF90A4AE.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 5f)
        })
        for ((n, col) in listOf("Cyan" to 0xFF00E5FF, "Pink" to 0xFFFF4081)) {
            val cc = col.toInt()
            add(id++, "Highlights", "$n neon frame", "neon frame glow outline border box $n", live = 4, art = { c, _ ->
                val w = floatArrayOf(40f, 28f, 18f, 8f)
                val al = intArrayOf(40, 70, 120, 255)
                for (i in 0 until 4) {
                    val p = lineP((cc and 0x00FFFFFF) or (al[i] shl 24), w[i])
                    c.drawRoundRect(RectF(34f, 50f, 222f, 206f), 28f, 28f, p)
                }
                c.drawRoundRect(RectF(34f, 50f, 222f, 206f), 28f, 28f, lineP(WHITE, 3f))
            })
        }
        add(id++, "Highlights", "Focus brackets", "focus brackets corners camera viewfinder frame", frames = 2, fps = 2f, art = { c, f ->
            val o = if (f == 0) 20f else 36f
            val p = lineP(0xFFFFEB3B.toInt(), 14f)
            val a = o; val b = 256f - o
            val l = 58f
            c.drawLine(a, a, a + l, a, p); c.drawLine(a, a, a, a + l, p)
            c.drawLine(b, a, b - l, a, p); c.drawLine(b, a, b, a + l, p)
            c.drawLine(a, b, a + l, b, p); c.drawLine(a, b, a, b - l, p)
            c.drawLine(b, b, b - l, b, p); c.drawLine(b, b, b, b - l, p)
        })
    }

    private data class Quint(val n: String, val a: Int, val r: Int, val g: Int, val b: Int)

    internal fun dome(l: Float, r: Float, base: Float, top: Float) = Path().apply {
        moveTo(l, base); cubicTo(l, top, r, top, r, base); close()
    }

    private fun siren(lit: Int, dark: Int, light: Int): (Canvas, Int) -> Unit = { c, f ->
        val on = f == 0
        if (on) {
            glow(c, 128f, 140f, 124f, light)
            for (k in 0 until 7) {
                val a = rad(200f + k * 23.3f)
                c.drawLine((128 + 90 * cos(a)).toFloat(), (150 + 90 * sin(a)).toFloat(), (128 + 122 * cos(a)).toFloat(), (150 + 122 * sin(a)).toFloat(), lineP(light, 9f))
            }
        }
        gloss(c, roundRect(52f, 196f, 204f, 236f, 10f), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 6f)
        gloss(c, roundRect(68f, 174f, 188f, 200f, 8f), 0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 0xFF263238.toInt(), 5f)
        gloss(c, dome(72f, 184f, 176f, 56f), if (on) lit else dark, if (on) light else 0xFF3E2723.toInt().let { dark }, 0xFF263238.toInt(), 6f)
        shine(c, 98f, 112f, 18f, 30f, 12f)
    }

    private fun bar(f: Int, leftOn: Boolean, rightOn: Boolean): (Canvas) -> Unit = { c ->
        if (leftOn) glow(c, 76f, 130f, 90f, 0xFFFF1744.toInt())
        if (rightOn) glow(c, 180f, 130f, 90f, 0xFF2979FF.toInt())
        gloss(c, roundRect(14f, 170f, 242f, 214f, 12f), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 6f)
        gloss(c, dome(26f, 124f, 172f, 70f), if (leftOn) 0xFFFF8A80.toInt() else 0xFF7A2B2B.toInt(), if (leftOn) 0xFFFF1744.toInt() else 0xFF4A1515.toInt(), 0xFF263238.toInt(), 6f)
        gloss(c, dome(132f, 230f, 172f, 70f), if (rightOn) 0xFF82B1FF.toInt() else 0xFF2B3A7A.toInt(), if (rightOn) 0xFF2979FF.toInt() else 0xFF152250.toInt(), 0xFF263238.toInt(), 6f)
    }

    private fun alerts() {
        var id = 260
        add(id++, "Alerts", "Red siren", "siren alarm police emergency light red flashing danger alert", frames = 2, fps = 3f, art = siren(0xFFFF8A80.toInt(), 0xFF6A1B1B.toInt(), 0xFFFF1744.toInt()))
        add(id++, "Alerts", "Blue siren", "siren alarm police emergency light blue flashing", frames = 2, fps = 3f, art = siren(0xFF82B1FF.toInt(), 0xFF1A2A5E.toInt(), 0xFF2979FF.toInt()))
        add(id++, "Alerts", "Yellow beacon", "siren beacon warning light yellow flashing amber caution", frames = 2, fps = 3f, art = siren(0xFFFFF59D.toInt(), 0xFF5D4A0A.toInt(), 0xFFFFC400.toInt()))
        add(id++, "Alerts", "Green beacon", "siren beacon light green flashing safe all clear", frames = 2, fps = 3f, art = siren(0xFFB9F6CA.toInt(), 0xFF1B4D2E.toInt(), 0xFF00E676.toInt()))
        add(id++, "Alerts", "Fast red siren", "siren fast urgent emergency red flashing quick alarm", frames = 2, fps = 8f, art = siren(0xFFFF8A80.toInt(), 0xFF6A1B1B.toInt(), 0xFFFF1744.toInt()))
        add(id++, "Alerts", "Slow red siren", "siren slow red alarm pulse", frames = 2, fps = 1.5f, art = siren(0xFFFF8A80.toInt(), 0xFF6A1B1B.toInt(), 0xFFFF1744.toInt()))
        add(id++, "Alerts", "Police lights", "siren police light bar red blue cops emergency flashing", frames = 2, fps = 4f, art = { c, f -> bar(f, f == 0, f == 1)(c) })
        add(id++, "Alerts", "Emergency light bar", "siren emergency light bar red blue flashing ambulance police", frames = 3, fps = 5f, art = { c, f -> bar(f, f == 0 || f == 2, f == 1 || f == 2)(c) })
        add(id++, "Alerts", "Red alert", "red alert banner warning emergency flashing urgent", frames = 2, fps = 3f, art = { c, f ->
            gloss(c, roundRect(12f, 82f, 244f, 174f, 20f), if (f == 0) 0xFFFF5252.toInt() else 0xFFC62828.toInt(), if (f == 0) 0xFFD50000.toInt() else 0xFF8E0000.toInt(), WHITE, 8f)
            fit(c, "RED ALERT", 128f, 128f, 196f, WHITE, 60f)
        })
        add(id++, "Alerts", "Breaking news", "breaking news banner headline report urgent tv", frames = 2, fps = 2.5f, art = { c, f ->
            gloss(c, roundRect(12f, 66f, 244f, 132f, 14f), if (f == 0) 0xFFFF5252.toInt() else 0xFFD32F2F.toInt(), if (f == 0) 0xFFD50000.toInt() else 0xFF9A0007.toInt(), WHITE, 5f)
            c.drawRoundRect(RectF(12f, 128f, 244f, 190f), 14f, 14f, fillP().apply { color = WHITE })
            fit(c, "BREAKING", 128f, 99f, 200f, WHITE, 48f)
            fit(c, "NEWS", 128f, 160f, 150f, 0xFFB71C1C.toInt(), 54f)
        })
        add(id++, "Alerts", "Live badge", "live badge broadcast stream streaming on air", frames = 2, fps = 1.6f, art = { c, f ->
            gloss(c, roundRect(30f, 84f, 226f, 172f, 44f), 0xFFFF5252.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 6f)
            c.drawCircle(80f, 128f, 15f, fillP().apply { color = if (f == 0) WHITE else 0x66FFFFFF })
            fit(c, "LIVE", 154f, 128f, 104f, WHITE, 56f)
        })
        add(id++, "Alerts", "REC recording", "rec record recording camera red dot", frames = 2, fps = 1.6f, art = { c, f ->
            gloss(c, roundRect(26f, 84f, 230f, 172f, 44f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 6f)
            c.drawCircle(78f, 128f, 20f, fillP().apply { color = if (f == 0) 0xFFFF1744.toInt() else 0xFF5A1B1B.toInt() })
            fit(c, "REC", 156f, 128f, 100f, WHITE, 58f)
        })
    }

    private fun lockBody(c: Canvas) {
        gloss(c, roundRect(58f, 112f, 198f, 228f, 22f), 0xFFFFD54F.toInt(), 0xFFFF8F00.toInt(), 0xFF8D5A00.toInt(), 8f)
        c.drawCircle(128f, 160f, 14f, fillP().apply { color = 0xFF5D4037.toInt() })
        c.drawRect(RectF(121f, 160f, 135f, 196f), fillP().apply { color = 0xFF5D4037.toInt() })
    }

    private fun warnings() {
        var id = 290
        add(id++, "Warning", "Danger sign", "danger warning caution diamond sign hazard exclamation", frames = 2, fps = 2.5f, art = { c, f ->
            val d = Path().apply { moveTo(128f, 8f); lineTo(248f, 128f); lineTo(128f, 248f); lineTo(8f, 128f); close() }
            gloss(c, d, if (f == 0) 0xFFFFF176.toInt() else 0xFFFFD54F.toInt(), if (f == 0) 0xFFFFC400.toInt() else 0xFFFF9800.toInt(), 0xFF212121.toInt(), 10f)
            c.drawLine(128f, 70f, 128f, 142f, lineP(0xFF212121.toInt(), 22f))
            c.drawCircle(128f, 184f, 13f, fillP().apply { color = 0xFF212121.toInt() })
        })
        add(id++, "Warning", "Caution tape", "caution tape police line barrier crime scene yellow black stripes", art = { c, _ ->
            c.save()
            c.rotate(-16f, 128f, 128f)
            c.clipRect(-40f, 90f, 300f, 166f)
            c.drawRect(-40f, 90f, 300f, 166f, fillP().apply { color = 0xFFFFD600.toInt() })
            var x = -80f
            while (x < 320f) {
                val st = Path().apply { moveTo(x, 90f); lineTo(x + 26f, 90f); lineTo(x + 58f, 166f); lineTo(x + 32f, 166f); close() }
                c.drawPath(st, fillP().apply { color = 0xFF212121.toInt() })
                x += 64f
            }
            c.restore()
        })
        add(id++, "Warning", "Stop sign", "stop sign octagon halt no red", art = { c, _ ->
            val o = Path()
            for (i in 0 until 8) {
                val a = rad(22.5f + i * 45f)
                val x = (128 + 118 * cos(a)).toFloat(); val y = (128 + 118 * sin(a)).toFloat()
                if (i == 0) o.moveTo(x, y) else o.lineTo(x, y)
            }
            o.close()
            gloss(c, o, 0xFFFF5252.toInt(), 0xFFC62828.toInt(), WHITE, 8f)
            fit(c, "STOP", 128f, 128f, 150f, WHITE, 70f)
        })
        add(id++, "Warning", "Security shield", "shield security protect safe guard secure check", art = { c, _ ->
            val s = Path().apply {
                moveTo(128f, 14f); lineTo(214f, 48f); cubicTo(214f, 150f, 184f, 208f, 128f, 244f)
                cubicTo(72f, 208f, 42f, 150f, 42f, 48f); close()
            }
            gloss(c, s, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 8f)
            val t = Path().apply { moveTo(86f, 128f); lineTo(118f, 162f); lineTo(176f, 94f) }
            c.drawPath(t, lineP(WHITE, 22f))
            shine(c, 84f, 64f, 22f, 10f)
        })
        add(id++, "Warning", "Padlock closing", "lock padlock closing secure private locked", frames = 2, fps = 1.5f, art = { c, f ->
            val p = lineP(0xFF78909C.toInt(), 20f)
            if (f == 1) {
                c.drawLine(88f, 118f, 88f, 84f, p); c.drawArc(RectF(88f, 44f, 168f, 124f), 180f, 180f, false, p); c.drawLine(168f, 84f, 168f, 118f, p)
            } else {
                c.drawLine(88f, 100f, 88f, 54f, p); c.drawArc(RectF(88f, 14f, 168f, 94f), 180f, 180f, false, p); c.drawLine(168f, 54f, 168f, 74f, p)
            }
            lockBody(c)
        })
        add(id++, "Warning", "Broken lock", "lock broken hacked unsafe breach crack", live = 5, art = { c, _ ->
            c.drawLine(88f, 100f, 88f, 56f, lineP(0xFF78909C.toInt(), 20f))
            c.drawArc(RectF(88f, 16f, 168f, 96f), 180f, 150f, false, lineP(0xFF78909C.toInt(), 20f))
            lockBody(c)
            val z = Path().apply { moveTo(128f, 112f); lineTo(112f, 148f); lineTo(144f, 168f); lineTo(118f, 204f); lineTo(134f, 228f) }
            c.drawPath(z, lineP(0xFF3E2723.toInt(), 8f))
        })
        add(id++, "Warning", "Smoke cloud", "smoke cloud puff fog steam gray", frames = 2, fps = 2f, art = { c, f ->
            val k = if (f == 0) 0f else 10f
            val pts = arrayOf(floatArrayOf(84f, 150f, 52f), floatArrayOf(138f, 122f - k, 62f), floatArrayOf(182f, 158f, 48f), floatArrayOf(120f, 176f + k / 2f, 50f))
            for (q in pts) {
                c.drawCircle(q[0], q[1], q[2], fillP().apply { shader = RadialGradient(q[0], q[1] - 10f, q[2], 0xFFF5F5F5.toInt(), 0xFF9E9E9E.toInt(), Shader.TileMode.CLAMP) })
            }
        })
        add(id++, "Warning", "Electric shock", "electric shock lightning bolt power voltage energy flash", frames = 2, fps = 6f, art = { c, f ->
            if (f == 1) glow(c, 128f, 128f, 120f, 0xFFFFEA00.toInt())
            val b = Path().apply { moveTo(164f, 8f); lineTo(64f, 142f); lineTo(122f, 142f); lineTo(90f, 248f); lineTo(194f, 100f); lineTo(136f, 100f); lineTo(184f, 8f); close() }
            gloss(c, b, 0xFFFFF176.toInt(), 0xFFFFB300.toInt(), 0xFF8D5A00.toInt(), 7f)
        })
        add(id++, "Warning", "Radiation", "radiation nuclear radioactive danger atomic", live = 6, art = { c, _ ->
            c.drawCircle(128f, 128f, 116f, fillP().apply { color = 0xFFFFD600.toInt() })
            c.drawCircle(128f, 128f, 116f, lineP(0xFF212121.toInt(), 8f))
            for (k in 0 until 3) {
                val w = Path().apply { moveTo(128f, 128f); arcTo(RectF(128f - 88f, 128f - 88f, 128f + 88f, 128f + 88f), k * 120f - 60f + 30f, 60f); close() }
                c.drawPath(w, fillP().apply { color = 0xFF212121.toInt() })
            }
            c.drawCircle(128f, 128f, 30f, fillP().apply { color = 0xFFFFD600.toInt() })
            c.drawCircle(128f, 128f, 17f, fillP().apply { color = 0xFF212121.toInt() })
        })
        add(id++, "Warning", "No entry", "no entry forbidden not allowed stop road sign", art = { c, _ ->
            c.drawCircle(128f, 128f, 112f, fillP().apply { color = 0xFFE53935.toInt() })
            c.drawCircle(128f, 128f, 112f, lineP(WHITE, 8f))
            c.drawRoundRect(RectF(56f, 106f, 200f, 150f), 10f, 10f, fillP().apply { color = WHITE })
        })
        add(id++, "Warning", "Prohibited", "prohibited banned not allowed forbidden no restricted slash", art = { c, _ ->
            c.drawCircle(128f, 128f, 96f, fillP().apply { color = 0x66FFFFFF })
            c.drawCircle(128f, 128f, 100f, lineP(0xFFE53935.toInt(), 24f))
            c.drawLine(58f, 58f, 198f, 198f, lineP(0xFFE53935.toInt(), 24f))
        })
        add(id++, "Warning", "Error", "error wrong fail cross x red circle problem", art = { c, _ ->
            gloss(c, Path().apply { addCircle(128f, 128f, 112f, Path.Direction.CW) }, 0xFFFF5252.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 8f)
            val p = lineP(WHITE, 26f)
            c.drawLine(84f, 84f, 172f, 172f, p); c.drawLine(172f, 84f, 84f, 172f, p)
        })
        add(id++, "Warning", "Red X", "x cross wrong no incorrect red mark", art = { c, _ ->
            c.drawLine(40f, 40f, 216f, 216f, lineP(0xFF7F0000.toInt(), 56f)); c.drawLine(216f, 40f, 40f, 216f, lineP(0xFF7F0000.toInt(), 56f))
            c.drawLine(40f, 40f, 216f, 216f, lineP(0xFFFF1744.toInt(), 38f)); c.drawLine(216f, 40f, 40f, 216f, lineP(0xFFFF1744.toInt(), 38f))
        })
        add(id++, "Warning", "Green check", "check tick correct right yes done ok green success", art = { c, _ ->
            gloss(c, Path().apply { addCircle(128f, 128f, 112f, Path.Direction.CW) }, 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt(), 8f)
            c.drawPath(Path().apply { moveTo(72f, 132f); lineTo(112f, 172f); lineTo(188f, 88f) }, lineP(WHITE, 26f))
        })
        for ((n, col) in listOf("APPROVED" to 0xFF2E7D32, "REJECTED" to 0xFFC62828)) {
            val cc = col.toInt()
            add(id++, "Warning", "$n stamp", "stamp ${n.lowercase()} verdict official yes no", art = { c, _ ->
                c.save(); c.rotate(-12f, 128f, 128f)
                c.drawRoundRect(RectF(12f, 82f, 244f, 174f), 14f, 14f, lineP(cc, 10f))
                c.drawRoundRect(RectF(24f, 94f, 232f, 162f), 8f, 8f, lineP(cc, 3f))
                fit(c, n, 128f, 128f, 190f, cc, 48f)
                c.restore()
            })
        }
        add(id++, "Warning", "Fire alarm", "fire alarm bell emergency ring red box", live = 0, frames = 2, fps = 4f, art = { c, f ->
            gloss(c, roundRect(60f, 24f, 196f, 232f, 18f), 0xFFFF5252.toInt(), 0xFFB71C1C.toInt(), DARKRED, 8f)
            fit(c, "FIRE", 128f, 62f, 100f, WHITE, 40f)
            c.drawCircle(128f, 150f, 46f, fillP().apply { color = 0xFFFFD54F.toInt() })
            c.drawCircle(128f, 150f, 46f, lineP(0xFF8D5A00.toInt(), 6f))
            if (f == 1) {
                c.drawArc(RectF(52f, 90f, 204f, 210f), 160f, 40f, false, lineP(WHITE, 8f))
                c.drawArc(RectF(52f, 90f, 204f, 210f), 340f, 40f, false, lineP(WHITE, 8f))
            }
        })
    }

    private fun clockFace(c: Canvas) {
        c.drawCircle(128f, 128f, 116f, fillP().apply { color = 0xFF37474F.toInt() })
        c.drawCircle(128f, 128f, 102f, fillP().apply { color = WHITE })
        for (i in 0 until 12) {
            val a = rad(i * 30f)
            c.drawLine((128 + 84 * sin(a)).toFloat(), (128 - 84 * cos(a)).toFloat(), (128 + 96 * sin(a)).toFloat(), (128 - 96 * cos(a)).toFloat(), lineP(0xFF37474F.toInt(), if (i % 3 == 0) 7f else 4f))
        }
    }

    internal fun hand(c: Canvas, cx: Float, cy: Float, deg: Float, len: Float, w: Float, color: Int) {
        val a = rad(deg)
        c.drawLine(cx, cy, (cx + len * sin(a)).toFloat(), (cy - len * cos(a)).toFloat(), lineP(color, w))
    }

    private fun times() {
        var id = 320
        add(id++, "Time", "Clock ticking", "clock ticking time seconds tick tock watch", frames = 6, fps = 6f, art = { c, f ->
            clockFace(c)
            hand(c, 128f, 128f, 305f, 50f, 12f, INK); hand(c, 128f, 128f, 60f, 74f, 8f, INK)
            hand(c, 128f, 128f, f * 60f, 86f, 5f, 0xFFE53935.toInt())
            c.drawCircle(128f, 128f, 9f, fillP().apply { color = 0xFFE53935.toInt() })
        })
        add(id++, "Time", "Clock spinning", "clock spinning fast time passing hours speed timelapse", frames = 8, fps = 10f, art = { c, f ->
            clockFace(c)
            hand(c, 128f, 128f, 300f + f * 3.75f, 50f, 12f, INK); hand(c, 128f, 128f, f * 45f, 76f, 8f, INK)
            c.drawCircle(128f, 128f, 9f, fillP().apply { color = INK })
        })
        add(id++, "Time", "Stopwatch", "stopwatch timer race fast time speed seconds", frames = 6, fps = 6f, art = { c, f ->
            c.drawRoundRect(RectF(108f, 8f, 148f, 36f), 8f, 8f, fillP().apply { color = 0xFF546E7A.toInt() })
            c.drawRect(120f, 30f, 136f, 52f, fillP().apply { color = 0xFF546E7A.toInt() })
            c.drawCircle(128f, 148f, 98f, fillP().apply { color = 0xFFE53935.toInt() })
            c.drawCircle(128f, 148f, 82f, fillP().apply { color = WHITE })
            for (i in 0 until 12) {
                val a = rad(i * 30f)
                c.drawLine((128 + 66 * sin(a)).toFloat(), (148 - 66 * cos(a)).toFloat(), (128 + 78 * sin(a)).toFloat(), (148 - 78 * cos(a)).toFloat(), lineP(0xFF37474F.toInt(), 4f))
            }
            hand(c, 128f, 148f, f * 60f, 64f, 7f, 0xFFE53935.toInt())
            c.drawCircle(128f, 148f, 9f, fillP().apply { color = INK })
        })
        add(id++, "Time", "Alarm clock ringing", "alarm clock ringing wake up morning bell time", live = 5, frames = 2, fps = 5f, art = { c, f ->
            c.drawCircle(60f, 62f, 38f, fillP().apply { color = 0xFFFFC107.toInt() })
            c.drawCircle(196f, 62f, 38f, fillP().apply { color = 0xFFFFC107.toInt() })
            c.drawLine(70f, 226f, 52f, 248f, lineP(INK, 12f)); c.drawLine(186f, 226f, 204f, 248f, lineP(INK, 12f))
            c.drawCircle(128f, 140f, 92f, fillP().apply { color = 0xFFE53935.toInt() })
            c.drawCircle(128f, 140f, 74f, fillP().apply { color = WHITE })
            hand(c, 128f, 140f, 300f, 38f, 9f, INK); hand(c, 128f, 140f, 0f, 56f, 6f, INK)
            c.drawCircle(128f, 140f, 7f, fillP().apply { color = INK })
            if (f == 1) {
                c.drawArc(RectF(2f, 20f, 40f, 90f), 110f, 140f, false, lineP(0xFF263238.toInt(), 6f))
                c.drawArc(RectF(216f, 20f, 254f, 90f), 290f, 140f, false, lineP(0xFF263238.toInt(), 6f))
            }
        })
        add(id++, "Time", "Hourglass", "hourglass sand time waiting running out deadline", frames = 3, fps = 1.2f, art = { c, f ->
            val glass = Path().apply { moveTo(64f, 36f); lineTo(192f, 36f); lineTo(140f, 128f); lineTo(192f, 220f); lineTo(64f, 220f); lineTo(116f, 128f); close() }
            c.drawPath(glass, fillP().apply { color = 0x55B3E5FC })
            c.save(); c.clipPath(glass)
            c.drawRect(60f, 36f + f * 40f, 196f, 128f, fillP().apply { color = 0xFFFFC107.toInt() })
            val h = 24f + f * 34f
            c.drawRect(60f, 220f - h, 196f, 224f, fillP().apply { color = 0xFFFFC107.toInt() })
            c.drawLine(128f, 128f, 128f, 220f - h, lineP(0xFFFFC107.toInt(), 5f))
            c.restore()
            c.drawPath(glass, lineP(0xFF546E7A.toInt(), 7f))
            c.drawRoundRect(RectF(46f, 14f, 210f, 38f), 8f, 8f, fillP().apply { color = 0xFF8D6E63.toInt() })
            c.drawRoundRect(RectF(46f, 218f, 210f, 242f), 8f, 8f, fillP().apply { color = 0xFF8D6E63.toInt() })
        })
        add(id++, "Time", "Calendar days", "calendar date day days month schedule flipping", frames = 3, fps = 2f, art = { c, f ->
            gloss(c, roundRect(26f, 36f, 230f, 232f, 20f), WHITE, 0xFFECEFF1.toInt(), 0xFF546E7A.toInt(), 6f)
            c.drawRoundRect(RectF(26f, 36f, 230f, 100f), 20f, 20f, fillP().apply { color = 0xFFE53935.toInt() })
            c.drawRect(26f, 80f, 230f, 100f, fillP().apply { color = 0xFFE53935.toInt() })
            c.drawCircle(76f, 34f, 12f, fillP().apply { color = INK }); c.drawCircle(180f, 34f, 12f, fillP().apply { color = INK })
            fit(c, listOf("17", "18", "19")[f], 128f, 170f, 120f, INK, 100f)
        })
        add(id++, "Time", "Countdown 3-2-1", "countdown 3 2 1 timer start launch ready go numbers", frames = 3, fps = 1f, art = { c, f ->
            gloss(c, Path().apply { addCircle(128f, 128f, 112f, Path.Direction.CW) }, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 8f)
            fit(c, listOf("3", "2", "1")[f], 128f, 128f, 110f, WHITE, 150f)
        })
        add(id++, "Time", "Speedometer", "speedometer speed gauge fast meter dial performance", frames = 6, fps = 6f, art = { c, f ->
            val cx = 128f; val cy = 170f; val r = 88f
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 180f, 60f, false, lineP(0xFF43A047.toInt(), 26f).apply { strokeCap = Paint.Cap.BUTT })
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 240f, 60f, false, lineP(0xFFFFC107.toInt(), 26f).apply { strokeCap = Paint.Cap.BUTT })
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 300f, 60f, false, lineP(0xFFE53935.toInt(), 26f).apply { strokeCap = Paint.Cap.BUTT })
            val ang = floatArrayOf(195f, 235f, 275f, 325f, 275f, 235f)[f]
            val a = rad(ang)
            c.drawLine(cx, cy, (cx + 76 * cos(a)).toFloat(), (cy + 76 * sin(a)).toFloat(), lineP(INK, 10f))
            c.drawCircle(cx, cy, 14f, fillP().apply { color = INK })
        })
    }

    private fun barsArt(colorOf: (Int) -> Int): (Canvas, Int) -> Unit = { c, f ->
        val n = 13
        for (i in 0 until n) {
            val u = (i + 0.5f) / n
            val env = 0.35f + 0.65f * (1f - abs(u - 0.5f) * 1.4f)
            val h = (36f + 180f * hz(f * 7 + 3, i) * env).coerceAtMost(226f)
            val x = 22f + i * 17.5f
            c.drawLine(x, 128f - h / 2f, x, 128f + h / 2f, lineP(colorOf(i), 11f))
        }
    }

    private fun speaker(c: Canvas, arcs: Int, muted: Boolean) {
        val body = Path().apply { moveTo(34f, 100f); lineTo(80f, 100f); lineTo(136f, 56f); lineTo(136f, 200f); lineTo(80f, 156f); lineTo(34f, 156f); close() }
        gloss(c, body, 0xFFE3F2FD.toInt(), 0xFF64B5F6.toInt(), 0xFF0B3D7A.toInt(), 8f)
        for (k in 0 until arcs) {
            val r = 36f + k * 30f
            c.drawArc(RectF(136f - r + 20f, 128f - r, 136f + r + 20f, 128f + r), -45f, 90f, false, lineP(0xFF1565C0.toInt(), 12f))
        }
        if (muted) {
            val p = lineP(0xFFE53935.toInt(), 16f)
            c.drawLine(168f, 98f, 228f, 158f, p); c.drawLine(228f, 98f, 168f, 158f, p)
        }
    }

    private fun sounds() {
        var id = 340
        val rainbow = { i: Int -> Color.HSVToColor(floatArrayOf(i * 300f / 13f, 0.85f, 1f)) }
        add(id++, "Sound", "Sound wave rainbow", "sound wave audio voice bars rainbow colourful music recording", frames = 8, fps = 9f, art = barsArt(rainbow))
        for ((n, col) in listOf("red" to 0xFFFF1744, "cyan" to 0xFF00E5FF, "green" to 0xFF00E676, "purple" to 0xFFD500F9, "gold" to 0xFFFFC400)) {
            val cc = col.toInt()
            add(id++, "Sound", "Sound wave $n", "sound wave audio voice bars $n music recording", frames = 8, fps = 9f, art = barsArt { cc })
        }
        add(id++, "Sound", "Equalizer", "equalizer eq levels audio music led bars", frames = 8, fps = 8f, art = { c, f ->
            for (col in 0 until 9) {
                val lvl = 2 + (hz(f * 5 + 1, col) * 8f).toInt()
                for (row in 0 until lvl) {
                    val color = if (row < 5) 0xFF00E676.toInt() else if (row < 8) 0xFFFFEA00.toInt() else 0xFFFF1744.toInt()
                    c.drawRoundRect(RectF(14f + col * 26f, 232f - row * 22f, 34f + col * 26f, 246f - row * 22f), 4f, 4f, fillP().apply { this.color = color })
                }
            }
        })
        add(id++, "Sound", "Line wave", "sound wave line sine audio signal frequency", frames = 8, fps = 10f, art = { c, f ->
            val path = Path()
            val ph = f * PI / 4
            var x = 8
            while (x <= 248) {
                val u = (x - 128) / 120.0
                val env = 1.0 - u * u
                val y = (128 + 76 * env * sin(x / 17.0 + ph)).toFloat()
                if (x == 8) path.moveTo(x.toFloat(), y) else path.lineTo(x.toFloat(), y)
                x += 4
            }
            c.drawPath(path, lineP(0x5500E5FF, 26f))
            c.drawPath(path, lineP(0xFF00E5FF.toInt(), 9f))
            c.drawPath(path, lineP(WHITE, 3f))
        })
        add(id++, "Sound", "Circle wave", "sound wave circle ripple pulse sonar radar signal", frames = 4, fps = 4f, art = { c, f ->
            for (k in 0 until 3) {
                val t = ((f / 4f) + k / 3f) % 1f
                val r = 16f + 104f * t
                val a = ((1f - t) * 255).toInt()
                c.drawCircle(128f, 128f, r, lineP((0xFF00E5FF.toInt() and 0x00FFFFFF) or (a shl 24), 10f))
            }
            c.drawCircle(128f, 128f, 14f, fillP().apply { color = 0xFF00E5FF.toInt() })
        })
        add(id++, "Sound", "Heartbeat line", "heartbeat ecg pulse heart rate line medical monitor", live = 4, art = { c, _ ->
            val p = Path().apply {
                moveTo(8f, 140f); lineTo(70f, 140f); lineTo(90f, 108f); lineTo(106f, 184f); lineTo(124f, 40f); lineTo(144f, 220f); lineTo(160f, 140f); lineTo(248f, 140f)
            }
            c.drawPath(p, lineP(0x5500E676, 24f))
            c.drawPath(p, lineP(0xFF00E676.toInt(), 9f))
        })
        add(id++, "Sound", "Microphone", "microphone mic voice speak podcast record audio", live = 4, art = { c, _ ->
            gloss(c, roundRect(90f, 16f, 166f, 142f, 38f), 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 0xFF263238.toInt(), 7f)
            for (i in 0 until 4) c.drawLine(98f, 44f + i * 20f, 158f, 44f + i * 20f, lineP(0xFF455A64.toInt(), 4f))
            c.drawArc(RectF(60f, 70f, 196f, 186f), 0f, 180f, false, lineP(0xFF455A64.toInt(), 12f))
            c.drawLine(128f, 186f, 128f, 228f, lineP(0xFF455A64.toInt(), 12f))
            c.drawLine(88f, 232f, 168f, 232f, lineP(0xFF455A64.toInt(), 14f))
        })
        add(id++, "Sound", "Headphones", "headphones music listen audio headset", live = 4, art = { c, _ ->
            c.drawArc(RectF(40f, 30f, 216f, 206f), 180f, 180f, false, lineP(0xFF37474F.toInt(), 18f))
            gloss(c, roundRect(26f, 112f, 82f, 208f, 22f), 0xFFBA68C8.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt(), 6f)
            gloss(c, roundRect(174f, 112f, 230f, 208f, 22f), 0xFFBA68C8.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt(), 6f)
        })
        add(id++, "Sound", "Volume up", "volume up loud speaker louder sound audio", frames = 3, fps = 3f, art = { c, f -> speaker(c, (f + 2) % 3 + 1, false) })
        add(id++, "Sound", "Volume down", "volume down quiet speaker lower softer sound audio", frames = 3, fps = 3f, art = { c, f -> speaker(c, 3 - f, false) })
        add(id++, "Sound", "Muted speaker", "mute muted speaker silent no sound off", art = { c, _ -> speaker(c, 0, true) })
    }
}
