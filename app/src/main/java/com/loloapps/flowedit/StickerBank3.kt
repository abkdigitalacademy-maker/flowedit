package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import com.loloapps.flowedit.StickerArt.star4
import com.loloapps.flowedit.StickerBank.fit
import com.loloapps.flowedit.StickerBank.glow
import com.loloapps.flowedit.StickerBank.hz
import com.loloapps.flowedit.StickerBank.rad
import com.loloapps.flowedit.StickerBank.roundRect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Third part of the sticker bank: curve waves, money and business, learning, and technology. */
object StickerBank3 {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    private val WHITE = Color.WHITE
    private val INK = 0xFF263238.toInt()
    private val GOLD1 = 0xFFFFE082.toInt()
    private val GOLD2 = 0xFFFFA000.toInt()
    private val GOLDE = 0xFF8D5A00.toInt()

    private fun disc(c: Canvas, cx: Float, cy: Float, r: Float, top: Int, bot: Int, edge: Int, w: Float = 7f) {
        gloss(c, Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }, top, bot, edge, w)
    }

    private fun txt(c: Canvas, s: String, cx: Float, cy: Float, maxW: Float, color: Int, size: Float) = fit(c, s, cx, cy, maxW, color, size)

    private fun coin(c: Canvas, cx: Float, cy: Float, r: Float, sx: Float = 1f) {
        c.save(); c.scale(sx, 1f, cx, cy)
        disc(c, cx, cy, r, GOLD1, GOLD2, GOLDE, r * 0.12f)
        c.drawCircle(cx, cy, r * 0.72f, lineP(GOLDE, r * 0.07f))
        txt(c, "$", cx, cy, r * 0.9f, GOLDE, r * 1.1f)
        c.restore()
    }

    private fun bill(c: Canvas, cx: Float, cy: Float, w: Float, h: Float, rot: Float) {
        c.save(); c.rotate(rot, cx, cy)
        gloss(c, roundRect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, h * 0.14f), 0xFF81C784.toInt(), 0xFF2E7D32.toInt(), 0xFF1B5E20.toInt(), 5f)
        c.drawCircle(cx, cy, h * 0.3f, fillP().apply { color = 0xFFC8E6C9.toInt() })
        txt(c, "$", cx, cy, h * 0.4f, 0xFF1B5E20.toInt(), h * 0.5f)
        c.restore()
    }

    private fun arrowShape(c: Canvas, up: Boolean, top: Int, bot: Int, edge: Int) {
        val p = Path().apply {
            moveTo(110f, 120f); lineTo(110f, 50f); lineTo(84f, 50f); lineTo(128f, 6f); lineTo(172f, 50f); lineTo(146f, 50f); lineTo(146f, 120f); close()
        }
        if (!up) { c.save(); c.rotate(180f, 128f, 63f); gloss(c, p, top, bot, edge, 6f); c.restore() } else gloss(c, p, top, bot, edge, 6f)
    }

    init {
        curves()
        money()
        learn()
        tech()
    }

    // ------------------------------------------------------------ curve waves (in the Sound group)

    private fun curveArt(rot: Float, col: Int, shadow: Boolean, counts: IntArray): (Canvas, Int) -> Unit = { c, f ->
        c.save(); c.rotate(rot, 128f, 128f)
        val n = counts[f % counts.size]
        for (k in 0 until n) {
            val r = 44f + k * 32f
            val rect = RectF(59f - r, 128f - r, 59f + r, 128f + r)
            if (shadow) c.drawArc(rect, -42f, 84f, false, lineP(0x66000000, 22f))
            c.drawArc(rect, -42f, 84f, false, lineP(col, 16f))
        }
        c.restore()
    }

    private fun curves() {
        var id = 470
        val seq = intArrayOf(3, 1, 2, 3)
        val blue = 0xFF1E88E5.toInt()
        for ((n, r) in listOf("right" to 0f, "left" to 180f, "up" to 270f, "down" to 90f)) {
            add(id++, "Sound", "Curve wave $n", "curve wave curved sound waves signal arcs speaker $n blue", frames = 4, fps = 3f, art = curveArt(r, blue, false, seq))
        }
        for ((n, col) in listOf("red" to 0xFFE53935, "green" to 0xFF00C853, "yellow" to 0xFFFFC400, "purple" to 0xFF8E24AA, "orange" to 0xFFFF6D00)) {
            add(id++, "Sound", "Curve wave $n", "curve wave curved sound waves signal arcs $n", frames = 4, fps = 3f, art = curveArt(0f, col.toInt(), false, seq))
        }
        add(id++, "Sound", "Curve wave white", "curve wave curved sound waves signal arcs white", frames = 4, fps = 3f, art = curveArt(0f, WHITE, true, seq))
        add(id++, "Sound", "Curve wave still", "curve wave curved sound waves arcs still static", art = curveArt(0f, blue, false, intArrayOf(3)))
        add(id++, "Sound", "Curve wave pulse", "curve wave curved sound waves arcs pulse beat", live = 4, art = curveArt(0f, 0xFF00B0FF.toInt(), false, intArrayOf(3)))
        add(id++, "Sound", "Curve waves both sides", "curve waves both sides sound spread arcs left right", frames = 4, fps = 3f, art = { c, f ->
            curveArt(0f, blue, false, seq)(c, f)
            curveArt(180f, blue, false, seq)(c, f)
        })
    }

    // ------------------------------------------------------------ money and business

    private fun money() {
        var id = 500
        add(id++, "Money", "Flying money", "money flying dollar bills cash rich fly", frames = 3, fps = 3f, art = { c, f ->
            bill(c, 90f, 70f + f * 6f, 120f, 68f, -18f + f * 6f)
            bill(c, 166f, 130f - f * 6f, 120f, 68f, 14f - f * 5f)
            bill(c, 110f, 194f + f * 5f, 120f, 68f, -6f + f * 8f)
        })
        add(id++, "Money", "Falling coins", "coins falling money rain gold cash drop", frames = 4, fps = 4f, art = { c, f ->
            val xs = floatArrayOf(50f, 110f, 170f, 214f, 84f, 150f)
            for (i in 0 until 6) {
                val t = ((f / 4f) + i * 0.17f) % 1f
                coin(c, xs[i], 24f + t * 208f, 24f + (i % 2) * 6f)
            }
        })
        add(id++, "Money", "Stacked money", "money stack bills cash pile savings", art = { c, _ ->
            for (i in 0 until 4) {
                val y = 180f - i * 36f
                gloss(c, roundRect(36f + (i % 2) * 6f, y, 220f - (i % 2) * 6f, y + 44f, 8f), 0xFF81C784.toInt(), 0xFF2E7D32.toInt(), 0xFF1B5E20.toInt(), 5f)
                c.drawRect(112f, y + 2f, 144f, y + 42f, fillP().apply { color = 0xFFFFF59D.toInt() })
            }
            txt(c, "$", 128f, 88f, 60f, 0xFF1B5E20.toInt(), 64f)
        })
        add(id++, "Money", "Money bag", "money bag sack cash dollar rich wealth", live = 2, art = { c, _ ->
            val bag = Path().apply { moveTo(96f, 62f); lineTo(160f, 62f); cubicTo(244f, 130f, 232f, 244f, 128f, 244f); cubicTo(24f, 244f, 12f, 130f, 96f, 62f); close() }
            gloss(c, bag, 0xFFD7A86E.toInt(), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 7f)
            c.drawRoundRect(RectF(84f, 56f, 172f, 84f), 10f, 10f, fillP().apply { color = 0xFF5D4037.toInt() })
            txt(c, "$", 128f, 164f, 90f, WHITE, 120f)
            c.drawPath(Path().apply { moveTo(96f, 62f); lineTo(80f, 22f); lineTo(112f, 46f); lineTo(128f, 14f); lineTo(144f, 46f); lineTo(176f, 22f); lineTo(160f, 62f); close() }, fillP().apply { color = 0xFFD7A86E.toInt() })
        })
        add(id++, "Money", "Opening wallet", "wallet open money cash pay pocket", frames = 2, fps = 1.5f, art = { c, f ->
            if (f == 1) { bill(c, 108f, 82f, 110f, 62f, -12f); bill(c, 148f, 74f, 110f, 62f, 8f) }
            gloss(c, roundRect(22f, 92f, 234f, 220f, 24f), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1B14.toInt(), 7f)
            if (f == 0) gloss(c, roundRect(22f, 92f, 234f, 150f, 24f), 0xFFA1887F.toInt(), 0xFF5D4037.toInt(), 0xFF2B1B14.toInt(), 6f)
            gloss(c, roundRect(172f, 140f, 244f, 190f, 16f), 0xFF6D4C41.toInt(), 0xFF3E2723.toInt(), 0xFF1B100B.toInt(), 5f)
            c.drawCircle(196f, 165f, 11f, fillP().apply { color = 0xFFFFC107.toInt() })
        })
        add(id++, "Money", "Empty wallet", "wallet empty broke no money poor", art = { c, _ ->
            gloss(c, roundRect(22f, 80f, 234f, 220f, 24f), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1B14.toInt(), 7f)
            c.drawRoundRect(RectF(36f, 92f, 220f, 138f), 14f, 14f, fillP().apply { color = 0xFF1B100B.toInt() })
            txt(c, "0", 128f, 178f, 60f, 0xFFE0E0E0.toInt(), 70f)
        })
        for ((up, n) in listOf(true to "Growing money", false to "Shrinking money")) {
            add(id++, "Money", n, "money balance ${if (up) "growing increase profit grow rich up" else "decreasing decrease loss shrink poor down"} bank savings", frames = 3, fps = 2f, art = { c, f ->
                val rows = if (up) (if (f == 0) 3 else f) else 3 - f
                for (r in 0 until rows) {
                    val y = 224f - r * 28f
                    c.drawOval(RectF(48f, y - 16f, 208f, y + 18f), fillP().apply { color = GOLDE })
                    c.drawOval(RectF(48f, y - 24f, 208f, y + 8f), fillP().apply { color = GOLD2 })
                    c.drawOval(RectF(60f, y - 20f, 196f, y + 2f), fillP().apply { color = GOLD1 })
                }
                c.save(); c.translate(0f, if (up) 0f else 40f)
                if (up) arrowShape(c, true, 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt()) else arrowShape(c, false, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt())
                c.restore()
            })
        }
        for ((up, n) in listOf(true to "Profit graph", false to "Loss graph")) {
            add(id++, "Money", n, "graph chart ${if (up) "up growth profit increase rising stocks" else "down loss decline falling crash drop"} financial business", frames = 3, fps = 2f, art = { c, f ->
                c.drawRoundRect(RectF(12f, 20f, 244f, 232f), 16f, 16f, fillP().apply { color = 0xFFECEFF1.toInt() })
                c.drawLine(32f, 40f, 32f, 210f, lineP(0xFF78909C.toInt(), 6f)); c.drawLine(32f, 210f, 230f, 210f, lineP(0xFF78909C.toInt(), 6f))
                val ys = if (up) floatArrayOf(190f, 150f, 166f, 110f, 54f) else floatArrayOf(54f, 100f, 84f, 150f, 194f)
                val xs = floatArrayOf(44f, 84f, 124f, 164f, 212f)
                val n2 = (3 + f).coerceAtMost(5)
                val line = Path()
                for (i in 0 until n2) if (i == 0) line.moveTo(xs[i], ys[i]) else line.lineTo(xs[i], ys[i])
                val col = if (up) 0xFF00C853.toInt() else 0xFFE53935.toInt()
                c.drawPath(line, lineP(col, 12f))
                c.drawCircle(xs[n2 - 1], ys[n2 - 1], 14f, fillP().apply { color = col })
            })
        }
        add(id++, "Money", "Profit", "profit gain plus win money green positive", art = { c, _ ->
            disc(c, 128f, 128f, 112f, 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt(), 8f)
            txt(c, "+$", 128f, 128f, 160f, WHITE, 110f)
        })
        add(id++, "Money", "Loss", "loss minus lose money red negative debt", art = { c, _ ->
            disc(c, 128f, 128f, 112f, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 8f)
            txt(c, "-$", 128f, 128f, 160f, WHITE, 110f)
        })
        add(id++, "Money", "Calculator", "calculator maths numbers count budget sum", frames = 2, fps = 1f, art = { c, f ->
            gloss(c, roundRect(48f, 14f, 208f, 242f, 22f), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 7f)
            c.drawRoundRect(RectF(64f, 32f, 192f, 84f), 10f, 10f, fillP().apply { color = 0xFF1B5E20.toInt() })
            txt(c, if (f == 0) "1,250" else "9,870", 128f, 58f, 108f, 0xFFB9F6CA.toInt(), 40f)
            for (r in 0 until 4) for (k in 0 until 3) {
                val col = if (k == 2 && r < 3) 0xFFFFA726.toInt() else 0xFFECEFF1.toInt()
                c.drawRoundRect(RectF(66f + k * 42f, 100f + r * 34f, 98f + k * 42f, 128f + r * 34f), 7f, 7f, fillP().apply { color = col })
            }
        })
        add(id++, "Money", "Credit card", "credit card bank payment pay visa debit chip", art = { c, _ ->
            gloss(c, roundRect(12f, 56f, 244f, 200f, 24f), 0xFF42A5F5.toInt(), 0xFF1A237E.toInt(), 0xFF0D1250.toInt(), 6f)
            gloss(c, roundRect(36f, 96f, 88f, 132f, 8f), GOLD1, GOLD2, GOLDE, 3f)
            txt(c, "1234  5678", 128f, 162f, 180f, WHITE, 30f)
            c.drawCircle(196f, 100f, 18f, fillP().apply { color = 0xCCFF5252.toInt() }); c.drawCircle(214f, 100f, 18f, fillP().apply { color = 0xCCFFC107.toInt() })
        })
        add(id++, "Money", "Debit card", "debit card bank atm payment pay chip", art = { c, _ ->
            gloss(c, roundRect(12f, 56f, 244f, 200f, 24f), 0xFFFFB74D.toInt(), 0xFFE65100.toInt(), 0xFF8A3B00.toInt(), 6f)
            c.drawRect(12f, 84f, 244f, 112f, fillP().apply { color = 0xFF263238.toInt() })
            gloss(c, roundRect(36f, 128f, 88f, 164f, 8f), GOLD1, GOLD2, GOLDE, 3f)
            txt(c, "DEBIT", 176f, 168f, 90f, WHITE, 34f)
        })
        add(id++, "Money", "Bank building", "bank building finance money government savings institution", art = { c, _ ->
            gloss(c, Path().apply { moveTo(128f, 20f); lineTo(244f, 84f); lineTo(12f, 84f); close() }, 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 6f)
            txt(c, "$", 128f, 66f, 40f, 0xFF455A64.toInt(), 44f)
            for (i in 0 until 5) gloss(c, roundRect(30f + i * 44f, 96f, 52f + i * 44f, 190f, 4f), WHITE, 0xFFCFD8DC.toInt(), 0xFF455A64.toInt(), 4f)
            gloss(c, roundRect(14f, 190f, 242f, 212f, 4f), 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 4f)
            gloss(c, roundRect(2f, 212f, 254f, 238f, 4f), 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 4f)
        })
        add(id++, "Money", "ATM machine", "atm machine cash withdraw bank money dispense", frames = 2, fps = 1.5f, art = { c, f ->
            gloss(c, roundRect(36f, 16f, 220f, 238f, 18f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 7f)
            c.drawRoundRect(RectF(54f, 36f, 202f, 100f), 8f, 8f, fillP().apply { color = 0xFF1976D2.toInt() })
            txt(c, "ATM", 128f, 68f, 80f, WHITE, 40f)
            for (r in 0 until 2) for (k in 0 until 4) c.drawRoundRect(RectF(58f + k * 36f, 112f + r * 22f, 84f + k * 36f, 128f + r * 22f), 4f, 4f, fillP().apply { color = 0xFFCFD8DC.toInt() })
            c.drawRoundRect(RectF(60f, 170f, 196f, 186f), 6f, 6f, fillP().apply { color = 0xFF111111.toInt() })
            if (f == 1) bill(c, 128f, 192f, 100f, 40f, 0f)
        })
        add(id++, "Money", "Piggy bank", "piggy bank savings save money coin pig", frames = 3, fps = 2f, art = { c, f ->
            c.drawOval(RectF(24f, 80f, 224f, 214f), fillP().apply { shader = LinearGradient(0f, 80f, 0f, 214f, 0xFFFF9FB5.toInt(), 0xFFE91E63.toInt(), Shader.TileMode.CLAMP) })
            c.drawOval(RectF(24f, 80f, 224f, 214f), lineP(0xFF880E4F.toInt(), 6f))
            c.drawPath(Path().apply { moveTo(70f, 92f); lineTo(74f, 52f); lineTo(106f, 84f); close() }, fillP().apply { color = 0xFFE91E63.toInt() })
            c.drawOval(RectF(196f, 118f, 244f, 168f), fillP().apply { color = 0xFFF48FB1.toInt() })
            c.drawOval(RectF(196f, 118f, 244f, 168f), lineP(0xFF880E4F.toInt(), 5f))
            c.drawCircle(214f, 138f, 5f, fillP().apply { color = 0xFF880E4F.toInt() }); c.drawCircle(230f, 148f, 5f, fillP().apply { color = 0xFF880E4F.toInt() })
            c.drawCircle(176f, 120f, 9f, fillP().apply { color = INK })
            c.drawRect(60f, 200f, 90f, 240f, fillP().apply { color = 0xFFC2185B.toInt() }); c.drawRect(150f, 200f, 180f, 240f, fillP().apply { color = 0xFFC2185B.toInt() })
            c.drawRoundRect(RectF(88f, 90f, 150f, 100f), 5f, 5f, fillP().apply { color = 0xFF880E4F.toInt() })
            coin(c, 120f, 22f + f * 22f, 22f - f * 2f)
        })
        add(id++, "Money", "Candlestick chart", "candlestick chart stock market trading forex crypto invest", frames = 2, fps = 1.5f, art = { c, f ->
            c.drawRoundRect(RectF(10f, 20f, 246f, 236f), 16f, 16f, fillP().apply { color = 0xFF1C262B.toInt() })
            val xs = floatArrayOf(34f, 70f, 106f, 142f, 178f, 214f)
            val tops = floatArrayOf(150f, 120f, 130f, 90f, 100f, if (f == 0) 70f else 44f)
            val bots = floatArrayOf(196f, 170f, 176f, 150f, 140f, 120f)
            val ups = booleanArrayOf(false, true, false, true, true, true)
            for (i in 0 until 6) {
                val col = if (ups[i]) 0xFF00E676.toInt() else 0xFFFF1744.toInt()
                c.drawLine(xs[i], tops[i] - 16f, xs[i], bots[i] + 16f, lineP(col, 4f))
                c.drawRect(xs[i] - 10f, tops[i], xs[i] + 10f, bots[i], fillP().apply { color = col })
            }
        })
        add(id++, "Money", "Briefcase", "briefcase business work job office bag career", art = { c, _ ->
            c.drawRoundRect(RectF(88f, 40f, 168f, 100f), 16f, 16f, lineP(0xFF4E342E.toInt(), 14f))
            gloss(c, roundRect(18f, 84f, 238f, 220f, 20f), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1B14.toInt(), 7f)
            c.drawLine(18f, 144f, 238f, 144f, lineP(0xFF2B1B14.toInt(), 6f))
            gloss(c, roundRect(110f, 130f, 146f, 168f, 6f), GOLD1, GOLD2, GOLDE, 4f)
        })
        add(id++, "Money", "Gold bars", "gold bars bullion rich wealth treasure investment", frames = 2, fps = 2f, art = { c, f ->
            fun bar(x: Float, y: Float, w: Float, h: Float) {
                val p = Path().apply { moveTo(x + h * 0.35f, y); lineTo(x + w - h * 0.35f, y); lineTo(x + w, y + h); lineTo(x, y + h); close() }
                gloss(c, p, GOLD1, GOLD2, GOLDE, 5f)
            }
            bar(24f, 168f, 110f, 56f); bar(122f, 168f, 110f, 56f); bar(72f, 106f, 112f, 58f)
            if (f == 1) c.drawPath(star4(150f, 120f, 34f, 0.28f), fillP().apply { color = WHITE })
        })
        add(id++, "Money", "Cash register", "cash register shop till sale store checkout money", frames = 2, fps = 1.5f, art = { c, f ->
            gloss(c, roundRect(30f, 90f, 226f, 170f, 14f), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 6f)
            gloss(c, roundRect(60f, 28f, 196f, 92f, 12f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 6f)
            c.drawRoundRect(RectF(72f, 40f, 184f, 76f), 6f, 6f, fillP().apply { color = 0xFF00C853.toInt() })
            txt(c, "$", 128f, 58f, 30f, 0xFF005A2B.toInt(), 40f)
            for (k in 0 until 6) c.drawRoundRect(RectF(46f + k * 28f, 106f, 66f + k * 28f, 126f), 4f, 4f, fillP().apply { color = 0xFFECEFF1.toInt() })
            if (f == 1) { c.drawRoundRect(RectF(40f, 170f, 216f, 214f), 6f, 6f, fillP().apply { color = 0xFF1C262B.toInt() }); bill(c, 128f, 178f, 130f, 36f, 0f) }
            else c.drawRoundRect(RectF(30f, 170f, 226f, 214f), 10f, 10f, fillP().apply { color = 0xFF546E7A.toInt() })
        })
        add(id++, "Money", "Shopping cart", "shopping cart buy shop basket store purchase trolley", live = 7, art = { c, _ ->
            val p = lineP(0xFF37474F.toInt(), 12f)
            c.drawLine(14f, 40f, 48f, 40f, p); c.drawLine(48f, 40f, 82f, 156f, p)
            val body = Path().apply { moveTo(60f, 76f); lineTo(236f, 76f); lineTo(212f, 156f); lineTo(82f, 156f); close() }
            c.drawPath(body, fillP().apply { color = 0xFFFFC107.toInt() }); c.drawPath(body, p)
            c.drawCircle(104f, 118f, 18f, fillP().apply { color = 0xFFE53935.toInt() }); c.drawCircle(150f, 112f, 18f, fillP().apply { color = 0xFF42A5F5.toInt() }); c.drawCircle(194f, 118f, 18f, fillP().apply { color = 0xFF66BB6A.toInt() })
            c.drawCircle(100f, 196f, 16f, fillP().apply { color = 0xFF37474F.toInt() }); c.drawCircle(200f, 196f, 16f, fillP().apply { color = 0xFF37474F.toInt() })
            c.drawLine(82f, 156f, 206f, 156f, p)
        })
        add(id++, "Money", "Price tag", "price tag sale label discount shop cost", live = 3, art = { c, _ ->
            c.save(); c.rotate(-22f, 128f, 128f)
            val t = Path().apply { moveTo(36f, 70f); lineTo(176f, 70f); lineTo(232f, 128f); lineTo(176f, 186f); lineTo(36f, 186f); close() }
            gloss(c, t, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 7f)
            c.drawCircle(70f, 128f, 12f, fillP().apply { color = WHITE })
            txt(c, "$", 144f, 128f, 70f, WHITE, 96f)
            c.restore()
        })
        add(id++, "Money", "Spinning coin", "coin spinning dollar money gold flip spin", frames = 4, fps = 6f, art = { c, f -> coin(c, 128f, 128f, 108f, floatArrayOf(1f, 0.6f, 0.18f, 0.6f)[f]) })
        add(id++, "Money", "Percent", "percent percentage discount sale interest rate off", art = { c, _ ->
            disc(c, 128f, 128f, 112f, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 8f)
            txt(c, "%", 128f, 128f, 130f, WHITE, 140f)
        })
        add(id++, "Money", "Money warning", "financial warning money danger risk debt alert dollar", frames = 2, fps = 2f, art = { c, f ->
            gloss(c, Path().apply { moveTo(128f, 20f); lineTo(240f, 216f); lineTo(16f, 216f); close() }, if (f == 0) 0xFFFFE066.toInt() else 0xFFFFB74D.toInt(), if (f == 0) 0xFFFFB300.toInt() else 0xFFF57C00.toInt(), 0xFF3E2723.toInt(), 10f)
            txt(c, "$", 128f, 160f, 80f, INK, 110f)
        })
        add(id++, "Money", "Budget checklist", "budget checklist plan list todo clipboard finance tasks", art = { c, _ ->
            gloss(c, roundRect(40f, 26f, 216f, 238f, 16f), 0xFFFFF3E0.toInt(), 0xFFFFCC80.toInt(), 0xFF8D5A00.toInt(), 6f)
            gloss(c, roundRect(88f, 12f, 168f, 48f, 10f), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 4f)
            for (r in 0 until 4) {
                val y = 84f + r * 38f
                c.drawRoundRect(RectF(58f, y - 12f, 82f, y + 12f), 4f, 4f, lineP(0xFF8D5A00.toInt(), 4f))
                c.drawPath(Path().apply { moveTo(62f, y); lineTo(70f, y + 8f); lineTo(88f, y - 10f) }, lineP(0xFF00A152.toInt(), 6f))
                c.drawLine(104f, y, 190f - (if (r == 3) 40f else 0f), y, lineP(0xFF8D6E63.toInt(), 7f))
            }
        })
        add(id++, "Money", "Wallet with wings", "wallet wings flying money gone spend lose fly away", live = 7, art = { c, _ ->
            for (side in listOf(-1f, 1f)) for (k in 0 until 3) {
                c.save(); c.rotate(side * (-10f + k * 22f), 128f, 150f)
                c.drawOval(RectF(128f + side * 40f - (if (side < 0) 78f else 0f), 118f + k * 4f, 128f + side * 40f + (if (side < 0) 0f else 78f), 146f + k * 4f), fillP().apply { color = if (k == 0) WHITE else 0xFFE3F2FD.toInt() })
                c.restore()
            }
            gloss(c, roundRect(76f, 112f, 180f, 196f, 16f), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1B14.toInt(), 6f)
            c.drawCircle(160f, 154f, 9f, fillP().apply { color = 0xFFFFC107.toInt() })
        })
        add(id++, "Money", "Bitcoin", "bitcoin crypto coin digital currency btc blockchain", live = 4, art = { c, _ ->
            disc(c, 128f, 128f, 112f, 0xFFFFB74D.toInt(), 0xFFF57C00.toInt(), 0xFF8A3B00.toInt(), 8f)
            txt(c, "B", 128f, 128f, 90f, WHITE, 130f)
            for (x in listOf(112f, 140f)) { c.drawLine(x, 40f, x, 62f, lineP(WHITE, 9f)); c.drawLine(x, 194f, x, 216f, lineP(WHITE, 9f)) }
        })
        add(id++, "Money", "Receipt", "receipt bill invoice paper shopping total printing", frames = 3, fps = 2f, art = { c, f ->
            val r = Path().apply {
                moveTo(50f, 16f); lineTo(206f, 16f); lineTo(206f, 230f)
                var x = 206f
                var up = true
                while (x > 50f) { x -= 26f; lineTo(maxOf(x, 50f), if (up) 244f else 230f); up = !up }
                close()
            }
            gloss(c, r, WHITE, 0xFFECEFF1.toInt(), 0xFF78909C.toInt(), 5f)
            for (i in 0..(f + 2)) c.drawLine(72f, 48f + i * 26f, 184f - (if (i % 2 == 1) 30f else 0f), 48f + i * 26f, lineP(0xFF90A4AE.toInt(), 7f))
            txt(c, "$", 128f, 214f, 40f, 0xFF2E7D32.toInt(), 44f)
        })
    }

    // ------------------------------------------------------------ learning

    private fun learn() {
        var id = 540
        add(id++, "Learn", "Graduation cap", "graduation cap school degree university graduate education", live = 2, art = { c, _ ->
            gloss(c, Path().apply { moveTo(66f, 118f); lineTo(66f, 168f); cubicTo(66f, 198f, 190f, 198f, 190f, 168f); lineTo(190f, 118f); close() }, 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 5f)
            gloss(c, Path().apply { moveTo(128f, 52f); lineTo(244f, 100f); lineTo(128f, 148f); lineTo(12f, 100f); close() }, 0xFF607D8B.toInt(), 0xFF263238.toInt(), 0xFF000000.toInt(), 6f)
            c.drawLine(222f, 108f, 222f, 176f, lineP(0xFFFFC107.toInt(), 6f)); c.drawCircle(222f, 182f, 12f, fillP().apply { color = 0xFFFFC107.toInt() })
        })
        add(id++, "Learn", "Open book", "book open read reading study pages learn library", art = { c, _ ->
            gloss(c, Path().apply { moveTo(128f, 70f); lineTo(14f, 56f); lineTo(14f, 204f); lineTo(128f, 220f); close() }, WHITE, 0xFFE0E0E0.toInt(), 0xFF455A64.toInt(), 6f)
            gloss(c, Path().apply { moveTo(128f, 70f); lineTo(242f, 56f); lineTo(242f, 204f); lineTo(128f, 220f); close() }, WHITE, 0xFFE0E0E0.toInt(), 0xFF455A64.toInt(), 6f)
            for (i in 0 until 4) { c.drawLine(32f, 88f + i * 26f, 110f, 100f + i * 26f, lineP(0xFF90A4AE.toInt(), 6f)); c.drawLine(146f, 100f + i * 26f, 224f, 88f + i * 26f, lineP(0xFF90A4AE.toInt(), 6f)) }
        })
        add(id++, "Learn", "Closed book", "book closed cover read study learn blue", art = { c, _ ->
            gloss(c, roundRect(60f, 24f, 204f, 232f, 14f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 7f)
            c.drawRoundRect(RectF(60f, 24f, 90f, 232f), 14f, 14f, fillP().apply { color = 0xFF0D47A1.toInt() })
            c.drawLine(112f, 80f, 182f, 80f, lineP(WHITE, 8f)); c.drawLine(112f, 108f, 164f, 108f, lineP(WHITE, 8f))
            c.drawPath(Path().apply { moveTo(160f, 232f); lineTo(160f, 190f); lineTo(176f, 204f); lineTo(192f, 190f); lineTo(192f, 232f); close() }, fillP().apply { color = 0xFFE53935.toInt() })
        })
        add(id++, "Learn", "Stack of books", "books stack pile library study reading knowledge", art = { c, _ ->
            val cols = arrayOf(intArrayOf(0xFFEF5350.toInt(), 0xFFB71C1C.toInt()), intArrayOf(0xFF66BB6A.toInt(), 0xFF1B5E20.toInt()), intArrayOf(0xFF42A5F5.toInt(), 0xFF0D47A1.toInt()))
            val rects = arrayOf(floatArrayOf(20f, 168f, 236f, 226f), floatArrayOf(40f, 112f, 214f, 166f), floatArrayOf(28f, 54f, 224f, 110f))
            for (i in 0 until 3) {
                val r = rects[i]
                gloss(c, roundRect(r[0], r[1], r[2], r[3], 8f), cols[i][0], cols[i][1], INK, 5f)
                c.drawLine(r[0] + 20f, r[1] + 14f, r[0] + 20f, r[3] - 14f, lineP(0x66FFFFFF, 5f))
                c.drawLine(r[0] + 50f, (r[1] + r[3]) / 2f, r[2] - 40f, (r[1] + r[3]) / 2f, lineP(WHITE, 6f))
            }
        })
        add(id++, "Learn", "Pencil", "pencil write draw sketch school homework note", live = 3, art = { c, _ ->
            c.save(); c.rotate(-38f, 128f, 128f)
            c.drawRect(60f, 104f, 200f, 152f, fillP().apply { color = 0xFFFFCA28.toInt() })
            c.drawRect(60f, 104f, 200f, 120f, fillP().apply { color = 0xFFFFE082.toInt() })
            c.drawRect(60f, 104f, 200f, 152f, lineP(0xFF8D5A00.toInt(), 5f))
            c.drawPath(Path().apply { moveTo(200f, 104f); lineTo(244f, 128f); lineTo(200f, 152f); close() }, fillP().apply { color = 0xFFFFCC80.toInt() })
            c.drawPath(Path().apply { moveTo(232f, 120f); lineTo(244f, 128f); lineTo(232f, 136f); close() }, fillP().apply { color = INK })
            c.drawRoundRect(RectF(26f, 104f, 62f, 152f), 8f, 8f, fillP().apply { color = 0xFFF48FB1.toInt() })
            c.drawRect(56f, 104f, 66f, 152f, fillP().apply { color = 0xFFB0BEC5.toInt() })
            c.restore()
        })
        add(id++, "Learn", "Pen", "pen write sign ink signature writing blue", live = 3, art = { c, _ ->
            c.save(); c.rotate(-38f, 128f, 128f)
            gloss(c, roundRect(40f, 108f, 192f, 148f, 14f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 5f)
            c.drawPath(Path().apply { moveTo(192f, 112f); lineTo(244f, 128f); lineTo(192f, 144f); close() }, fillP().apply { color = 0xFFB0BEC5.toInt() })
            c.drawLine(190f, 128f, 244f, 128f, lineP(INK, 3f))
            c.drawRoundRect(RectF(60f, 112f, 76f, 144f), 4f, 4f, fillP().apply { color = 0xFFFFC107.toInt() })
            c.restore()
        })
        add(id++, "Learn", "Notebook", "notebook notes diary write school journal pad", art = { c, _ ->
            gloss(c, roundRect(54f, 22f, 214f, 236f, 14f), WHITE, 0xFFECEFF1.toInt(), 0xFF455A64.toInt(), 6f)
            for (i in 0 until 7) { c.drawLine(40f, 44f + i * 28f, 72f, 44f + i * 28f, lineP(0xFF78909C.toInt(), 8f)); c.drawLine(88f, 54f + i * 28f, 196f, 54f + i * 28f, lineP(0xFF90CAF9.toInt(), 4f)) }
            c.drawLine(84f, 30f, 84f, 230f, lineP(0xFFEF5350.toInt(), 3f))
        })
        add(id++, "Learn", "Exam paper", "exam paper test grade score a plus homework result", live = 3, art = { c, _ ->
            gloss(c, roundRect(44f, 16f, 212f, 240f, 10f), WHITE, 0xFFECEFF1.toInt(), 0xFF455A64.toInt(), 6f)
            for (i in 0 until 4) c.drawLine(64f, 100f + i * 28f, 192f - (if (i == 3) 50f else 0f), 100f + i * 28f, lineP(0xFF90A4AE.toInt(), 6f))
            c.drawCircle(150f, 60f, 34f, lineP(0xFFE53935.toInt(), 6f))
            txt(c, "A+", 150f, 60f, 54f, 0xFFE53935.toInt(), 44f)
        })
        add(id++, "Learn", "Certificate", "certificate award diploma achievement prize paper proof", art = { c, _ ->
            gloss(c, roundRect(14f, 38f, 242f, 190f, 8f), 0xFFFFF8E1.toInt(), 0xFFFFECB3.toInt(), GOLDE, 7f)
            c.drawRoundRect(RectF(26f, 50f, 230f, 178f), 4f, 4f, lineP(GOLD2, 3f))
            txt(c, "CERTIFICATE", 128f, 84f, 160f, 0xFF5D4037.toInt(), 28f)
            c.drawLine(52f, 118f, 204f, 118f, lineP(0xFFBCAAA4.toInt(), 5f)); c.drawLine(70f, 142f, 186f, 142f, lineP(0xFFBCAAA4.toInt(), 5f))
            c.drawPath(Path().apply { moveTo(180f, 190f); lineTo(168f, 244f); lineTo(190f, 232f); lineTo(212f, 244f); lineTo(200f, 190f); close() }, fillP().apply { color = 0xFFE53935.toInt() })
            disc(c, 190f, 176f, 26f, 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), GOLDE, 4f)
        })
        add(id++, "Learn", "Math board", "maths math equation formula chalkboard blackboard e mc2 physics science", art = { c, _ ->
            gloss(c, roundRect(10f, 30f, 246f, 214f, 12f), 0xFF2E7D32.toInt(), 0xFF1B5E20.toInt(), 0xFF8D6E63.toInt(), 12f)
            txt(c, "E = mc²", 128f, 92f, 180f, WHITE, 64f)
            txt(c, "2 + 2 = 4", 128f, 156f, 150f, 0xFFFFF59D.toInt(), 44f)
            c.drawRoundRect(RectF(30f, 214f, 226f, 226f), 4f, 4f, fillP().apply { color = 0xFF8D6E63.toInt() })
        })
        add(id++, "Learn", "Ruler", "ruler measure length school maths geometry", live = 3, art = { c, _ ->
            c.save(); c.rotate(-25f, 128f, 128f)
            gloss(c, roundRect(10f, 96f, 246f, 160f, 8f), 0xFFFFE082.toInt(), 0xFFFFB300.toInt(), 0xFF8D5A00.toInt(), 5f)
            for (i in 0 until 16) c.drawLine(26f + i * 14f, 96f, 26f + i * 14f, if (i % 5 == 0) 128f else 114f, lineP(INK, 3f))
            c.restore()
        })
        add(id++, "Learn", "Microscope", "microscope science lab biology research zoom small cells", art = { c, _ ->
            gloss(c, roundRect(60f, 214f, 200f, 240f, 8f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 5f)
            c.drawArc(RectF(70f, 70f, 210f, 214f), -70f, 220f, false, lineP(0xFF37474F.toInt(), 20f))
            c.save(); c.rotate(28f, 110f, 80f)
            gloss(c, roundRect(88f, 20f, 132f, 130f, 8f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 5f)
            c.drawRoundRect(RectF(96f, 130f, 124f, 152f), 4f, 4f, fillP().apply { color = 0xFF455A64.toInt() })
            c.restore()
            c.drawRoundRect(RectF(110f, 176f, 190f, 192f), 4f, 4f, fillP().apply { color = 0xFFB0BEC5.toInt() })
        })
        add(id++, "Learn", "Lab flask", "flask lab science chemistry experiment liquid bubbles potion", frames = 3, fps = 3f, art = { c, f ->
            val fl = Path().apply { moveTo(100f, 24f); lineTo(156f, 24f); lineTo(156f, 100f); lineTo(224f, 214f); cubicTo(232f, 232f, 220f, 240f, 200f, 240f); lineTo(56f, 240f); cubicTo(36f, 240f, 24f, 232f, 32f, 214f); lineTo(100f, 100f); close() }
            c.drawPath(fl, fillP().apply { color = 0x44B3E5FC })
            c.save(); c.clipPath(fl)
            c.drawRect(0f, 150f, 256f, 256f, fillP().apply { color = 0xFF69F0AE.toInt() })
            c.restore()
            c.drawPath(fl, lineP(0xFF455A64.toInt(), 8f))
            for (i in 0 until 3) { val t = ((f / 3f) + i * 0.33f) % 1f; c.drawCircle(100f + i * 30f, 210f - t * 90f, 8f + i * 2f, fillP().apply { color = 0x88FFFFFF.toInt() }) }
        })
        add(id++, "Learn", "DNA helix", "dna helix genetics biology science gene spiral", frames = 4, fps = 4f, art = { c, f ->
            val ph = f * PI / 2
            val a = Path(); val b = Path()
            var first = true
            var y = 16
            while (y <= 240) {
                val t = y / 224.0 * 3 * PI + ph
                val x1 = (128 + 62 * sin(t)).toFloat(); val x2 = (128 - 62 * sin(t)).toFloat()
                if (first) { a.moveTo(x1, y.toFloat()); b.moveTo(x2, y.toFloat()); first = false } else { a.lineTo(x1, y.toFloat()); b.lineTo(x2, y.toFloat()) }
                if (y % 28 == 16) c.drawLine(x1, y.toFloat(), x2, y.toFloat(), lineP(0xFFB0BEC5.toInt(), 6f))
                y += 4
            }
            c.drawPath(a, lineP(0xFF42A5F5.toInt(), 12f)); c.drawPath(b, lineP(0xFFEC407A.toInt(), 12f))
        })
        add(id++, "Learn", "Atom", "atom science physics chemistry electron nucleus orbit rotating", live = 6, art = { c, _ ->
            for (k in 0 until 3) {
                c.save(); c.rotate(k * 60f, 128f, 128f)
                c.drawOval(RectF(18f, 84f, 238f, 172f), lineP(0xFF42A5F5.toInt(), 7f))
                c.drawCircle(238f, 128f, 12f, fillP().apply { color = 0xFFFFC107.toInt() })
                c.restore()
            }
            disc(c, 128f, 128f, 26f, 0xFFFF8A80.toInt(), 0xFFE53935.toInt(), 0xFF7F0000.toInt(), 4f)
        })
        add(id++, "Learn", "Science beaker", "beaker science lab chemistry liquid experiment purple potion", frames = 3, fps = 3f, art = { c, f ->
            val bk = Path().apply { moveTo(56f, 28f); lineTo(200f, 28f); lineTo(190f, 40f); lineTo(190f, 214f); cubicTo(190f, 234f, 176f, 240f, 160f, 240f); lineTo(96f, 240f); cubicTo(80f, 240f, 66f, 234f, 66f, 214f); lineTo(66f, 40f); close() }
            c.drawPath(bk, fillP().apply { color = 0x44B3E5FC })
            c.save(); c.clipPath(bk); c.drawRect(0f, 110f, 256f, 256f, fillP().apply { color = 0xFFAB47BC.toInt() }); c.restore()
            c.drawPath(bk, lineP(0xFF455A64.toInt(), 8f))
            for (i in 0 until 3) c.drawLine(190f, 70f + i * 28f, 170f, 70f + i * 28f, lineP(0xFF455A64.toInt(), 4f))
            for (i in 0 until 3) { val t = ((f / 3f) + i * 0.33f) % 1f; c.drawCircle(98f + i * 28f, 220f - t * 100f, 9f, fillP().apply { color = 0xAAFFFFFF.toInt() }) }
        })
        add(id++, "Learn", "Blackboard", "blackboard chalkboard class school teaching lesson abc board", art = { c, _ ->
            gloss(c, roundRect(8f, 28f, 248f, 200f, 12f), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 0xFF8D6E63.toInt(), 12f)
            txt(c, "ABC", 128f, 100f, 150f, WHITE, 80f)
            c.drawLine(50f, 150f, 200f, 150f, lineP(0xCCFFFFFF.toInt(), 5f))
            c.drawRoundRect(RectF(30f, 200f, 226f, 216f), 4f, 4f, fillP().apply { color = 0xFF8D6E63.toInt() })
            c.drawRoundRect(RectF(60f, 190f, 90f, 200f), 3f, 3f, fillP().apply { color = WHITE })
        })
        add(id++, "Learn", "School bell", "school bell ring class lesson alarm hand bell", live = 9, art = { c, _ ->
            val bell = Path().apply { moveTo(56f, 168f); cubicTo(74f, 150f, 72f, 100f, 84f, 80f); cubicTo(96f, 40f, 160f, 40f, 172f, 80f); cubicTo(184f, 100f, 182f, 150f, 200f, 168f); close() }
            gloss(c, bell, GOLD1, GOLD2, GOLDE, 7f)
            c.drawCircle(128f, 188f, 16f, fillP().apply { color = GOLD2 })
            gloss(c, roundRect(108f, 124f, 148f, 240f, 14f), 0xFFA1887F.toInt(), 0xFF5D4037.toInt(), 0xFF2B1B14.toInt(), 5f)
        })
        add(id++, "Learn", "Knowledge tree", "tree knowledge growth learning ideas nature wisdom", frames = 2, fps = 2f, art = { c, f ->
            c.drawRoundRect(RectF(108f, 130f, 148f, 240f), 10f, 10f, fillP().apply { color = 0xFF6D4C41.toInt() })
            for ((x, y, r) in listOf(Triple(128f, 70f, 56f), Triple(78f, 116f, 50f), Triple(178f, 116f, 50f))) {
                c.drawCircle(x, y, r, fillP().apply { color = 0xFF43A047.toInt() }); c.drawCircle(x, y, r, lineP(0xFF1B5E20.toInt(), 5f))
            }
            val pos = arrayOf(floatArrayOf(110f, 60f), floatArrayOf(150f, 84f), floatArrayOf(70f, 116f), floatArrayOf(186f, 120f), floatArrayOf(124f, 126f))
            for (i in pos.indices) c.drawCircle(pos[i][0], pos[i][1], 11f, fillP().apply { color = if ((i + f) % 2 == 0) 0xFFFFEB3B.toInt() else 0xFFFFF59D.toInt() })
        })
        add(id++, "Learn", "Puzzle pieces", "puzzle pieces connect solve fit together teamwork jigsaw", frames = 2, fps = 1.5f, art = { c, f ->
            val gap = if (f == 0) 22f else 0f
            c.save(); c.translate(-gap, 0f)
            gloss(c, roundRect(30f, 68f, 130f, 188f, 14f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 6f)
            c.drawCircle(144f, 128f, 22f, fillP().apply { color = 0xFF1976D2.toInt() }); c.drawCircle(144f, 128f, 22f, lineP(0xFF0B3D7A.toInt(), 5f))
            c.restore()
            c.save(); c.translate(gap, 0f)
            gloss(c, roundRect(126f, 68f, 226f, 188f, 14f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 6f)
            c.drawCircle(126f, 128f, 22f, fillP().apply { color = 0xFFFFB74D.toInt() })
            c.restore()
        })
        add(id++, "Learn", "Steps up", "steps stairs progress growth level up success improve educational arrow", frames = 4, fps = 2f, art = { c, f ->
            for (i in 0 until 4) {
                val on = i <= (f + 3) % 4
                val col = if (on) 0xFFFFC107.toInt() else 0xFF90A4AE.toInt()
                c.drawRoundRect(RectF(18f + i * 54f, 200f - i * 40f, 72f + i * 54f, 236f), 6f, 6f, fillP().apply { color = col })
                c.drawRoundRect(RectF(18f + i * 54f, 200f - i * 40f, 72f + i * 54f, 236f), 6f, 6f, lineP(INK, 4f))
            }
            c.save(); c.translate(-16f, -20f); c.rotate(0f, 128f, 128f); c.scale(0.6f, 0.6f, 60f, 100f)
            arrowShape(c, true, 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt())
            c.restore()
        })
        add(id++, "Learn", "Information", "information info i help about details explain", art = { c, _ ->
            disc(c, 128f, 128f, 112f, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 8f)
            c.drawCircle(128f, 70f, 14f, fillP().apply { color = WHITE })
            c.drawRoundRect(RectF(112f, 98f, 144f, 184f), 8f, 8f, fillP().apply { color = WHITE })
        })
    }

    // ------------------------------------------------------------ technology

    private fun screenDevice(c: Canvas, l: Float, t: Float, r: Float, b: Float) {
        gloss(c, roundRect(l, t, r, b, 14f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 6f)
        c.drawRoundRect(RectF(l + 10f, t + 10f, r - 10f, b - 10f), 6f, 6f, fillP().apply { shader = LinearGradient(0f, t, 0f, b, 0xFF4FC3F7.toInt(), 0xFF1565C0.toInt(), Shader.TileMode.CLAMP) })
    }

    private fun tech() {
        var id = 600
        add(id++, "Tech", "Laptop", "laptop computer notebook pc work screen tech", art = { c, _ ->
            screenDevice(c, 40f, 46f, 216f, 168f)
            gloss(c, Path().apply { moveTo(14f, 172f); lineTo(242f, 172f); lineTo(226f, 208f); lineTo(30f, 208f); close() }, 0xFFB0BEC5.toInt(), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 5f)
            c.drawLine(104f, 190f, 152f, 190f, lineP(0xFF546E7A.toInt(), 6f))
        })
        add(id++, "Tech", "Desktop computer", "desktop computer monitor pc screen tech", art = { c, _ ->
            screenDevice(c, 28f, 30f, 228f, 164f)
            c.drawRect(112f, 164f, 144f, 204f, fillP().apply { color = 0xFF78909C.toInt() })
            gloss(c, roundRect(76f, 200f, 180f, 226f, 8f), 0xFFB0BEC5.toInt(), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 5f)
        })
        add(id++, "Tech", "Tablet", "tablet ipad screen touch device tech", art = { c, _ ->
            screenDevice(c, 56f, 14f, 200f, 242f)
            c.drawCircle(128f, 228f, 5f, fillP().apply { color = 0xFF90A4AE.toInt() })
        })
        add(id++, "Tech", "Robot waving", "robot waving hello ai bot machine android tech hi", frames = 2, fps = 2.5f, art = { c, f ->
            c.drawLine(128f, 40f, 128f, 64f, lineP(0xFF78909C.toInt(), 8f)); c.drawCircle(128f, 34f, 10f, fillP().apply { color = 0xFFE53935.toInt() })
            gloss(c, roundRect(56f, 64f, 200f, 156f, 24f), 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 0xFF37474F.toInt(), 6f)
            c.drawCircle(96f, 106f, 16f, fillP().apply { color = 0xFF00E5FF.toInt() }); c.drawCircle(160f, 106f, 16f, fillP().apply { color = 0xFF00E5FF.toInt() })
            c.drawArc(RectF(98f, 114f, 158f, 144f), 20f, 140f, false, lineP(0xFF37474F.toInt(), 6f))
            gloss(c, roundRect(80f, 160f, 176f, 238f, 14f), 0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 0xFF37474F.toInt(), 6f)
            c.save(); c.rotate(if (f == 0) -30f else 10f, 188f, 176f)
            gloss(c, roundRect(180f, 100f, 206f, 180f, 12f), 0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 0xFF37474F.toInt(), 5f)
            c.restore()
        })
        add(id++, "Tech", "AI chip", "ai chip processor cpu artificial intelligence tech circuit gpu", frames = 2, fps = 2f, art = { c, f ->
            for (i in 0 until 5) {
                val p = 84f + i * 22f
                c.drawLine(p, 48f, p, 70f, lineP(0xFFB0BEC5.toInt(), 8f)); c.drawLine(p, 186f, p, 208f, lineP(0xFFB0BEC5.toInt(), 8f))
                c.drawLine(48f, p, 70f, p, lineP(0xFFB0BEC5.toInt(), 8f)); c.drawLine(186f, p, 208f, p, lineP(0xFFB0BEC5.toInt(), 8f))
            }
            if (f == 0) glow(c, 128f, 128f, 100f, 0xFF00E5FF.toInt())
            gloss(c, roundRect(66f, 66f, 190f, 190f, 14f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF00E5FF.toInt(), 6f)
            txt(c, "AI", 128f, 128f, 80f, 0xFF00E5FF.toInt(), 80f)
        })
        add(id++, "Tech", "Wi-Fi", "wifi wireless signal internet connection network online", frames = 4, fps = 3f, art = { c, f ->
            val n = intArrayOf(3, 1, 2, 3)[f]
            c.drawCircle(128f, 200f, 14f, fillP().apply { color = 0xFF1E88E5.toInt() })
            for (k in 0 until n) {
                val r = 46f + k * 44f
                c.drawArc(RectF(128f - r, 200f - r, 128f + r, 200f + r), 225f, 90f, false, lineP(0xFF1E88E5.toInt(), 18f))
            }
        })
        add(id++, "Tech", "Bluetooth", "bluetooth wireless connect pair device symbol", art = { c, _ ->
            disc(c, 128f, 128f, 112f, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 8f)
            c.drawPath(Path().apply { moveTo(88f, 90f); lineTo(168f, 166f); lineTo(128f, 202f); lineTo(128f, 54f); lineTo(168f, 90f); lineTo(88f, 166f) }, lineP(WHITE, 14f))
        })
        add(id++, "Tech", "Battery charging", "battery charging power charge energy bolt phone full", frames = 4, fps = 2f, art = { c, f ->
            val lvl = intArrayOf(4, 1, 2, 3)[f]
            c.drawRoundRect(RectF(26f, 70f, 214f, 186f), 20f, 20f, lineP(INK, 10f))
            c.drawRoundRect(RectF(214f, 108f, 236f, 148f), 6f, 6f, fillP().apply { color = INK })
            for (i in 0 until lvl) c.drawRoundRect(RectF(40f + i * 44f, 84f, 76f + i * 44f, 172f), 8f, 8f, fillP().apply { color = 0xFF00E676.toInt() })
            c.drawPath(Path().apply { moveTo(136f, 56f); lineTo(94f, 134f); lineTo(124f, 134f); lineTo(116f, 202f); lineTo(166f, 112f); lineTo(134f, 112f); close() }, fillP().apply { color = 0xFFFFEA00.toInt() })
        })
        add(id++, "Tech", "Low battery", "battery low warning empty power red charge needed", frames = 2, fps = 2f, art = { c, f ->
            c.drawRoundRect(RectF(26f, 70f, 214f, 186f), 20f, 20f, lineP(INK, 10f))
            c.drawRoundRect(RectF(214f, 108f, 236f, 148f), 6f, 6f, fillP().apply { color = INK })
            if (f == 0) c.drawRoundRect(RectF(40f, 84f, 76f, 172f), 8f, 8f, fillP().apply { color = 0xFFFF1744.toInt() })
            txt(c, "!", 128f, 128f, 40f, 0xFFFF1744.toInt(), 80f)
        })
        add(id++, "Tech", "Full battery", "battery full charged power complete green", art = { c, _ ->
            c.drawRoundRect(RectF(26f, 70f, 214f, 186f), 20f, 20f, lineP(INK, 10f))
            c.drawRoundRect(RectF(214f, 108f, 236f, 148f), 6f, 6f, fillP().apply { color = INK })
            for (i in 0 until 4) c.drawRoundRect(RectF(40f + i * 44f, 84f, 76f + i * 44f, 172f), 8f, 8f, fillP().apply { color = 0xFF00E676.toInt() })
        })
        for ((up, n) in listOf(false to "Download", true to "Upload")) {
            add(id++, "Tech", n, "$n ${if (up) "upload send file cloud up" else "download save file get down"} arrow transfer", frames = 3, fps = 3f, art = { c, f ->
                c.drawPath(Path().apply { moveTo(40f, 150f); lineTo(40f, 214f); lineTo(216f, 214f); lineTo(216f, 150f) }, lineP(0xFF37474F.toInt(), 14f))
                c.save(); c.translate(0f, if (up) 100f - f * 16f - 20f else f * 16f + 20f)
                c.save(); c.scale(0.9f, 0.9f, 128f, 60f)
                arrowShape(c, up, 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt())
                c.restore(); c.restore()
            })
        }
        add(id++, "Tech", "Cloud storage", "cloud storage online backup upload internet data drive", frames = 2, fps = 2f, art = { c, f ->
            val cl = Path().apply { addCircle(86f, 140f, 48f, Path.Direction.CW); addCircle(138f, 104f, 58f, Path.Direction.CW); addCircle(188f, 144f, 44f, Path.Direction.CW); addRoundRect(RectF(60f, 140f, 220f, 190f), 24f, 24f, Path.Direction.CW) }
            gloss(c, cl, 0xFFE3F2FD.toInt(), 0xFF90CAF9.toInt(), 0xFF1565C0.toInt(), 7f)
            c.drawLine(128f, 176f - f * 8f, 128f, 128f - f * 8f, lineP(0xFF1565C0.toInt(), 12f))
            c.drawPath(Path().apply { moveTo(104f, 136f - f * 8f); lineTo(128f, 106f - f * 8f); lineTo(152f, 136f - f * 8f) }, lineP(0xFF1565C0.toInt(), 12f))
        })
        add(id++, "Tech", "Fingerprint scan", "fingerprint scan security biometric identity touch id", frames = 4, fps = 4f, art = { c, f ->
            for (k in 0 until 5) {
                val r = 20f + k * 18f
                c.drawArc(RectF(128f - r, 128f - r, 128f + r, 128f + r), 200f + k * 10f, 250f - k * 20f, false, lineP(0xFF00E5FF.toInt(), 8f))
            }
            val y = 50f + f * 52f
            c.drawLine(30f, y, 226f, y, lineP(0x5500E5FF, 20f)); c.drawLine(30f, y, 226f, y, lineP(WHITE, 4f))
        })
        add(id++, "Tech", "Face scan", "face scan recognition id security biometric camera detect", frames = 4, fps = 4f, art = { c, f ->
            val p = lineP(0xFF00E5FF.toInt(), 12f)
            val a = 24f; val b = 232f; val l = 50f
            c.drawLine(a, a, a + l, a, p); c.drawLine(a, a, a, a + l, p); c.drawLine(b, a, b - l, a, p); c.drawLine(b, a, b, a + l, p)
            c.drawLine(a, b, a + l, b, p); c.drawLine(a, b, a, b - l, p); c.drawLine(b, b, b - l, b, p); c.drawLine(b, b, b, b - l, p)
            c.drawOval(RectF(84f, 70f, 172f, 188f), lineP(WHITE, 6f))
            c.drawCircle(108f, 116f, 7f, fillP().apply { color = WHITE }); c.drawCircle(148f, 116f, 7f, fillP().apply { color = WHITE })
            c.drawArc(RectF(106f, 130f, 150f, 166f), 20f, 140f, false, lineP(WHITE, 5f))
            val y = 52f + f * 50f
            c.drawLine(34f, y, 222f, y, lineP(0x5500E5FF, 18f)); c.drawLine(34f, y, 222f, y, lineP(0xFF00E5FF.toInt(), 4f))
        })
        add(id++, "Tech", "Satellite", "satellite space orbit signal communication gps antenna", live = 7, art = { c, _ ->
            c.save(); c.rotate(-35f, 128f, 128f)
            gloss(c, roundRect(96f, 96f, 160f, 160f, 10f), 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), GOLDE, 5f)
            for (side in listOf(0f, 1f)) {
                val x0 = if (side == 0f) 8f else 168f
                gloss(c, roundRect(x0, 100f, x0 + 80f, 156f, 4f), 0xFF42A5F5.toInt(), 0xFF0D47A1.toInt(), 0xFF0B2A5F.toInt(), 4f)
                for (i in 1..3) c.drawLine(x0 + i * 20f, 100f, x0 + i * 20f, 156f, lineP(0x88FFFFFF.toInt(), 3f))
            }
            c.drawLine(128f, 96f, 128f, 58f, lineP(0xFFB0BEC5.toInt(), 6f)); c.drawCircle(128f, 52f, 9f, fillP().apply { color = 0xFFE53935.toInt() })
            c.restore()
        })
        add(id++, "Tech", "Computer mouse", "computer mouse click pointer pc cursor", frames = 2, fps = 2f, art = { c, f ->
            val m = Path().apply { addRoundRect(RectF(84f, 26f, 172f, 234f), 44f, 44f, Path.Direction.CW) }
            gloss(c, m, 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 0xFF37474F.toInt(), 7f)
            if (f == 1) c.drawArc(RectF(84f, 26f, 172f, 100f), 180f, 90f, true, fillP().apply { color = 0x6600E5FF })
            c.drawLine(84f, 112f, 172f, 112f, lineP(0xFF37474F.toInt(), 5f)); c.drawLine(128f, 28f, 128f, 112f, lineP(0xFF37474F.toInt(), 5f))
            c.drawRoundRect(RectF(120f, 54f, 136f, 90f), 6f, 6f, fillP().apply { color = 0xFF455A64.toInt() })
        })
        add(id++, "Tech", "Keyboard typing", "keyboard typing keys type write computer input", frames = 3, fps = 4f, art = { c, f ->
            gloss(c, roundRect(8f, 60f, 248f, 200f, 16f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 6f)
            val pressed = intArrayOf(5, 11, 17)[f]
            var n = 0
            for (r in 0 until 3) for (k in 0 until 7) {
                val on = n == pressed
                c.drawRoundRect(RectF(20f + k * 31f, 76f + r * 38f + (if (on) 3f else 0f), 44f + k * 31f, 104f + r * 38f), 5f, 5f, fillP().apply { color = if (on) 0xFF00E5FF.toInt() else 0xFFECEFF1.toInt() })
                n++
            }
            c.drawRoundRect(RectF(60f, 174f, 196f, 192f), 5f, 5f, fillP().apply { color = 0xFFECEFF1.toInt() })
        })
        add(id++, "Tech", "Circuit board", "circuit board electronics chip tech pcb wires hardware", frames = 2, fps = 2f, art = { c, f ->
            gloss(c, roundRect(14f, 14f, 242f, 242f, 18f), 0xFF2E7D32.toInt(), 0xFF1B5E20.toInt(), 0xFF0B3D10.toInt(), 6f)
            val tr = lineP(0xFFC8E6C9.toInt(), 5f)
            c.drawPath(Path().apply { moveTo(40f, 60f); lineTo(120f, 60f); lineTo(150f, 90f); lineTo(216f, 90f) }, tr)
            c.drawPath(Path().apply { moveTo(40f, 128f); lineTo(100f, 128f); lineTo(130f, 160f); lineTo(216f, 160f) }, tr)
            c.drawPath(Path().apply { moveTo(40f, 200f); lineTo(150f, 200f); lineTo(176f, 176f); lineTo(216f, 176f) }, tr)
            val nodes = arrayOf(floatArrayOf(40f, 60f), floatArrayOf(216f, 90f), floatArrayOf(40f, 128f), floatArrayOf(216f, 160f), floatArrayOf(40f, 200f), floatArrayOf(216f, 176f))
            for (i in nodes.indices) c.drawCircle(nodes[i][0], nodes[i][1], 9f, fillP().apply { color = if ((i + f) % 2 == 0) 0xFFFFEA00.toInt() else 0xFFC8E6C9.toInt() })
            gloss(c, roundRect(96f, 100f, 156f, 150f, 6f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 3f)
        })
        add(id++, "Tech", "Hologram", "hologram projection future cube light 3d sci-fi tech", live = 7, art = { c, _ ->
            val cone = Path().apply { moveTo(88f, 200f); lineTo(168f, 200f); lineTo(214f, 40f); lineTo(42f, 40f); close() }
            c.drawPath(cone, fillP().apply { shader = LinearGradient(0f, 200f, 0f, 40f, 0xAA00E5FF.toInt(), 0x0000E5FF, Shader.TileMode.CLAMP) })
            val q = lineP(0xFFB2EBF2.toInt(), 5f)
            c.drawRect(98f, 80f, 158f, 140f, q); c.drawRect(116f, 62f, 176f, 122f, q)
            c.drawLine(98f, 80f, 116f, 62f, q); c.drawLine(158f, 80f, 176f, 62f, q); c.drawLine(98f, 140f, 116f, 122f, q); c.drawLine(158f, 140f, 176f, 122f, q)
            gloss(c, roundRect(52f, 200f, 204f, 232f, 14f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 5f)
        })
        add(id++, "Tech", "Glitch text", "glitch text effect error digital distortion rgb hack", frames = 3, fps = 8f, art = { c, f ->
            val o = floatArrayOf(8f, 14f, 4f)[f]
            fit(c, "GLITCH", 128f - o, 124f, 230f, 0xCCFF1744.toInt(), 72f)
            fit(c, "GLITCH", 128f + o, 132f, 230f, 0xCC00E5FF.toInt(), 72f)
            fit(c, "GLITCH", 128f, 128f, 230f, WHITE, 72f)
            c.drawRect(20f, 100f + f * 20f, 236f, 108f + f * 20f, fillP().apply { color = 0x88FFFFFF.toInt() })
        })
    }
}
