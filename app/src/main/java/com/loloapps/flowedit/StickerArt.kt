package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Colourful emoji-style stickers, drawn in code (no downloads, no licences). Animated ones are a few drawings shown one after the other
 * (a traffic light, a blinking bulb) and/or moved by the sticker's motion (beat, bounce, wobble...). Still ones use the phone's own emoji font.
 */
object StickerArt {
    class Def(
        val id: Int, val icon: String, val name: String, val live: Int, val frames: Int, val fps: Float,
        val cat: String = "Animated", val keys: String = "", val art: ((Canvas, Int) -> Unit)? = null
    )

    /** Live motions a sticker can have (Pop.live). */
    val motions = listOf("None", "Beat", "Bounce", "Wobble", "Pulse", "Shake", "Spin", "Float", "Blink", "Swing")

    const val EMOJI = 99

    val animated = listOf(
        Def(20, "❤️", "Beating heart", 1, 1, 0f),
        Def(21, "💔", "Broken heart", 4, 2, 2.5f),
        Def(22, "💡", "Light bulb", 0, 2, 2.5f),
        Def(23, "🌈", "Rainbow", 4, 1, 0f),
        Def(24, "🚿", "Shower", 0, 3, 8f),
        Def(25, "🚦", "Traffic light", 0, 3, 1f),
        Def(26, "💥", "Explosion with hearts", 4, 2, 6f),
        Def(27, "🎇", "Fireworks", 0, 3, 5f),
        Def(28, "🧨", "Dynamite", 0, 2, 8f),
        Def(29, "⚠️", "Warning", 0, 2, 2.5f),
        Def(30, "🔔", "Bell", 9, 1, 0f),
        Def(31, "💬", "Speech bubble", 2, 1, 0f),
        Def(32, "💭", "Thought bubble", 7, 1, 0f),
        Def(33, "📳", "Phone buzzing", 5, 1, 0f),
        Def(34, "🎼", "Music", 2, 1, 0f),
        Def(35, "🔥", "Fire", 0, 2, 6f),
        Def(36, "✨", "Sparkle", 4, 1, 0f)
    )

    /** Still emoji, drawn with the phone's own emoji font. The sticker id is 100 + the place in this list. */
    val emojis = listOf(
        "♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓", "⛎",
        "♀️", "♥️", "♨️", "🚫", "🚭", "🫀", "❤️‍🔥", "💔", "🔕", "💬", "💭", "📳", "🎼", "🌈", "🎇", "🧨", "💡", "🚿", "⚠️", "🚦"
    )

    /** The hand-made animated stickers plus the big sticker bank (StickerBank.kt). */
    val all: List<Def> by lazy { animated + StickerBank.items + StickerBank2.items + StickerBank3.items + StickerBank4.items + StickerBank5.items + StickerBank6.items + StickerBank7.items }
    private val byId: Map<Int, Def> by lazy { all.associateBy { it.id } }

    fun animatedDef(shape: Int): Def? = byId[shape]

    val categories = listOf("Animated", "Alerts", "Warning", "Arrows", "Highlights", "Time", "Sound", "Chat", "Video", "Fx", "Money", "Learn", "Tech", "Achieve", "Faces", "Callout", "Symbols", "Hands", "Objects", "Animals", "Food", "Transport", "Shapes", "Emoji")

    /** Stickers whose name, keywords or group contain every word of [query]. */
    fun search(query: String): List<Def> {
        val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return all.filter { d ->
            val hay = (d.name + " " + d.keys + " " + d.cat).lowercase()
            words.all { hay.contains(it) }
        }
    }

    fun frameCount(p: Pop): Int = if (p.kind == PopKind.ARROW && p.path.isEmpty()) (animatedDef(p.shape)?.frames ?: 1) else 1

    /** Which drawing to show [tSec] seconds into the scene. */
    fun frameIndex(p: Pop, tSec: Float): Int {
        val d = animatedDef(p.shape) ?: return 0
        if (d.frames <= 1 || d.fps <= 0f) return 0
        val n = ((tSec - p.startSec).coerceAtLeast(0f) * d.fps).toInt()
        return n % d.frames
    }

    fun nameOf(p: Pop): String? = when {
        p.shape == EMOJI -> p.text
        else -> animatedDef(p.shape)?.let { (it.icon + " " + it.name).trim() }
    }

    fun frames(p: Pop): List<Bitmap> {
        if (p.shape == EMOJI) return listOf(emoji(p.text))
        val d = animatedDef(p.shape) ?: return listOf(emoji("⭐"))
        val art = d.art
        return List(d.frames) { f ->
            if (art == null) draw(d.id, f) else {
                val (b, c) = newBmp()
                c.scale(0.92f, 0.92f, 128f, 128f)
                art(c, f)
                b
            }
        }
    }

    // ------------------------------------------------------------ helpers

    internal const val S = 256

    internal fun newBmp(): Pair<Bitmap, Canvas> {
        val b = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        return b to Canvas(b)
    }

    internal fun fillP() = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    internal fun lineP(col: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = w; color = col; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    /** Draws [path] filled with a top-to-bottom gradient and an edge line. */
    internal fun gloss(c: Canvas, path: Path, top: Int, bottom: Int, edge: Int, edgeW: Float = 8f) {
        val b = RectF(); path.computeBounds(b, true)
        val f = fillP().apply { shader = LinearGradient(0f, b.top, 0f, b.bottom, top, bottom, Shader.TileMode.CLAMP) }
        c.drawPath(path, f)
        c.drawPath(path, lineP(edge, edgeW))
    }

    internal fun shine(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, rot: Float = -25f) {
        c.save(); c.rotate(rot, cx, cy)
        c.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), fillP().apply { color = Color.argb(150, 255, 255, 255) })
        c.restore()
    }

    internal fun heartPath(cx: Float, cy: Float, k: Float): Path {
        val p = Path().apply {
            moveTo(128f, 226f)
            cubicTo(-10f, 130f, 20f, 20f, 128f, 86f)
            cubicTo(236f, 20f, 266f, 130f, 128f, 226f)
            close()
        }
        val m = Matrix()
        m.setScale(k, k, 128f, 140f)
        m.postTranslate(cx - 128f, cy - 140f)
        p.transform(m)
        return p
    }

    internal fun star4(cx: Float, cy: Float, r: Float, inner: Float): Path = Path().apply {
        for (i in 0 until 8) {
            val a = -PI / 2 + i * PI / 4
            val rr = if (i % 2 == 0) r else r * inner
            val x = (cx + rr * cos(a)).toFloat(); val y = (cy + rr * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    internal fun burst(cx: Float, cy: Float, rOut: Float, rIn: Float, n: Int, rot: Float): Path = Path().apply {
        for (i in 0 until n * 2) {
            val a = rot + i * PI / n
            val jit = if (i % 4 == 0) 1f else if (i % 4 == 2) 0.88f else 1f
            val rr = if (i % 2 == 0) rOut * jit else rIn
            val x = (cx + rr * cos(a)).toFloat(); val y = (cy + rr * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    // ------------------------------------------------------------ emoji font

    fun emoji(text: String): Bitmap {
        val (b, c) = newBmp()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 190f; textAlign = Paint.Align.CENTER }
        val fm = p.fontMetrics
        c.drawText(text, 128f, 128f - (fm.ascent + fm.descent) / 2f, p)
        return b
    }

    // ------------------------------------------------------------ the drawings

    private fun draw(id: Int, f: Int): Bitmap {
        val (b, c) = newBmp()
        c.scale(0.92f, 0.92f, 128f, 128f)
        when (id) {
            20 -> {
                val h = heartPath(128f, 140f, 1f)
                gloss(c, h, 0xFFFF6B7D.toInt(), 0xFFD01F3C.toInt(), 0xFF8B0F25.toInt())
                shine(c, 82f, 84f, 26f, 14f)
            }
            21 -> {
                val dx = if (f == 0) 0f else 9f
                val rot = if (f == 0) 0f else 5f
                val zig = floatArrayOf(128f, 0f, 112f, 60f, 148f, 104f, 112f, 150f, 142f, 196f, 126f, 256f)
                fun half(left: Boolean) = Path().apply {
                    moveTo(if (left) 0f else 256f, 0f)
                    lineTo(zig[0], zig[1]); lineTo(zig[2], zig[3]); lineTo(zig[4], zig[5]); lineTo(zig[6], zig[7]); lineTo(zig[8], zig[9]); lineTo(zig[10], zig[11])
                    lineTo(if (left) 0f else 256f, 256f); close()
                }
                for (left in listOf(true, false)) {
                    c.save()
                    c.translate(if (left) -dx else dx, 0f)
                    c.rotate(if (left) -rot else rot, 128f, 226f)
                    c.clipPath(half(left))
                    gloss(c, heartPath(128f, 140f, 1f), 0xFFFF6B7D.toInt(), 0xFFB71C35.toInt(), 0xFF8B0F25.toInt())
                    c.restore()
                }
                shine(c, 82f, 84f, 24f, 12f)
            }
            22 -> {
                val on = f == 1
                if (on) {
                    for (k in 0 until 9) {
                        val a = PI + k * PI / 8
                        c.drawLine((128 + 82 * cos(a)).toFloat(), (112 + 82 * sin(a)).toFloat(), (128 + 112 * cos(a)).toFloat(), (112 + 112 * sin(a)).toFloat(), lineP(0xFFFFB300.toInt(), 10f))
                    }
                    c.drawCircle(128f, 112f, 78f, fillP().apply { shader = RadialGradient(128f, 112f, 78f, 0x66FFF59D, 0x00FFF59D, Shader.TileMode.CLAMP) })
                }
                val bulb = Path().apply {
                    addCircle(128f, 108f, 58f, Path.Direction.CW)
                    moveTo(98f, 150f); lineTo(158f, 150f); lineTo(150f, 184f); lineTo(106f, 184f); close()
                }
                if (on) gloss(c, bulb, 0xFFFFF59D.toInt(), 0xFFFFD600.toInt(), 0xFFB38600.toInt())
                else gloss(c, bulb, 0xFFE6E2C8.toInt(), 0xFFB5B198.toInt(), 0xFF7A7860.toInt())
                shine(c, 104f, 84f, 20f, 11f)
                val cap = Path().apply { addRoundRect(RectF(100f, 184f, 156f, 224f), 10f, 10f, Path.Direction.CW) }
                gloss(c, cap, 0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 0xFF37474F.toInt())
                c.drawLine(104f, 198f, 152f, 198f, lineP(0xFF37474F.toInt(), 5f))
                c.drawLine(106f, 211f, 150f, 211f, lineP(0xFF37474F.toInt(), 5f))
            }
            23 -> {
                val cols = intArrayOf(0xFFF44336.toInt(), 0xFFFF9800.toInt(), 0xFFFFEB3B.toInt(), 0xFF4CAF50.toInt(), 0xFF2196F3.toInt(), 0xFF9C27B0.toInt())
                for (k in cols.indices) {
                    val r = 112f - k * 15f
                    c.drawArc(RectF(128f - r, 196f - r, 128f + r, 196f + r), 180f, 180f, false, lineP(cols[k], 17f).apply { strokeCap = Paint.Cap.BUTT })
                }
                for (side in listOf(40f, 216f)) {
                    val cl = Path().apply {
                        addCircle(side - 18f, 210f, 24f, Path.Direction.CW); addCircle(side + 4f, 196f, 30f, Path.Direction.CW)
                        addCircle(side + 26f, 212f, 22f, Path.Direction.CW)
                    }
                    c.drawPath(cl, fillP().apply { color = Color.WHITE })
                    c.drawPath(cl, lineP(0xFFB0BEC5.toInt(), 4f))
                }
            }
            24 -> {
                val head = Path().apply { moveTo(48f, 70f); cubicTo(60f, 6f, 196f, 6f, 208f, 70f); close() }
                gloss(c, head, 0xFFCFD8DC.toInt(), 0xFF78909C.toInt(), 0xFF37474F.toInt())
                c.drawLine(128f, 6f, 128f, 0f, lineP(0xFF37474F.toInt(), 8f))
                for (k in 0 until 5) c.drawCircle(70f + k * 29f, 78f, 5f, fillP().apply { color = 0xFF37474F.toInt() })
                for (col in 0 until 5) {
                    for (row in 0 until 3) {
                        val x = 70f + col * 29f
                        val y = 96f + ((row * 50 + f * 17 + col * 11) % 150)
                        c.drawLine(x, y, x - 2f, y + 22f, lineP(0xFF4FC3F7.toInt(), 8f))
                    }
                }
            }
            25 -> {
                val box = Path().apply { addRoundRect(RectF(72f, 10f, 184f, 246f), 30f, 30f, Path.Direction.CW) }
                gloss(c, box, 0xFF546E7A.toInt(), 0xFF263238.toInt(), 0xFF000000.toInt())
                val on = intArrayOf(0xFFFF1744.toInt(), 0xFFFFD600.toInt(), 0xFF00E676.toInt())
                val dim = intArrayOf(0xFF5A2A2A.toInt(), 0xFF5A5A2A.toInt(), 0xFF2A5A3A.toInt())
                for (k in 0 until 3) {
                    val cy = 64f + k * 64f
                    val lit = k == f
                    if (lit) c.drawCircle(128f, cy, 44f, fillP().apply { shader = RadialGradient(128f, cy, 44f, (on[k] and 0x00FFFFFF) or 0x77000000, on[k] and 0x00FFFFFF, Shader.TileMode.CLAMP) })
                    c.drawCircle(128f, cy, 26f, fillP().apply { color = if (lit) on[k] else dim[k] })
                    if (lit) shine(c, 120f, cy - 8f, 9f, 5f)
                }
            }
            26 -> {
                val rot = if (f == 0) 0f else 0.2f
                val k = if (f == 0) 1f else 0.93f
                gloss(c, burst(128f, 128f, 120f * k, 62f, 9, rot), 0xFFFF7043.toInt(), 0xFFE53935.toInt(), 0xFFB71C1C.toInt(), 6f)
                c.drawPath(burst(128f, 128f, 96f * k, 50f, 9, rot), fillP().apply { color = 0xFFFF9800.toInt() })
                c.drawPath(burst(128f, 128f, 70f * k, 38f, 9, rot), fillP().apply { color = 0xFFFFEB3B.toInt() })
                c.drawPath(burst(128f, 128f, 42f * k, 24f, 9, rot), fillP().apply { color = 0xFFFFFDE7.toInt() })
                val hx = floatArrayOf(40f, 128f, 214f, 52f, 204f, 124f, 70f, 188f)
                val hy = floatArrayOf(60f, 22f, 70f, 188f, 184f, 232f, 120f, 130f)
                for (i in hx.indices) {
                    val s = (if (i % 2 == 0) 0.2f else 0.15f) * (if (f == 0) 1f else 1.15f)
                    gloss(c, heartPath(hx[i], hy[i], s), 0xFFFF6B7D.toInt(), 0xFFD01F3C.toInt(), 0xFF8B0F25.toInt(), 3f)
                }
            }
            27 -> {
                val cols = intArrayOf(0xFFF44336.toInt(), 0xFFFFEB3B.toInt(), 0xFF2196F3.toInt(), 0xFF4CAF50.toInt(), 0xFFE040FB.toInt(), 0xFFFF9800.toInt())
                val r1 = 18f + f * 24f
                val r2 = 56f + f * 34f
                for (k in 0 until 14) {
                    val a = k * 2 * PI / 14
                    val col = cols[k % cols.size]
                    c.drawLine((128 + r1 * cos(a)).toFloat(), (128 + r1 * sin(a)).toFloat(), (128 + r2 * cos(a)).toFloat(), (128 + r2 * sin(a)).toFloat(), lineP(col, 9f))
                    c.drawCircle((128 + (r2 + 12f) * cos(a)).toFloat(), (128 + (r2 + 12f) * sin(a)).toFloat(), 6f - f, fillP().apply { color = col })
                }
                c.drawCircle(128f, 128f, 14f - f * 3f, fillP().apply { color = 0xFFFFFDE7.toInt() })
            }
            28 -> {
                c.save(); c.rotate(-25f, 128f, 150f)
                val stick = Path().apply { addRoundRect(RectF(84f, 90f, 172f, 236f), 18f, 18f, Path.Direction.CW) }
                gloss(c, stick, 0xFFFF5252.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt())
                c.drawRect(RectF(84f, 130f, 172f, 150f), fillP().apply { color = 0xFFFFEBEE.toInt() })
                c.drawRect(RectF(84f, 184f, 172f, 204f), fillP().apply { color = 0xFFFFEBEE.toInt() })
                c.drawLine(128f, 92f, 128f, 70f, lineP(0xFF5D4037.toInt(), 6f))
                c.restore()
                val fuse = Path().apply { moveTo(158f, 74f); quadTo(190f, 30f, 168f, 20f) }
                c.drawPath(fuse, lineP(0xFF5D4037.toInt(), 6f))
                val sx = 168f; val sy = 20f
                val sr = if (f == 0) 24f else 17f
                c.drawPath(star4(sx, sy, sr, 0.45f), fillP().apply { color = 0xFFFFC107.toInt() })
                c.drawPath(star4(sx, sy, sr * 0.55f, 0.45f), fillP().apply { color = Color.WHITE })
            }
            29 -> {
                val tri = Path().apply { moveTo(128f, 20f); lineTo(236f, 218f); lineTo(20f, 218f); close() }
                if (f == 0) gloss(c, tri, 0xFFFFE066.toInt(), 0xFFFFB300.toInt(), 0xFF3E2723.toInt(), 12f)
                else gloss(c, tri, 0xFFFF8A50.toInt(), 0xFFE64A19.toInt(), 0xFF3E2723.toInt(), 12f)
                c.drawLine(128f, 88f, 128f, 154f, lineP(0xFF212121.toInt(), 18f))
                c.drawCircle(128f, 188f, 11f, fillP().apply { color = 0xFF212121.toInt() })
            }
            30 -> {
                val bell = Path().apply {
                    moveTo(60f, 190f); cubicTo(78f, 168f, 74f, 120f, 82f, 98f); cubicTo(92f, 60f, 164f, 60f, 174f, 98f)
                    cubicTo(182f, 120f, 178f, 168f, 196f, 190f); close()
                }
                gloss(c, bell, 0xFFFFE082.toInt(), 0xFFFF8F00.toInt(), 0xFF8D5A00.toInt())
                c.drawCircle(128f, 56f, 12f, fillP().apply { color = 0xFFFFB300.toInt() })
                c.drawCircle(128f, 56f, 12f, lineP(0xFF8D5A00.toInt(), 6f))
                c.drawCircle(128f, 206f, 20f, fillP().apply { color = 0xFFFFB300.toInt() })
                c.drawCircle(128f, 206f, 20f, lineP(0xFF8D5A00.toInt(), 6f))
                shine(c, 104f, 110f, 10f, 28f, 8f)
            }
            31 -> {
                val body = Path().apply { addRoundRect(RectF(20f, 30f, 236f, 180f), 44f, 44f, Path.Direction.CW) }
                val tail = Path().apply { moveTo(70f, 170f); lineTo(54f, 230f); lineTo(124f, 176f); close() }
                body.op(tail, Path.Op.UNION)
                gloss(c, body, 0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt())
                for (k in 0 until 3) c.drawCircle(80f + k * 48f, 105f, 13f, fillP().apply { color = 0xFF455A64.toInt() })
            }
            32 -> {
                val cloud = Path().apply {
                    addCircle(84f, 110f, 46f, Path.Direction.CW); addCircle(130f, 84f, 52f, Path.Direction.CW)
                    addCircle(178f, 112f, 44f, Path.Direction.CW); addRoundRect(RectF(70f, 112f, 196f, 160f), 24f, 24f, Path.Direction.CW)
                }
                gloss(c, cloud, 0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt())
                c.drawCircle(78f, 196f, 15f, fillP().apply { color = Color.WHITE }); c.drawCircle(78f, 196f, 15f, lineP(0xFF546E7A.toInt(), 6f))
                c.drawCircle(46f, 232f, 9f, fillP().apply { color = Color.WHITE }); c.drawCircle(46f, 232f, 9f, lineP(0xFF546E7A.toInt(), 5f))
            }
            33 -> {
                val ph = Path().apply { addRoundRect(RectF(84f, 22f, 172f, 234f), 22f, 22f, Path.Direction.CW) }
                gloss(c, ph, 0xFF546E7A.toInt(), 0xFF263238.toInt(), 0xFF000000.toInt())
                c.drawRoundRect(RectF(94f, 46f, 162f, 196f), 8f, 8f, fillP().apply { color = 0xFF81D4FA.toInt() })
                c.drawCircle(128f, 216f, 7f, fillP().apply { color = 0xFF90A4AE.toInt() })
                for (side in listOf(-1f, 1f)) for (k in 0 until 2) {
                    val x = 128f + side * (74f + k * 22f)
                    c.drawArc(RectF(x - 12f, 98f, x + 12f, 158f), if (side < 0) 120f else -60f, 120f, false, lineP(0xFF78909C.toInt(), 8f))
                }
            }
            34 -> {
                val col = 0xFF7E57C2.toInt()
                val dk = 0xFF4527A0.toInt()
                for (nx in listOf(70f, 170f)) {
                    c.drawOval(RectF(nx - 30f, 170f, nx + 14f, 206f), fillP().apply { color = col })
                    c.drawOval(RectF(nx - 30f, 170f, nx + 14f, 206f), lineP(dk, 5f))
                    c.drawLine(nx + 12f, 188f, nx + 12f, 60f, lineP(dk, 10f))
                }
                val beam = Path().apply { moveTo(82f, 56f); lineTo(182f, 36f); lineTo(182f, 74f); lineTo(82f, 94f); close() }
                gloss(c, beam, 0xFF9575CD.toInt(), 0xFF5E35B1.toInt(), dk, 5f)
            }
            35 -> {
                val w = if (f == 0) 0f else 10f
                val outer = Path().apply {
                    moveTo(128f, 12f); cubicTo(150f + w, 70f, 214f, 96f, 206f, 160f)
                    cubicTo(200f, 220f, 150f, 246f, 128f, 246f); cubicTo(100f, 246f, 50f, 220f, 48f, 160f)
                    cubicTo(46f, 120f, 78f, 100f, 88f, 62f); cubicTo(106f - w, 84f, 112f, 62f, 128f, 12f); close()
                }
                gloss(c, outer, 0xFFFF9800.toInt(), 0xFFE53935.toInt(), 0xFFB71C1C.toInt())
                val inner = Path().apply {
                    moveTo(128f, 96f); cubicTo(146f, 130f + w / 2f, 180f, 150f, 174f, 190f)
                    cubicTo(168f, 232f, 90f, 232f, 84f, 190f); cubicTo(80f, 160f, 112f, 140f, 128f, 96f); close()
                }
                gloss(c, inner, 0xFFFFF176.toInt(), 0xFFFFA000.toInt(), 0x00000000, 0f)
            }
            36 -> {
                gloss(c, star4(120f, 132f, 100f, 0.28f), 0xFFFFF59D.toInt(), 0xFFFFC107.toInt(), 0xFFB38600.toInt(), 6f)
                gloss(c, star4(196f, 56f, 40f, 0.3f), 0xFFFFF59D.toInt(), 0xFFFFC107.toInt(), 0xFFB38600.toInt(), 4f)
                gloss(c, star4(60f, 210f, 30f, 0.3f), 0xFFFFF59D.toInt(), 0xFFFFC107.toInt(), 0xFFB38600.toInt(), 4f)
            }
        }
        return b
    }
}
